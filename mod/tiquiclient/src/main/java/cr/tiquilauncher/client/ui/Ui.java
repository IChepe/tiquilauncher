package cr.tiquilauncher.client.ui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Espacio de diseño de 1600×900 (las medidas de Figma), centrado y escalado a la ventana.
 * Así el menú se ve igual con cualquier "Escala de interfaz" de Minecraft.
 */
public final class Ui {
	public static final float W = 1600, H = 900;
	public float phys, S, ox, oy;

	public void update(Minecraft mc) {
		Window w = mc.getWindow();
		phys = Math.min(w.getWidth() / W, w.getHeight() / H);
		double gs = w.getGuiScale();
		S = (float) (phys / gs);
		ox = (float) ((w.getWidth() - W * phys) / 2 / gs);
		oy = (float) ((w.getHeight() - H * phys) / 2 / gs);
	}

	public void apply(GuiGraphics g) {
		g.pose().translate(ox, oy, 0);
		g.pose().scale(S, S, 1);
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
