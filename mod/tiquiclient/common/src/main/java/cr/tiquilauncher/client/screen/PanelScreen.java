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
import cr.tiquilauncher.client.cosmetics.Wardrobe;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.platform.Keys;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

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
	private long tabAt = Game.millis();
	private Module open;
	private Category filter;
	private String search = "";
	private boolean searchFocus;
	private float scroll, scrollTarget, maxScroll;
	private Setting.Key capturing;
	private Setting.Slider dragging;
	private float dragX, dragW;
	private Wardrobe.Kind kind = Wardrobe.Kind.CAPE;
	private float yaw, yawTarget = 205, turnYaw;
	private boolean turning;
	private double turnX;

	public PanelScreen(Tab tab, TiquiScreen parent) {
		super(parent);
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
		search = "";
		resetPage();
	}

	private void openModule(Module m) {
		open = m;
		resetPage();
	}

	private void resetPage() {
		tabAt = Game.millis();
		scroll = scrollTarget = 0;
		anim.set("scroll", 0);
		capturing = null;
		dragging = null;
		searchFocus = false;
	}

	@Override
	protected void draw(Gfx g, float t) {
		Theme th = Theme.get();
		float base = Draw.alpha;
		float sc = 0.965f + 0.035f * t;
		g.translate(800, 450);
		g.scale(sc);
		g.translate(-800, -450);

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
		g.push();
		g.translate(0, (1 - ct) * 14);
		scroll = anim.to("scroll", scrollTarget, 16);
		if (open != null) options(g, th, open);
		else if (tab == Tab.MODS) mods(g, th);
		else if (tab == Tab.COSMETICS) cosmetics(g, th);
		else if (tab == Tab.SETTINGS) settings(g, th);
		g.pop();
		Draw.alpha = base;
	}

	// ───────────────────────── Barra lateral ─────────────────────────

	private void sidebar(Gfx g, Theme th) {
		Draw.round(g, 62, 52, 222, 796, 22, th.rail);
		Draw.logo(g, 82, 74, 46);
		Draw.text(g, "TiquiClient", Draw.BOLD, 138, 78, 20, th.text);
		Draw.text(g, "Minecraft " + game.version(), Draw.REGULAR, 138, 104, 12, th.muted);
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
		long on = Modules.enabledCount();
		Draw.round(g, 78, 752, 190, 70, 16, th.surface);
		Draw.text(g, on + " de " + Modules.ALL.size(), Draw.BOLD, 94, 764, 18, th.text);
		Draw.text(g, "mods activados", Draw.REGULAR, 94, 790, 13, th.muted);
		Draw.circle(g, 246, 787, 6, th.success);
	}

	private void header(Gfx g, Theme th, String title, String sub) {
		Draw.text(g, title, Draw.DISPLAY, CX, 66, 34, th.text);
		Draw.text(g, sub, Draw.REGULAR, CX, 110, 15, th.muted);
	}

	// ───────────────────────── Mods ─────────────────────────

	private List<Module> visibleModules() {
		String q = search.toLowerCase(Locale.ROOT).trim();
		return Modules.ALL.stream()
				.filter(m -> filter == null || m.in(filter))
				.filter(m -> q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q))
				.collect(Collectors.toList());
	}

	private void searchBox(Gfx g, Theme th, float sx, float sy, float sw, String hint) {
		float sh = 46;
		boolean sh0 = hover(sx, sy, sw, sh);
		float f = anim.to("searchF", searchFocus, 16);
		Draw.round(g, sx, sy, sw, sh, 15, Theme.mix(th.surface2, th.surface3, sh0 ? 0.6f : 0));
		Draw.ring(g, sx, sy, sw, sh, 15, 1.5f, Theme.mix(th.border, th.accent, f));
		Draw.icon(g, Icon.SEARCH, sx + 15, sy + 13, 20, th.faint);
		if (search.isEmpty() && !searchFocus) Draw.text(g, hint, Draw.REGULAR, sx + 46, sy + 15, 15, th.faint);
		float tw = Draw.text(g, search, Draw.REGULAR, sx + 46, sy + 15, 15, th.text);
		if (searchFocus && (Game.millis() / 500) % 2 == 0) Draw.rect(g, sx + 47 + tw, sy + 13, 1.5f, 20, th.accent);
		hit(sx, sy, sw, sh, () -> searchFocus = true);
	}

	private void mods(Gfx g, Theme th) {
		long on = Modules.enabledCount();
		header(g, th, "Mods", on + " activados · clic para encender o apagar, engranaje para opciones");

		searchBox(g, th, CX + CW - 380, 66, 330, "Buscar mods…");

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

	private void scrollbar(Gfx g, Theme th, float y, float h) {
		if (maxScroll <= 0) return;
		float view = h, total = h + maxScroll;
		float bh = Math.max(40, h * view / total);
		float by = y + (h - bh) * (scroll / maxScroll);
		Draw.round(g, CX + CW + 14, by, 5, bh, 2.5f, th.borderStrong);
	}

	private void card(Gfx g, Theme th, Module m, float x, float y, float w, float h) {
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

	private void toggle(Gfx g, Theme th, float x, float y, float o, boolean enabled, boolean emphasize) {
		float k = enabled ? 1 : 0.45f;
		Draw.round(g, x, y, 52, 30, 15, Theme.fade(Theme.mix(th.surface3, th.accent, o), k));
		if (o < 0.99f) Draw.ring(g, x, y, 52, 30, 15, 1.5f, Theme.fade(th.borderStrong, (1 - o) * k));
		Draw.circle(g, x + 15 + o * 22, y + 15, 11, Theme.fade(Theme.mix(th.muted, 0xFFFFFFFF, o), k));
	}

	// ───────────────────────── Opciones de un mod ─────────────────────────

	private void options(Gfx g, Theme th, Module m) {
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
				if (m instanceof HudModule) ((HudModule) m).resetPosition();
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

	private void row(Gfx g, Theme th, Setting<?> s, float x, float y, float w, float h) {
		boolean hov = hover(x, y, w, h);
		float hv = anim.to(s, hov, 18);
		Draw.round(g, x, y, w, h, 18, Theme.mix(th.surface, th.surface2, hv));
		Draw.text(g, s.name, Draw.SEMIBOLD, x + 24, y + 20, 16, th.text);
		Draw.text(g, s.desc, Draw.REGULAR, x + 24, y + 46, 13, th.muted);
		float r = x + w - 24;
		if (s instanceof Setting.Bool) {
			Setting.Bool b = (Setting.Bool) s;
			float o = anim.to("b" + System.identityHashCode(b), b.on(), 16);
			toggle(g, th, r - 52, y + (h - 30) / 2, o, true, hov);
			hit(x, y, w, h, b::toggle);
		} else if (s instanceof Setting.Slider) {
			Setting.Slider sl = (Setting.Slider) s;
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
		} else if (s instanceof Setting.Choice) {
			Setting.Choice c = (Setting.Choice) s;
			pill(g, th, c.label(), r, y + (h - 42) / 2, false, Icon.CHEVRON);
			hit(x, y, w, h, c::next);
			hit(x, y, w, h, 1, () -> c.set(Math.floorMod(c.get() - 1, c.options.length)));
		} else if (s instanceof Setting.Key) {
			Setting.Key k = (Setting.Key) s;
			boolean cap = capturing == k;
			pill(g, th, cap ? "Presiona una tecla…" : k.label(), r, y + (h - 42) / 2, cap, null);
			hit(x, y, w, h, () -> capturing = k);
		}
	}

	private void pill(Gfx g, Theme th, String text, float right, float y, boolean active, Icon icon) {
		float w = Draw.width(text, Draw.SEMIBOLD, 14) + (icon != null ? 58 : 36);
		float x = right - w;
		Draw.round(g, x, y, w, 42, 14, active ? th.accentSoft : th.surface3);
		Draw.ring(g, x, y, w, 42, 14, 1.5f, active ? th.accent : th.border);
		Draw.text(g, text, Draw.SEMIBOLD, x + 18, y + 14, 14, active ? th.accent : th.text);
		if (icon != null) Draw.icon(g, icon, x + w - 34, y + 12, 18, th.muted);
	}

	// ───────────────────────── Cosméticos ─────────────────────────

	private static final float PVW = 328, PVX = CX + CW - PVW, GRID = CW - PVW - 34;

	/** Cambia de catálogo (capas, alas, sombreros o mascotas). */
	public void showKind(Wardrobe.Kind k) {
		kind = k;
		scrollTarget = 0;
		// Las capas y las alas se ven por detrás; los sombreros y las mascotas, de frente.
		yawTarget = k == Wardrobe.Kind.HAT ? 22 : k == Wardrobe.Kind.PET ? 8 : 205;
	}

	private void cosmetics(Gfx g, Theme th) {
		header(g, th, "Cosméticos", "Clic para ponértelo: se ve al instante y lo ven los demás jugadores con TiquiLauncher");
		searchBox(g, th, CX + CW - 380, 66, 330, "Buscar cosméticos…");

		// Capas · Alas · Sombreros · Mascotas
		float x = CX, y = 140;
		for (Wardrobe.Kind k : Wardrobe.Kind.values()) {
			float w = Draw.width(k.label, Draw.SEMIBOLD, 14) + 60;
			float s = anim.to("kind" + k, kind == k, 16), h = anim.to("kindh" + k, hover(x, y, w, 36), 18);
			int fg = Theme.mix(th.muted, th.onAccent, s);
			Draw.round(g, x, y, w, 36, 18, Theme.mix(Theme.mix(th.surface2, th.surface3, h), th.accent, s));
			Draw.icon(g, k == Wardrobe.Kind.CAPE ? Icon.SHIRT : k == Wardrobe.Kind.WINGS ? Icon.WINGS : k == Wardrobe.Kind.HAT ? Icon.HAT : Icon.PAW, x + 15, y + 9, 18, fg);
			Draw.text(g, k.label, Draw.SEMIBOLD, x + 41, y + 11, 14, fg);
			hit(x, y, w, 36, () -> showKind(k));
			x += w + 10;
		}

		List<Wardrobe.Item> all = Wardrobe.catalog(kind);
		String worn = Wardrobe.worn(kind);
		preview(g, th, all, worn);

		float gy = 196;
		if (all == null) {
			maxScroll = 0;
			String error = Wardrobe.catalogError(kind);
			Draw.textCentered(g, error != null ? error : "Cargando catálogo…", Draw.REGULAR, CX + GRID / 2, gy + 120, 16, th.muted);
			if (error != null) {
				float w = 160, bx = CX + (GRID - w) / 2, by = gy + 156, h = anim.to("retry", hover(bx, by, w, 44), 18);
				Draw.round(g, bx, by, w, 44, 15, Theme.mix(th.surface2, th.surface3, h));
				Draw.textCentered(g, "Reintentar", Draw.SEMIBOLD, bx + w / 2, by + 15, 14, th.text);
				hit(bx, by, w, 44, () -> Wardrobe.retry(kind));
			}
			return;
		}

		// Cuadrícula por colecciones
		String q = search.toLowerCase(Locale.ROOT).trim();
		float gap = 14, cw = (GRID - 4 * gap) / 5, ch = 176, cy = gy - scroll;
		scissor(g, CX - 10, gy - 8, CX + GRID + 10, GB);
		String group = null;
		int col = 0;
		boolean any = false;
		for (Wardrobe.Item i : all) {
			if (!q.isEmpty() && !i.name.toLowerCase(Locale.ROOT).contains(q) && !i.collection.toLowerCase(Locale.ROOT).contains(q)) continue;
			if (!i.collection.equals(group)) {
				boolean first = group == null;
				if (!first) cy += ch + gap;
				col = 0;
				group = i.collection;
				if (cy > gy - 40 && cy < GB) Draw.text(g, group.toUpperCase(Locale.ROOT), Draw.BOLD, CX, cy + 12, 13, th.faint);
				cy += 38;
				if (first && q.isEmpty()) wearCard(g, th, null, CX + col++ * (cw + gap), cy, cw, ch, worn == null);
			} else if (col == 5) {
				col = 0;
				cy += ch + gap;
			}
			wearCard(g, th, i, CX + col++ * (cw + gap), cy, cw, ch, i.id.equals(worn));
			any = true;
		}
		if (!any) Draw.textCentered(g, "Nada coincide con \"" + search + "\"", Draw.REGULAR, CX + GRID / 2, gy + 80, 16, th.muted);
		endScissor(g);
		maxScroll = Math.max(0, cy + scroll + ch - GB + 10);
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
		if (maxScroll > 0) {
			float h = GB - gy, bh = Math.max(40, h * h / (h + maxScroll));
			Draw.round(g, CX + GRID + 10, gy + (h - bh) * Math.min(1, scroll / maxScroll), 5, bh, 2.5f, th.borderStrong);
		}
	}

	/** Tarjeta del catálogo (item null = quitárselo). */
	private void wearCard(Gfx g, Theme th, Wardrobe.Item item, float x, float y, float w, float h, boolean on) {
		if (y > GB || y + h < 188) return;
		String key = kind + (item == null ? "" : item.id);
		float hv = anim.to("wh" + key, hover(x, y, w, h), 18), o = anim.to("wo" + key, on, 16), yy = y - 3 * hv;
		Draw.round(g, x, yy, w, h, 18, Theme.mix(Theme.mix(th.surface, th.surface2, hv), th.accentSoft, o));
		Draw.ring(g, x, yy, w, h, 18, 1.5f + o, Theme.mix(th.border, th.accent, o));
		if (item == null) Draw.icon(g, Icon.CLOSE, x + w / 2 - 20, yy + 50, 40, th.muted);
		else {
			Object t = item.thumb();
			if (t != null) Draw.picture(g, t, item.thumbW(), item.thumbH(), x + 14, yy + 14, w - 28, 116, kind == Wardrobe.Kind.HAT || kind == Wardrobe.Kind.PET);
		}
		Draw.textCentered(g, item == null ? kind.none : Draw.fit(item.name, Draw.SEMIBOLD, 13, w - 20), Draw.SEMIBOLD, x + w / 2, yy + 146, 13, Theme.mix(th.muted, th.text, Math.max(hv, o)));
		if (o > 0.01f) {
			Draw.circle(g, x + w - 20, yy + 20, 11, Theme.fade(th.accent, o));
			Draw.icon(g, Icon.CHECK, x + w - 28, yy + 12, 16, Theme.fade(th.onAccent, o));
		}
		hit(x, y, w, h, () -> Wardrobe.wear(kind, item));
	}

	/** Tu jugador con lo que llevas puesto; se gira arrastrando. */
	private void preview(Gfx g, Theme th, List<Wardrobe.Item> all, String worn) {
		float x = PVX, y = 140, h = GB - y, top = y + 12, mid = x + PVW / 2;
		// La mascota necesita espacio para sus controles.
		float bottom = y + (kind == Wardrobe.Kind.PET ? 296 : 470);
		Draw.round(g, x, y, PVW, h, 22, th.surface);
		Draw.ring(g, x, y, PVW, h, 22, 1.5f, th.border);
		Wardrobe.Item item = null;
		if (all != null && worn != null) for (Wardrobe.Item i : all) if (i.id.equals(worn)) item = i;

		yaw = anim.to("yaw", yawTarget, 14);
		if (game.inWorld()) {
			// El jugador no se puede hacer transparente: aparece cuando el panel ya casi está.
			if (Draw.alpha > 0.6f) {
				// Cabe de punta a punta de las alas y con el sombrero más alto
				int x0 = Math.round(ui.gx(x + 4)), y0 = Math.round(ui.gy(top)), x1 = Math.round(ui.gx(x + PVW - 4)), y1 = Math.round(ui.gy(bottom));
				g.scissor(x0, y0, x1, y1);
				g.player(x0, y0, x1, y1, Math.min((y1 - y0) / 3.4f, (x1 - x0) / 2.7f), yaw);
				g.endScissor();
			}
			hit(x, y, PVW, bottom - y, () -> {
				turning = true;
				turnX = mx;
				turnYaw = yawTarget;
			});
			Draw.textCentered(g, "Arrastra para girar", Draw.REGULAR, mid, bottom + 2, 12, th.faint);
		} else {
			Object t = item == null ? null : item.thumb();
			if (t != null) Draw.picture(g, t, item.thumbW(), item.thumbH(), x + 34, top + 60, PVW - 68, 260, kind == Wardrobe.Kind.HAT || kind == Wardrobe.Kind.PET);
			Draw.textCentered(g, "Entra a un mundo para verte en 3D", Draw.REGULAR, mid, bottom + 2, 12, th.faint);
		}

		float ty = bottom + 30;
		Draw.textCentered(g, kind.mine, Draw.REGULAR, mid, ty, 13, th.muted);
		String name = item != null ? item.name : worn != null ? pretty(worn) : kind.none;
		Draw.textCentered(g, Draw.fit(name, Draw.BOLD, 20, PVW - 40), Draw.BOLD, mid, ty + 20, 20, th.text);
		String error = Wardrobe.saveError(kind);
		if (error != null) {
			float ly = ty + 50;
			for (String line : wrap(error, 12, PVW - 40)) {
				Draw.textCentered(g, line, Draw.SEMIBOLD, mid, ly, 12, th.danger);
				ly += 17;
			}
		} else if (Wardrobe.saving(kind)) Draw.textCentered(g, "Guardando…", Draw.REGULAR, mid, ty + 52, 13, th.muted);
		else if (Wardrobe.justSaved(kind)) Draw.textCentered(g, "Guardado", Draw.SEMIBOLD, mid, ty + 52, 13, th.success);

		if (kind == Wardrobe.Kind.PET && worn != null && !Wardrobe.petColors().isEmpty()) petStyle(g, th, x + 14, GB - 292, PVW - 28);

		// Mostrar u ocultar este tipo de cosmético en el juego
		float ry = GB - 66;
		boolean hov = hover(x + 14, ry, PVW - 28, 52);
		Draw.round(g, x + 14, ry, PVW - 28, 52, 16, Theme.mix(th.surface2, th.surface3, anim.to("show", hov, 18)));
		Draw.text(g, "Mostrar " + kind.label.toLowerCase(Locale.ROOT), Draw.SEMIBOLD, x + 32, ry + 19, 14, th.text);
		toggle(g, th, x + PVW - 14 - 18 - 52, ry + 11, anim.to("shown" + kind, kind.visible.on(), 16), true, hov);
		hit(x + 14, ry, PVW - 28, 52, kind.visible::toggle);
	}

	/** Personalizar la mascota: color, accesorio, hombro y tamaño. */
	private void petStyle(Gfx g, Theme th, float x, float y, float w) {
		List<Wardrobe.Extra> colors = Wardrobe.petColors();
		float step = w / colors.size();
		for (int i = 0; i < colors.size(); i++) {
			int c = i;
			float cx = x + step * (i + 0.5f), cy = y + 18, on = anim.to("pc" + i, Wardrobe.petColor() == i, 16), hv = anim.to("pch" + i, hover(cx - step / 2, y, step, 36), 18);
			if (on > 0.01f) Draw.circle(g, cx, cy, 16, Theme.fade(th.accent, on));
			Draw.circle(g, cx, cy, 13, th.surface);
			int s = colors.get(i).swatch;
			float r = 10.5f + hv;
			if (s != 0) Draw.circle(g, cx, cy, r, s);
			else {
				int[] rainbow = {0xFFE0463F, 0xFFF7D23A, 0xFF3FD66A, 0xFF3A8FE0};
				for (int k = 0; k < 4; k++) Draw.circle(g, cx + (k % 2 == 0 ? -4 : 4), cy + (k < 2 ? -4 : 4), r - 4.5f, rainbow[k]);
			}
			hit(cx - step / 2, y, step, 36, () -> Wardrobe.setPetColor(c));
		}

		float ay = y + 48;
		Draw.round(g, x, ay, w, 44, 14, th.surface2);
		Draw.textCentered(g, Draw.fit(Wardrobe.petAccessoryName(), Draw.SEMIBOLD, 14, w - 100), Draw.SEMIBOLD, x + w / 2, ay + 15, 14, th.text);
		for (int d = -1; d <= 1; d += 2) {
			int dir = d;
			float bx = d < 0 ? x + 4 : x + w - 40, hv = anim.to("pa" + d, hover(bx, ay + 4, 36, 36), 18);
			Draw.round(g, bx, ay + 4, 36, 36, 12, Theme.mix(th.surface2, th.surface3, hv));
			Draw.textCentered(g, d < 0 ? "<" : ">", Draw.BOLD, bx + 18, ay + 14, 16, Theme.mix(th.muted, th.accent, hv));
			hit(bx, ay + 4, 36, 36, () -> Wardrobe.turnPetAccessory(dir));
		}

		segments(g, th, "ps", x, y + 102, w, new String[]{"Hombro derecho", "Izquierdo"}, Wardrobe.petLeft() ? 1 : 0, i -> Wardrobe.setPetSide(i == 1));
		segments(g, th, "pz", x, y + 156, w, Wardrobe.SIZE_NAMES, Wardrobe.petSize(), Wardrobe::setPetSize);
	}

	/** Botones pegados: solo uno está activo. */
	private void segments(Gfx g, Theme th, String key, float x, float y, float w, String[] labels, int active, java.util.function.IntConsumer pick) {
		Draw.round(g, x, y, w, 44, 14, th.surface2);
		float sw = (w - 8) / labels.length;
		for (int i = 0; i < labels.length; i++) {
			int c = i;
			float bx = x + 4 + sw * i, on = anim.to(key + i, active == i, 16), hv = anim.to(key + "h" + i, hover(bx, y + 4, sw, 36), 18);
			Draw.round(g, bx, y + 4, sw, 36, 12, Theme.mix(Theme.mix(th.surface2, th.surface3, hv), th.accent, on));
			Draw.textCentered(g, labels[i], Draw.SEMIBOLD, bx + sw / 2, y + 16, 13, Theme.mix(th.muted, th.onAccent, on));
			hit(bx, y + 4, sw, 36, () -> pick.accept(c));
		}
	}

	/** Parte un texto en renglones que quepan en max. */
	private static List<String> wrap(String s, float size, float max) {
		List<String> out = new ArrayList<>();
		String line = "";
		for (String w : s.split(" ")) {
			String next = line.isEmpty() ? w : line + " " + w;
			if (!line.isEmpty() && Draw.width(next, Draw.SEMIBOLD, size) > max) {
				out.add(line);
				line = w;
			} else line = next;
		}
		out.add(line);
		return out;
	}

	/** "alas_quetzal" → "Alas quetzal". */
	private static String pretty(String id) {
		String s = id.replace('_', ' ');
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	// ───────────────────────── Ajustes ─────────────────────────

	private void settings(Gfx g, Theme th) {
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
		for (Setting<?> s : ClientSettings.GENERAL) {
			row(g, th, s, CX, ry, CW, 78);
			ry += 88;
		}
		Draw.text(g, "La tecla del menú se cambia en Opciones › Controles › TiquiClient.", Draw.REGULAR, CX, ry + 10, 14, th.faint);
	}

	// ───────────────────────── Entrada ─────────────────────────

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
	public boolean mouseDragged(double mouseX, double mouseY) {
		if (turning) {
			yawTarget = turnYaw + (float) (ui.dx(mouseX) - turnX) * 0.9f;
			anim.set("yaw", yawTarget);
			return true;
		}
		if (dragging != null) {
			dragging.setFraction((ui.dx(mouseX) - dragX) / dragW);
			return true;
		}
		return false;
	}

	@Override
	public void mouseReleased() {
		dragging = null;
		turning = false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) delta * 70));
		return true;
	}

	@Override
	public boolean keyPressed(int key, boolean ctrl, boolean menuKey) {
		if (capturing != null) {
			if (key == Keys.BACKSPACE || key == Keys.DELETE) capturing.set(-1);
			else if (key != Keys.ESCAPE) capturing.set(key);
			capturing = null;
			return true;
		}
		if (searchFocus) {
			if (key == Keys.ESCAPE || key == Keys.ENTER) {
				searchFocus = false;
				return true;
			}
			if (key == Keys.BACKSPACE) {
				if (!search.isEmpty()) search = ctrl ? "" : search.substring(0, search.length() - 1);
				scrollTarget = 0;
				return true;
			}
		}
		if (key == Keys.ESCAPE && open != null) {
			open = null;
			resetPage();
			return true;
		}
		if (!searchFocus && (tab == Tab.MODS || tab == Tab.COSMETICS) && open == null && key == Keys.F && ctrl) {
			searchFocus = true;
			return true;
		}
		return super.keyPressed(key, ctrl, menuKey);
	}

	@Override
	public boolean charTyped(char c) {
		if (searchFocus && c >= ' ' && search.length() < 32) {
			search += c;
			scrollTarget = 0;
			return true;
		}
		return false;
	}
}
