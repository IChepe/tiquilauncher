package cr.tiquilauncher.client.dev;

import com.google.gson.JsonParser;
import cr.tiquilauncher.client.cosmetics.HatService;
import cr.tiquilauncher.client.cosmetics.Wardrobe;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.screen.HudEditorScreen;
import cr.tiquilauncher.client.screen.MenuScreen;
import cr.tiquilauncher.client.screen.PanelScreen;

import java.io.InputStreamReader;
import java.net.URL;
import java.util.UUID;

/** Autoprueba (-Pdev): recorre el cliente solo y guarda capturas en run/screenshots. No va en el jar publicado. */
public abstract class DevRun {
	protected abstract void createWorld(String name);

	protected abstract void command(String cmd);

	/** Pone un jugador de mentira mirando a la cámara. */
	protected abstract void fakePlayer(int n, UUID id, double x, double y, double z);

	protected abstract void shot(String name);

	public final void start() {
		Thread t = new Thread(this::run, "TiquiClient autoprueba");
		t.setDaemon(true);
		t.start();
	}

	private void run() {
		Game g = Game.get();
		// Certificado de mentira del servidor local (en el juego real lo entrega Mojang)
		Wardrobe.certificates = uuid -> new JsonParser().parse(new InputStreamReader(
				new URL(System.getProperty("tiquicapes.api") + "/test/cert?uuid=" + uuid).openStream())).getAsJsonObject();
		try {
			while (!ready(g)) {
				Thread.sleep(500);
				g = Game.get();
			}
			Thread.sleep(9000);
			take("01-inicio");
			g.execute(() -> createWorld("dev" + System.currentTimeMillis()));
			while (!g.inWorld()) Thread.sleep(500);
			Thread.sleep(8000);
			final Game game = g;
			g.execute(() -> {
				game.setScreen(null);
				command("time set noon");
			});
			HatService.hatId(g.userId());
			Thread.sleep(4000);
			take("02-hud");
			g.execute(() -> game.setScreen(new MenuScreen()));
			Thread.sleep(2500);
			take("03-menu");
			for (PanelScreen.Tab tab : new PanelScreen.Tab[]{PanelScreen.Tab.MODS, PanelScreen.Tab.COSMETICS, PanelScreen.Tab.SETTINGS}) {
				g.execute(() -> game.setScreen(new PanelScreen(tab, null)));
				Thread.sleep(2000);
				take("04-" + tab.name().toLowerCase());
			}
			// Si no se puede guardar, avisa y vuelve a lo que había
			Wardrobe.Certificates good = Wardrobe.certificates;
			Wardrobe.certificates = uuid -> {
				throw new java.io.IOException("prueba");
			};
			while (Wardrobe.catalog(Wardrobe.Kind.CAPE) == null) Thread.sleep(200);
			g.execute(() -> {
				game.setScreen(new PanelScreen(PanelScreen.Tab.COSMETICS, null));
				Wardrobe.wear(Wardrobe.Kind.CAPE, Wardrobe.catalog(Wardrobe.Kind.CAPE).get(3));
			});
			Thread.sleep(3000);
			take("05-armario-error");
			System.out.println("[autoprueba] rechazo: puesto=" + Wardrobe.worn(Wardrobe.Kind.CAPE) + " error=" + Wardrobe.saveError(Wardrobe.Kind.CAPE));
			Wardrobe.certificates = good;
			for (Wardrobe.Kind k : Wardrobe.Kind.values()) {
				PanelScreen panel = new PanelScreen(PanelScreen.Tab.COSMETICS, null);
				g.execute(() -> {
					game.setScreen(panel);
					panel.showKind(k);
				});
				while (Wardrobe.catalog(k) == null) Thread.sleep(200);
				Wardrobe.Item pick = Wardrobe.catalog(k).get(k == Wardrobe.Kind.HAT ? 2 : 1);
				g.execute(() -> Wardrobe.wear(k, pick));
				Thread.sleep(4000);
				take("05-armario-" + k.name().toLowerCase());
				System.out.println("[autoprueba] " + k + " puesto=" + Wardrobe.worn(k) + " guardando=" + Wardrobe.saving(k) + " error=" + Wardrobe.saveError(k));
			}
			// Quitarse el sombrero y ponerse otro
			g.execute(() -> Wardrobe.wear(Wardrobe.Kind.HAT, null));
			Thread.sleep(2500);
			System.out.println("[autoprueba] sin sombrero puesto=" + Wardrobe.worn(Wardrobe.Kind.HAT) + " error=" + Wardrobe.saveError(Wardrobe.Kind.HAT));
			g.execute(() -> Wardrobe.wear(Wardrobe.Kind.HAT, Wardrobe.catalog(Wardrobe.Kind.HAT).get(5)));
			Thread.sleep(2500);
			g.execute(() -> game.setScreen(new HudEditorScreen(null)));
			Thread.sleep(2000);
			take("05-editor");
			g.execute(() -> game.setScreen(null));
			g.execute(() -> game.setPerspective(2));
			Thread.sleep(2500);
			take("06-frente");
			g.execute(() -> game.setPerspective(1));
			Thread.sleep(2000);
			take("07-atras");
			g.execute(() -> game.setPerspective(0));
			double x = g.x(), y = g.y(), z = g.z();
			g.execute(() -> {
				for (int i = 0; i < 50; i++)
					fakePlayer(i, new UUID(0, i + 1), x + (4.5 - i % 10) * 1.75, y + 8 - (i / 10) * 2.9, z + 9);
			});
			Thread.sleep(9000);
			take("08-sombreros");
			System.out.println("[autoprueba] LISTO");
			Thread.sleep(1500);
			g.execute(game::quit);
		} catch (Throwable e) {
			System.out.println("[autoprueba] ERROR");
			e.printStackTrace();
		}
	}

	private static boolean ready(Game g) {
		try {
			return g != null && g.windowWidth() > 0 && g.screenOpen();
		} catch (RuntimeException e) {
			return false; // el juego todavía está arrancando
		}
	}

	private void take(String name) throws InterruptedException {
		Game.get().execute(() -> shot(name));
		Thread.sleep(700);
	}
}
