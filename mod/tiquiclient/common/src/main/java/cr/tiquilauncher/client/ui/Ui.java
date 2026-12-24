package cr.tiquilauncher.client.ui;

import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;

/**
 * Espacio de diseño de 1600×900 (las medidas de Figma), centrado y escalado a la ventana.
 * Así el menú se ve igual con cualquier "Escala de interfaz" de Minecraft.
 */
public final class Ui {
	public static final float W = 1600, H = 900;
	public float phys, S, ox, oy;

	public void update() {
		Game mc = Game.get();
		int ww = mc.windowWidth(), wh = mc.windowHeight();
		phys = Math.min(ww / W, wh / H);
		double gs = mc.guiScale();
		S = (float) (phys / gs);
		ox = (float) ((ww - W * phys) / 2 / gs);
		oy = (float) ((wh - H * phys) / 2 / gs);
	}

	public void apply(Gfx g) {
		g.translate(ox, oy);
		g.scale(S);
	}

	public double dx(double guiX) {
		return (guiX - ox) / S;
	}

	public double dy(double guiY) {
		return (guiY - oy) / S;
	}

	public float gx(float x) {
		return ox + x * S;
	}

	public float gy(float y) {
		return oy + y * S;
	}
}
