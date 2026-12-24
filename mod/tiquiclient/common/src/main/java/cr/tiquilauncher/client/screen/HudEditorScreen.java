package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import cr.tiquilauncher.client.platform.Gfx;

import java.util.List;

/** Editor de HUD: arrastra los widgets, rueda para cambiar el tamaño, guías para centrar. */
public final class HudEditorScreen extends TiquiScreen {
	private static final int SNAP = 4;
	private HudModule dragging;
	private double offX, offY;
	private boolean guideX, guideY;

	public HudEditorScreen(TiquiScreen parent) {
		super(parent);
	}

	@Override
	protected void background(Gfx g, float partialTick, float t) {
		Draw.fill(g, 0, 0, width, height, Theme.fade(0x55000000, t));
		// Cuadrícula tenue
		int c = Theme.fade(0x14FFFFFF, t);
		for (int x = 0; x < width; x += 20) Draw.fill(g, x, 0, x + 1, height, c);
		for (int y = 0; y < height; y += 20) Draw.fill(g, 0, y, width, y + 1, c);
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private HudModule at(double x, double y) {
		List<HudModule> list = Modules.hud();
		for (int i = list.size() - 1; i >= 0; i--) {
			HudModule m = list.get(i);
			if (!m.enabled()) continue;
			int mx0 = m.x(width), my0 = m.y(height);
			if (x >= mx0 && y >= my0 && x < mx0 + m.width() * m.s() && y < my0 + m.height() * m.s()) return m;
		}
		return null;
	}

	@Override
	public void render(Gfx g, float mouseX, float mouseY, float partialTick) {
		float t = openT();
		if (t > 0) {
			background(g, partialTick, t);
			Theme th = Theme.get();
			if (dragging != null) {
				if (guideX) Draw.fill(g, width / 2, 0, width / 2 + 1, height, th.accent);
				if (guideY) Draw.fill(g, 0, height / 2, width, height / 2 + 1, th.accent);
			}
			HudModule hov = dragging != null ? dragging : at(mouseX, mouseY);
			for (HudModule m : Modules.hud()) {
				if (!m.enabled()) continue;
				int x = m.x(width), y = m.y(height);
				int w = Math.round(m.width() * m.s()), h = Math.round(m.height() * m.s());
				m.renderAt(g, width, height, true);
				Draw.outline(g, x - 1, y - 1, w + 2, h + 2, m == hov ? th.accent : 0x66FFFFFF);
			}
		}
		super.render(g, mouseX, mouseY, partialTick);
	}

	@Override
	protected void draw(Gfx g, float t) {
		Theme th = Theme.get();
		String hint = "Arrastra para mover  ·  Rueda del ratón para cambiar el tamaño";
		float hw = Draw.width(hint, Draw.SEMIBOLD, 15) + 40;
		Draw.round(g, 800 - hw / 2, 28, hw, 42, 21, th.bg);
		Draw.textCentered(g, hint, Draw.SEMIBOLD, 800, 42, 15, th.text);

		float bw = 180, bh = 50, gap = 14, y = 826, x0 = 800 - bw - gap / 2;
		button(g, th, "Restablecer", Icon.RESET, x0, y, bw, bh, false, () -> Modules.hud().forEach(HudModule::resetPosition));
		button(g, th, "Listo", Icon.CHECK, x0 + bw + gap, y, bw, bh, true, this::close);
	}

	private void button(Gfx g, Theme th, String label, Icon icon, float x, float y, float w, float h, boolean primary, Runnable r) {
		float hv = anim.to("btn" + label, hover(x, y, w, h), 18);
		int bg = primary ? Theme.mix(th.accent, th.accent2, hv * 0.5f) : Theme.mix(th.bg, th.surface3, hv);
		int fg = primary ? th.onAccent : th.text;
		Draw.round(g, x, y, w, h, h / 2, bg);
		if (!primary) Draw.ring(g, x, y, w, h, h / 2, 1.5f, th.borderStrong);
		float lw = Draw.width(label, Draw.SEMIBOLD, 16), cx = x + (w - lw - 30) / 2;
		Draw.icon(g, icon, cx, y + (h - 22) / 2, 22, fg);
		Draw.text(g, label, Draw.SEMIBOLD, cx + 30, y + (h - 16) / 2 + 1, 16, fg);
		hit(x, y, w, h, r);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) return true;
		if (button != 0) return false;
		HudModule m = at(mouseX, mouseY);
		if (m == null) return false;
		dragging = m;
		offX = mouseX - m.x(width);
		offY = mouseY - m.y(height);
		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY) {
		if (dragging == null) return false;
		double w = dragging.width() * dragging.s(), h = dragging.height() * dragging.s();
		double x = clamp(mouseX - offX, 0, width - w), y = clamp(mouseY - offY, 0, height - h);
		guideX = Math.abs(x + w / 2 - width / 2.0) < SNAP;
		guideY = Math.abs(y + h / 2 - height / 2.0) < SNAP;
		if (guideX) x = width / 2.0 - w / 2;
		if (guideY) y = height / 2.0 - h / 2;
		if (x < SNAP) x = 0;
		if (y < SNAP) y = 0;
		if (width - (x + w) < SNAP) x = width - w;
		if (height - (y + h) < SNAP) y = height - h;
		dragging.fx = x / width;
		dragging.fy = y / height;
		return true;
	}

	@Override
	public void mouseReleased() {
		dragging = null;
		guideX = guideY = false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		HudModule m = at(mouseX, mouseY);
		if (m == null) return false;
		Setting.Slider s = m.scale;
		s.set(clamp(Math.round((s.get() + Math.signum(delta) * s.step) * 10) / 10.0, s.min, s.max));
		return true;
	}
}
