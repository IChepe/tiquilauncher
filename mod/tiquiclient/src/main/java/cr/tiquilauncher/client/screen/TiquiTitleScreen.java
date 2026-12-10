package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** Menú principal de TiquiClient: panorama de Minecraft, botones de vidrio y novedades. */
public final class TiquiTitleScreen extends TiquiScreen {
	private record Btn(String label, Icon icon, Runnable action) {
	}

	public TiquiTitleScreen() {
		super("TiquiClient", null);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void background(GuiGraphics g, float partialTick, float t) {
		PANORAMA.render(partialTick, 1f);
		g.fillGradient(0, 0, width, height, 0x22000000, 0x88000000);
	}

	@Override
	protected void draw(GuiGraphics g, float t) {
		Theme th = Theme.get();
		float base = Draw.alpha;
		// Lado izquierdo oscurecido para leer bien los botones
		for (int i = 0; i < 24; i++) Draw.rect(g, -400 + i * 40, -200, 40, 1300, Theme.a(0x000000, 0.5f * (1 - i / 24f) * (1 - i / 24f)));

		float lt = progress(openedAt, 0, 420);
		Draw.alpha = base * lt;
		g.pose().pushPose();
		g.pose().translate((1 - lt) * -24, 0, 0);
		Draw.logo(g, 110, 150, 76);
		Draw.text(g, "TiquiClient", Draw.DISPLAY, 204, 156, 46, 0xFFFFFFFF);
		Draw.text(g, "Minecraft " + SharedConstants.getCurrentVersion().getName() + " · Fabric", Draw.REGULAR, 206, 208, 16, Theme.a(0xFFFFFF, 0.7f));
		g.pose().popPose();

		Btn[] btns = {
				new Btn("Un jugador", Icon.PLAY, () -> navigate(new SelectWorldScreen(this))),
				new Btn("Multijugador", Icon.GLOBE, () -> navigate(new JoinMultiplayerScreen(this))),
				new Btn("Mods de TiquiClient", Icon.MODS, () -> navigate(new PanelScreen(PanelScreen.Tab.MODS, this))),
				new Btn("Opciones", Icon.GEAR, () -> navigate(new OptionsScreen(this, minecraft.options))),
				new Btn("Salir del juego", Icon.CLOSE, minecraft::stop)};
		float x = 110, y = 300, w = 400, h = 62, gap = 14;
		for (int i = 0; i < btns.length; i++) {
			Btn b = btns[i];
			float bt = progress(openedAt, 80 + 55 * i, 360);
			Draw.alpha = base * bt;
			float by = y + i * (h + gap) + (i == btns.length - 1 ? 18 : 0);
			boolean primary = i == 0;
			float hv = anim.to("tb" + i, hover(x, by, w, h), 18);
			float bx = x + (1 - bt) * -30 + hv * 8;
			int bg = primary ? Theme.mix(th.accent, th.accent2, hv * 0.6f) : Theme.mix(th.bg, th.surface3, hv);
			int fg = primary ? th.onAccent : th.text;
			Draw.round(g, bx, by, w, h, 18, bg);
			if (!primary) Draw.ring(g, bx, by, w, h, 18, 1.5f, Theme.mix(th.borderStrong, Theme.a(th.accent, 0.7f), hv));
			Draw.icon(g, b.icon, bx + 22, by + 19, 24, primary ? fg : Theme.mix(th.muted, th.accent, hv));
			Draw.text(g, b.label, Draw.SEMIBOLD, bx + 62, by + 22, 18, fg);
			Draw.icon(g, Icon.CHEVRON, bx + w - 40, by + 21, 20, Theme.fade(fg, 0.3f + 0.7f * hv));
			hit(x, by, w, h, b.action);
		}

		// Novedades
		float nt = progress(openedAt, 250, 420);
		Draw.alpha = base * nt;
		float nx = 1110 + (1 - nt) * 30, ny = 300, nw = 380, nh = 300;
		Draw.round(g, nx, ny, nw, nh, 24, th.bg);
		Draw.ring(g, nx, ny, nw, nh, 24, 1.5f, th.borderStrong);
		Draw.text(g, "NOVEDADES", Draw.BOLD, nx + 28, ny + 28, 13, th.accent);
		Draw.text(g, "TiquiClient 1.0", Draw.DISPLAY, nx + 28, ny + 52, 26, th.text);
		String[] items = {
				"Menú con Shift derecho",
				Modules.ALL.size() + " mods integrados",
				"Editor de HUD con guías",
				"Zoom, Freelook y mira propia",
				"FPS Boost con Sodium"};
		for (int i = 0; i < items.length; i++) {
			float iy = ny + 104 + i * 36;
			Draw.circle(g, nx + 40, iy + 9, 11, th.accentSoft);
			Draw.icon(g, Icon.CHECK, nx + 32, iy + 1, 16, th.accent);
			Draw.text(g, items[i], Draw.REGULAR, nx + 62, iy + 2, 15, th.text);
		}

		// Jugador
		float pw = 380, ph = 74, px = 1110 + (1 - nt) * 30, py = 620;
		Draw.round(g, px, py, pw, ph, 20, th.bg);
		Draw.ring(g, px, py, pw, ph, 20, 1.5f, th.border);
		Draw.circle(g, px + 37, py + 37, 21, th.accentSoft);
		Draw.icon(g, Icon.USER, px + 25, py + 25, 24, th.accent);
		Draw.text(g, minecraft.getUser().getName(), Draw.SEMIBOLD, px + 72, py + 18, 17, th.text);
		Draw.text(g, "Shift derecho abre los mods en el juego", Draw.REGULAR, px + 72, py + 42, 13, th.muted);

		Draw.alpha = base;
		Draw.text(g, "Minecraft " + SharedConstants.getCurrentVersion().getName() + " / Fabric", Draw.REGULAR, 24, 868, 13, Theme.a(0xFFFFFF, 0.6f));
		Draw.textRight(g, "Copyright Mojang AB. ¡No distribuir!", Draw.REGULAR, 1576, 868, 13, Theme.a(0xFFFFFF, 0.6f));
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (TiquiClient.MENU != null && TiquiClient.MENU.matches(key, scan)) {
			navigate(new PanelScreen(PanelScreen.Tab.MODS, this));
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}
}
