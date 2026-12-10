package cr.tiquilauncher.client;

import cr.tiquilauncher.client.module.Setting;

import java.util.List;

/** Ajustes generales del cliente (pestaña Ajustes). */
public final class ClientSettings {
	public static final Setting.Choice THEME = new Setting.Choice("theme", "Tema", "Colores del cliente.", 0,
			"Arenal", "Bosque Nuboso", "Carreta de Sarchí", "Tricolor");
	public static final Setting.Bool BLUR = new Setting.Bool("blur", "Desenfocar el juego detrás",
			"Efecto de vidrio cuando el menú está abierto.", true);
	public static final Setting.Choice ANIMATIONS = new Setting.Choice("animations", "Velocidad de animaciones",
			"Transiciones del menú y los paneles.", 1, "Rápida", "Normal", "Lenta", "Sin animación");
	public static final Setting.Bool HIDE_HUD_IN_MENU = new Setting.Bool("hideHudInMenu", "Ocultar el HUD con el menú abierto",
			"Esconde los widgets mientras usas el menú.", true);

	public static final Setting.Bool CUSTOM_TITLE = new Setting.Bool("customTitle", "Pantalla de inicio de TiquiClient",
			"Reemplaza el menú principal de Minecraft.", true);

	public static final List<Setting<?>> ALL = List.of(BLUR, ANIMATIONS, HIDE_HUD_IN_MENU, CUSTOM_TITLE);

	/** Multiplicador de duración de las animaciones (0 = sin animación). */
	public static float animScale() {
		return switch (ANIMATIONS.get()) {
			case 0 -> 0.6f;
			case 2 -> 1.6f;
			case 3 -> 0f;
			default -> 1f;
		};
	}

	private ClientSettings() {
	}
}
