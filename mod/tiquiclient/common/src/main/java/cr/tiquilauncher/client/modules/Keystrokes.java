package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.GameKey;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.ui.Draw;

/** W A S D, clics y espacio. Las teclas se iluminan con una transición suave al presionarlas. */
public final class Keystrokes extends HudModule {
	final Setting.Bool mouse = add(new Setting.Bool("mouse", "Mostrar ratón", "Botones izquierdo y derecho.", true));
	final Setting.Bool cps = add(new Setting.Bool("cps", "Mostrar CPS en los clics", "Clics por segundo debajo de LMB/RMB.", true));
	final Setting.Bool space = add(new Setting.Bool("space", "Mostrar barra espaciadora", "La tecla de saltar.", true));
	private final float[] glow = new float[7];

	private static final int K = 22, GAP = 2;

	public Keystrokes() {
		super("keystrokes", "Keystrokes", "Muestra las teclas que presionas.", Icon.KEYS, true, 0.006, 0.13, Category.HUD, Category.PVP);
	}

	@Override
	public int width() {
		return K * 3 + GAP * 2;
	}

	@Override
	public int height() {
		int h = K * 2 + GAP;
		if (mouse.on()) h += GAP + K;
		if (space.on()) h += GAP + 12;
		return h;
	}

	private void key(Gfx g, int i, int x, int y, int w, int h, String label, String sub, boolean down) {
		glow[i] += ((down ? 1f : 0f) - glow[i]) * 0.35f;
		float k = glow[i];
		int bgA = (int) (0x6B + (0xD9 - 0x6B) * k);
		int c = (int) (255 * k);
		int bg = (bgA << 24) | (c << 16) | (c << 8) | c;
		if (background.on() || k > 0.02f) Draw.fill(g, x, y, x + w, y + h, bg);
		int tc = k > 0.5f ? 0xFF120B17 : 0xFFFFFFFF;
		if (sub == null) {
			g.text(label, Face.MC, x + (w - strW(label)) / 2, y + (h - 8) / 2, tc, k <= 0.5f);
		} else {
			g.push();
			g.text(label, Face.MC, x + (w - strW(label)) / 2, y + 3, tc, k <= 0.5f);
			g.translate(x + w / 2f, y + 13);
			g.scale(0.75f);
			g.text(sub, Face.MC, -strW(sub) / 2, 0, tc, false);
			g.pop();
		}
	}

	private String keyName(GameKey k) {
		String s = mc.keyName(k);
		return (s.length() > 3 ? s.substring(0, 3) : s).toUpperCase(java.util.Locale.ROOT);
	}

	@Override
	public void render(Gfx g, boolean preview) {
		key(g, 0, K + GAP, 0, K, K, keyName(GameKey.FORWARD), null, mc.keyDown(GameKey.FORWARD));
		int y = K + GAP;
		key(g, 1, 0, y, K, K, keyName(GameKey.LEFT), null, mc.keyDown(GameKey.LEFT));
		key(g, 2, K + GAP, y, K, K, keyName(GameKey.BACK), null, mc.keyDown(GameKey.BACK));
		key(g, 3, (K + GAP) * 2, y, K, K, keyName(GameKey.RIGHT), null, mc.keyDown(GameKey.RIGHT));
		y += K + GAP;
		int half = (width() - GAP) / 2;
		if (mouse.on()) {
			key(g, 4, 0, y, half, K, "LMB", cps.on() ? CpsTracker.left() + " CPS" : null, mc.keyDown(GameKey.ATTACK));
			key(g, 5, half + GAP, y, width() - half - GAP, K, "RMB", cps.on() ? CpsTracker.right() + " CPS" : null, mc.keyDown(GameKey.USE));
			y += K + GAP;
		}
		if (space.on()) {
			boolean d = mc.keyDown(GameKey.JUMP);
			glow[6] += ((d ? 1f : 0f) - glow[6]) * 0.35f;
			float k = glow[6];
			int bgA = (int) (0x6B + (0xD9 - 0x6B) * k), c = (int) (255 * k);
			Draw.fill(g, 0, y, width(), y + 12, (bgA << 24) | (c << 16) | (c << 8) | c);
			Draw.fill(g, width() / 2 - 14, y + 5, width() / 2 + 14, y + 7, k > 0.5f ? 0xFF120B17 : 0xFFFFFFFF);
		}
	}
}
