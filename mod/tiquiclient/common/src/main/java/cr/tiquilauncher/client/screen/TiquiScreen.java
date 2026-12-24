package cr.tiquilauncher.client.screen;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.Config;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.platform.Keys;
import cr.tiquilauncher.client.ui.Anim;
import cr.tiquilauncher.client.ui.Draw;
import cr.tiquilauncher.client.ui.Theme;
import cr.tiquilauncher.client.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Base de las pantallas de TiquiClient: espacio de diseño, desenfoque, animación de entrada/salida y zonas clicables.
 * No depende de Minecraft: cada versión la mete dentro de una pantalla del juego (HostScreen).
 */
public abstract class TiquiScreen {
	protected final Game game = Game.get();
	protected final Ui ui = new Ui();
	protected final Anim anim = new Anim();
	protected long openedAt = Game.millis();
	/** Tamaño de la interfaz de Minecraft (lo pone HostScreen antes de dibujar). */
	public int width, height;
	/** Pantalla del juego que muestra esta (la crea y la usa cada versión). */
	public Object host;
	private boolean closing;
	private long closeAt;
	/** Pantalla a la que vuelve Escape (null = cerrar y volver al juego). */
	protected TiquiScreen parent;
	private TiquiScreen next;
	/** Pantalla de Minecraft que se abre al terminar la animación de salida. */
	private Runnable nextVanilla;
	/** El fondo ya estaba puesto por otra pantalla de TiquiClient: no lo volvemos a animar. */
	private boolean bgInstant;
	private static long handoffAt = -10_000;
	/** Ratón en coordenadas de diseño. */
	protected double mx, my;
	private final List<Hit> hits = new ArrayList<>();
	/** Recorte vertical activo para zonas clicables (las tarjetas que se salen del área no responden). */
	protected float clipY0 = -1e9f, clipY1 = 1e9f;

	private static final class Hit {
		final float x0, y0, x1, y1;
		final int button;
		final Runnable action;

		Hit(float x0, float y0, float x1, float y1, int button, Runnable action) {
			this.x0 = x0;
			this.y0 = y0;
			this.x1 = x1;
			this.y1 = y1;
			this.button = button;
			this.action = action;
		}
	}

	protected TiquiScreen(TiquiScreen parent) {
		this.parent = parent;
	}

	/** Se llama cada vez que la pantalla se muestra (también al volver a ella): repite la entrada. */
	public void shown() {
		openedAt = Game.millis();
		closing = false;
		next = null;
		nextVanilla = null;
		bgInstant = Game.millis() - handoffAt < 300;
		// El cursor del sistema no siempre se ve en pantalla completa: dibujamos uno propio.
		game.cursorVisible(false);
	}

	public void hidden() {
		game.cursorVisible(true);
		Config.save();
	}

	/** Va a otra pantalla con animación de salida (null = volver al juego). */
	public void navigate(TiquiScreen target) {
		leave(target, null);
	}

	/** Abre una pantalla de Minecraft con animación de salida. */
	protected void navigateVanilla(Runnable open) {
		leave(null, open);
	}

	private void leave(TiquiScreen target, Runnable vanilla) {
		if (closing) return;
		next = target;
		nextVanilla = vanilla;
		closing = true;
		closeAt = Game.millis();
		if (ClientSettings.animScale() <= 0) finishClose();
	}

	/** Shift derecho: cierra todo el menú y vuelve al juego. */
	public void closeAll() {
		navigate(game.inWorld() ? null : parent);
	}

	/** Escape. */
	public void close() {
		navigate(parent);
	}

	public boolean closesOnEsc() {
		return true;
	}

	private void finishClose() {
		TiquiScreen target = next;
		Runnable vanilla = nextVanilla;
		next = null;
		nextVanilla = null;
		closing = false;
		if (target != null) handoffAt = Game.millis();
		if (vanilla != null) vanilla.run();
		else game.setScreen(target);
	}

	/** Cursor del tema (anillo + punto), siempre visible encima de todo. */
	private void drawCursor(Gfx g, float mouseX, float mouseY) {
		Theme th = Theme.get();
		g.push();
		g.translate(mouseX, mouseY);
		g.above();
		g.scale(Math.max(ui.S, 0.35f));
		Draw.circle(g, 0, 0, 9, 0x66000000);
		Draw.ring(g, -8, -8, 16, 16, 8, 2.2f, th.accent);
		Draw.circle(g, 0, 0, 3.2f, 0xFFFFFFFF);
		g.pop();
	}

	protected float since(long t) {
		return Game.millis() - t;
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

	/** Dibuja la pantalla. mouseX/mouseY en unidades de interfaz de Minecraft. */
	public void render(Gfx g, float mouseX, float mouseY, float partialTick) {
		anim.frame();
		ui.update();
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
		g.push();
		g.above();
		ui.apply(g);
		Draw.alpha = t;
		draw(g, t);
		Draw.alpha = 1;
		g.pop();
		drawCursor(g, mouseX, mouseY);
	}

	/** Opacidad del fondo: no parpadea al pasar entre pantallas de TiquiClient. */
	private float backgroundT(float t) {
		if (closing && next != null) return 1;
		return bgInstant ? 1 : t;
	}

	protected void background(Gfx g, float partialTick, float t) {
		t = backgroundT(t);
		if (!game.inWorld()) g.panorama(partialTick);
		else if (ClientSettings.BLUR.on()) g.blur(partialTick);
		Draw.fill(g, 0, 0, width, height, Theme.fade(Theme.get().light ? 0x40FFFFFF : 0x66000000, t));
	}

	protected abstract void draw(Gfx g, float t);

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

	protected void scissor(Gfx g, float x0, float y0, float x1, float y1) {
		g.scissor((int) Math.floor(ui.gx(x0)), (int) Math.floor(ui.gy(y0)), (int) Math.ceil(ui.gx(x1)), (int) Math.ceil(ui.gy(y1)));
		clipY0 = y0;
		clipY1 = y1;
	}

	protected void endScissor(Gfx g) {
		g.endScissor();
		clipY0 = -1e9f;
		clipY1 = 1e9f;
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double x = ui.dx(mouseX), y = ui.dy(mouseY);
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (h.button == button && x >= h.x0 && x < h.x1 && y >= h.y0 && y < h.y1) {
				h.action.run();
				return true;
			}
		}
		return false;
	}

	public boolean mouseDragged(double mouseX, double mouseY) {
		return false;
	}

	public void mouseReleased() {
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		return false;
	}

	/** key: código GLFW. menuKey: es la tecla asignada al menú. */
	public boolean keyPressed(int key, boolean ctrl, boolean menuKey) {
		if (menuKey) {
			menuKey();
			return true;
		}
		if (key == Keys.ESCAPE && closesOnEsc()) {
			close();
			return true;
		}
		return false;
	}

	protected void menuKey() {
		closeAll();
	}

	public boolean charTyped(char c) {
		return false;
	}
}
