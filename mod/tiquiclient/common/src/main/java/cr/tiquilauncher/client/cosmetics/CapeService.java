package cr.tiquilauncher.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.platform.Game;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Pregunta al servidor de TiquiLauncher qué capa y qué alas usa cada jugador y carga la imagen de la capa.
 * Todo es asíncrono: mientras no haya respuesta, el jugador se ve con su capa normal.
 *
 * Una capa es una textura de 64·s × 32·s (s = escala). Las animadas traen además una tira con
 * la cara de afuera de cada fotograma (10s × 16s); al cambiar de fotograma se copia a la cara de
 * afuera y a las alas de la élitra, y se vuelve a subir la textura.
 */
public final class CapeService {
	/** Quien lleva algo puesto se vuelve a consultar antes, para ver pronto sus cambios. */
	private static final long TTL_MS = 5 * 60_000, WORN_TTL_MS = 2 * 60_000;
	private static final long RETRY_MS = 60_000;
	private static final Pattern CAPE_ID = Pattern.compile("[a-z0-9_]{1,32}");
	private static final int MAX_SCALE = 16;
	private static final int MAX_FRAMES = 120;

	/** Cómo es una capa: escala de la textura y fotogramas (1 = fija). */
	private static final class Info {
		final String id;
		final int scale, frames, frameMs;

		Info(String id, int scale, int frames, int frameMs) {
			this.id = id;
			this.scale = scale;
			this.frames = frames;
			this.frameMs = frameMs;
		}

		boolean same(Info o) {
			return id.equals(o.id) && scale == o.scale && frames == o.frames && frameMs == o.frameMs;
		}
	}

	/** Capa de cada jugador (info null = sin capa de TiquiLauncher). */
	private static final class Entry {
		final Info info;
		final long fetchedAt;
		final boolean pending;

		Entry(Info info, long fetchedAt, boolean pending) {
			this.info = info;
			this.fetchedAt = fetchedAt;
			this.pending = pending;
		}
	}

	/** Capa cargada. strip es null si no es animada. */
	private static final class Loaded {
		final Info info;
		final Object texture;
		final int[] pixels, strip;
		int shown;

		Loaded(Info info, Object texture, int[] pixels, int[] strip) {
			this.info = info;
			this.texture = texture;
			this.pixels = pixels;
			this.strip = strip;
		}
	}

	private static final Map<UUID, Entry> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> TEXTURES = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	/** Entrada del jugador; si no hay o ya venció, se pregunta al servidor en segundo plano. */
	private static Entry entry(UUID id) {
		long now = System.currentTimeMillis();
		Entry e = PLAYERS.get(id);
		if (e == null || (!e.pending && now - e.fetchedAt > (e.info != null || WingService.wears(id) || HatService.wears(id) || PetService.wears(id) ? WORN_TTL_MS : TTL_MS))) {
			Info previous = e == null ? null : e.info;
			PLAYERS.put(id, new Entry(previous, now, true));
			Api.POOL.execute(() -> fetch(id, previous));
		}
		return e;
	}

	static void ask(UUID id) {
		entry(id);
	}

	/** Cambio hecho en este juego: se aplica ya, sin esperar al servidor. */
	static void wear(UUID id, JsonObject o) {
		Info info = parse(o);
		PLAYERS.put(id, new Entry(info, System.currentTimeMillis(), false));
		if (info != null) Api.POOL.execute(() -> load(info));
	}

	/** Vuelve a preguntar por este jugador. */
	static void refresh(UUID id) {
		Entry e = PLAYERS.get(id);
		Api.POOL.execute(() -> fetch(id, e == null ? null : e.info));
	}

	/** Id de la capa del jugador, o null. */
	public static String capeId(UUID id) {
		Entry e = id == null ? null : entry(id);
		return e == null || e.info == null ? null : e.info.id;
	}

	/** Textura (de Game.createTexture) de la capa de TiquiLauncher del jugador, o null si no tiene o no ha cargado. */
	public static Object capeFor(UUID id) {
		if (id == null || !ClientSettings.CAPES.on()) return null;
		Entry e = entry(id);
		if (e == null || e.info == null) return null;
		Loaded cape = TEXTURES.get(e.info.id);
		if (cape == null) return null;
		if (cape.strip != null && Game.get().onRenderThread()) animate(cape);
		return cape.texture;
	}

	/** Pone el fotograma que toca según el reloj (todas las capas iguales van sincronizadas). */
	private static void animate(Loaded cape) {
		Info info = cape.info;
		int frame = (int) ((System.currentTimeMillis() / info.frameMs) % info.frames);
		if (frame == cape.shown) return;
		cape.shown = frame;
		int s = info.scale, w = 64 * s, fw = 10 * s, fh = 16 * s, top = frame * fh;
		// Cara de afuera (1,1)
		for (int y = 0; y < fh; y++) System.arraycopy(cape.strip, (top + y) * fw, cape.pixels, (s + y) * w + s, fw);
		// Élitra: frente (24,2) y atrás (36,2), 10×20; la cara se estira de 16 a 20 filas.
		for (int y = 0; y < 20 * s; y++) {
			int src = (top + y * 16 / 20) * fw, dst = (2 * s + y) * w;
			for (int x = 0; x < fw; x++) {
				cape.pixels[dst + 24 * s + x] = cape.strip[src + x];
				cape.pixels[dst + 36 * s + x] = cape.strip[src + fw - 1 - x];
			}
		}
		Game.get().updateTexture(cape.texture, cape.pixels);
	}

	static int intOr(JsonObject o, String key, int def) {
		JsonElement v = o.get(key);
		return v == null || !v.isJsonPrimitive() ? def : v.getAsInt();
	}

	private static Info parse(JsonObject o) {
		JsonElement cape = o.get("cape");
		if (cape == null || cape.isJsonNull()) return null;
		String id = cape.getAsString();
		int scale = intOr(o, "scale", 1), frames = intOr(o, "frames", 1), frameMs = intOr(o, "frameMs", 100);
		if (!CAPE_ID.matcher(id).matches() || scale < 1 || scale > MAX_SCALE || frames < 1 || frames > MAX_FRAMES || frameMs < 20) return null;
		return new Info(id, scale, frames, frameMs);
	}

	private static void fetch(UUID id, Info previous) {
		try {
			String body = new String(Api.get("/v1/players/" + id.toString().replace("-", ""), 64 * 1024), StandardCharsets.UTF_8);
			JsonObject o = new JsonParser().parse(body).getAsJsonObject();
			Wardrobe.overlay(id, o);
			WingService.accept(id, o);
			HatService.accept(id, o);
			PetService.accept(id, o);
			Info info = parse(o);
			PLAYERS.put(id, new Entry(info, System.currentTimeMillis(), false));
			if (info != null) load(info);
		} catch (Exception e) {
			// Sin conexión o error: se reintenta en un minuto, conservando lo que había.
			PLAYERS.put(id, new Entry(previous, System.currentTimeMillis() - (previous != null ? WORN_TTL_MS : TTL_MS) + RETRY_MS, false));
		}
	}

	private static void load(Info info) {
		Loaded old = TEXTURES.get(info.id);
		if ((old != null && old.info.same(info)) || !LOADING.add(info.id)) return;
		try {
			int s = info.scale;
			int[] pixels = Api.image("/v1/capes/" + info.id + ".hd.png", 64 * s, 32 * s, 512 * 1024);
			int[] strip = info.frames > 1 ? Api.image("/v1/capes/" + info.id + ".anim.png", 10 * s, 16 * s * info.frames, 2 * 1024 * 1024) : null;
			// Las texturas se registran en el hilo de render.
			Game.get().execute(() -> TEXTURES.put(info.id, new Loaded(info, Game.get().createTexture("capes/" + info.id, 64 * s, 32 * s, pixels), pixels, strip)));
		} catch (Exception ignored) {
			// se vuelve a intentar cuando venza la entrada del jugador
		} finally {
			LOADING.remove(info.id);
		}
	}

	private CapeService() {
	}
}
