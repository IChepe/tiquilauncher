package cr.tiquilauncher.client.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.platform.Game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * El armario: catálogos de capas, alas, sombreros y mascotas para ponérselos sin salir del juego.
 *
 * Al elegir algo se ve al instante en tu jugador y, medio segundo después (por si sigues probando), se guarda en el
 * servidor. Para demostrar que la cuenta es tuya se firma con el certificado de jugador de Mojang, igual que en el
 * launcher (src-tauri/src/capes.rs): el token de la sesión solo se le manda a Mojang.
 */
public final class Wardrobe {
	private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,32}");
	private static final long SAVE_DELAY_MS = 600, KEEP_MS = 3 * 60_000;

	public enum Kind {
		CAPE("Capas", "Tu capa", "Ninguna", "cape", "/v1/capes", "tiquicapes", ClientSettings.CAPES),
		WINGS("Alas", "Tus alas", "Ninguna", "wings", "/v1/wings", "tiquiwings", ClientSettings.WINGS),
		HAT("Sombreros", "Tu sombrero", "Ninguno", "hat", "/v1/hats", "tiquihat", ClientSettings.HATS),
		PET("Mascotas", "Tu mascota", "Ninguna", "pet", "/v1/pets", "tiquipet", ClientSettings.PETS);

		public final String label, mine, none;
		public final Setting.Bool visible;
		final String field, path, message;

		private volatile List<Item> items;
		private volatile boolean loading;
		private volatile String loadError;

		/** Lo último que se eligió aquí: manda sobre lo que diga el servidor hasta que se guarde (y un rato después). */
		private volatile JsonElement chosen;
		private volatile long chosenAt;
		private volatile int seq;
		private volatile boolean saving;
		private volatile String saveError;
		private volatile long savedAt;

		Kind(String label, String mine, String none, String field, String path, String message, Setting.Bool visible) {
			this.label = label;
			this.mine = mine;
			this.none = none;
			this.field = field;
			this.path = path;
			this.message = message;
			this.visible = visible;
		}
	}

	/** Un cosmético del catálogo. */
	public static final class Item {
		public final Kind kind;
		public final String id, name, collection;
		final JsonObject data;
		private boolean asked;
		private volatile Object thumb;
		private volatile int thumbW = 1, thumbH = 1;

		Item(Kind kind, String id, String name, String collection, JsonObject data) {
			this.kind = kind;
			this.id = id;
			this.name = name;
			this.collection = collection;
			this.data = data;
		}

		/** Miniatura (de Game.createTexture), o null mientras carga. La primera vez la pide. */
		public Object thumb() {
			if (!asked) {
				asked = true;
				IMAGES.execute(this::loadThumb);
			}
			return thumb;
		}

		public int thumbW() {
			return thumbW;
		}

		public int thumbH() {
			return thumbH;
		}

		private void loadThumb() {
			try {
				int w, h;
				int[] px;
				if (kind == Kind.CAPE) {
					// Cara de afuera de la capa
					int s = CapeService.intOr(data, "scale", 1);
					if (s < 1 || s > 16) return;
					int[] full = Api.image("/v1/capes/" + id + ".hd.png", 64 * s, 32 * s, 512 * 1024);
					w = 10 * s;
					h = 16 * s;
					px = new int[w * h];
					for (int y = 0; y < h; y++) System.arraycopy(full, (s + y) * 64 * s + s, px, y * w, w);
				} else if (kind == Kind.WINGS) {
					int one = CapeService.intOr(data, "w", 0), layers = CapeService.intOr(data, "layers", 1), frames = CapeService.intOr(data, "frames", 1);
					h = CapeService.intOr(data, "h", 0);
					if (one < 4 || h < 4 || one > 128 || h > 128 || layers < 1 || layers > 4 || frames < 1 || frames > 64) return;
					px = pair(Api.image("/v1/wings/" + id + ".png", one * layers, h * frames, 2 * 1024 * 1024), one, h, layers);
					w = one * 2;
				} else {
					w = h = 160;
					px = Api.image((kind == Kind.PET ? "/v1/pets/" : "/v1/hats/") + id + ".mini.png", w, h, 256 * 1024);
					// Al suavizarla, la fila de abajo se asomaría por arriba.
					Arrays.fill(px, w * (h - 1), w * h, 0);
				}
				final int tw = w, th = h;
				Game.get().execute(() -> {
					Object t = Game.get().createTexture("thumb/" + kind.field + "/" + id, tw, th, px);
					thumbW = tw;
					thumbH = th;
					thumb = t;
				});
			} catch (Exception ignored) {
				// queda el cuadro vacío
			}
		}

		/** Las dos alas abiertas: las capas una encima de otra, y la izquierda en espejo. */
		private static int[] pair(int[] strip, int w, int h, int layers) {
			int[] out = new int[w * 2 * h];
			for (int l = 0; l < layers; l++)
				for (int y = 0; y < h; y++)
					for (int x = 0; x < w; x++) {
						int c = strip[y * w * layers + l * w + x];
						if (c >>> 24 < 16) continue;
						out[y * w * 2 + w + x] = c;
						out[y * w * 2 + w - 1 - x] = c;
					}
			return out;
		}
	}

	// ── Personalización de la mascota ──

	/** Un color o un accesorio que se le puede poner a la mascota. */
	public static final class Extra {
		public final String id, name;
		/** Color de muestra (ARGB); 0 = arcoíris. */
		public final int swatch;
		final JsonObject data;

		Extra(String id, String name, int swatch, JsonObject data) {
			this.id = id;
			this.name = name;
			this.swatch = swatch;
			this.data = data;
		}
	}

	private static final String[] SIZES = {"chica", "normal", "grande"};
	private static final float[] SCALES = {0.8f, 1f, 1.2f};
	public static final String[] SIZE_NAMES = {"Chica", "Normal", "Grande"};
	private static volatile List<Extra> petColors = new ArrayList<>(), petAccessories = new ArrayList<>();
	/** Estilo elegido. petAccessory: -1 = ninguno. */
	private static int petColor, petAccessory = -1, petSize = 1;
	private static boolean petLeft, styleRead;

	public static List<Extra> petColors() {
		return petColors;
	}

	public static int petColor() {
		return petColor;
	}

	public static int petSize() {
		return petSize;
	}

	public static boolean petLeft() {
		return petLeft;
	}

	public static String petAccessoryName() {
		return petAccessory < 0 || petAccessory >= petAccessories.size() ? "Sin accesorio" : petAccessories.get(petAccessory).name;
	}

	public static void setPetColor(int color) {
		petColor = color;
		restyle();
	}

	/** Pasa al accesorio siguiente (1) o anterior (-1); en medio está "ninguno". */
	public static void turnPetAccessory(int step) {
		int n = petAccessories.size() + 1;
		petAccessory = (petAccessory + 1 + step + n) % n - 1;
		restyle();
	}

	public static void setPetSide(boolean left) {
		petLeft = left;
		restyle();
	}

	public static void setPetSize(int size) {
		petSize = size;
		restyle();
	}

	private static void restyle() {
		String id = worn(Kind.PET);
		if (id != null && Kind.PET.items != null) for (Item i : Kind.PET.items) if (i.id.equals(id)) wear(Kind.PET, i);
	}

	/** La primera vez, los controles empiezan con lo que la mascota ya tenía puesto. */
	private static void readStyle(UUID me) {
		if (styleRead || petColors.isEmpty()) return;
		String value = PetService.petValue(me);
		if (value == null) return;
		styleRead = true;
		String[] p = value.split(":");
		if (p.length != 5) return;
		for (int i = 0; i < petColors.size(); i++) if (petColors.get(i).id.equals(p[1])) petColor = i;
		for (int i = 0; i < petAccessories.size(); i++) if (petAccessories.get(i).id.equals(p[2])) petAccessory = i;
		petLeft = p[3].equals("i");
		petSize = Math.max(0, Arrays.asList(SIZES).indexOf(p[4]));
	}

	/** La mascota con el estilo elegido, con la misma forma que usa GET /v1/players. */
	private static JsonObject styled(Item item) {
		styleRead = true;
		Extra acc = petAccessory < 0 || petAccessory >= petAccessories.size() ? null : petAccessories.get(petAccessory);
		JsonObject o = new JsonObject();
		o.addProperty("id", item.id);
		o.add("rev", item.data.get("rev"));
		o.addProperty("color", petColor);
		o.add("acc", acc == null ? JsonNull.INSTANCE : acc.data);
		o.addProperty("lado", petLeft ? "i" : "d");
		o.addProperty("tam", SCALES[petSize]);
		o.addProperty("valor", item.id + ":" + (petColor < petColors.size() ? petColors.get(petColor).id : "natural") + ":" + (acc == null ? "-" : acc.id)
				+ ":" + (petLeft ? "i" : "d") + ":" + SIZES[petSize]);
		return o;
	}

	private static List<Extra> extras(JsonArray list) {
		List<Extra> out = new ArrayList<>();
		for (JsonElement e : list) {
			JsonObject o = e.getAsJsonObject();
			String id = o.get("id").getAsString(), c = text(o, "muestra", "");
			if (ID.matcher(id).matches()) out.add(new Extra(id, text(o, "name", id), c.matches("#[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(c.substring(1), 16) : 0, o));
		}
		return out;
	}

	/** De dónde sale el certificado de jugador (la autoprueba pone uno de mentira). */
	public interface Certificates {
		JsonObject get(String uuid) throws IOException;
	}

	public static Certificates certificates = Wardrobe::fromMojang;
	private static JsonObject certificate;
	private static String certificateOf;

	private static final ExecutorService IMAGES = Executors.newFixedThreadPool(4, daemon("TiquiClient catálogo"));
	/** Un solo hilo: los cambios se guardan en el orden en que se hicieron. */
	private static final ScheduledExecutorService SAVER = Executors.newSingleThreadScheduledExecutor(daemon("TiquiClient armario"));

	private static ThreadFactory daemon(String name) {
		return r -> {
			Thread t = new Thread(r, name);
			t.setDaemon(true);
			return t;
		};
	}

	// ── Catálogo ──

	/** Catálogo, o null si aún no carga (la primera vez lo pide; ver error). */
	public static List<Item> catalog(Kind k) {
		if (k.items == null && !k.loading && k.loadError == null) {
			k.loading = true;
			IMAGES.execute(() -> loadCatalog(k));
		}
		return k.items;
	}

	public static String catalogError(Kind k) {
		return k.loadError;
	}

	public static void retry(Kind k) {
		k.loadError = null;
	}

	private static void loadCatalog(Kind k) {
		try {
			JsonElement all = new JsonParser().parse(new String(Api.get(k.path, 1024 * 1024), StandardCharsets.UTF_8));
			if (k == Kind.PET) {
				petColors = extras(all.getAsJsonObject().getAsJsonArray("colors"));
				petAccessories = extras(all.getAsJsonObject().getAsJsonArray("accessories"));
			}
			JsonArray list = k == Kind.PET ? all.getAsJsonObject().getAsJsonArray("pets") : all.getAsJsonArray();
			List<Item> out = new ArrayList<>();
			for (JsonElement e : list) {
				JsonObject o = e.getAsJsonObject();
				String id = o.get("id").getAsString();
				if (!ID.matcher(id).matches()) continue;
				out.add(new Item(k, id, text(o, "name", id), text(o, "collection", ""), o));
			}
			k.items = out;
		} catch (Exception e) {
			k.loadError = "No se pudo cargar el catálogo. Revisa tu conexión.";
		} finally {
			k.loading = false;
		}
	}

	private static String text(JsonObject o, String key, String def) {
		JsonElement e = o.get(key);
		return e == null || !e.isJsonPrimitive() ? def : e.getAsString();
	}

	// ── Lo que llevas puesto ──

	/** Id de lo que llevas puesto, o null. */
	public static String worn(Kind k) {
		UUID me = Game.get().accountId();
		if (k == Kind.PET) {
			String id = PetService.petId(me);
			readStyle(me);
			return id;
		}
		return k == Kind.CAPE ? CapeService.capeId(me) : k == Kind.WINGS ? WingService.wingsId(me) : HatService.hatId(me);
	}

	/** Se lo pone (item null = quitarlo): se ve ya mismo y se guarda en segundo plano. */
	public static void wear(Kind k, Item item) {
		UUID me = Game.get().accountId();
		if (me == null) {
			k.saveError = "Inicia sesión con tu cuenta de Minecraft para usar cosméticos.";
			return;
		}
		JsonObject data = item == null ? null : k == Kind.PET ? styled(item) : item.data;
		String value = item == null ? null : k == Kind.PET ? data.get("valor").getAsString() : item.id;
		k.chosen = data == null ? JsonNull.INSTANCE : data;
		k.chosenAt = System.currentTimeMillis();
		k.saveError = null;
		k.savedAt = 0;
		k.saving = true;
		int turn = ++k.seq;
		if (item != null && !k.visible.on()) k.visible.toggle();
		JsonObject o = new JsonObject();
		put(k, o);
		if (k == Kind.CAPE) CapeService.wear(me, o);
		else if (k == Kind.WINGS) WingService.wear(me, o);
		else if (k == Kind.HAT) HatService.wear(me, o);
		else PetService.wear(me, o);
		SAVER.schedule(() -> save(k, turn, me, value), SAVE_DELAY_MS, TimeUnit.MILLISECONDS);
	}

	public static boolean saving(Kind k) {
		return k.saving;
	}

	public static String saveError(Kind k) {
		return k.saveError;
	}

	public static boolean justSaved(Kind k) {
		return k.savedAt != 0 && System.currentTimeMillis() - k.savedAt < 6000;
	}

	/** Escribe la elección con la misma forma que usa GET /v1/players. */
	private static void put(Kind k, JsonObject o) {
		JsonElement c = k.chosen;
		if (k == Kind.CAPE && c.isJsonObject()) {
			JsonObject d = c.getAsJsonObject();
			o.add("cape", d.get("id"));
			for (String f : new String[]{"scale", "frames", "frameMs"}) {
				o.remove(f);
				if (d.has(f)) o.add(f, d.get(f));
			}
		} else o.add(k.field, c);
	}

	/** Pone tus elecciones recientes encima de la respuesta del servidor (que puede ir atrasada). */
	static void overlay(UUID id, JsonObject o) {
		if (!id.equals(Game.get().accountId())) return;
		for (Kind k : Kind.values())
			if (k.chosen != null && (k.saving || System.currentTimeMillis() - k.chosenAt < KEEP_MS)) put(k, o);
	}

	// ── Guardar ──

	private static void save(Kind k, int turn, UUID account, String value) {
		if (turn != k.seq) return; // ya eligió otra cosa
		String error = null;
		try {
			String uuid = account.toString().replace("-", "");
			JsonObject cert = certificate(uuid);
			JsonObject pair = cert.getAsJsonObject("keyPair");
			long ts = System.currentTimeMillis() / 1000;
			PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der(pair.get("privateKey").getAsString())));
			Signature s = Signature.getInstance("SHA256withRSA");
			s.initSign(key);
			s.update((k.message + ":" + uuid + ":" + ts + ":" + (value == null ? "" : value)).getBytes(StandardCharsets.UTF_8));

			JsonObject body = new JsonObject();
			body.addProperty("uuid", uuid);
			body.addProperty("ts", ts);
			body.addProperty("publicKey", Base64.getEncoder().encodeToString(der(pair.get("publicKey").getAsString())));
			body.add("expiresAt", cert.get("expiresAt"));
			body.add("keySignature", cert.get("publicKeySignatureV2"));
			body.addProperty("signature", Base64.getEncoder().encodeToString(s.sign()));
			body.add(k.field, value == null ? JsonNull.INSTANCE : new com.google.gson.JsonPrimitive(value));
			// toString de JsonObject conserva los null (hacen falta para quitarse algo).
			Api.put("/v1/me/" + k.field, body.toString());
		} catch (Api.Refused e) {
			error = e.getMessage();
		} catch (Exception e) {
			error = "No se pudo guardar. Revisa tu conexión.";
		}
		if (turn != k.seq) return;
		if (error == null) k.savedAt = System.currentTimeMillis();
		else {
			k.saveError = error;
			k.chosen = null; // vuelve a lo que tenías
		}
		k.saving = false;
		if (error != null) CapeService.refresh(account);
	}

	private static JsonObject certificate(String uuid) throws IOException {
		if (certificate != null && uuid.equals(certificateOf)) {
			try {
				if (Instant.parse(certificate.get("expiresAt").getAsString()).isAfter(Instant.now().plusSeconds(600))) return certificate;
			} catch (RuntimeException ignored) {
				// se pide otro
			}
		}
		JsonObject c = certificates.get(uuid);
		if (!c.has("keyPair") || !c.has("expiresAt") || !c.has("publicKeySignatureV2")) throw new IOException("Certificado incompleto");
		certificate = c;
		certificateOf = uuid;
		return c;
	}

	private static JsonObject fromMojang(String uuid) throws IOException {
		return new JsonParser().parse(Api.mojangCertificate(Game.get().accessToken())).getAsJsonObject();
	}

	/** Mojang dice "RSA PRIVATE KEY" pero manda PKCS#8. */
	private static byte[] der(String pem) {
		return Base64.getMimeDecoder().decode(pem.replaceAll("-----[A-Z ]+-----", ""));
	}

	private Wardrobe() {
	}
}
