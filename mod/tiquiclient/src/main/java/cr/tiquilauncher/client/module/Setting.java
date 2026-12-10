package cr.tiquilauncher.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Un ajuste de un módulo. Se guarda en config/tiquiclient.json por su id. */
public abstract class Setting<T> {
	public final String id;
	public final String name;
	public final String desc;
	protected T value;
	private final T def;

	protected Setting(String id, String name, String desc, T def) {
		this.id = id;
		this.name = name;
		this.desc = desc;
		this.value = def;
		this.def = def;
	}

	public T get() {
		return value;
	}

	public void set(T v) {
		value = v;
	}

	public void reset() {
		value = def;
	}

	public abstract JsonElement save();

	public abstract void load(JsonElement e);

	public static final class Bool extends Setting<Boolean> {
		public Bool(String id, String name, String desc, boolean def) {
			super(id, name, desc, def);
		}

		public boolean on() {
			return value;
		}

		public void toggle() {
			value = !value;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement e) {
			if (e.isJsonPrimitive()) value = e.getAsBoolean();
		}
	}

	public static final class Slider extends Setting<Double> {
		public final double min, max, step;
		public final String unit;

		public Slider(String id, String name, String desc, double def, double min, double max, double step, String unit) {
			super(id, name, desc, def);
			this.min = min;
			this.max = max;
			this.step = step;
			this.unit = unit;
		}

		public double fraction() {
			return (value - min) / (max - min);
		}

		public void setFraction(double f) {
			double v = min + Math.max(0, Math.min(1, f)) * (max - min);
			value = Math.round(v / step) * step;
		}

		public String label() {
			double v = value;
			String n = step >= 1 ? String.valueOf((long) Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v);
			return n + unit;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement e) {
			if (e.isJsonPrimitive()) value = Math.max(min, Math.min(max, e.getAsDouble()));
		}
	}

	public static final class Choice extends Setting<Integer> {
		public final String[] options;

		public Choice(String id, String name, String desc, int def, String... options) {
			super(id, name, desc, def);
			this.options = options;
		}

		public String label() {
			return options[value];
		}

		public void next() {
			value = (value + 1) % options.length;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement e) {
			if (e.isJsonPrimitive()) value = Math.floorMod(e.getAsInt(), options.length);
		}
	}

	/** Tecla (código GLFW). -1 = sin asignar. */
	public static final class Key extends Setting<Integer> {
		public Key(String id, String name, String desc, int def) {
			super(id, name, desc, def);
		}

		public boolean isDown() {
			if (value < 0) return false;
			var mc = net.minecraft.client.Minecraft.getInstance();
			return com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(), value);
		}

		public String label() {
			if (value < 0) return "Ninguna";
			return com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(value).getDisplayName().getString();
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement e) {
			if (e.isJsonPrimitive()) value = e.getAsInt();
		}
	}
}
