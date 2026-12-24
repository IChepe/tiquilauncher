package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.Keys;

/** Mira alrededor de tu personaje sin girarlo. EntityMixin desvía el ratón y CameraMixin usa estos ángulos. */
public final class Freelook extends Module {
	public final Setting.Key key = add(new Setting.Key("key", "Tecla de Freelook", "Mantén presionada para mirar alrededor.", Keys.LEFT_ALT));
	public final Setting.Bool toggleMode = add(new Setting.Bool("toggle", "Alternar en lugar de mantener", "Un toque activa, otro desactiva.", false));
	public final Setting.Choice view = add(new Setting.Choice("view", "Vista", "Desde dónde miras al activar.", 0, "Tercera persona (atrás)", "Tercera persona (frente)", "Primera persona"));
	public final Setting.Bool invert = add(new Setting.Bool("invert", "Invertir eje vertical", "Mover el ratón arriba mira abajo.", false));

	private boolean active, wasDown;
	private int previous;
	public float yaw, pitch;

	public Freelook() {
		super("freelook", "Freelook", "Mira alrededor sin girar a tu personaje.", Icon.EYE, true, Category.MECHANIC);
	}

	@Override
	public void tick() {
		if (!mc.inWorld()) return;
		boolean down = !mc.screenOpen() && key.isDown();
		boolean next = toggleMode.on() ? (down && !wasDown) != active : down;
		wasDown = down;
		if (next && !active) start();
		else if (!next && active) stop();
	}

	private void start() {
		active = true;
		yaw = mc.yaw();
		pitch = mc.pitch();
		previous = mc.perspective();
		mc.setPerspective(view.get() == 1 ? 2 : view.get() == 2 ? 0 : 1);
	}

	private void stop() {
		active = false;
		mc.setPerspective(previous);
	}

	@Override
	protected void onDisable() {
		if (active) stop();
	}

	public boolean active() {
		return enabled() && active;
	}

	public void turn(double dy, double dx) {
		yaw += (float) dy * 0.15f;
		pitch = Math.max(-90f, Math.min(90f, pitch + (float) dx * 0.15f * (invert.on() ? -1 : 1)));
	}
}
