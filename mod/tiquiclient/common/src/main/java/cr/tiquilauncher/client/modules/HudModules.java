package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.Effect;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.platform.Stack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Los widgets de HUD sencillos. */
public final class HudModules {

	public static final class Fps extends HudModule {
		public Fps() {
			super("fps", "Contador FPS", "Muestra los cuadros por segundo.", Icon.FPS, true, 0.006, 0.01, Category.HUD);
		}

		private String v() {
			return String.valueOf(mc.fps());
		}

		@Override
		public int width() {
			return textBoxWidth("FPS:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "FPS:", v());
		}
	}

	public static final class Cps extends HudModule {
		final Setting.Bool showRight = add(new Setting.Bool("right", "Mostrar clic derecho", "Muestra también los clics derechos.", true));

		public Cps() {
			super("cps", "Contador CPS", "Clics por segundo.", Icon.CPS, true, 0.006, 0.045, Category.HUD, Category.PVP);
		}

		private String v() {
			return showRight.on() ? CpsTracker.left() + " | " + CpsTracker.right() : String.valueOf(CpsTracker.left());
		}

		@Override
		public int width() {
			return textBoxWidth("CPS:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "CPS:", v());
		}
	}

	public static final class Ping extends HudModule {
		public Ping() {
			super("ping", "Ping", "Latencia con el servidor.", Icon.PING, true, 0.006, 0.08, Category.HUD, Category.SERVER);
		}

		private String v() {
			if (!mc.inWorld()) return "— ms";
			int ms = mc.localServer() ? 0 : mc.ping();
			return ms < 0 ? "— ms" : ms + " ms";
		}

		@Override
		public int width() {
			return textBoxWidth("Ping:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "Ping:", v());
		}
	}

	public static final class Memory extends HudModule {
		public Memory() {
			super("memory", "Memoria", "RAM que está usando el juego.", Icon.MEMORY, false, 0.006, 0.115, Category.HUD);
		}

		private String v() {
			Runtime r = Runtime.getRuntime();
			long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
			return (used * 100 / Math.max(1, max)) + "% (" + used + " MB)";
		}

		@Override
		public int width() {
			return textBoxWidth("RAM:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "RAM:", v());
		}
	}

	public static final class Clock extends HudModule {
		final Setting.Bool h24 = add(new Setting.Bool("24h", "Formato 24 horas", "13:00 en lugar de 1:00 p. m.", false));

		public Clock() {
			super("clock", "Reloj", "La hora de tu computadora.", Icon.CLOCK, false, 0.006, 0.15, Category.HUD);
		}

		private String v() {
			return LocalTime.now().format(DateTimeFormatter.ofPattern(h24.on() ? "HH:mm" : "h:mm a"));
		}

		@Override
		public int width() {
			return textBoxWidth("", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "", v());
		}
	}

	public static final class Coords extends HudModule {
		final Setting.Bool showDir = add(new Setting.Bool("direction", "Mostrar dirección", "Norte, Sur, Este u Oeste.", true));
		final Setting.Bool showBiome = add(new Setting.Bool("biome", "Mostrar bioma", "El bioma donde estás.", false));

		public Coords() {
			super("coords", "Coordenadas", "Tu posición X, Y, Z.", Icon.COORDS, true, 0.006, 0.26, Category.HUD);
		}

		private List<String[]> lines() {
			List<String[]> l = new ArrayList<>();
			if (!mc.inWorld()) {
				l.add(new String[]{"XYZ:", "128, 64, -340"});
				return l;
			}
			l.add(new String[]{"XYZ:", (int) Math.floor(mc.x()) + ", " + (int) Math.floor(mc.y()) + ", " + (int) Math.floor(mc.z())});
			if (showDir.on()) {
				String n = new String[]{"Sur (+Z)", "Oeste (-X)", "Norte (-Z)", "Este (+X)"}[mc.facing() & 3];
				l.add(new String[]{"Dir:", n});
			}
			if (showBiome.on()) l.add(new String[]{"Bioma:", mc.biome()});
			return l;
		}

		@Override
		public int width() {
			int w = 0;
			for (String[] s : lines()) w = Math.max(w, textBoxWidth(s[0], s[1]));
			return w;
		}

		@Override
		public int height() {
			return 8 + 11 * lines().size();
		}

		@Override
		public void render(Gfx g, boolean preview) {
			backdrop(g);
			int y = 5;
			for (String[] s : lines()) {
				str(g, s[0], 5, y, labelColor());
				str(g, s[1], 5 + strW(s[0]) + 3, y, 0xFFFFFFFF);
				y += 11;
			}
		}
	}

	public static final class Potions extends HudModule {
		public Potions() {
			super("potions", "Efectos de pociones", "Tus efectos activos y cuánto les queda.", Icon.POTION, false, 0.006, 0.4, Category.HUD);
		}

		private List<Effect> effects() {
			return mc.inWorld() ? mc.effects() : new ArrayList<Effect>();
		}

		@Override
		public int width() {
			int w = 90;
			for (Effect e : effects()) w = Math.max(w, 26 + strW(e.name) + 6);
			return w;
		}

		@Override
		public int height() {
			int n = Math.max(effects().size(), 1);
			return 4 + n * 22;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			List<Effect> list = effects();
			backdrop(g);
			if (list.isEmpty()) {
				str(g, "Sin efectos", 5, 9, 0xFFAAAAAA);
				return;
			}
			int y = 4;
			for (Effect e : list) {
				g.effect(e.handle, 4, y + 1);
				str(g, e.name, 26, y + 1, labelColor());
				str(g, e.duration, 26, y + 11, 0xFFFFFFFF);
				y += 22;
			}
		}
	}

	public static final class Armor extends HudModule {
		final Setting.Choice mode = add(new Setting.Choice("durability", "Mostrar durabilidad", "Cómo mostrar lo que le queda a cada pieza.", 0, "Número", "Porcentaje", "Nada"));
		final Setting.Bool hand = add(new Setting.Bool("hand", "Mostrar ítem en mano", "Incluye lo que tienes en la mano.", true));

		public Armor() {
			super("armor", "Estado de armadura", "Tu armadura y su durabilidad.", Icon.ARMOR, true, 0.94, 0.72, Category.HUD);
		}

		private List<Stack> items(boolean preview) {
			List<Stack> l = mc.inWorld() ? mc.equipment(hand.on()) : new ArrayList<Stack>();
			return l.isEmpty() && preview ? mc.sampleArmor() : l;
		}

		private String dur(Stack s) {
			if (s.maxDamage <= 0 || mode.get() == 2) return s.count > 1 ? String.valueOf(s.count) : "";
			int left = s.maxDamage - s.damage;
			return mode.get() == 0 ? String.valueOf(left) : (left * 100 / s.maxDamage) + "%";
		}

		@Override
		public int width() {
			int w = 20;
			for (Stack s : items(true)) w = Math.max(w, 22 + strW(dur(s)));
			return w + 4;
		}

		@Override
		public int height() {
			return Math.max(1, items(true).size()) * 18 + 2;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			List<Stack> list = items(preview);
			if (!list.isEmpty()) backdrop(g);
			int y = 2;
			for (Stack s : list) {
				g.item(s.handle, 2, y);
				String d = dur(s);
				int col = 0xFFFFFFFF;
				if (s.maxDamage > 0) {
					float f = 1f - (float) s.damage / s.maxDamage;
					col = f < 0.25f ? 0xFFFF5D5D : f < 0.6f ? 0xFFFFC45E : 0xFFFFFFFF;
				}
				str(g, d, 21, y + 5, col);
				y += 18;
			}
		}
	}

	private HudModules() {
	}
}
