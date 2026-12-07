package cr.tiquilauncher.capes;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Pregunta al servidor de TiquiLauncher qué capa usa cada jugador y carga su imagen.
 * Todo es asíncrono: mientras no haya respuesta, el jugador se ve con su capa normal.
 */
public final class CapeService {
	private static final String API = "https://tiquilauncher-capes.tiquilauncher.workers.dev";
	private static final long TTL_MS = 5 * 60_000;
	private static final long RETRY_MS = 60_000;
	private static final Pattern CAPE_ID = Pattern.compile("[a-z0-9_]{1,32}");

	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	/** Capa de cada jugador (null = sin capa de TiquiLauncher). */
	private record Entry(String cape, long fetchedAt, boolean pending) {}

	private static final Map<UUID, Entry> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, ClientAsset.Texture> TEXTURES = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	private CapeService() {}

	/** Textura de la capa de TiquiLauncher del jugador, o null si no tiene (o todavía no cargó). */
	public static ClientAsset.Texture capeFor(UUID id) {
		if (id == null) return null;
		long now = System.currentTimeMillis();
		Entry e = PLAYERS.get(id);
		if (e == null || (!e.pending() && now - e.fetchedAt() > TTL_MS)) {
			PLAYERS.put(id, new Entry(e == null ? null : e.cape(), now, true));
			fetchPlayer(id, e == null ? null : e.cape());
		}
		if (e == null || e.cape() == null) return null;
		return TEXTURES.get(e.cape());
	}

	private static HttpRequest get(String path) {
		return HttpRequest.newBuilder(URI.create(API + path))
			.timeout(Duration.ofSeconds(10))
			.header("User-Agent", "TiquiCapes/1.0")
			.GET()
			.build();
	}

	private static void fetchPlayer(UUID id, String previous) {
		String uuid = id.toString().replace("-", "");
		HTTP.sendAsync(get("/v1/players/" + uuid), HttpResponse.BodyHandlers.ofString())
			.thenAccept(res -> {
				if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
				JsonElement cape = JsonParser.parseString(res.body()).getAsJsonObject().get("cape");
				String capeId = cape == null || cape.isJsonNull() ? null : cape.getAsString();
				if (capeId != null && !CAPE_ID.matcher(capeId).matches()) capeId = null;
				PLAYERS.put(id, new Entry(capeId, System.currentTimeMillis(), false));
				if (capeId != null) loadTexture(capeId);
			})
			.exceptionally(err -> {
				// Sin conexión o error: se reintenta en un minuto, conservando lo que había.
				PLAYERS.put(id, new Entry(previous, System.currentTimeMillis() - TTL_MS + RETRY_MS, false));
				return null;
			});
	}

	private static void loadTexture(String capeId) {
		if (TEXTURES.containsKey(capeId) || !LOADING.add(capeId)) return;
		HTTP.sendAsync(get("/v1/capes/" + capeId + ".png"), HttpResponse.BodyHandlers.ofByteArray())
			.thenAccept(res -> {
				byte[] bytes = res.body();
				if (res.statusCode() != 200 || bytes.length > 64 * 1024) {
					throw new IllegalStateException("Capa inválida");
				}
				// Las texturas se registran en el hilo de render.
				Minecraft.getInstance().execute(() -> {
					try {
						NativeImage image = NativeImage.read(bytes);
						if (image.getWidth() != 64 || image.getHeight() != 32) {
							image.close();
							LOADING.remove(capeId);
							return;
						}
						Identifier location = Identifier.fromNamespaceAndPath("tiquicapes", "capes/" + capeId);
						Minecraft.getInstance().getTextureManager()
							.register(location, new DynamicTexture(() -> "TiquiCapes " + capeId, image));
						TEXTURES.put(capeId, new ClientAsset.ResourceTexture(location, location));
					} catch (Exception ex) {
						LOADING.remove(capeId);
					}
				});
			})
			.exceptionally(err -> {
				LOADING.remove(capeId);
				return null;
			});
	}
}
