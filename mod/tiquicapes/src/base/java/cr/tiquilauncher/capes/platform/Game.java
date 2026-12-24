package cr.tiquilauncher.capes.platform;

import cr.tiquilauncher.capes.Juego;

/** Lo único que los cosméticos necesitan de Minecraft. Cada familia de versiones trae su {@link Juego}. */
public abstract class Game {
	private static final Game INSTANCE = new Juego();

	public static Game get() {
		return INSTANCE;
	}

	public static long millis() {
		return System.nanoTime() / 1_000_000L;
	}

	public abstract void execute(Runnable renderThread);

	public abstract boolean onRenderThread();

	/** Textura nueva con estos pixeles ARGB. */
	public abstract Object createTexture(String name, int w, int h, int[] argb);

	public abstract void updateTexture(Object texture, int[] argb);
}
