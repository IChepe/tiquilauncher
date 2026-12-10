package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import net.minecraft.Util;
import org.lwjgl.glfw.GLFW;

/** Zoom tipo catalejo. GameRendererMixin divide el FOV; MouseHandlerMixin usa la rueda. */
public final class Zoom extends Module {
	public final Setting.Key key = add(new Setting.Key("key", "Tecla de zoom", "Mantén presionada para acercar.", GLFW.GLFW_KEY_C));
	public final Setting.Bool toggleMode = add(new Setting.Bool("toggle", "Alternar en lugar de mantener", "Un toque activa, otro toque desactiva.", false));
	public final Setting.Bool scroll = add(new Setting.Bool("scroll", "Ajustar con la rueda del ratón", "Gira la rueda mientras haces zoom.", true));
	public final Setting.Slider level = add(new Setting.Slider("level", "Nivel de zoom", "Qué tanto se acerca al presionar.", 4, 2, 10, 0.5, "×"));
	public final Setting.Bool smooth = add(new Setting.Bool("smooth", "Zoom suave", "Anima el acercamiento en lugar de saltar.", true));
	public final Setting.Bool cinematic = add(new Setting.Bool("cinematic", "Cámara cinemática", "Suaviza el movimiento del ratón al hacer zoom.", false));
	public final Setting.Slider sensitivity = add(new Setting.Slider("sensitivity", "Sensibilidad en zoom", "Reduce la sensibilidad para apuntar mejor.", 50, 10, 100, 5, "%"));

	private boolean active, wasDown, prevSmooth;
	private double target = 1, current = 1, scrollMul = 1;
	private long lastFrame = Util.getMillis();

	public Zoom() {
		super("zoom", "Zoom", "Acerca la cámara como un catalejo.", Icon.ZOOM, true, Category.MECHANIC);
	}

	@Override
	public void tick() {
		boolean down = mc.screen == null && key.isDown();
		boolean was = active;
		if (toggleMode.on()) {
			if (down && !wasDown) active = !active;
		} else active = down;
		wasDown = down;
		if (active && !was) {
			scrollMul = 1;
			if (cinematic.on()) {
				prevSmooth = mc.options.smoothCamera;
				mc.options.smoothCamera = true;
			}
		} else if (!active && was && cinematic.on()) {
			mc.options.smoothCamera = prevSmooth;
		}
	}

	@Override
	protected void onDisable() {
		if (active && cinematic.on()) mc.options.smoothCamera = prevSmooth;
		active = false;
	}

	public boolean active() {
		return enabled() && active;
	}

	/** Factor por el que se divide el FOV en este cuadro. */
	public double factor() {
		long now = Util.getMillis();
		double dt = (now - lastFrame) / 1000.0;
		lastFrame = now;
		if (!(dt > 0)) dt = 0;
		dt = Math.min(0.1, dt);
		if (!Double.isFinite(scrollMul) || scrollMul <= 0) scrollMul = 1;
		double lv = level.get() == null ? 4 : level.get();
		target = active() ? Math.max(1.2, Math.min(60, lv * scrollMul)) : 1;
		if (!Double.isFinite(current) || current < 1) current = 1;
		if (smooth.on() && cr.tiquilauncher.client.ClientSettings.animScale() > 0) current += (target - current) * (1 - Math.exp(-dt * 14));
		else current = target;
		if (!Double.isFinite(current) || Math.abs(current - target) < 0.001) current = target;
		return current;
	}

	public void onScroll(double amount) {
		scrollMul *= Math.pow(1.18, Math.signum(amount));
		scrollMul = Math.max(0.3, Math.min(8, scrollMul));
	}

	public double mouseScale() {
		return active() ? sensitivity.get() / 100.0 : 1.0;
	}
}
