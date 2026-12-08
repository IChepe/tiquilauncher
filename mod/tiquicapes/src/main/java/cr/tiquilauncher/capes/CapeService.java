package cr.tiquilauncher.capes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Pregunta al servidor de TiquiLauncher qué capa usa cada jugador y carga su imagen.
 * Todo es asíncrono: mientras no haya respuesta, el jugador se ve con su capa normal.
 *
 * Una capa es una textura de 64·s × 32·s (s = escala). Las animadas traen además una tira con
 * la cara de afuera de cada fotograma (10s × 16s); al cambiar de fotograma se copia a la cara de
 * afuera y a las alas de la élitra, y se vuelve a subir la textura.
 */
public final class CapeService {
	/**
	 * Servidor de capas y alas. El launcher en modo desarrollo puede apuntarlo a un servidor de prueba
	 * en la propia máquina con -Dtiquicapes.api=http://127.0.0.1:PUERTO (solo se acepta localhost).
	 */
	static final String API = api();

	private static String api() {
		String dev = System.getProperty("tiquicapes.api", "");
		if (dev.matches("http://(127\\.0\\.0\\.1|localhost)(:\\d{1,5})?")) return dev;
		return "https://tiquilauncher-capes.tiquilauncher.workers.dev";
	}
	private static final long TTL_MS = 5 * 60_000;
	private static final long RETRY_MS = 60_000;
	private static final Pattern CAPE_ID = Pattern.compile("[a-z0-9_]{1,32}");
	private static final int MAX_SCALE = 16;
	private static final int MAX_FRAMES = 120;

	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	/** Cómo es una capa: escala de la textura y fotogramas (1 = fija). */
	private record Info(String id, int scale, int frames, int frameMs) {}

	/** Capa de cada jugador (info null = sin capa de TiquiLauncher). */
	private record Entry(Info info, long fetchedAt, boolean pending) {}

	/** Capa cargada. strip es null si no es animada. */
	private static final class Loaded {
		final ClientAsset.Texture asset;
		final DynamicTexture texture;
		final NativeImage strip;
		final Info info;
		int shown = 0;

		Loaded(ClientAsset.Texture asset, DynamicTexture texture, NativeImage strip, Info info) {
			this.asset = asset;
			this.texture = texture;
			this.strip = strip;
			this.info = info;
		}
	}

	private static final Map<UUID, Entry> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> TEXTURES = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	private CapeService() {}

	/** Textura de la capa de TiquiLauncher del jugador, o null si no tiene (o todavía no cargó). */
	public static ClientAsset.Texture capeFor(UUID id) {
		if (id == null) return null;
		long now = System.currentTimeMillis();
		Entry e = PLAYERS.get(id);
		if (e == null || (!e.pending() && now - e.fetchedAt() > TTL_MS)) {
			PLAYERS.put(id, new Entry(e == null ? null : e.info(), now, true));
			fetchPlayer(id, e == null ? null : e.info());
		}
		if (e == null || e.info() == null) return null;
		Loaded cape = TEXTURES.get(e.info().id());
		if (cape == null) return null;
		if (cape.strip != null && RenderSystem.isOnRenderThread()) animate(cape, now);
		return cape.asset;
	}

	/** Pone el fotograma que toca según el reloj (todas las capas iguales van sincronizadas). */
	private static void animate(Loaded cape, long now) {
		Info info = cape.info;
		int frame = (int) ((now / info.frameMs()) % info.frames());
		if (frame == cape.shown) return;
		cape.shown = frame;
		int s = info.scale(), fw = 10 * s, fh = 16 * s, top = frame * fh;
		NativeImage px = cape.texture.getPixels();
		if (px == null) return;
		// Cara de afuera (1,1)
		for (int y = 0; y < fh; y++) {
			for (int x = 0; x < fw; x++) px.setPixel(s + x, s + y, cape.strip.getPixel(x, top + y));
		}
		// Élitra: frente (24,2) y atrás (36,2), 10×20; la cara se estira de 16 a 20 filas.
		for (int y = 0; y < 20 * s; y++) {
			int sy = top + y * 16 / 20;
			for (int x = 0; x < fw; x++) {
				px.setPixel(24 * s + x, 2 * s + y, cape.strip.getPixel(x, sy));
				px.setPixel(36 * s + x, 2 * s + y, cape.strip.getPixel(fw - 1 - x, sy));
			}
		}
		cape.texture.upload();
	}

	private static HttpRequest get(String path) {
		return HttpRequest.newBuilder(URI.create(API + path))
			.timeout(Duration.ofSeconds(10))
			.header("User-Agent", "TiquiCapes/1.3")
			.GET()
			.build();
	}

	private static int intOr(JsonObject o, String key, int def) {
		JsonElement v = o.get(key);
		return v == null || !v.isJsonPrimitive() ? def : v.getAsInt();
	}

	private static Info parse(String body) {
		JsonObject o = JsonParser.parseString(body).getAsJsonObject();
		JsonElement cape = o.get("cape");
		if (cape == null || cape.isJsonNull()) return null;
		String id = cape.getAsString();
		int scale = intOr(o, "scale", 1), frames = intOr(o, "frames", 1), frameMs = intOr(o, "frameMs", 100);
		if (!CAPE_ID.matcher(id).matches() || scale < 1 || scale > MAX_SCALE || frames < 1 || frames > MAX_FRAMES || frameMs < 20) {
			return null;
		}
		return new Info(id, scale, frames, frameMs);
	}

	private static void fetchPlayer(UUID id, Info previous) {
		String uuid = id.toString().replace("-", "");
		HTTP.sendAsync(get("/v1/players/" + uuid), HttpResponse.BodyHandlers.ofString())
			.thenAccept(res -> {
				if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
				WingService.accept(id, res.body());
				Info info = parse(res.body());
				PLAYERS.put(id, new Entry(info, System.currentTimeMillis(), false));
				if (info != null) loadTexture(info);
			})
			.exceptionally(err -> {
				// Sin conexión o error: se reintenta en un minuto, conservando lo que había.
				PLAYERS.put(id, new Entry(previous, System.currentTimeMillis() - TTL_MS + RETRY_MS, false));
				return null;
			});
	}

	private static CompletableFuture<byte[]> bytes(String path, int max) {
		return HTTP.sendAsync(get(path), HttpResponse.BodyHandlers.ofByteArray()).thenApply(res -> {
			if (res.statusCode() != 200 || res.body().length > max) throw new IllegalStateException("Capa inválida");
			return res.body();
		});
	}

	private static void loadTexture(Info info) {
		String capeId = info.id();
		Loaded old = TEXTURES.get(capeId);
		if ((old != null && old.info.equals(info)) || !LOADING.add(capeId)) return;
		boolean animated = info.frames() > 1;
		CompletableFuture<byte[]> hd = bytes("/v1/capes/" + capeId + ".hd.png", 512 * 1024);
		CompletableFuture<byte[]> anim = animated
			? bytes("/v1/capes/" + capeId + ".anim.png", 2 * 1024 * 1024)
			: CompletableFuture.completedFuture(null);
		hd.thenCombine(anim, (hdBytes, animBytes) -> {
			// Las texturas se registran en el hilo de render.
			Minecraft.getInstance().execute(() -> register(info, hdBytes, animBytes));
			return null;
		}).exceptionally(err -> {
			LOADING.remove(capeId);
			return null;
		});
	}

	private static void register(Info info, byte[] hdBytes, byte[] animBytes) {
		String capeId = info.id();
		NativeImage image = null, strip = null;
		try {
			int s = info.scale();
			image = NativeImage.read(hdBytes);
			if (image.getWidth() != 64 * s || image.getHeight() != 32 * s) throw new IllegalStateException("Tamaño");
			if (animBytes != null) {
				strip = NativeImage.read(animBytes);
				if (strip.getWidth() != 10 * s || strip.getHeight() != 16 * s * info.frames()) throw new IllegalStateException("Tamaño");
			}
			Identifier location = Identifier.fromNamespaceAndPath("tiquicapes", "capes/" + capeId);
			DynamicTexture texture = new DynamicTexture(() -> "TiquiCapes " + capeId, image);
			Minecraft.getInstance().getTextureManager().register(location, texture); // libera la anterior
			Loaded previous = TEXTURES.put(capeId, new Loaded(new ClientAsset.ResourceTexture(location, location), texture, strip, info));
			if (previous != null && previous.strip != null) previous.strip.close();
		} catch (Exception ex) {
			if (image != null) image.close();
			if (strip != null) strip.close();
		} finally {
			LOADING.remove(capeId);
		}
	}
}
