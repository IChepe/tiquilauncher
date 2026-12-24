package cr.tiquilauncher.client.platform;

/** Tipografías: la del juego (MC) y las Sora del cliente (assets/tiquiclient/font). */
public enum Face {
	MC("", ""), REGULAR("regular", "sora-400.ttf"), SEMIBOLD("semibold", "sora-600.ttf"), BOLD("bold", "sora-700.ttf"), DISPLAY("display", "sora-800.ttf");

	/** Nombre del JSON de fuente (Minecraft 1.16+) y archivo TTF (1.8.9). */
	public final String id, file;

	Face(String id, String file) {
		this.id = id;
		this.file = file;
	}
}
