package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.GameKey;
import cr.tiquilauncher.client.platform.Gfx;

/**
 * Toggle Sneak / Toggle Sprint: un toque deja la tecla "presionada" hasta el siguiente toque.
 * Se aplica al inicio del tick para que el jugador nunca suelte la tecla ni un tick.
 */
public final class Toggles {

	public abstract static class Toggle extends HudModule {
		final Setting.Bool showHud = add(new Setting.Bool("hud", "Mostrar estado en pantalla", "Texto como [Corriendo (activado)].", true));
		boolean active, wasDown;

		Toggle(String id, String name, String desc, Icon icon, double y) {
			super(id, name, desc, icon, true, 0.006, y, Category.MECHANIC);
		}

		abstract GameKey key();

		abstract String status();

		@Override
		public void preTick() {
			if (!mc.inWorld()) return;
			boolean physical = mc.keyPhysical(key());
			if (!mc.screenOpen() && physical && !wasDown) active = !active;
			wasDown = physical;
			if (active) mc.setKeyDown(key(), true);
		}

		@Override
		protected void onDisable() {
			if (active) mc.setKeyDown(key(), false);
			active = false;
		}

		@Override
		public int width() {
			return textBoxWidth("", "[" + status() + "]");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(Gfx g, boolean preview) {
			if (!showHud.on() || (!active && !preview)) return;
			textBox(g, "", "[" + status() + "]");
		}
	}

	public static final class Sneak extends Toggle {
		public Sneak() {
			super("togglesneak", "Toggle Sneak", "Un toque para agacharte, otro para pararte.", Icon.SNEAK, 0.94);
		}

		@Override
		GameKey key() {
			return GameKey.SNEAK;
		}

		@Override
		String status() {
			return "Agachado (activado)";
		}
	}

	public static final class Sprint extends Toggle {
		public Sprint() {
			super("togglesprint", "Toggle Sprint", "Corre siempre sin mantener la tecla.", Icon.SPRINT, 0.97);
		}

		@Override
		GameKey key() {
			return GameKey.SPRINT;
		}

		@Override
		String status() {
			return "Corriendo (activado)";
		}
	}

	private Toggles() {
	}
}
