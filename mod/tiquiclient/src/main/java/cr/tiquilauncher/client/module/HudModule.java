package cr.tiquilauncher.client.module;

import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Módulo que dibuja un widget en el HUD. La posición se guarda como fracción de la pantalla
 * (0..1) para que se mantenga al cambiar el tamaño de la ventana o la escala de la interfaz.
 */
public abstract class HudModule extends Module {
	public double fx, fy;
	public final double defX, defY;
	public final Setting.Slider scale;
	public final Setting.Bool background;
	public final Setting.Choice color;

	protected HudModule(String id, String name, String desc, Icon icon, boolean enabled, double x, double y, Category... cats) {
		super(id, name, desc, icon, enabled, cats);
		this.fx = this.defX = x;
		this.fy = this.defY = y;
		scale = add(new Setting.Slider("scale", "Escala", "Tamaño del widget en pantalla.", 1.0, 0.5, 2.0, 0.1, "×"));
		background = add(new Setting.Bool("background", "Fondo", "Fondo oscuro detrás del texto.", true));
		color = add(new Setting.Choice("color", "Color de la etiqueta", "Color de la parte izquierda del texto.", 0, "Tema", "Blanco"));
	}

	/** Ancho y alto sin escalar, en unidades de interfaz de Minecraft. */
	public abstract int width();

	public abstract int height();

	/** Dibuja en (0,0) sin escalar. preview = editor de HUD (mostrar datos de ejemplo si hace falta). */
	public abstract void render(GuiGraphics g, boolean preview);

	public float s() {
		return scale.get().floatValue();
	}

	public int x(int screenW) {
		return (int) Math.round(Math.max(0, Math.min(screenW - width() * s(), fx * screenW)));
	}

	public int y(int screenH) {
		return (int) Math.round(Math.max(0, Math.min(screenH - height() * s(), fy * screenH)));
	}

	public void resetPosition() {
		fx = defX;
		fy = defY;
		scale.reset();
	}

	public int labelColor() {
		return color.get() == 0 ? Theme.get().accent2 : 0xFFFFFFFF;
	}

	/** Caja estilo Minecraft con "Etiqueta: valor". */
	protected void textBox(GuiGraphics g, String label, String value) {
		var font = mc.font;
		int w = width();
		if (background.on()) g.fill(0, 0, w, height(), 0x6B000000);
		int x = 5;
		if (!label.isEmpty()) {
			g.drawString(font, label, x, 5, labelColor(), true);
			x += font.width(label) + 3;
		}
		g.drawString(font, value, x, 5, 0xFFFFFFFF, true);
	}

	protected int textBoxWidth(String label, String value) {
		var font = mc.font;
		return 10 + (label.isEmpty() ? 0 : font.width(label) + 3) + font.width(value);
	}
}
