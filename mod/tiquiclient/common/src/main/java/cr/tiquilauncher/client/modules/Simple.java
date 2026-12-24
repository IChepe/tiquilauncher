package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.platform.Game;

public final class Simple {

	/** Brillo máximo: LightTextureMixin cambia el gamma solo al calcular la luz (no toca options.txt). */
	public static final class Fullbright extends Module {
		public Fullbright() {
			super("fullbright", "Fullbright", "Ve en la oscuridad sin antorchas.", Icon.SUN, false, Category.VISUAL);
		}
	}

	/** Lo instala el launcher (Sodium, Lithium, FerriteCore, EntityCulling). Aquí solo se informa. */
	public static final class FpsBoost extends Module {
		public FpsBoost() {
			super("fpsboost", "FPS Boost", "Sodium · Lithium · FerriteCore · EntityCulling", Icon.ROCKET, false, Category.PERFORMANCE);
		}

		public static boolean installed() {
			return Game.get().modLoaded("sodium");
		}

		public static String detail() {
			StringBuilder b = new StringBuilder();
			for (String[] m : new String[][]{{"sodium", "Sodium"}, {"lithium", "Lithium"}, {"ferritecore", "FerriteCore"}, {"entityculling", "EntityCulling"}, {"immediatelyfast", "ImmediatelyFast"}}) {
				if (Game.get().modLoaded(m[0])) {
					if (b.length() > 0) b.append(" · ");
					b.append(m[1]);
				}
			}
			return b.length() == 0 ? "No instalado — créalo de nuevo desde TiquiLauncher" : b.toString();
		}

		@Override
		public boolean enabled() {
			return installed();
		}

		@Override
		public boolean canToggle() {
			return false;
		}
	}

	private Simple() {
	}
}
