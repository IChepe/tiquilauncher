package cr.tiquilauncher.client;

import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.screen.HudEditorScreen;
import cr.tiquilauncher.client.screen.MenuScreen;
import cr.tiquilauncher.client.screen.TiquiScreen;

/** Lo que cada versión de Minecraft llama desde sus eventos o mixins. */
public final class Core {
	public static void init(Game game) {
		Game.set(game);
		Config.load();
	}

	/** Inicio del tick, antes de que el juego lea las teclas. */
	public static void preTick() {
		for (Module m : Modules.ALL) if (m.enabled()) m.preTick();
	}

	public static void tick() {
		for (Module m : Modules.ALL) if (m.enabled()) m.tick();
	}

	/** Se presionó la tecla del menú sin ninguna pantalla abierta. */
	public static void openMenu() {
		if (!Game.get().screenOpen() && Game.get().inWorld()) Game.get().setScreen(new MenuScreen());
	}

	public static void renderHud(Gfx g) {
		if (Game.get().hudHidden()) return;
		TiquiScreen s = Game.get().screen();
		if (s instanceof HudEditorScreen) return;
		if (s != null && ClientSettings.HIDE_HUD_IN_MENU.on()) return;
		int w = g.width(), h = g.height();
		for (HudModule m : Modules.hud()) {
			if (m.enabled()) m.renderAt(g, w, h, false);
		}
	}

	private Core() {
	}
}
