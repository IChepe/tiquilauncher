package cr.tiquilauncher.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.platform.Game;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Alas de TiquiLauncher. El servidor dice qué alas usa cada jugador (en la misma respuesta que la
 * capa, ver {@link CapeService}); aquí se cargan sus texturas y se lleva el estado de su aleteo.
 *
 * Una textura de alas es UN ala (la derecha vista desde atrás, la raíz a la izquierda); la otra es
 * su espejo. Trae sus capas de profundidad una al lado de la otra (w pixels cada una: la 0 pegada
 * a la espalda, las siguientes más afuera) y, si es animada, los fotogramas uno debajo de otro.
 */
public final class WingService {
	private static final Pattern WING_ID = Pattern.compile("[a-z0-9_]{1,32}");
	private static final int MAX_SIDE = 128, MAX_LAYERS = 4, MAX_FRAMES = 64;

	/** Cómo son unas alas. flap: bird | bat | flutter | hover. glowMask: un bit por capa que brilla. */
	static final class Info {
		String id, flap;
		int w, h, layers, rootX, rootY, joint, frames, frameMs, glowMask;
		float size;

		boolean glows(int layer) {
			return (glowMask >> layer & 1) != 0;
		}

		String key() {
			return id + '|' + flap + '|' + w + '|' + h + '|' + layers + '|' + rootX + '|' + rootY + '|' + joint + '|' + frames + '|' + frameMs + '|' + glowMask + '|' + size;
		}
	}

	/** Alas listas para dibujar: textura con el fotograma actual y los bordes de cada fotograma. */
	public static final class Loaded {
		final Info info;
		public final Object texture;
		final int[] pixels, strip;
		/** Por fotograma y capa: bordes como {x, y, lado} (lado 0 izq, 1 der, 2 arriba, 3 abajo). */
		final int[][][] edges;
		int shown;

		Loaded(Info info, Object texture, int[] pixels, int[] strip, int[][][] edges) {
			this.info = info;
			this.texture = texture;
			this.pixels = pixels;
			this.strip = strip;
			this.edges = edges;
		}
	}

	/** Estado del aleteo de cada jugador (se suaviza entre fotogramas). */
	static final class Motion {
		float phase, speed, amp, spread, fold;
		private long last;

		/** Segundos desde la última vez que se dibujó este jugador (máx. 0,1). */
		float tick() {
			long now = System.nanoTime();
			float dt = last == 0 ? 0f : Math.min(0.1f, (now - last) / 1e9f);
			last = now;
			return dt;
		}
	}

	private static final Map<UUID, Info> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> TEXTURES = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, Motion> MOTION = new ConcurrentHashMap<>();

	/** Lee el campo "wings" de la respuesta del servidor para un jugador. */
	static void accept(UUID id, JsonObject o) {
		Info info = set(id, o);
		if (info != null) load(info);
	}

	/** Cambio hecho en este juego: se aplica ya y la textura carga en segundo plano. */
	static void wear(UUID id, JsonObject o) {
		Info info = set(id, o);
		if (info != null) Api.POOL.execute(() -> load(info));
	}

	static boolean wears(UUID id) {
		return PLAYERS.containsKey(id);
	}

	private static Info set(UUID id, JsonObject o) {
		Info info = null;
		try {
			JsonElement w = o.get("wings");
			if (w != null && w.isJsonObject()) info = parse(w.getAsJsonObject());
		} catch (Exception ignored) {
			// respuesta rara: sin alas
		}
		if (info == null) {
			PLAYERS.remove(id);
			return null;
		}
		PLAYERS.put(id, info);
		return info;
	}

	private static Info parse(JsonObject o) {
		JsonElement idEl = o.get("id");
		if (idEl == null || !idEl.isJsonPrimitive()) return null;
		Info i = new Info();
		i.id = idEl.getAsString();
		i.w = CapeService.intOr(o, "w", 48);
		i.h = CapeService.intOr(o, "h", 40);
		i.frames = CapeService.intOr(o, "frames", 1);
		i.frameMs = CapeService.intOr(o, "frameMs", 100);
		i.rootX = CapeService.intOr(o, "rootX", 1);
		i.rootY = CapeService.intOr(o, "rootY", 13);
		i.joint = Math.max(1, Math.min(i.w - 1, CapeService.intOr(o, "joint", i.w / 2)));
		i.flap = o.has("flap") ? o.get("flap").getAsString() : "bird";
		i.layers = CapeService.intOr(o, "layers", 1);
		i.size = o.has("size") ? o.get("size").getAsFloat() : 1f;
		if (!WING_ID.matcher(i.id).matches() || i.w < 4 || i.h < 4 || i.w > MAX_SIDE || i.h > MAX_SIDE || i.layers < 1 || i.layers > MAX_LAYERS
				|| i.frames < 1 || i.frames > MAX_FRAMES || i.frameMs < 20 || !(i.size >= 0.3f && i.size <= 2f)) return null;
		i.glowMask = o.has("glowMask") ? CapeService.intOr(o, "glowMask", 0)
				: (o.has("glow") && o.get("glow").getAsBoolean() ? (1 << i.layers) - 1 : 0);
		return i;
	}

	/** Id de las alas del jugador, o null. */
	public static String wingsId(UUID id) {
		if (id == null) return null;
		CapeService.ask(id);
		Info i = PLAYERS.get(id);
		return i == null ? null : i.id;
	}

	/** Alas del jugador listas para dibujar, o null. Avanza la animación de la textura. */
	public static Loaded wingsFor(UUID id) {
		if (id == null || !ClientSettings.WINGS.on()) return null;
		CapeService.ask(id); // asegura que se pregunte al servidor por este jugador
		Info info = PLAYERS.get(id);
		if (info == null) return null;
		Loaded l = TEXTURES.get(info.id);
		if (l == null || !l.info.key().equals(info.key())) return null;
		if (l.strip != null && Game.get().onRenderThread()) animate(l);
		return l;
	}

	static Motion motion(UUID id) {
		return MOTION.computeIfAbsent(id, k -> new Motion());
	}

	private static void animate(Loaded l) {
		Info info = l.info;
		int frame = (int) ((System.currentTimeMillis() / info.frameMs) % info.frames);
		if (frame == l.shown) return;
		l.shown = frame;
		System.arraycopy(l.strip, frame * l.pixels.length, l.pixels, 0, l.pixels.length);
		Game.get().updateTexture(l.texture, l.pixels);
	}

	private static void load(Info info) {
		Loaded old = TEXTURES.get(info.id);
		if ((old != null && old.info.key().equals(info.key())) || !LOADING.add(info.id)) return;
		try {
			int fullW = info.w * info.layers;
			int[] strip = Api.image("/v1/wings/" + info.id + ".png", fullW, info.h * info.frames, 2 * 1024 * 1024);
			int[] pixels = Arrays.copyOf(strip, fullW * info.h);
			int[][][] edges = new int[info.frames][info.layers][];
			for (int f = 0; f < info.frames; f++)
				for (int l = 0; l < info.layers; l++) edges[f][l] = edges(strip, info, f, l);
			Game.get().execute(() -> TEXTURES.put(info.id, new Loaded(info,
					Game.get().createTexture("wings/" + info.id, fullW, info.h, pixels), pixels, info.frames > 1 ? strip : null, edges)));
		} catch (Exception ignored) {
			// se vuelve a intentar cuando venza la entrada del jugador
		} finally {
			LOADING.remove(info.id);
		}
	}

	private static boolean opaque(int[] img, Info info, int f, int l, int x, int y) {
		if (x < 0 || y < 0 || x >= info.w || y >= info.h) return false;
		return img[(f * info.h + y) * info.w * info.layers + l * info.w + x] >>> 24 > 16;
	}

	/** Lados de cada pixel opaco que dan a un pixel transparente: ahí va el grosor del ala. */
	private static int[] edges(int[] img, Info info, int f, int l) {
		int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
		int[] out = new int[info.w * info.h * 4 * 3];
		int n = 0;
		for (int y = 0; y < info.h; y++)
			for (int x = 0; x < info.w; x++) {
				if (!opaque(img, info, f, l, x, y)) continue;
				for (int d = 0; d < 4; d++) {
					if (opaque(img, info, f, l, x + dirs[d][0], y + dirs[d][1])) continue;
					out[n++] = x;
					out[n++] = y;
					out[n++] = d;
				}
			}
		return Arrays.copyOf(out, n);
	}

	private WingService() {
	}
}
