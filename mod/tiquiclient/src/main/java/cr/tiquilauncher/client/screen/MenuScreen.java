package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** Menú de Shift derecho: logo y accesos a Cosméticos, Mods y Ajustes. */
public final class MenuScreen extends TiquiScreen {
	private static final String[][] TILES = {
			{"Cosméticos", "Capas y alas"},
			{"Mods", Modules.ALL.size() + " mods integrados"},
			{"Ajustes", "Tema y opciones"}};
	private static final Icon[] ICONS = {Icon.SHIRT, Icon.MODS, Icon.GEAR};
	private static final PanelScreen.Tab[] TABS = {PanelScreen.Tab.COSMETICS, PanelScreen.Tab.MODS, PanelScreen.Tab.SETTINGS};

	public MenuScreen() {
		super("TiquiClient", null);
	}

	@Override
	protected void draw(GuiGraphics g, float t) {
		Theme th = Theme.get();
		float base = Draw.alpha;

		float lt = progress(openedAt, 0, 320);
		Draw.alpha = base * lt;
		g.pose().pushPose();
		g.pose().translate(0, (1 - lt) * 16, 0);
		float ls = 96;
		Draw.circle(g, 800, 206 + ls / 2, 70, Theme.a(th.accent, 0.12f));
		Draw.logo(g, 800 - ls / 2, 206, ls);
		Draw.textCentered(g, "TiquiClient", Draw.DISPLAY, 800, 326, 46, th.text);
		Draw.textCentered(g, "Shift derecho para abrir y cerrar", Draw.REGULAR, 800, 384, 16, th.muted);
		g.pose().popPose();

		float tw = 240, thh = 190, gap = 28, x0 = 800 - (3 * tw + 2 * gap) / 2, y = 436;
		for (int i = 0; i < 3; i++) {
			float ti = progress(openedAt, 70 + 60 * i, 300);
			Draw.alpha = base * ti;
			float x = x0 + i * (tw + gap);
			boolean hov = hover(x, y, tw, thh);
			float h = anim.to("tile" + i, hov, 18);
			float ty = y + (1 - ti) * 22 - 4 * h;
			Draw.round(g, x, ty, tw, thh, 24, Theme.mix(th.surface, th.surface2, h));
			Draw.ring(g, x, ty, tw, thh, 24, 1.5f, Theme.mix(th.border, Theme.a(th.accent, 0.6f), h));
			Draw.circle(g, x + tw / 2, ty + 66, 38, Theme.mix(th.surface3, th.accentSoft, h));
			Draw.icon(g, ICONS[i], x + tw / 2 - 22, ty + 44, 44, th.accent);
			Draw.textCentered(g, TILES[i][0], Draw.BOLD, x + tw / 2, ty + 122, 21, th.text);
			Draw.textCentered(g, TILES[i][1], Draw.REGULAR, x + tw / 2, ty + 152, 14, th.muted);
			final PanelScreen.Tab tab = TABS[i];
			hit(x, y, tw, thh, () -> navigate(new PanelScreen(tab, this)));
		}

		float et = progress(openedAt, 280, 300);
		Draw.alpha = base * et;
		float bw = 210, bh = 50, bx = 800 - bw / 2, by = 664 + (1 - et) * 14;
		boolean hov = hover(bx, by, bw, bh);
		float h = anim.to("hud", hov, 18);
		Draw.round(g, bx, by, bw, bh, 25, Theme.mix(th.surface2, th.surface3, h));
		Draw.ring(g, bx, by, bw, bh, 25, 1.5f, Theme.mix(th.border, th.borderStrong, h));
		float lw = Draw.width("Editar HUD", Draw.SEMIBOLD, 16);
		float cx = 800 - (lw + 30) / 2;
		Draw.icon(g, Icon.HUD, cx, by + 14, 22, th.text);
		Draw.text(g, "Editar HUD", Draw.SEMIBOLD, cx + 30, by + 17, 16, th.text);
		hit(bx, by, bw, bh, () -> navigate(new HudEditorScreen(this)));
		Draw.alpha = base;
	}
}
