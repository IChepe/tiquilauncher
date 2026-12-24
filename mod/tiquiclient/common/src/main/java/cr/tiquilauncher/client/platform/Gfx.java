package cr.tiquilauncher.client.platform;

/** Dibujo 2D en unidades de interfaz. Cada versión de Minecraft lo implementa con su API. */
public interface Gfx {
	int width();

	int height();

	void push();

	void pop();

	void translate(float x, float y);

	void scale(float s);

	/** Lo que se dibuje después queda encima de todo lo anterior (ítems incluidos). */
	void above();

	/** n rectángulos {x0, y0, x1, y1} seguidos, del mismo color ARGB. */
	void quads(float[] xy, int n, int argb);

	void gradient(int x0, int y0, int x1, int y1, int top, int bottom);

	/** Trozo (u, v, uw, vh) en pixeles de una textura de tw × th, teñido con argb. */
	void image(Image img, float x, float y, float w, float h, float u, float v, float uw, float vh, int argb);

	/** Una textura entera de Game.createTexture (de tw × th pixeles), teñida con argb. smooth: suavizada al cambiar de tamaño. */
	void picture(Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth, int argb);

	/**
	 * Tu jugador en 3D con sus cosméticos dentro del rectángulo (en unidades de interfaz: no usa push/translate/scale).
	 * size = unidades por bloque; yaw = 0 de frente, 180 de espaldas. Solo con un mundo abierto.
	 */
	void player(int x0, int y0, int x1, int y1, float size, float yaw);

	/** Texto con la altura nativa de la fuente (9 unidades). */
	void text(String s, Face face, float x, float y, int argb, boolean shadow);

	void item(Object handle, int x, int y);

	void effect(Object handle, int x, int y);

	void scissor(int x0, int y0, int x1, int y1);

	void endScissor();

	/** Panorama del menú principal, a pantalla completa. */
	void panorama(float partialTick);

	/** Desenfoca lo que ya se dibujó (el juego detrás del menú). */
	void blur(float partialTick);

	enum Image {
		ICONS("textures/gui/icons.png", cr.tiquilauncher.client.ui.Icon.ATLAS_W, 48), LOGO("textures/gui/logo.png", 128, 128);

		public final String path;
		public final int w, h;

		Image(String path, int w, int h) {
			this.path = path;
			this.w = w;
			this.h = h;
		}
	}
}
