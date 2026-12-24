package cr.tiquilauncher.capes;

import cr.tiquilauncher.capes.cosmetics.CapeService;

import java.util.UUID;

/** Autoprueba (-Pdev): abre un mundo, pone jugadores con sombreros y guarda capturas. No va en el jar publicado. */
public final class Prueba {
	public static void empezar() {
		Thread t = new Thread(Prueba::correr, "TiquiCapes autoprueba");
		t.setDaemon(true);
		t.start();
	}

	private static void esperar(java.util.function.BooleanSupplier b) throws InterruptedException {
		while (true) {
			try {
				if (b.getAsBoolean()) return;
			} catch (RuntimeException ignored) {
				// todavía está arrancando
			}
			Thread.sleep(300);
		}
	}

	private static void hacer(Runnable r) {
		PruebaJuego.ejecutar(() -> {
			try {
				r.run();
			} catch (Throwable e) {
				System.out.println("[autoprueba] ERROR " + e);
				e.printStackTrace();
			}
		});
	}

	private static void correr() {
		try {
			esperar(PruebaJuego::enMenu);
			Thread.sleep(2500);
			hacer(() -> Mundo.crear("prueba" + System.currentTimeMillis()));
			esperar(PruebaJuego::enMundo);
			hacer(() -> CapeService.capeFor(PruebaJuego.yo()));
			Thread.sleep(5000);
			hacer(() -> PruebaJuego.camara(2));
			Thread.sleep(1500);
			hacer(() -> PruebaJuego.captura("1-frente"));
			Thread.sleep(500);
			hacer(() -> PruebaJuego.camara(1));
			Thread.sleep(700);
			hacer(() -> PruebaJuego.captura("2-atras"));
			Thread.sleep(500);
			hacer(() -> {
				PruebaJuego.camara(0);
				for (int i = 0; i < 50; i++)
					PruebaJuego.jugador(i, new UUID(0, i + 1), (4.5 - i % 10) * 1.75, 8 - (i / 10) * 2.9, 9);
			});
			Thread.sleep(6000);
			hacer(() -> PruebaJuego.captura("3-sombreros"));
			Thread.sleep(1200);
			System.out.println("[autoprueba] LISTO");
			hacer(PruebaJuego::salir);
		} catch (Throwable e) {
			System.out.println("[autoprueba] ERROR");
			e.printStackTrace();
		}
	}

	private Prueba() {
	}
}
