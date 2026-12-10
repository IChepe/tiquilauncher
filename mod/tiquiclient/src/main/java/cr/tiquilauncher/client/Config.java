package cr.tiquilauncher.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Guarda y carga config/tiquiclient.json. */
public final class Config {
	private static final Logger LOG = LoggerFactory.getLogger("TiquiClient");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("tiquiclient.json");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
			if (root.has("client")) readSettings(root.getAsJsonObject("client"), ClientSettings.ALL);
			if (root.has("client") && root.getAsJsonObject("client").has(ClientSettings.THEME.id))
				ClientSettings.THEME.load(root.getAsJsonObject("client").get(ClientSettings.THEME.id));
			JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
			for (Module m : Modules.ALL) {
				if (!mods.has(m.id)) continue;
				JsonObject o = mods.getAsJsonObject(m.id);
				if (o.has("enabled") && m.canToggle()) m.setEnabled(o.get("enabled").getAsBoolean());
				if (o.has("settings")) readSettings(o.getAsJsonObject("settings"), m.settings);
				if (m instanceof HudModule h && o.has("x") && o.has("y")) {
					h.fx = o.get("x").getAsDouble();
					h.fy = o.get("y").getAsDouble();
				}
			}
		} catch (Exception e) {
			LOG.warn("No se pudo leer {}: {}", f, e.toString());
		}
	}

	private static void readSettings(JsonObject o, List<Setting<?>> list) {
		for (Setting<?> s : list) {
			JsonElement e = o.get(s.id);
			if (e != null) {
				try {
					s.load(e);
				} catch (Exception ignored) {
				}
			}
		}
	}

	private static JsonObject writeSettings(List<Setting<?>> list) {
		JsonObject o = new JsonObject();
		for (Setting<?> s : list) o.add(s.id, s.save());
		return o;
	}

	public static void save() {
		JsonObject root = new JsonObject();
		JsonObject client = writeSettings(ClientSettings.ALL);
		client.add(ClientSettings.THEME.id, ClientSettings.THEME.save());
		root.add("client", client);
		JsonObject mods = new JsonObject();
		for (Module m : Modules.ALL) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.enabled());
			o.add("settings", writeSettings(m.settings));
			if (m instanceof HudModule h) {
				o.addProperty("x", h.fx);
				o.addProperty("y", h.fy);
			}
			mods.add(m.id, o);
		}
		root.add("modules", mods);
		try {
			Path f = file();
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling("tiquiclient.json.tmp");
			Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
			Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			LOG.warn("No se pudo guardar la configuración: {}", e.toString());
		}
	}

	private Config() {
	}
}
