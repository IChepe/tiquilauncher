package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.modules.Simple;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/** Panel principal: barra lateral + Mods (cuadrícula y opciones), Cosméticos y Ajustes. */
public final class PanelScreen extends TiquiScreen {
	public enum Tab {
		MODS("Mods", Icon.MODS), COSMETICS("Cosméticos", Icon.SHIRT), SETTINGS("Ajustes", Icon.GEAR), HUD("Editar HUD", Icon.HUD);
		final String label;
		final Icon icon;

		Tab(String label, Icon icon) {
			this.label = label;
			this.icon = icon;
		}
	}

	private static final float PX = 50, PY = 40, PW = 1500, PH = 820;
	private static final float CX = 318, CW = 1196, GB = PY + PH - 22;

	private Tab tab;
	private long tabAt = Util.getMillis();
	private Module open;
	private Category filter;
	private String search = "";
	private boolean searchFocus;
	private float scroll, scrollTarget, maxScroll;
	private Setting.Key capturing;
	private Setting.Slider dragging;
	private float dragX, dragW;

	public PanelScreen(Tab tab, net.minecraft.client.gui.screens.Screen parent) {
		super("TiquiClient", parent);
		this.tab = tab;
	}

	private void setTab(Tab t) {
		if (t == Tab.HUD) {
			navigate(new HudEditorScreen(this));
			return;
		}
		if (t == tab && open == null) return;
		tab = t;
		open = null;
		resetPage();
	}

	private void openModule(Module m) {
		open = m;
		resetPage();
	}

	private void resetPage() {
		tabAt = Util.getMillis();
		scroll = scrollTarget = 0;
		anim.set("scroll", 0);
		capturing = null;
		dragging = null;
		searchFocus = false;
	}

	@Override
	protected void draw(GuiGraphics g, float t) {
		Theme th = Theme.get();
		float base = Draw.alpha;
		float sc = 0.965f + 0.035f * t;
		g.pose().translate(800, 450, 0);
		g.pose().scale(sc, sc, 1);
		g.pose().translate(-800, -450, 0);

		Draw.round(g, PX, PY, PW, PH, 30, th.bg);
		Draw.ring(g, PX, PY, PW, PH, 30, 1.5f, th.borderStrong);
		sidebar(g, th);

		// Cerrar
		float bx = PX + PW - 64, by = PY + 22;
		float hc = anim.to("close", hover(bx, by, 42, 42), 18);
		Draw.round(g, bx, by, 42, 42, 13, Theme.fade(th.surface3, hc));
		Draw.icon(g, Icon.CLOSE, bx + 11, by + 11, 20, Theme.mix(th.muted, th.text, hc));
		hit(bx, by, 42, 42, this::closeAll);

		float ct = progress(tabAt, 0, 230);
		Draw.alpha = base * ct;
		g.pose().pushPose();
		g.pose().translate(0, (1 - ct) * 14, 0);
		scroll = anim.to("scroll", scrollTarget, 16);
		if (open != null) options(g, th, open);
		else switch (tab) {
			case MODS -> mods(g, th);
			case COSMETICS -> cosmetics(g, th);
			case SETTINGS -> settings(g, th);
			default -> {
			}
		}
		g.pose().popPose();
		Draw.alpha = base;
	}

	// ───────────────────────── Barra lateral ─────────────────────────

	private void sidebar(GuiGraphics g, Theme th) {
		Draw.round(g, 62, 52, 222, 796, 22, th.rail);
		Draw.logo(g, 82, 74, 46);
		Draw.text(g, "TiquiClient", Draw.BOLD, 138, 78, 20, th.text);
		Draw.text(g, "Minecraft " + SharedConstants.getCurrentVersion().getName(), Draw.REGULAR, 138, 104, 12, th.muted);
		float y = 160;
		for (Tab t : Tab.values()) {
			if (t == Tab.HUD) {
				y += 14;
				Draw.rect(g, 86, y - 8, 174, 1, th.border);
			}
			boolean sel = t == tab;
			boolean hov = hover(74, y, 198, 50);
			float s = anim.to("nav" + t, sel, 16), h = anim.to("navh" + t, hov, 18);
			Draw.round(g, 74, y, 198, 50, 15, Theme.mix(Theme.fade(th.surface2, h), th.accentSoft, s));
			if (s > 0.01f) Draw.round(g, 74, y + 13, 4, 24, 2, Theme.fade(th.accent, s));
			int fg = Theme.mix(th.muted, th.text, Math.max(h, s));
			Draw.icon(g, t.icon, 92, y + 13, 24, Theme.mix(fg, th.accent, s));
			Draw.text(g, t.label, Draw.SEMIBOLD, 128, y + 18, 15, Theme.mix(fg, th.text, s));
			final Tab tt = t;
			hit(74, y, 198, 50, () -> setTab(tt));
			y += 58;
		}
		long on = Modules.ALL.stream().filter(Module::enabled).count();
		Draw.round(g, 78, 752, 190, 70, 16, th.surface);
		Draw.text(g, on + " de " + Modules.ALL.size(), Draw.BOLD, 94, 764, 18, th.text);
		Draw.text(g, "mods activados", Draw.REGULAR, 94, 790, 13, th.muted);
		Draw.circle(g, 246, 787, 6, th.success);
	}

	private void header(GuiGraphics g, Theme th, String title, String sub) {
		Draw.text(g, title, Draw.DISPLAY, CX, 66, 34, th.text);
		Draw.text(g, sub, Draw.REGULAR, CX, 110, 15, th.muted);
	}

	// ───────────────────────── Mods ─────────────────────────

	private List<Module> visibleModules() {
		String q = search.toLowerCase(Locale.ROOT).trim();
		return Modules.ALL.stream()
				.filter(m -> filter == null || m.in(filter))
				.filter(m -> q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q))
				.toList();
	}

	private void mods(GuiGraphics g, Theme th) {
		long on = Modules.ALL.stream().filter(Module::enabled).count();
		header(g, th, "Mods", on + " activados · clic para encender o apagar, engranaje para opciones");

		// Buscador
		float sx = CX + CW - 380, sy = 66, sw = 330, sh = 46;
		boolean sh0 = hover(sx, sy, sw, sh);
		float f = anim.to("searchF", searchFocus, 16);
		Draw.round(g, sx, sy, sw, sh, 15, Theme.mix(th.surface2, th.surface3, sh0 ? 0.6f : 0));
		Draw.ring(g, sx, sy, sw, sh, 15, 1.5f, Theme.mix(th.border, th.accent, f));
		Draw.icon(g, Icon.SEARCH, sx + 15, sy + 13, 20, th.faint);
		if (search.isEmpty() && !searchFocus) Draw.text(g, "Buscar mods…", Draw.REGULAR, sx + 46, sy + 15, 15, th.faint);
		float tw = Draw.text(g, search, Draw.REGULAR, sx + 46, sy + 15, 15, th.text);
		if (searchFocus && (Util.getMillis() / 500) % 2 == 0) Draw.rect(g, sx + 47 + tw, sy + 13, 1.5f, 20, th.accent);
		hit(sx, sy, sw, sh, () -> searchFocus = true);

		// Filtros
		float x = CX, y = 140;
		for (int i = -1; i < Category.values().length; i++) {
			Category c = i < 0 ? null : Category.values()[i];
			String label = c == null ? "Todos" : c.label;
			float w = Draw.width(label, Draw.SEMIBOLD, 14) + 34;
			boolean sel = filter == c;
			float s = anim.to("chip" + i, sel, 16), h = anim.to("chiph" + i, hover(x, y, w, 36), 18);
			Draw.round(g, x, y, w, 36, 18, Theme.mix(Theme.mix(th.surface2, th.surface3, h), th.accent, s));
			Draw.text(g, label, Draw.SEMIBOLD, x + 17, y + 11, 14, Theme.mix(th.muted, th.onAccent, s));
			hit(x, y, w, 36, () -> {
				filter = c;
				scrollTarget = 0;
			});
			x += w + 10;
		}

		// Cuadrícula
		List<Module> list = visibleModules();
		float gy = 196, gap = 16, cw = (CW - 3 * gap) / 4, ch = 158;
		int rows = (list.size() + 3) / 4;
		maxScroll = Math.max(0, rows * (ch + gap) - gap - (GB - gy) + 8);
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
		scissor(g, CX - 10, gy - 8, CX + CW + 10, GB);
		if (list.isEmpty())
			Draw.textCentered(g, "Ningún mod coincide con \"" + search + "\"", Draw.REGULAR, CX + CW / 2, gy + 80, 16, th.muted);
		for (int i = 0; i < list.size(); i++) {
			float cx = CX + (i % 4) * (cw + gap), cy = gy + (i / 4) * (ch + gap) - scroll;
			if (cy > GB || cy + ch < gy - 8) continue;
			card(g, th, list.get(i), cx, cy, cw, ch);
		}
		endScissor(g);
		scrollbar(g, th, gy, GB - gy);
	}

	private void scrollbar(GuiGraphics g, Theme th, float y, float h) {
		if (maxScroll <= 0) return;
		float view = h, total = h + maxScroll;
		float bh = Math.max(40, h * view / total);
		float by = y + (h - bh) * (scroll / maxScroll);
		Draw.round(g, CX + CW + 14, by, 5, bh, 2.5f, th.borderStrong);
	}

	private void card(GuiGraphics g, Theme th, Module m, float x, float y, float w, float h) {
		boolean hov = hover(x, y, w, h);
		float hv = anim.to("h" + m.id, hov, 18), o = anim.to("o" + m.id, m.enabled(), 16);
		float yy = y - 3 * hv;
		Draw.round(g, x, yy, w, h, 20, Theme.mix(th.surface, th.surface2, hv));
		Draw.ring(g, x, yy, w, h, 20, 1.5f, Theme.mix(th.border, Theme.a(th.accent, 0.55f), o));
		Draw.round(g, x + 18, yy + 18, 54, 54, 15, Theme.mix(th.surface3, th.accentSoft, o));
		Draw.icon(g, m.icon, x + 30, yy + 30, 30, Theme.mix(th.muted, th.accent, o));
		Draw.text(g, m.name, Draw.SEMIBOLD, x + 18, yy + 88, 18, th.text);
		Draw.text(g, m.categoryLabel(), Draw.REGULAR, x + 18, yy + 116, 13, th.muted);
		toggle(g, th, x + w - 18 - 52, yy + h - 18 - 30, o, m.canToggle(), hov);
		hit(x, y, w, h, () -> {
			if (m.canToggle()) m.toggle();
			else openModule(m);
		});
		// Engranaje
		float gx = x + w - 18 - 38, gy = yy + 18;
		float gh = anim.to("g" + m.id, hover(gx, gy, 38, 38), 18);
		Draw.round(g, gx, gy, 38, 38, 12, Theme.fade(th.surface3, Math.max(gh, hv * 0.5f)));
		Draw.icon(g, Icon.GEAR, gx + 9, gy + 9, 20, Theme.mix(th.faint, th.text, gh));
		hit(gx, gy, 38, 38, () -> openModule(m));
	}

	private void toggle(GuiGraphics g, Theme th, float x, float y, float o, boolean enabled, boolean emphasize) {
		float k = enabled ? 1 : 0.45f;
		Draw.round(g, x, y, 52, 30, 15, Theme.fade(Theme.mix(th.surface3, th.accent, o), k));
		if (o < 0.99f) Draw.ring(g, x, y, 52, 30, 15, 1.5f, Theme.fade(th.borderStrong, (1 - o) * k));
		Draw.circle(g, x + 15 + o * 22, y + 15, 11, Theme.fade(Theme.mix(th.muted, 0xFFFFFFFF, o), k));
	}

	// ───────────────────────── Opciones de un mod ─────────────────────────

	private void options(GuiGraphics g, Theme th, Module m) {
		float bx = CX, by = 66;
		float hb = anim.to("back", hover(bx, by, 46, 46), 18);
		Draw.round(g, bx, by, 46, 46, 14, Theme.mix(th.surface2, th.surface3, hb));
		Draw.icon(g, Icon.BACK, bx + 12, by + 12, 22, th.text);
		hit(bx, by, 46, 46, () -> {
			open = null;
			resetPage();
		});
		Draw.text(g, m.name, Draw.DISPLAY, CX + 64, 64, 32, th.text);
		Draw.text(g, m.desc, Draw.REGULAR, CX + 64, 104, 15, th.muted);

		float rx = CX + CW - 60;
		if (m.canToggle()) {
			float o = anim.to("o" + m.id, m.enabled(), 16);
			toggle(g, th, rx - 52, 74, o, true, false);
			hit(rx - 52, 74, 52, 30, m::toggle);
			rx -= 72;
		}
		if (!m.settings.isEmpty()) {
			float w = Draw.width("Restablecer", Draw.SEMIBOLD, 14) + 52;
			float x = rx - w;
			float hr = anim.to("reset", hover(x, 68, w, 42), 18);
			Draw.round(g, x, 68, w, 42, 14, Theme.mix(th.surface2, th.surface3, hr));
			Draw.icon(g, Icon.RESET, x + 14, 79, 20, th.muted);
			Draw.text(g, "Restablecer", Draw.SEMIBOLD, x + 40, 82, 14, th.text);
			hit(x, 68, w, 42, () -> {
				m.settings.forEach(Setting::reset);
				if (m instanceof HudModule h) h.resetPosition();
			});
		}

		float y0 = 150, rh = 78, gap = 10;
		List<Setting<?>> list = m.settings;
		int extra = m instanceof Simple.FpsBoost ? 1 : 0;
		maxScroll = Math.max(0, (list.size() + extra) * (rh + gap) - gap - (GB - y0) + 8);
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
		scissor(g, CX - 10, y0 - 6, CX + CW + 10, GB);
		float y = y0 - scroll;
		if (m instanceof Simple.FpsBoost) {
			Draw.round(g, CX, y, CW, rh, 18, th.surface);
			boolean ok = Simple.FpsBoost.installed();
			Draw.circle(g, CX + 30, y + rh / 2, 7, ok ? th.success : th.danger);
			Draw.text(g, ok ? "Mods de rendimiento instalados" : "Mods de rendimiento no instalados", Draw.SEMIBOLD, CX + 50, y + 20, 16, th.text);
			Draw.text(g, Simple.FpsBoost.detail(), Draw.REGULAR, CX + 50, y + 46, 13, th.muted);
			y += rh + gap;
		}
		if (list.isEmpty() && extra == 0)
			Draw.textCentered(g, "Este mod no tiene opciones.", Draw.REGULAR, CX + CW / 2, y + 40, 16, th.muted);
		for (Setting<?> s : list) {
			row(g, th, s, CX, y, CW, rh);
			y += rh + gap;
		}
		endScissor(g);
		scrollbar(g, th, y0, GB - y0);
	}

	private void row(GuiGraphics g, Theme th, Setting<?> s, float x, float y, float w, float h) {
		boolean hov = hover(x, y, w, h);
		float hv = anim.to(s, hov, 18);
		Draw.round(g, x, y, w, h, 18, Theme.mix(th.surface, th.surface2, hv));
		Draw.text(g, s.name, Draw.SEMIBOLD, x + 24, y + 20, 16, th.text);
		Draw.text(g, s.desc, Draw.REGULAR, x + 24, y + 46, 13, th.muted);
		float r = x + w - 24;
		if (s instanceof Setting.Bool b) {
			float o = anim.to("b" + System.identityHashCode(b), b.on(), 16);
			toggle(g, th, r - 52, y + (h - 30) / 2, o, true, hov);
			hit(x, y, w, h, b::toggle);
		} else if (s instanceof Setting.Slider sl) {
			String lbl = sl.label();
			Draw.textRight(g, lbl, Draw.SEMIBOLD, r, y + 30, 15, th.text);
			float tw = 300, tx = r - 84 - tw, ty = y + h / 2;
			float fr = anim.to("sl" + System.identityHashCode(sl), (float) sl.fraction(), 22);
			Draw.round(g, tx, ty - 3, tw, 6, 3, th.surface3);
			Draw.round(g, tx, ty - 3, tw * fr, 6, 3, th.accent);
			boolean active = dragging == sl;
			Draw.circle(g, tx + tw * fr, ty, active ? 12 : 10, th.accent);
			Draw.circle(g, tx + tw * fr, ty, active ? 6 : 5, 0xFFFFFFFF);
			hit(tx - 14, y, tw + 28, h, () -> {
				dragging = sl;
				dragX = tx;
				dragW = tw;
				sl.setFraction((mx - tx) / tw);
			});
		} else if (s instanceof Setting.Choice c) {
			pill(g, th, c.label(), r, y + (h - 42) / 2, false, Icon.CHEVRON);
			hit(x, y, w, h, c::next);
			hit(x, y, w, h, 1, () -> c.set(Math.floorMod(c.get() - 1, c.options.length)));
		} else if (s instanceof Setting.Key k) {
			boolean cap = capturing == k;
			pill(g, th, cap ? "Presiona una tecla…" : k.label(), r, y + (h - 42) / 2, cap, null);
			hit(x, y, w, h, () -> capturing = k);
		}
	}

	private void pill(GuiGraphics g, Theme th, String text, float right, float y, boolean active, Icon icon) {
		float w = Draw.width(text, Draw.SEMIBOLD, 14) + (icon != null ? 58 : 36);
		float x = right - w;
		Draw.round(g, x, y, w, 42, 14, active ? th.accentSoft : th.surface3);
		Draw.ring(g, x, y, w, 42, 14, 1.5f, active ? th.accent : th.border);
		Draw.text(g, text, Draw.SEMIBOLD, x + 18, y + 14, 14, active ? th.accent : th.text);
		if (icon != null) Draw.icon(g, icon, x + w - 34, y + 12, 18, th.muted);
	}

	// ───────────────────────── Cosméticos ─────────────────────────

	private void cosmetics(GuiGraphics g, Theme th) {
		header(g, th, "Cosméticos", "Capas y alas que todos los jugadores con TiquiClient pueden ver");
		float y = 170, h = 340;
		Draw.round(g, CX, y, CW, h, 24, th.surface);
		Draw.ring(g, CX, y, CW, h, 24, 1.5f, th.border);
		Draw.circle(g, CX + CW / 2, y + 96, 52, th.accentSoft);
		Draw.icon(g, Icon.SPARKLES, CX + CW / 2 - 30, y + 66, 60, th.accent);
		Draw.textCentered(g, "Muy pronto", Draw.DISPLAY, CX + CW / 2, y + 176, 30, th.text);
		Draw.textCentered(g, "Las capas y alas de TiquiCapes llegan a TiquiClient en la próxima actualización.", Draw.REGULAR, CX + CW / 2, y + 222, 16, th.muted);
		Draw.textCentered(g, "Se verán en cualquier servidor, para todos los que usen TiquiClient.", Draw.REGULAR, CX + CW / 2, y + 248, 16, th.muted);
	}

	// ───────────────────────── Ajustes ─────────────────────────

	private void settings(GuiGraphics g, Theme th) {
		header(g, th, "Ajustes", "Personaliza cómo se ve y se siente TiquiClient");
		Draw.text(g, "TEMA", Draw.BOLD, CX, 150, 13, th.faint);
		float gap = 16, cw = (CW - 3 * gap) / 4, ch = 124, y = 174;
		for (int i = 0; i < Theme.ALL.length; i++) {
			Theme t = Theme.ALL[i];
			float x = CX + i * (cw + gap);
			boolean sel = ClientSettings.THEME.get() == i;
			float hv = anim.to("th" + i, hover(x, y, cw, ch), 18), s = anim.to("ths" + i, sel, 16);
			float yy = y - 3 * hv;
			Draw.round(g, x, yy, cw, ch, 20, Theme.a(t.bg, t.light ? 0.92f : 0.85f));
			Draw.ring(g, x, yy, cw, ch, 20, 1.5f + 1.5f * s, Theme.mix(th.border, th.accent, s));
			Draw.circle(g, x + 34, yy + 36, 14, t.accent);
			Draw.circle(g, x + 64, yy + 36, 14, t.accent2);
			Draw.circle(g, x + 94, yy + 36, 14, t.text);
			Draw.text(g, t.name, Draw.SEMIBOLD, x + 20, yy + 78, 17, t.text);
			Draw.text(g, t.light ? "Claro" : "Oscuro", Draw.REGULAR, x + 20, yy + 100, 12, t.muted);
			if (s > 0.01f) {
				Draw.circle(g, x + cw - 32, yy + 32, 14, Theme.fade(th.accent, s));
				Draw.icon(g, Icon.CHECK, x + cw - 42, yy + 22, 20, Theme.fade(th.onAccent, s));
			}
			final int idx = i;
			hit(x, y, cw, ch, () -> ClientSettings.THEME.set(idx));
		}
		Draw.text(g, "GENERAL", Draw.BOLD, CX, 330, 13, th.faint);
		float ry = 354;
		for (Setting<?> s : ClientSettings.ALL) {
			row(g, th, s, CX, ry, CW, 78);
			ry += 88;
		}
		Draw.text(g, "La tecla del menú se cambia en Opciones › Controles › TiquiClient.", Draw.REGULAR, CX, ry + 10, 14, th.faint);
	}

	// ───────────────────────── Entrada ─────────────────────────

	@Override
	protected boolean clickedNothing(double x, double y, int button) {
		searchFocus = false;
		capturing = null;
		return false;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		boolean wasFocus = searchFocus;
		Setting.Key wasCap = capturing;
		searchFocus = false;
		boolean r = super.mouseClicked(mouseX, mouseY, button);
		if (capturing == wasCap && wasCap != null) capturing = null;
		if (!r) searchFocus = false;
		return r || wasFocus;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		if (dragging != null) {
			dragging.setFraction((ui.dx(mouseX) - dragX) / dragW);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		dragging = null;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) delta * 70));
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (capturing != null) {
			if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) capturing.set(-1);
			else if (key != GLFW.GLFW_KEY_ESCAPE) capturing.set(key);
			capturing = null;
			return true;
		}
		if (searchFocus) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
				searchFocus = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!search.isEmpty()) search = hasControlDown() ? "" : search.substring(0, search.length() - 1);
				scrollTarget = 0;
				return true;
			}
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && open != null) {
			open = null;
			resetPage();
			return true;
		}
		if (!searchFocus && tab == Tab.MODS && open == null && key == GLFW.GLFW_KEY_F && hasControlDown()) {
			searchFocus = true;
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public boolean charTyped(char c, int mods) {
		if (searchFocus && c >= ' ' && search.length() < 32) {
			search += c;
			scrollTarget = 0;
			return true;
		}
		return false;
	}
}
