package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Mira alrededor de tu personaje sin girarlo. EntityMixin desvía el ratón y CameraMixin usa estos ángulos. */
public final class Freelook extends Module {
	public final Setting.Key key = add(new Setting.Key("key", "Tecla de Freelook", "Mantén presionada para mirar alrededor.", GLFW.GLFW_KEY_LEFT_ALT));
	public final Setting.Bool toggleMode = add(new Setting.Bool("toggle", "Alternar en lugar de mantener", "Un toque activa, otro desactiva.", false));
	public final Setting.Choice view = add(new Setting.Choice("view", "Vista", "Desde dónde miras al activar.", 0, "Tercera persona (atrás)", "Tercera persona (frente)", "Primera persona"));
	public final Setting.Bool invert = add(new Setting.Bool("invert", "Invertir eje vertical", "Mover el ratón arriba mira abajo.", false));

	private boolean active, wasDown;
	private CameraType previous;
	public float yaw, pitch;

	public Freelook() {
		super("freelook", "Freelook", "Mira alrededor sin girar a tu personaje.", Icon.EYE, true, Category.MECHANIC);
	}

	@Override
	public void tick() {
		if (mc.player == null) return;
		boolean down = mc.screen == null && key.isDown();
		boolean next = toggleMode.on() ? (down && !wasDown) != active : down;
		wasDown = down;
		if (next && !active) start();
		else if (!next && active) stop();
	}

	private void start() {
		active = true;
		yaw = mc.player.getYRot();
		pitch = mc.player.getXRot();
		previous = mc.options.getCameraType();
		mc.options.setCameraType(switch (view.get()) {
			case 1 -> CameraType.THIRD_PERSON_FRONT;
			case 2 -> CameraType.FIRST_PERSON;
			default -> CameraType.THIRD_PERSON_BACK;
		});
	}

	private void stop() {
		active = false;
		if (previous != null) mc.options.setCameraType(previous);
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
		pitch = Mth.clamp(pitch + (float) dx * 0.15f * (invert.on() ? -1 : 1), -90f, 90f);
	}
}
