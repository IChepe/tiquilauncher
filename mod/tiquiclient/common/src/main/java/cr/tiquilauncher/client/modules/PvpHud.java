package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.platform.Stack;

import java.util.Locale;

/** Widgets de HUD para PvP y servidores: alcance, combo, velocidad, flechas, servidor y día. */
public final class PvpHud {

	/** El jugador golpeó una entidad. {@code distance}: de los ojos al punto del golpe. */
	public static void onAttack(int entity, double distance, boolean living) {
		long now = Game.millis();
		Reach.last = distance;
		Reach.at = now;
		if (!living) return;
		if (entity == Combo.target && now - Combo.at < 2500) Combo.count++;
		else Combo.count = 1;
		Combo.target = entity;
		Combo.at = now;
	}

	public static final class Reach extends HudModule {
		static double last = -1;
		static long at;
		final Setting.Slider keep = add(new Setting.Slider("keep", "Mostrar durante", "Segundos que se ve el último golpe.", 3, 1, 10, 1, " s"));

		public Reach() {
			super("reach", "Alcance", "Distancia a la que golpeaste por última vez.", Icon.SWORD, false, 0.006, 0.36, Category.HUD, Category.PVP);
		}

		private String v() {
			if (last < 0 || Game.millis() - at > keep.get() * 1000) return "—";
			return String.format(Locale.ROOT, "%.2f bloques", last);
		}

		@Override
		public int width() {
			return textBoxWidth("Alcance:", "0.00 bloques");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "Alcance:", preview && last < 0 ? "3.00 bloques" : v());
		}
	}

	public static final class Combo extends HudModule {
		static int count, target = -1;
		static long at;

		public Combo() {
			super("combo", "Contador de combo", "Golpes seguidos sin que te peguen.", Icon.SPARKLES, false, 0.006, 0.395, Category.HUD, Category.PVP);
		}

		@Override
		public void tick() {
			if (!mc.inWorld()) return;
			if (mc.hurtTime() > 0 || Game.millis() - at > 2500) count = 0;
		}

		private String v() {
			return count <= 1 ? "Sin combo" : count + " golpes";
		}

		@Override
		public int width() {
			return textBoxWidth("Combo:", "Sin combo");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "Combo:", preview && count <= 1 ? "4 golpes" : v());
		}
	}

	public static final class Speed extends HudModule {
		private double speed;

		public Speed() {
			super("speed", "Velocidad", "Bloques por segundo a los que te mueves.", Icon.SPEED, false, 0.006, 0.43, Category.HUD);
		}

		@Override
		public void tick() {
			if (!mc.inWorld()) return;
			speed = mc.stepDistance() * 20;
		}

		@Override
		public int width() {
			return textBoxWidth("Velocidad:", "00.00 b/s");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "Velocidad:", String.format(Locale.ROOT, "%.2f b/s", speed));
		}
	}

	public static final class Arrows extends HudModule {
		public Arrows() {
			super("arrows", "Contador de flechas", "Flechas que llevas en el inventario.", Icon.CROSSHAIR, false, 0.006, 0.465, Category.HUD, Category.PVP);
		}

		private int count() {
			if (!mc.inWorld()) return 0;
			return mc.arrowCount();
		}

		@Override
		public int width() {
			return 40;
		}

		@Override
		public int height() {
			return 20;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			backdrop(g);
			int n = preview && count() == 0 ? 64 : count();
			Stack arrow = mc.arrow();
			g.item(arrow.handle, 2, 2);
			str(g, String.valueOf(n), 20, 6, n == 0 ? 0xFFFF5555 : 0xFFFFFFFF);
		}
	}

	public static final class Server extends HudModule {
		public Server() {
			super("server", "Dirección del servidor", "Muestra a qué servidor estás conectado.", Icon.GLOBE, false, 0.006, 0.5, Category.HUD, Category.SERVER);
		}

		private String v() {
			if (mc.localServer()) return "Un jugador";
			String ip = mc.serverAddress();
			return ip == null ? "—" : ip;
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

	public static final class Day extends HudModule {
		public Day() {
			super("day", "Contador de días", "Días que han pasado en el mundo.", Icon.SUN, false, 0.006, 0.535, Category.HUD);
		}

		private String v() {
			return !mc.inWorld() ? "1" : String.valueOf(mc.gameTime() / 24000L + 1);
		}

		@Override
		public int width() {
			return textBoxWidth("Día", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			textBox(g, "Día", v());
		}
	}

	private PvpHud() {
	}
}
