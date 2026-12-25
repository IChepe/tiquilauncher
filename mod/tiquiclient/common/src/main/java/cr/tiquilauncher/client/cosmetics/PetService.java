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
 * Mascotas de TiquiLauncher. El servidor dice qué mascota usa cada jugador y cómo la personalizó (en la misma
 * respuesta que la capa, ver {@link CapeService}); aquí se cargan su modelo, su textura y su accesorio.
 *
 * El modelo (/v1/pets/&lt;id&gt;.json) tiene huesos con canales de animación y caras ya calculadas por
 * cloudflare/capes/scripts/mascotas. La textura trae una copia por color, una debajo de otra.
 */
public final class PetService {
	private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,32}"), REV = Pattern.compile("[a-z0-9]{0,16}");
	private static final int MAX_SIDE = 256, MAX_COLORS = 16, MAX_BONES = 128, MAX_CHANNELS = 16, MAX_NUMBERS = 20 * 2000, MAX_COORD = 6400;
	private static final String[] PROPS = {"rx", "ry", "rz", "tx", "ty", "tz", "sx", "sy", "sz"};
	private static final String[] WAVES = {"sin", "beat", "flick", "hold", "blink", "spin", "on"};

	/** Lo que eligió un jugador. */
	static final class Choice {
		final String id, rev, acc, accRev, value;
		final int color;
		final boolean left;
		final float size;

		Choice(String id, String rev, int color, String acc, String accRev, boolean left, float size, String value) {
			this.id = id;
			this.rev = rev;
			this.color = color;
			this.acc = acc;
			this.accRev = accRev;
			this.left = left;
			this.size = size;
			this.value = value;
		}
	}

	/** Un hueso: de quién cuelga, dónde está y cómo se mueve. */
	static final class Bone {
		int parent = -1;
		final float[] p = new float[3], r = new float[3];
		/** Por canal: propiedad, onda, amplitud, milisegundos, fase y estado. */
		float[][] ch = new float[0][];
	}

	/** Caras que cuelgan del mismo hueso: x, y, z, u, v por vértice (pixels de mascota). */
	static final class Part {
		int bone;
		boolean glow;
		float[] q;
	}

	static final class Anchor {
		final int bone;
		final float x, y, z, s;

		Anchor(int bone, float x, float y, float z, float s) {
			this.bone = bone;
			this.x = x;
			this.y = y;
			this.z = z;
			this.s = s;
		}
	}

	static final class Loaded {
		String rev, place;
		int w, h;
		float scale, x;
		Bone[] bones;
		Part[] parts;
		final Map<String, Anchor> anchors = new ConcurrentHashMap<>();
		int[] strip;
		final Object[] textures = new Object[MAX_COLORS];
	}

	/** Cómo se está moviendo el jugador, suavizado. */
	static final class Motion {
		float walk, air, crouch;
		long last;
	}

	private static final Map<UUID, Choice> PLAYERS = new ConcurrentHashMap<>();
	private static final Map<UUID, Motion> MOTIONS = new ConcurrentHashMap<>();
	private static final Map<String, Loaded> MODELS = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	/** Lee el campo "pet" de la respuesta del servidor para un jugador. */
	static void accept(UUID id, JsonObject o) {
		Choice c = set(id, o);
		if (c != null) load(c);
	}

	/** Cambio hecho en este juego: se aplica ya y el modelo carga en segundo plano. */
	static void wear(UUID id, JsonObject o) {
		Choice c = set(id, o);
		if (c != null) Api.POOL.execute(() -> load(c));
	}

	static boolean wears(UUID id) {
		return PLAYERS.containsKey(id);
	}

	private static Choice set(UUID id, JsonObject o) {
		Choice c = null;
		JsonElement e = o.get("pet");
		if (e != null && e.isJsonObject()) c = choice(e.getAsJsonObject());
		if (c == null) PLAYERS.remove(id);
		else PLAYERS.put(id, c);
		return c;
	}

	private static Choice choice(JsonObject p) {
		String id = text(p, "id", ID), rev = text(p, "rev", REV);
		if (id == null) return null;
		String acc = null, accRev = "";
		JsonElement a = p.get("acc");
		if (a != null && a.isJsonObject()) {
			acc = text(a.getAsJsonObject(), "id", ID);
			accRev = text(a.getAsJsonObject(), "rev", REV);
		}
		JsonElement size = p.get("tam"), side = p.get("lado"), value = p.get("valor");
		float s = size != null && size.isJsonPrimitive() ? size.getAsFloat() : 1;
		return new Choice(id, rev == null ? "" : rev, Math.max(0, Math.min(MAX_COLORS - 1, CapeService.intOr(p, "color", 0))), acc, accRev == null ? "" : accRev,
				side != null && side.isJsonPrimitive() && side.getAsString().equals("i"), s >= 0.5f && s <= 1.5f ? s : 1,
				value != null && value.isJsonPrimitive() ? value.getAsString() : null);
	}

	private static String text(JsonObject o, String key, Pattern ok) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() && ok.matcher(e.getAsString()).matches() ? e.getAsString() : null;
	}

	/** Id de la mascota del jugador, o null. */
	public static String petId(UUID id) {
		if (id == null) return null;
		CapeService.ask(id);
		Choice c = PLAYERS.get(id);
		return c == null ? null : c.id;
	}

	/** Mascota con su personalización ("id:color:accesorio:lado:tamaño"), o null. */
	static String petValue(UUID id) {
		Choice c = id == null ? null : PLAYERS.get(id);
		return c == null ? null : c.value;
	}

	static Choice choiceFor(UUID id) {
		if (id == null || !ClientSettings.PETS.on()) return null;
		CapeService.ask(id);
		return PLAYERS.get(id);
	}

	static Motion motion(UUID id) {
		return MOTIONS.computeIfAbsent(id, k -> new Motion());
	}

	/** Modelo cargado de una mascota ("id") o de un accesorio ("acc/id"), o null. */
	static Loaded model(String key) {
		return MODELS.get(key);
	}

	/** Textura del color pedido; se sube a la tarjeta de video la primera vez que se dibuja. */
	static Object texture(String key, Loaded l, int color) {
		int colors = l.strip.length / (l.w * l.h), c = color < colors ? color : 0;
		if (l.textures[c] == null) {
			if (!Game.get().onRenderThread()) return null;
			l.textures[c] = Game.get().createTexture("pets/" + key + "/" + c, l.w, l.h, Arrays.copyOfRange(l.strip, c * l.w * l.h, (c + 1) * l.w * l.h));
		}
		return l.textures[c];
	}

	private static void load(Choice c) {
		load(c.id, c.rev);
		if (c.acc != null) load("acc/" + c.acc, c.accRev);
	}

	private static void load(String key, String rev) {
		Loaded old = MODELS.get(key);
		if ((old != null && old.rev.equals(rev)) || !LOADING.add(key)) return;
		try {
			String q = "?v=" + rev;
			JsonObject o = new JsonParser().parse(new String(Api.get("/v1/pets/" + key + ".json" + q, 512 * 1024), StandardCharsets.UTF_8)).getAsJsonObject();
			Loaded l = parse(o);
			int colors = CapeService.intOr(o, "colores", 1);
			if (colors < 1 || colors > MAX_COLORS) return;
			l.rev = rev;
			l.strip = Api.image("/v1/pets/" + key + ".png" + q, l.w, l.h * colors, 1024 * 1024);
			MODELS.put(key, l);
		} catch (Exception ignored) {
			// se vuelve a intentar cuando venza la entrada del jugador
		} finally {
			LOADING.remove(key);
		}
	}

	private static Loaded parse(JsonObject o) {
		Loaded l = new Loaded();
		l.w = CapeService.intOr(o, "w", 0);
		l.h = CapeService.intOr(o, "h", 0);
		check(l.w > 0 && l.h > 0 && l.w <= MAX_SIDE && l.h <= MAX_SIDE);
		l.scale = o.has("s") ? num(o.get("s"), 4) : 1;
		l.x = o.has("x") ? num(o.get("x"), 16) : 0;
		l.place = o.has("lugar") ? o.get("lugar").getAsString() : null;

		JsonArray hs = o.getAsJsonArray("huesos");
		check(hs.size() > 0 && hs.size() <= MAX_BONES);
		l.bones = new Bone[hs.size()];
		for (int i = 0; i < l.bones.length; i++) {
			JsonObject h = hs.get(i).getAsJsonObject();
			Bone b = l.bones[i] = new Bone();
			b.parent = h.get("padre").getAsInt();
			check(b.parent < i && b.parent >= -1);
			for (int k = 0; k < 3; k++) {
				b.p[k] = num(h.getAsJsonArray("p").get(k), 256);
				if (h.has("r")) b.r[k] = num(h.getAsJsonArray("r").get(k), 3600);
			}
			if (!h.has("ch")) continue;
			JsonArray cs = h.getAsJsonArray("ch");
			check(cs.size() <= MAX_CHANNELS);
			b.ch = new float[cs.size()][];
			for (int c = 0; c < b.ch.length; c++) {
				JsonArray a = cs.get(c).getAsJsonArray();
				float[] ch = b.ch[c] = new float[6];
				ch[0] = index(PROPS, a.get(0).getAsString());
				ch[1] = index(WAVES, a.get(1).getAsString());
				ch[2] = num(a.get(2), 3600);
				ch[3] = Math.max(1, num(a.get(3), 1e6f));
				ch[4] = a.size() > 4 ? num(a.get(4), 1000) : 0;
				ch[5] = a.size() > 5 ? a.get(5).getAsInt() : 0;
				check(ch[5] >= 0 && ch[5] <= 4);
			}
		}

		JsonArray ps = o.getAsJsonArray("parts");
		check(ps.size() <= MAX_BONES * 2);
		l.parts = new Part[ps.size()];
		int total = 0;
		for (int i = 0; i < l.parts.length; i++) {
			JsonObject p = ps.get(i).getAsJsonObject();
			JsonArray q = p.getAsJsonArray("q");
			total += q.size();
			check(q.size() % 20 == 0 && total <= MAX_NUMBERS);
			Part part = l.parts[i] = new Part();
			part.bone = p.get("b").getAsInt();
			check(part.bone >= 0 && part.bone < l.bones.length);
			part.glow = p.has("glow") && p.get("glow").getAsBoolean();
			part.q = new float[q.size()];
			for (int k = 0; k < part.q.length; k++) {
				float v = num(q.get(k), MAX_COORD);
				part.q[k] = k % 5 == 3 ? v / l.w : k % 5 == 4 ? v / l.h : v / 100f;
			}
		}

		if (o.has("anclas"))
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("anclas").entrySet()) {
				JsonObject a = e.getValue().getAsJsonObject();
				JsonArray p = a.getAsJsonArray("p");
				int b = a.get("b").getAsInt();
				check(b >= 0 && b < l.bones.length);
				l.anchors.put(e.getKey(), new Anchor(b, num(p.get(0), 256), num(p.get(1), 256), num(p.get(2), 256), num(a.get("s"), 8)));
			}
		return l;
	}

	private static int index(String[] list, String s) {
		int i = Arrays.asList(list).indexOf(s);
		check(i >= 0);
		return i;
	}

	private static float num(JsonElement e, float max) {
		float v = e.getAsFloat();
		check(Math.abs(v) <= max);
		return v;
	}

	private static void check(boolean ok) {
		if (!ok) throw new IllegalArgumentException("modelo inválido");
	}

	private PetService() {
	}
}
