package cr.tiquilauncher.client.ui;

import cr.tiquilauncher.client.ClientSettings;

/**
 * Los temas del launcher (src/lib/themes.ts), en versión "vidrio": los fondos son translúcidos
 * para que el juego se vea detrás, como en el diseño de Figma.
 */
public final class Theme {
	public final String id, name;
	public final boolean light;
	public final int bg, rail, surface, surface2, surface3, border, borderStrong;
	public final int text, muted, faint, accent, accent2, onAccent, accentSoft, danger, success;

	private Theme(String id, String name, boolean light, int bg, int rail, int surface, int surface2, int surface3,
				  int text, int muted, int faint, int accent, int accent2, int onAccent, int danger) {
		this.id = id;
		this.name = name;
		this.light = light;
		this.bg = a(bg, light ? 0.72f : 0.52f);
		this.rail = a(rail, light ? 0.6f : 0.38f);
		this.surface = a(surface, light ? 0.7f : 0.5f);
		this.surface2 = a(surface2, light ? 0.75f : 0.46f);
		this.surface3 = a(surface3, light ? 0.85f : 0.55f);
		this.border = light ? 0x1A0B1F4B : 0x17FFFFFF;
		this.borderStrong = light ? 0x2E0B1F4B : 0x29FFFFFF;
		this.text = 0xFF000000 | text;
		this.muted = 0xFF000000 | muted;
		this.faint = 0xFF000000 | faint;
		this.accent = 0xFF000000 | accent;
		this.accent2 = 0xFF000000 | accent2;
		this.onAccent = 0xFF000000 | onAccent;
		this.accentSoft = a(accent, 0.2f);
		this.danger = 0xFF000000 | danger;
		this.success = 0xFF3DDC84;
	}

	public static int a(int rgb, float alpha) {
		return ((int) (alpha * 255) << 24) | (rgb & 0xFFFFFF);
	}

	/** Multiplica la opacidad de un color ARGB (para animaciones de aparición). */
	public static int fade(int argb, float k) {
		int al = (int) (((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, k)));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	public static int mix(int a, int b, float k) {
		k = Math.max(0, Math.min(1, k));
		int r = 0;
		for (int sh = 0; sh < 32; sh += 8) {
			int ca = (a >>> sh) & 0xFF, cb = (b >>> sh) & 0xFF;
			r |= ((int) (ca + (cb - ca) * k) & 0xFF) << sh;
		}
		return r;
	}

	public static final Theme ARENAL = new Theme("arenal", "Arenal", false,
			0x120b17, 0x0e0812, 0x1b1222, 0x2a1b33, 0x3d2a48,
			0xf6eef8, 0xa993b3, 0x7f6a89, 0xff7a3d, 0xffb45e, 0x2a0e00, 0xff5d7a);
	public static final Theme BOSQUE = new Theme("bosque", "Bosque Nuboso", false,
			0x0d1411, 0x0a100d, 0x131c17, 0x1b2720, 0x24342b,
			0xe8f2ec, 0x8aa496, 0x6a8275, 0x3ddc84, 0xa3e635, 0x052012, 0xff5d6c);
	public static final Theme CARRETA = new Theme("carreta", "Carreta de Sarchí", false,
			0x170e0b, 0x120a08, 0x21140f, 0x2e1c15, 0x3b261d,
			0xfbeee3, 0xb89b88, 0x8f7564, 0xf6c945, 0xf08a24, 0x2a1400, 0xff6b5d);
	public static final Theme TRICOLOR = new Theme("tricolor", "Tricolor", true,
			0xf4f6fb, 0xffffff, 0xffffff, 0xeef1f8, 0xe3e8f2,
			0x0b1f4b, 0x5d6b86, 0x8b96ab, 0xd5203a, 0xef4058, 0xffffff, 0xd5203a);

	public static final Theme[] ALL = {ARENAL, BOSQUE, CARRETA, TRICOLOR};

	public static Theme get() {
		return ALL[Math.floorMod(ClientSettings.THEME.get(), ALL.length)];
	}
}
