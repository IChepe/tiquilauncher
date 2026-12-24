package cr.tiquilauncher.client.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.platform.Game;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Sombreros de TiquiLauncher. El servidor dice qué sombrero usa cada jugador (en la misma respuesta que la
 * capa, ver {@link CapeService}); aquí se cargan su modelo y su textura.
 *
 * El modelo (/v1/hats/&lt;id&gt;.json) son caras ya calculadas por cloudflare/capes/scripts/sombreros, agrupadas en
 * partes que pueden brillar o moverse. Por vértice: x, y, z en centésimas de pixel (origen en el cuello,
 * +y arriba, +z hacia la cara) y u, v en pixels de la textura.
 */
public final class HatService {
	private static final Pattern HAT_ID = Pattern.compile("[a-z0-9_]{1,32}"), REV = Pattern.compile("[a-z0-9]{0,16}");
	private static final int MAX_SIDE = 256, MAX_FRAMES = 32, MAX_PARTS = 64, MAX_NUMBERS = 20 * 2000, MAX_COORD = 6400;

	static final int NONE = 0, SPIN = 1, SWING = 2, BOB = 3;

	private static final class Info {
		final String id, rev;

		Info(String id, String rev) {
			this.id = id;
			this.rev = rev;
		}
	}

	/** Caras que se mueven y brillan juntas. */
	static final class Part {
		boolean glow;
		int anim = NONE;
		char axis = 'y';
		float px, py, pz, amp, phase;
		int ms = 1000;
		/** x, y, z, u, v, nx, ny, nz por vértice, en el espacio de la cabeza del juego (y abajo, cara en -z). */
		float[] v;
	}

	static final class Loaded {
		final String rev;
		final Object texture;
		final int[] pixels, strip;
		final int frames, frameMs;
		final Part[] parts;
		int shown;

		Loaded(String rev, Object texture, int[] pixels, int[] strip, int frames, int frameMs, Part[] parts) {
			this.rev = rev;
			this.texture = texture;
			this.pixels = pixels;
			this.strip = strip;
			this.frames = frames;
			this.frameMs = frameMs;
			this.parts = parts;
		}
	}

	private static final Map<UUID, Info> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> HATS = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	/** Lee el campo "hat" de la respuesta del servidor para un jugador. */
	static void accept(UUID id, JsonObject o) {
		Info info = set(id, o);
		if (info != null) load(info);
	}

	/** Cambio hecho en este juego: se aplica ya y el modelo carga en segundo plano. */
	static void wear(UUID id, JsonObject o) {
		Info info = set(id, o);
		if (info != null) Api.POOL.execute(() -> load(info));
	}

	static boolean wears(UUID id) {
		return PLAYERS.containsKey(id);
	}

	private static Info set(UUID id, JsonObject o) {
		Info info = null;
		JsonElement h = o.get("hat");
		if (h != null && h.isJsonObject()) {
			JsonElement hat = h.getAsJsonObject().get("id"), rev = h.getAsJsonObject().get("rev");
			if (hat != null && hat.isJsonPrimitive() && HAT_ID.matcher(hat.getAsString()).matches()) {
				String r = rev != null && rev.isJsonPrimitive() ? rev.getAsString() : "";
				info = new Info(hat.getAsString(), REV.matcher(r).matches() ? r : "");
			}
		}
		if (info == null) {
			PLAYERS.remove(id);
			return null;
		}
		PLAYERS.put(id, info);
		return info;
	}

	/** Id del sombrero del jugador, o null. */
	public static String hatId(UUID id) {
		if (id == null) return null;
		CapeService.ask(id);
		Info i = PLAYERS.get(id);
		return i == null ? null : i.id;
	}

	/** Sombrero del jugador listo para dibujar, o null. */
	static Loaded hatFor(UUID id) {
		if (id == null || !ClientSettings.HATS.on()) return null;
		CapeService.ask(id);
		Info info = PLAYERS.get(id);
		if (info == null) return null;
		Loaded l = HATS.get(info.id);
		if (l != null && l.strip != null && Game.get().onRenderThread()) animate(l);
		return l;
	}

	private static void animate(Loaded l) {
		int frame = (int) ((System.currentTimeMillis() / l.frameMs) % l.frames);
		if (frame == l.shown) return;
		l.shown = frame;
		System.arraycopy(l.strip, frame * l.pixels.length, l.pixels, 0, l.pixels.length);
		Game.get().updateTexture(l.texture, l.pixels);
	}

	private static void load(Info info) {
		Loaded old = HATS.get(info.id);
		if ((old != null && old.rev.equals(info.rev)) || !LOADING.add(info.id)) return;
		try {
			String q = "?v=" + info.rev;
			JsonObject o = new JsonParser().parse(new String(Api.get("/v1/hats/" + info.id + ".json" + q, 512 * 1024), StandardCharsets.UTF_8)).getAsJsonObject();
			int w = CapeService.intOr(o, "w", 0), h = CapeService.intOr(o, "h", 0);
			int frames = CapeService.intOr(o, "frames", 1), frameMs = CapeService.intOr(o, "frameMs", 200);
			if (w < 1 || h < 1 || w > MAX_SIDE || h > MAX_SIDE || frames < 1 || frames > MAX_FRAMES || frameMs < 20) return;
			Part[] parts = parts(o.getAsJsonArray("parts"), w, h);
			int[] strip = Api.image("/v1/hats/" + info.id + ".png" + q, w, h * frames, 1024 * 1024);
			int[] pixels = Arrays.copyOf(strip, w * h);
			Game.get().execute(() -> HATS.put(info.id, new Loaded(info.rev, Game.get().createTexture("hats/" + info.id, w, h, pixels),
					pixels, frames > 1 ? strip : null, frames, frameMs, parts)));
		} catch (Exception ignored) {
			// se vuelve a intentar cuando venza la entrada del jugador
		} finally {
			LOADING.remove(info.id);
		}
	}

	private static Part[] parts(JsonArray list, int w, int h) {
		if (list.size() > MAX_PARTS) throw new IllegalArgumentException("demasiadas partes");
		Part[] out = new Part[list.size()];
		int total = 0;
		for (int n = 0; n < out.length; n++) {
			JsonObject o = list.get(n).getAsJsonObject();
			JsonArray q = o.getAsJsonArray("q");
			total += q.size();
			if (q.size() % 20 != 0 || total > MAX_NUMBERS) throw new IllegalArgumentException("modelo inválido");
			Part p = out[n] = new Part();
			p.glow = o.has("glow") && o.get("glow").getAsBoolean();
			if (o.has("anim")) anim(p, o.getAsJsonObject("anim"));
			p.v = new float[q.size() / 5 * WingMesh.STRIDE];
			for (int i = 0, at = 0; i < q.size(); i += 5, at += WingMesh.STRIDE) {
				p.v[at] = coord(q, i);
				p.v[at + 1] = -coord(q, i + 1);
				p.v[at + 2] = -coord(q, i + 2);
				p.v[at + 3] = q.get(i + 3).getAsFloat() / w;
				p.v[at + 4] = q.get(i + 4).getAsFloat() / h;
			}
			for (int i = 0; i < p.v.length; i += WingMesh.STRIDE * 4) normal(p.v, i);
		}
		return out;
	}

	private static float coord(JsonArray q, int i) {
		float c = q.get(i).getAsFloat();
		if (!(Math.abs(c) <= MAX_COORD)) throw new IllegalArgumentException("modelo inválido");
		return c / 1600f;
	}

	private static void anim(Part p, JsonObject a) {
		String t = a.get("t").getAsString();
		p.anim = t.equals("spin") ? SPIN : t.equals("swing") ? SWING : t.equals("bob") ? BOB : NONE;
		p.axis = a.get("axis").getAsString().charAt(0);
		JsonArray c = a.getAsJsonArray("p");
		p.px = coord(c, 0);
		p.py = -coord(c, 1);
		p.pz = -coord(c, 2);
		p.ms = Math.max(50, a.get("ms").getAsInt());
		p.amp = a.get("amp").getAsFloat();
		p.phase = a.get("phase").getAsFloat();
	}

	/** Normal de la cara (producto cruz de dos lados), igual en sus 4 vértices. */
	private static void normal(float[] v, int a) {
		int s = WingMesh.STRIDE, b = a + s, c = a + s * 2;
		float ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2];
		float wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
		float x = uy * wz - uz * wy, y = uz * wx - ux * wz, z = ux * wy - uy * wx;
		float len = (float) Math.sqrt(x * x + y * y + z * z);
		if (len == 0) len = 1;
		for (int i = 0; i < 4; i++) {
			v[a + i * s + 5] = x / len;
			v[a + i * s + 6] = y / len;
			v[a + i * s + 7] = z / len;
		}
	}

	private HatService() {
	}
}
