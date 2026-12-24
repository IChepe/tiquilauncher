package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;

/** Pantalla de Minecraft que muestra una pantalla de TiquiClient. */
public final class HostScreen extends Screen {
	public final TiquiScreen content;

	private HostScreen(TiquiScreen content) {
		super(new TextComponent("TiquiClient"));
		this.content = content;
	}

	public static HostScreen of(TiquiScreen s) {
		if (s.host == null) s.host = new HostScreen(s);
		return (HostScreen) s.host;
	}

	private boolean open;

	@Override
	protected void init() {
		if (!open) {
			open = true;
			content.shown();
		}
		content.width = width;
		content.height = height;
		minecraft.mouseHandler.releaseMouse();
		cr.tiquilauncher.client.platform.Game.get().cursorVisible(false);
	}

	@Override
	public void removed() {
		open = false;
		content.hidden();
	}

	@Override
	public void render(PoseStack g, int mouseX, int mouseY, float partialTick) {
		content.render(new McGfx(g), mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false; // lo maneja content
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		return content.mouseClicked(x, y, button);
	}

	@Override
	public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
		return content.mouseDragged(x, y);
	}

	@Override
	public boolean mouseReleased(double x, double y, int button) {
		content.mouseReleased();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double delta) {
		return content.mouseScrolled(x, y, delta);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		return content.keyPressed(key, hasControlDown(), TiquiClient.MENU.matches(key, scan));
	}

	@Override
	public boolean charTyped(char c, int mods) {
		return content.charTyped(c);
	}
}
