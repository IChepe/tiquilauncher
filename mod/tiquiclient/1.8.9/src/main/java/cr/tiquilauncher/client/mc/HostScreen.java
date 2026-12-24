package cr.tiquilauncher.client.mc;

import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Pantalla de Minecraft que muestra una pantalla de TiquiClient. */
public final class HostScreen extends Screen {
	public final TiquiScreen content;
	private boolean open;

	private HostScreen(TiquiScreen content) {
		this.content = content;
	}

	public static HostScreen of(TiquiScreen s) {
		if (s.host == null) s.host = new HostScreen(s);
		return (HostScreen) s.host;
	}

	@Override
	public void init() {
		content.width = width;
		content.height = height;
		Keyboard.enableRepeatEvents(true);
		if (!open) {
			open = true;
			content.shown();
		}
		Game.get().cursorVisible(false);
	}

	@Override
	public void removed() {
		open = false;
		Keyboard.enableRepeatEvents(false);
		content.hidden();
	}

	private float guiX(int px) {
		return px * (float) width / client.width;
	}

	private float guiY(int px) {
		return height - px * (float) height / client.height;
	}

	@Override
	public void render(int mouseX, int mouseY, float tickDelta) {
		content.render(new McGfx(), guiX(Mouse.getX()), guiY(Mouse.getY()), tickDelta);
	}

	@Override
	public boolean shouldPauseGame() {
		return false;
	}

	@Override
	public void handleMouse() {
		double x = guiX(Mouse.getEventX()), y = guiY(Mouse.getEventY());
		int button = Mouse.getEventButton(), wheel = Mouse.getEventDWheel();
		if (wheel != 0) content.mouseScrolled(x, y, wheel > 0 ? 1 : -1);
		else if (button == -1) {
			if (Mouse.isButtonDown(0)) content.mouseDragged(x, y);
		} else if (Mouse.getEventButtonState()) content.mouseClicked(x, y, button);
		else content.mouseReleased();
	}

	@Override
	protected void keyPressed(char c, int code) {
		int key = KeyCodes.glfw(code);
		if (key != -1) content.keyPressed(key, hasControlDown(), code == TiquiClient.MENU.getCode());
		// Como en las versiones nuevas: primero la tecla y después el carácter, si la pantalla sigue abierta.
		if (c >= ' ' && c != 127 && client.currentScreen == this) content.charTyped(c);
	}
}
