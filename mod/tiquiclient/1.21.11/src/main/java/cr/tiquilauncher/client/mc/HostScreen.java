package cr.tiquilauncher.client.mc;

import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Pantalla de Minecraft que muestra una pantalla de TiquiClient. */
public final class HostScreen extends Screen {
	public final TiquiScreen content;

	private HostScreen(TiquiScreen content) {
		super(Component.literal("TiquiClient"));
		this.content = content;
	}

	public static HostScreen of(TiquiScreen s) {
		if (s.host == null) s.host = new HostScreen(s);
		return (HostScreen) s.host;
	}

	@Override
	public void added() {
		content.shown();
	}

	@Override
	protected void init() {
		content.width = width;
		content.height = height;
		minecraft.mouseHandler.releaseMouse();
		cr.tiquilauncher.client.platform.Game.get().cursorVisible(false);
	}

	@Override
	public void removed() {
		content.hidden();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		content.render(new McGfx(g), mouseX, mouseY, partialTick);
	}

	/** Sin el fondo ni el desenfoque de Minecraft: los pone content. */
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		minecraft.gui.renderDeferredSubtitles();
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
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		return content.mouseClicked(e.x(), e.y(), e.button());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return content.mouseDragged(e.x(), e.y());
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		content.mouseReleased();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		return content.mouseScrolled(x, y, dy);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		return content.keyPressed(e.key(), e.hasControlDown(), TiquiClient.MENU.matches(e));
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		return Character.isBmpCodePoint(e.codepoint()) && content.charTyped((char) e.codepoint());
	}
}
