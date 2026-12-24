package cr.tiquilauncher.client.ui;

import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;

/** Primitivas de dibujo con coordenadas decimales: rectángulos redondeados, anillos, íconos y texto Sora. */
public final class Draw {
	/** Opacidad global (animación de aparición del menú). */
	public static float alpha = 1f;

	public static final Face REGULAR = Face.REGULAR, SEMIBOLD = Face.SEMIBOLD, BOLD = Face.BOLD, DISPLAY = Face.DISPLAY;

	/** Rectángulos pendientes de la figura actual (se mandan juntos). */
	private static float[] buf = new float[4 * 256];
	private static int n;

	private static int col(int c) {
		return Theme.fade(c, alpha);
	}

	public static float ease(float t) {
		t = Math.max(0, Math.min(1, t));
		float u = 1 - t;
		return 1 - u * u * u;
	}

	private static void quad(float x0, float y0, float x1, float y1) {
		if (x1 <= x0 || y1 <= y0) return;
		if (n * 4 + 4 > buf.length) buf = java.util.Arrays.copyOf(buf, buf.length * 2);
		int i = n++ * 4;
		buf[i] = x0;
		buf[i + 1] = y0;
		buf[i + 2] = x1;
		buf[i + 3] = y1;
	}

	private static void flush(Gfx g, int c) {
		if (n > 0) g.quads(buf, n, c);
		n = 0;
	}

	/** Rectángulo de esquina a esquina, sin la opacidad global (HUD). */
	public static void fill(Gfx g, float x0, float y0, float x1, float y1, int c) {
		quad(x0, y0, x1, y1);
		flush(g, c);
	}

	/** Borde de 1 unidad, sin la opacidad global. */
	public static void outline(Gfx g, float x, float y, float w, float h, int c) {
		quad(x, y, x + w, y + 1);
		quad(x, y + h - 1, x + w, y + h);
		quad(x, y + 1, x + 1, y + h - 1);
		quad(x + w - 1, y + 1, x + w, y + h - 1);
		flush(g, c);
	}

	public static void rect(Gfx g, float x, float y, float w, float h, int c) {
		c = col(c);
		if ((c >>> 24) == 0) return;
		quad(x, y, x + w, y + h);
		flush(g, c);
	}

	private static float inset(float yc, float h, float r) {
		float d;
		if (yc < r) d = r - yc;
		else if (yc > h - r) d = yc - (h - r);
		else return 0;
		return r - (float) Math.sqrt(Math.max(0, r * r - d * d));
	}

	public static void round(Gfx g, float x, float y, float w, float h, float r, int c) {
		c = col(c);
		if ((c >>> 24) == 0 || w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		quad(x, y + r, x + w, y + h - r);
		final float step = 0.5f;
		for (float dy = 0; dy < r; dy += step) {
			float s = Math.min(step, r - dy);
			float in = inset(dy + s / 2, h, r);
			quad(x + in, y + dy, x + w - in, y + dy + s);
			quad(x + in, y + h - dy - s, x + w - in, y + h - dy);
		}
		flush(g, c);
	}

	/** Borde de un rectángulo redondeado (grosor t hacia adentro). */
	public static void ring(Gfx g, float x, float y, float w, float h, float r, float t, int c) {
		c = col(c);
		if ((c >>> 24) == 0 || w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		float ri = Math.max(0, r - t), iw = w - 2 * t, ih = h - 2 * t;
		float band = Math.min(Math.max(r, t), h / 2);
		final float step = 0.5f;
		for (float dy = 0; dy < band; dy += step) {
			float s = Math.min(step, band - dy);
			float yc = dy + s / 2;
			float oi = inset(yc, h, r);
			for (int side = 0; side < 2; side++) {
				float y0 = side == 0 ? y + dy : y + h - dy - s;
				if (yc < t || ih <= 0) quad(x + oi, y0, x + w - oi, y0 + s);
				else {
					float ii = t + inset(yc - t, ih, ri);
					quad(x + oi, y0, x + ii, y0 + s);
					quad(x + w - ii, y0, x + w - oi, y0 + s);
				}
			}
		}
		quad(x, y + band, x + t, y + h - band);
		quad(x + w - t, y + band, x + w, y + h - band);
		flush(g, c);
	}

	public static void circle(Gfx g, float cx, float cy, float r, int c) {
		round(g, cx - r, cy - r, 2 * r, 2 * r, r, c);
	}

	public static void icon(Gfx g, Icon i, float x, float y, float size, int c) {
		c = col(c);
		if ((c >>> 24) == 0) return;
		g.image(Gfx.Image.ICONS, x, y, size, size, i.ordinal() * Icon.SIZE, 0, Icon.SIZE, Icon.SIZE, c);
	}

	public static void logo(Gfx g, float x, float y, float size) {
		if (alpha <= 0.01f) return;
		g.image(Gfx.Image.LOGO, x, y, size, size, 0, 0, 128, 128, col(0xFFFFFFFF));
	}

	/** Miniatura encajada (sin deformarse) en el rectángulo. */
	public static void picture(Gfx g, Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth) {
		if (alpha <= 0.01f) return;
		float k = Math.min(w / tw, h / th);
		g.picture(texture, tw, th, x + (w - tw * k) / 2, y + (h - th * k) / 2, tw * k, th * k, smooth, col(0xFFFFFFFF));
	}

	/** El texto cortado con "…" si no cabe. */
	public static String fit(String s, Face font, float size, float max) {
		if (width(s, font, size) <= max) return s;
		int n = s.length();
		while (n > 1 && width(s.substring(0, n) + "…", font, size) > max) n--;
		return s.substring(0, n).trim() + "…";
	}

	public static float width(String s, Face font, float size) {
		return Game.get().textWidth(s, font) * size / 9f;
	}

	/** Dibuja texto con su esquina superior izquierda en (x, y). Devuelve el ancho. */
	public static float text(Gfx g, String s, Face font, float x, float y, float size, int c) {
		c = col(c);
		if ((c >>> 24) >= 8 && !s.isEmpty()) {
			g.push();
			g.translate(x, y);
			g.scale(size / 9f);
			g.text(s, font, 0, 0, c, false);
			g.pop();
		}
		return width(s, font, size);
	}

	public static void textCentered(Gfx g, String s, Face font, float cx, float y, float size, int c) {
		text(g, s, font, cx - width(s, font, size) / 2, y, size, c);
	}

	public static void textRight(Gfx g, String s, Face font, float right, float y, float size, int c) {
		text(g, s, font, right - width(s, font, size), y, size, c);
	}

	private Draw() {
	}
}
