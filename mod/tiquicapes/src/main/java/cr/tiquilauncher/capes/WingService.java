package cr.tiquilauncher.capes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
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
 * Alas de TiquiLauncher. El servidor dice qué alas usa cada jugador (en la misma respuesta que la
 * capa, ver {@link CapeService}); aquí se cargan sus texturas y se lleva el estado de su aleteo.
 *
 * Una textura de alas es UN ala (la derecha vista desde atrás, la raíz a la izquierda); la otra es
 * su espejo. Trae sus capas de profundidad una al lado de la otra (w pixels cada una: la 0 pegada
 * a la espalda, las siguientes más afuera) y, si es animada, los fotogramas uno debajo de otro.
 */
public final class WingService {
	private static final String API = CapeService.API;
	private static final Pattern WING_ID = Pattern.compile("[a-z0-9_]{1,32}");
	private static final int MAX_SIDE = 128;
	private static final int MAX_LAYERS = 4;
	private static final int MAX_FRAMES = 64;

	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	/** Cómo son unas alas. flap: bird | bat | flutter | hover. glowMask: un bit por capa que brilla. */
	public record Info(String id, int w, int h, int layers, int rootX, int rootY, int joint, int frames, int frameMs,
	                   String flap, int glowMask, float size) {
		public boolean glows(int layer) {
			return (glowMask >> layer & 1) != 0;
		}
	}

	/** Alas listas para dibujar: textura con el fotograma actual y los bordes de cada fotograma. */
	public static final class Loaded {
		public final Info info;
		public final Identifier location;
		final DynamicTexture texture;
		final NativeImage strip;
		/** Por fotograma y capa: bordes como {x, y, lado} (lado 0 izq, 1 der, 2 arriba, 3 abajo). */
		final int[][][] edges;
		int shown = 0;

		Loaded(Info info, Identifier location, DynamicTexture texture, NativeImage strip, int[][][] edges) {
			this.info = info;
			this.location = location;
			this.texture = texture;
			this.strip = strip;
			this.edges = edges;
		}

		public int[] edges(int layer) {
			return edges[shown][layer];
		}
	}

	/** Estado del aleteo de cada jugador (se suaviza entre fotogramas). */
	public static final class Motion {
		public float phase, speed, amp, spread, fold;
		long last;
	}

	private static final Map<UUID, Info> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> TEXTURES = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, Motion> MOTION = new ConcurrentHashMap<>();

	private WingService() {}

	/** Lee el campo "wings" de la respuesta del servidor para un jugador. */
	static void accept(UUID id, String body) {
		Info info = null;
		try {
			JsonObject o = JsonParser.parseString(body).getAsJsonObject();
			JsonElement w = o.get("wings");
			if (w != null && w.isJsonObject()) info = parse(w.getAsJsonObject());
		} catch (Exception ignored) {
			// respuesta rara: sin alas
		}
		if (info == null) {
			PLAYERS.remove(id);
			return;
		}
		PLAYERS.put(id, info);
		load(info);
	}

	private static int intOr(JsonObject o, String key, int def) {
		JsonElement v = o.get(key);
		return v == null || !v.isJsonPrimitive() ? def : v.getAsInt();
	}

	private static Info parse(JsonObject o) {
		JsonElement idEl = o.get("id");
		if (idEl == null || !idEl.isJsonPrimitive()) return null;
		String id = idEl.getAsString();
		int w = intOr(o, "w", 48), h = intOr(o, "h", 40);
		int frames = intOr(o, "frames", 1), frameMs = intOr(o, "frameMs", 100);
		int rootX = intOr(o, "rootX", 1), rootY = intOr(o, "rootY", 13), joint = intOr(o, "joint", w / 2);
		String flap = o.has("flap") ? o.get("flap").getAsString() : "bird";
		int layers = intOr(o, "layers", 1);
		int glowMask = o.has("glowMask") ? intOr(o, "glowMask", 0)
			: (o.has("glow") && o.get("glow").getAsBoolean() ? (1 << layers) - 1 : 0);
		float size = o.has("size") ? o.get("size").getAsFloat() : 1f;
		if (!WING_ID.matcher(id).matches() || w < 4 || h < 4 || w > MAX_SIDE || h > MAX_SIDE
			|| layers < 1 || layers > MAX_LAYERS || frames < 1 || frames > MAX_FRAMES || frameMs < 20 || size < 0.3f || size > 2f) return null;
		return new Info(id, w, h, layers, rootX, rootY, Math.max(1, Math.min(w - 1, joint)), frames, frameMs, flap, glowMask, size);
	}

	/** Alas del jugador listas para dibujar, o null. Avanza la animación de la textura. */
	public static Loaded wingsFor(UUID id) {
		if (id == null) return null;
		CapeService.capeFor(id); // asegura que se pregunte al servidor por este jugador
		Info info = PLAYERS.get(id);
		if (info == null) return null;
		Loaded l = TEXTURES.get(info.id());
		if (l == null || !l.info.equals(info)) return null;
		if (info.frames() > 1 && RenderSystem.isOnRenderThread()) animate(l);
		return l;
	}

	public static Motion motion(UUID id) {
		return MOTION.computeIfAbsent(id, k -> new Motion());
	}

	/** Segundos desde la última vez que se dibujó este jugador (máx. 0,1). */
	public static float tick(Motion m) {
		long now = System.nanoTime();
		float dt = m.last == 0 ? 0f : Math.min(0.1f, (now - m.last) / 1e9f);
		m.last = now;
		return dt;
	}

	private static void animate(Loaded l) {
		Info info = l.info;
		int frame = (int) ((System.currentTimeMillis() / info.frameMs()) % info.frames());
		if (frame == l.shown) return;
		NativeImage px = l.texture.getPixels();
		if (px == null) return;
		l.shown = frame;
		int top = frame * info.h();
		for (int y = 0; y < info.h(); y++)
			for (int x = 0; x < info.w() * info.layers(); x++) px.setPixel(x, y, l.strip.getPixel(x, top + y));
		l.texture.upload();
	}

	private static void load(Info info) {
		Loaded old = TEXTURES.get(info.id());
		if ((old != null && old.info.equals(info)) || !LOADING.add(info.id())) return;
		HttpRequest req = HttpRequest.newBuilder(URI.create(API + "/v1/wings/" + info.id() + ".png"))
			.timeout(Duration.ofSeconds(10))
			.header("User-Agent", "TiquiCapes/1.3")
			.GET()
			.build();
		HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofByteArray())
			.thenAccept(res -> {
				if (res.statusCode() != 200 || res.body().length > 2 * 1024 * 1024) throw new IllegalStateException("Alas inválidas");
				Minecraft.getInstance().execute(() -> register(info, res.body()));
			})
			.exceptionally(err -> {
				LOADING.remove(info.id());
				return null;
			});
	}

	private static void register(Info info, byte[] bytes) {
		NativeImage strip = null, image = null;
		try {
			strip = NativeImage.read(bytes);
			int fullW = info.w() * info.layers();
			if (strip.getWidth() != fullW || strip.getHeight() != info.h() * info.frames()) throw new IllegalStateException("Tamaño");
			image = new NativeImage(fullW, info.h(), true);
			for (int y = 0; y < info.h(); y++)
				for (int x = 0; x < fullW; x++) image.setPixel(x, y, strip.getPixel(x, y));
			int[][][] edges = new int[info.frames()][info.layers()][];
			for (int f = 0; f < info.frames(); f++)
				for (int l = 0; l < info.layers(); l++) edges[f][l] = edges(strip, info, f, l);
			Identifier location = Identifier.fromNamespaceAndPath("tiquicapes", "wings/" + info.id());
			DynamicTexture texture = new DynamicTexture(() -> "TiquiWings " + info.id(), image);
			Minecraft.getInstance().getTextureManager().register(location, texture);
			Loaded previous = TEXTURES.put(info.id(), new Loaded(info, location, texture, info.frames() > 1 ? strip : null, edges));
			if (info.frames() == 1) strip.close();
			if (previous != null && previous.strip != null) previous.strip.close();
		} catch (Exception ex) {
			if (strip != null) strip.close();
			if (image != null) image.close();
		} finally {
			LOADING.remove(info.id());
		}
	}

	private static boolean opaque(NativeImage img, Info info, int f, int l, int x, int y) {
		if (x < 0 || y < 0 || x >= info.w() || y >= info.h()) return false;
		return ((img.getPixel(l * info.w() + x, f * info.h() + y) >>> 24) & 0xff) > 16;
	}

	/** Lados de cada pixel opaco que dan a un pixel transparente: ahí va el grosor del ala. */
	private static int[] edges(NativeImage img, Info info, int f, int l) {
		int[] out = new int[info.w() * info.h() * 4 * 3];
		int n = 0;
		for (int y = 0; y < info.h(); y++)
			for (int x = 0; x < info.w(); x++) {
				if (!opaque(img, info, f, l, x, y)) continue;
				int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
				for (int d = 0; d < 4; d++) {
					if (opaque(img, info, f, l, x + dirs[d][0], y + dirs[d][1])) continue;
					out[n++] = x;
					out[n++] = y;
					out[n++] = d;
				}
			}
		return java.util.Arrays.copyOf(out, n);
	}
}
