package cr.tiquilauncher.client.modules;

import com.mojang.blaze3d.platform.InputConstants;
import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;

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

		abstract KeyMapping key();

		abstract String status();

		@Override
		public void preTick() {
			if (mc.player == null) return;
			KeyMapping k = key();
			InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(k);
			boolean physical = bound.getType() == InputConstants.Type.KEYSYM && bound.getValue() >= 0
					&& InputConstants.isKeyDown(mc.getWindow().getWindow(), bound.getValue());
			if (mc.screen == null && physical && !wasDown) active = !active;
			wasDown = physical;
			if (active) k.setDown(true);
		}

		@Override
		protected void onDisable() {
			if (active) key().setDown(false);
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
		public void render(GuiGraphics g, boolean preview) {
			if (!showHud.on() || (!active && !preview)) return;
			textBox(g, "", "[" + status() + "]");
		}
	}

	public static final class Sneak extends Toggle {
		public Sneak() {
			super("togglesneak", "Toggle Sneak", "Un toque para agacharte, otro para pararte.", Icon.SNEAK, 0.94);
		}

		@Override
		KeyMapping key() {
			return mc.options.keyShift;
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
		KeyMapping key() {
			return mc.options.keySprint;
		}

		@Override
		String status() {
			return "Corriendo (activado)";
		}
	}

	private Toggles() {
	}
}
