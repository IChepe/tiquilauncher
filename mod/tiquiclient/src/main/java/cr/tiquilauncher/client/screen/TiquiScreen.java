package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.Config;
import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.ui.Anim;
import cr.tiquilauncher.client.ui.Blur;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Theme;
import cr.tiquilauncher.client.ui.Ui;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.lwjgl.glfw.GLFW;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Base de las pantallas de TiquiClient: espacio de diseño, desenfoque, animación de entrada/salida y zonas clicables. */
public abstract class TiquiScreen extends Screen {
	protected final Ui ui = new Ui();
	protected final Anim anim = new Anim();
	protected long openedAt = Util.getMillis();
	private boolean closing;
	private long closeAt;
	/** Pantalla a la que vuelve Escape (null = cerrar y volver al juego). */
	protected Screen parent;
	private Screen next;
	/** El fondo ya estaba puesto por otra pantalla de TiquiClient: no lo volvemos a animar. */
	private boolean bgInstant;
	private static long handoffAt;
	/** Ratón en coordenadas de diseño. */
	protected double mx, my;
	private final List<Hit> hits = new ArrayList<>();
	/** Recorte vertical activo para zonas clicables (las tarjetas que se salen del área no responden). */
	protected float clipY0 = -1e9f, clipY1 = 1e9f;

	protected record Hit(float x0, float y0, float x1, float y1, int button, Runnable action) {
	}

	/** Fondo panorámico cuando no hay mundo (menú principal). */
	public static final PanoramaRenderer PANORAMA = new PanoramaRenderer(TitleScreen.CUBE_MAP);

	protected TiquiScreen(String title, Screen parent) {
		super(Component.literal(title));
		this.parent = parent;
	}

	/** Se llama cada vez que la pantalla se muestra (también al volver a ella): repite la entrada. */
	@Override
	public void added() {
		openedAt = Util.getMillis();
		closing = false;
		next = null;
		bgInstant = Util.getMillis() - handoffAt < 300;
	}

	/** Va a otra pantalla con animación de salida. */
	public void navigate(Screen target) {
		if (closing) return;
		next = target;
		if (ClientSettings.animScale() <= 0) {
			finishClose();
			return;
		}
		closing = true;
		closeAt = Util.getMillis();
	}

	/** Shift derecho: cierra todo el menú y vuelve al juego. */
	public void closeAll() {
		navigate(minecraft.level == null ? parent : null);
	}

	@Override
	protected void init() {
		// El cursor del sistema no siempre se ve en pantalla completa: dibujamos uno propio.
		minecraft.mouseHandler.releaseMouse();
		GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
	}

	/** Cursor del tema (anillo + punto), siempre visible encima de todo. */
	protected void drawCursor(GuiGraphics g, int mouseX, int mouseY) {
		Theme th = Theme.get();
		g.pose().pushPose();
		g.pose().translate(mouseX, mouseY, 500);
		float k = Math.max(ui.S, 0.35f);
		g.pose().scale(k, k, 1);
		Draw.circle(g, 0, 0, 9, 0x66000000);
		Draw.ring(g, -8, -8, 16, 16, 8, 2.2f, th.accent);
		Draw.circle(g, 0, 0, 3.2f, 0xFFFFFFFF);
		g.pose().popPose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	protected float since(long t) {
		return Util.getMillis() - t;
	}

	/** 0..1 según el progreso de una animación de dur ms que empezó en t (respeta la velocidad elegida). */
	protected float progress(long t, float delayMs, float durMs) {
		float s = ClientSettings.animScale();
		if (s <= 0) return 1;
		return Draw.ease((since(t) - delayMs * s) / (durMs * s));
	}

	protected float openT() {
		float k = progress(openedAt, 0, 260);
		if (closing) {
			float s = ClientSettings.animScale();
			k = Math.min(k, s <= 0 ? 0 : 1 - Draw.ease(since(closeAt) / (170f * s)));
		}
		return Math.max(0, Math.min(1, k));
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		anim.frame();
		ui.update(minecraft);
		float t = openT();
		if (closing && t <= 0) {
			finishClose();
			return;
		}
		background(g, partialTick, t);
		mx = ui.dx(mouseX);
		my = ui.dy(mouseY);
		hits.clear();
		clipY0 = -1e9f;
		clipY1 = 1e9f;
		g.pose().pushPose();
		g.pose().translate(0, 0, 200);
		ui.apply(g);
		Draw.alpha = t;
		draw(g, t);
		Draw.alpha = 1;
		g.pose().popPose();
		drawCursor(g, mouseX, mouseY);
	}

	/** Opacidad del fondo: no parpadea al pasar entre pantallas de TiquiClient. */
	protected float backgroundT(float t) {
		if (closing && next instanceof TiquiScreen) return 1;
		return bgInstant ? 1 : t;
	}

	protected void background(GuiGraphics g, float partialTick, float t) {
		t = backgroundT(t);
		if (minecraft.level == null) PANORAMA.render(partialTick, 1f);
		else if (ClientSettings.BLUR.on()) Blur.apply(partialTick);
		Theme th = Theme.get();
		int tint = th.light ? 0x40FFFFFF : 0x66000000;
		g.fill(0, 0, width, height, Theme.fade(tint, t));
	}

	protected abstract void draw(GuiGraphics g, float t);

	protected boolean hover(float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipY0 && my < clipY1;
	}

	protected void hit(float x, float y, float w, float h, Runnable action) {
		hit(x, y, w, h, 0, action);
	}

	protected void hit(float x, float y, float w, float h, int button, Runnable action) {
		float y0 = Math.max(y, clipY0), y1 = Math.min(y + h, clipY1);
		if (y1 > y0) hits.add(new Hit(x, y0, x + w, y1, button, action));
	}

	protected void scissor(GuiGraphics g, float x0, float y0, float x1, float y1) {
		g.enableScissor((int) Math.floor(ui.gx(x0)), (int) Math.floor(ui.gy(y0)), (int) Math.ceil(ui.gx(x1)), (int) Math.ceil(ui.gy(y1)));
		clipY0 = y0;
		clipY1 = y1;
	}

	protected void endScissor(GuiGraphics g) {
		g.disableScissor();
		clipY0 = -1e9f;
		clipY1 = 1e9f;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double x = ui.dx(mouseX), y = ui.dy(mouseY);
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (h.button == button && x >= h.x0 && x < h.x1 && y >= h.y0 && y < h.y1) {
				h.action.run();
				return true;
			}
		}
		return clickedNothing(x, y, button);
	}

	protected boolean clickedNothing(double x, double y, int button) {
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (TiquiClient.MENU != null && TiquiClient.MENU.matches(key, scan)) {
			closeAll();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public void onClose() {
		navigate(parent);
	}

	protected void finishClose() {
		Screen target = next;
		next = null;
		closing = false;
		if (target instanceof TiquiScreen) handoffAt = Util.getMillis();
		minecraft.setScreen(target);
	}

	@Override
	public void removed() {
		GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
		Config.save();
	}
}
