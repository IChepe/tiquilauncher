package cr.tiquilauncher.client.platform;

import cr.tiquilauncher.client.screen.TiquiScreen;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Todo lo que el cliente necesita de Minecraft. Hay una implementación (McGame) por versión. */
public abstract class Game {
	private static Game instance;

	public static Game get() {
		return instance;
	}

	public static void set(Game g) {
		instance = g;
	}

	/** Reloj en milisegundos para animaciones. */
	public static long millis() {
		return System.nanoTime() / 1_000_000L;
	}

	// ── Entorno ──
	public abstract String version();

	public abstract Path configDir();

	public abstract boolean modLoaded(String id);

	/** ¿El launcher instala mods de rendimiento en esta versión? */
	public boolean hasFpsBoost() {
		return true;
	}

	public abstract void execute(Runnable renderThread);

	public abstract boolean onRenderThread();

	/** Textura dinámica: crea o reemplaza "tiquiclient:<name>" y devuelve su identificador nativo. */
	public abstract Object createTexture(String name, int w, int h, int[] argb);

	/** Cambia los pixeles de una textura creada con createTexture (mismo tamaño). */
	public abstract void updateTexture(Object texture, int[] argb);

	// ── Ventana y pantallas ──
	public abstract int windowWidth();

	public abstract int windowHeight();

	public abstract double guiScale();

	public abstract float textWidth(String s, Face face);

	public abstract boolean screenOpen();

	/** La pantalla de TiquiClient abierta, o null. */
	public abstract TiquiScreen screen();

	/** Abre una pantalla del cliente (null = cerrar y volver al juego). */
	public abstract void setScreen(TiquiScreen s);

	public abstract void openSingleplayer();

	public abstract void openMultiplayer();

	public abstract void openOptions();

	public abstract void quit();

	public abstract void cursorVisible(boolean visible);

	// ── Teclado ──
	/** ¿Está presionada esta tecla (código GLFW) en el teclado? */
	public abstract boolean rawKeyDown(int glfw);

	public abstract String rawKeyName(int glfw);

	public abstract boolean keyDown(GameKey k);

	public abstract void setKeyDown(GameKey k, boolean down);

	/** Estado real del teclado para la tecla asignada (aunque el juego crea otra cosa). */
	public abstract boolean keyPhysical(GameKey k);

	public abstract String keyName(GameKey k);

	// ── Partida ──
	public abstract boolean inWorld();

	public abstract boolean hudHidden();

	public abstract int fps();

	/** Latencia en ms; -1 si no hay conexión. */
	public abstract int ping();

	public abstract boolean localServer();

	public abstract String serverAddress();

	public abstract String userName();

	public abstract UUID userId();

	/** UUID de la cuenta con la que se abrió el juego (en un servidor sin verificación, userId puede ser otro). */
	public abstract UUID accountId();

	/** Token de la sesión. Solo se le puede mandar a Mojang. */
	public abstract String accessToken();

	public abstract long gameTime();

	// ── Jugador (solo con inWorld) ──
	public abstract double x();

	public abstract double y();

	public abstract double z();

	/** Bloques avanzados en horizontal en el último tick. */
	public abstract double stepDistance();

	/** 0 = sur, 1 = oeste, 2 = norte, 3 = este. */
	public abstract int facing();

	public abstract String biome();

	public abstract int hurtTime();

	public abstract float yaw();

	public abstract float pitch();

	public abstract List<Effect> effects();

	/** Casco, pechera, pantalones y botas que lleva puestos (sin huecos) y, si hand, lo que tiene en la mano. */
	public abstract List<Stack> equipment(boolean hand);

	/** Armadura de diamante de ejemplo para el editor de HUD. */
	public abstract List<Stack> sampleArmor();

	public abstract Stack arrow();

	public abstract int arrowCount();

	// ── Cámara ──
	/** 0 = primera persona, 1 = atrás, 2 = de frente. */
	public abstract int perspective();

	public abstract void setPerspective(int p);

	public abstract boolean smoothCamera();

	public abstract void setSmoothCamera(boolean on);

	public abstract void setHitboxes(boolean on);
}
