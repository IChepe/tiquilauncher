package cr.tiquilauncher.client.module;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;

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
	public abstract void render(Gfx g, boolean preview);

	public float s() {
		return scale.get().floatValue();
	}

	public int x(int screenW) {
		return (int) Math.round(Math.max(0, Math.min(screenW - width() * s(), fx * screenW)));
	}

	public int y(int screenH) {
		double y = stacked() ? stackY(screenH) : fy * screenH;
		return (int) Math.round(Math.max(0, Math.min(screenH - height() * s(), y)));
	}

	/** Los widgets de la izquierda que nadie ha movido van uno debajo del otro, así no se enciman en ventanas chicas. */
	private boolean stacked() {
		return defX < 0.5 && fx == defX && fy == defY;
	}

	private double stackY(int screenH) {
		boolean bottom = defY > 0.9; // estos crecen desde abajo
		double at = 0, gap = 2;
		for (Module m : Modules.ALL) {
			if (m == this || !m.enabled() || !(m instanceof HudModule)) continue;
			HudModule h = (HudModule) m;
			if (!h.stacked() || (h.defY > 0.9) != bottom || (bottom ? h.defY <= defY : h.defY >= defY)) continue;
			at += h.height() * h.s() + gap;
		}
		return bottom ? screenH - 3 - at - height() * s() : 3 + at;
	}

	public void resetPosition() {
		fx = defX;
		fy = defY;
		scale.reset();
	}

	public int labelColor() {
		return color.get() == 0 ? Theme.get().accent2 : 0xFFFFFFFF;
	}

	/** Dibuja el widget en su lugar y con su escala. */
	public void renderAt(Gfx g, int screenW, int screenH, boolean preview) {
		g.push();
		g.translate(x(screenW), y(screenH));
		g.scale(s());
		render(g, preview);
		g.pop();
	}

	/** Texto con la fuente de Minecraft. */
	protected static void str(Gfx g, String s, float x, float y, int color) {
		g.text(s, Face.MC, x, y, color, true);
	}

	protected int strW(String s) {
		return Math.round(mc.textWidth(s, Face.MC));
	}

	protected void backdrop(Gfx g) {
		if (background.on()) Draw.fill(g, 0, 0, width(), height(), 0x6B000000);
	}

	/** Caja estilo Minecraft con "Etiqueta: valor". */
	protected void textBox(Gfx g, String label, String value) {
		backdrop(g);
		int x = 5;
		if (!label.isEmpty()) {
			str(g, label, x, 5, labelColor());
			x += strW(label) + 3;
		}
		str(g, value, x, 5, 0xFFFFFFFF);
	}

	protected int textBoxWidth(String label, String value) {
		return 10 + (label.isEmpty() ? 0 : strW(label) + 3) + strW(value);
	}
}
