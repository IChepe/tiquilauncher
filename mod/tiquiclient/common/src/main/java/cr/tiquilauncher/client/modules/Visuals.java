package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import cr.tiquilauncher.client.ui.Theme;
import cr.tiquilauncher.client.platform.Gfx;
import cr.tiquilauncher.client.ui.Draw;

/** Mods visuales. Los mixins consultan estos módulos (ver paquete mixin). */
public final class Visuals {

	public static final class Crosshair extends Module {
		public final Setting.Choice style = add(new Setting.Choice("style", "Estilo", "Forma de la mira.", 0, "Cruz", "Punto", "Círculo", "Cruz con punto"));
		public final Setting.Choice color = add(new Setting.Choice("color", "Color", "Color de la mira.", 0, "Blanco", "Tema", "Rojo", "Verde", "Cian"));
		public final Setting.Slider size = add(new Setting.Slider("size", "Tamaño", "Largo de los brazos.", 5, 2, 12, 1, " px"));
		public final Setting.Slider gap = add(new Setting.Slider("gap", "Separación", "Espacio en el centro.", 2, 0, 6, 1, " px"));
		public final Setting.Slider thickness = add(new Setting.Slider("thickness", "Grosor", "Grosor de las líneas.", 1, 1, 3, 1, " px"));
		public final Setting.Bool outline = add(new Setting.Bool("outline", "Contorno", "Borde negro para verla sobre cualquier fondo.", true));

		public Crosshair() {
			super("crosshair", "Mira personalizada", "Cambia la forma y el color de la mira.", Icon.CROSSHAIR, false, Category.VISUAL, Category.PVP);
		}

		private int argb() {
			switch (color.get()) {
				case 1:
					return Theme.get().accent;
				case 2:
					return 0xFFFF4040;
				case 3:
					return 0xFF3DDC84;
				case 4:
					return 0xFF40E0FF;
				default:
					return 0xFFFFFFFF;
			}
		}

		private void bar(Gfx g, int x0, int y0, int x1, int y1, int c) {
			if (outline.on()) Draw.fill(g, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xC0000000);
			Draw.fill(g, x0, y0, x1, y1, c);
		}

		public void render(Gfx g) {
			int cx = g.width() / 2, cy = g.height() / 2;
			int c = argb(), s = size.get().intValue(), gp = gap.get().intValue(), t = thickness.get().intValue();
			int h0 = t / 2, h1 = t - h0;
			int kind = style.get();
			if (kind == 1) {
				bar(g, cx - h0 - 1, cy - h0 - 1, cx + h1 + 1, cy + h1 + 1, c);
			} else if (kind == 2) {
				int r = s + gp;
				for (int a = 0; a < 360; a += 6) {
					double rad = Math.toRadians(a);
					int x = cx + (int) Math.round(Math.cos(rad) * r), y = cy + (int) Math.round(Math.sin(rad) * r);
					Draw.fill(g, x, y, x + t, y + t, c);
				}
				Draw.fill(g, cx, cy, cx + 1, cy + 1, c);
			} else {
				bar(g, cx - h0, cy - gp - s, cx + h1, cy - gp, c);
				bar(g, cx - h0, cy + gp + 1, cx + h1, cy + gp + 1 + s, c);
				bar(g, cx - gp - s, cy - h0, cx - gp, cy + h1, c);
				bar(g, cx + gp + 1, cy - h0, cx + gp + 1 + s, cy + h1, c);
				if (kind == 3) bar(g, cx - h0, cy - h0, cx + h1, cy + h1, c);
			}
		}
	}

	public static final class TimeChanger extends Module {
		public final Setting.Slider time = add(new Setting.Slider("time", "Hora", "0 = amanecer · 6000 = mediodía · 18000 = medianoche.", 6000, 0, 23999, 500, ""));

		public TimeChanger() {
			super("time", "Cambiar hora", "Elige la hora del día solo para ti.", Icon.CLOCK, false, Category.VISUAL);
		}
	}

	public static final class Weather extends Module {
		public Weather() {
			super("weather", "Clima despejado", "Quita la lluvia y las tormentas de tu pantalla.", Icon.SUN, false, Category.VISUAL);
		}
	}

	public static final class NoHurtCam extends Module {
		public NoHurtCam() {
			super("nohurtcam", "Sin sacudida", "Quita la sacudida de la cámara al recibir daño.", Icon.EYE, false, Category.PVP, Category.VISUAL);
		}
	}

	public static final class LowFire extends Module {
		public final Setting.Slider height = add(new Setting.Slider("height", "Bajar el fuego", "Qué tanto baja el fuego en pantalla.", 40, 10, 80, 5, "%"));

		public LowFire() {
			super("lowfire", "Fuego bajo", "Baja el fuego para que no tape la pantalla.", Icon.ROCKET, false, Category.PVP, Category.VISUAL);
		}
	}

	public static final class Hitboxes extends Module {
		public Hitboxes() {
			super("hitboxes", "Hitboxes", "Muestra las cajas de colisión de las entidades (como F3+B).", Icon.BLOCK, false, Category.PVP, Category.VISUAL);
		}

		private boolean applied;

		@Override
		protected void onDisable() {
			if (applied) mc.setHitboxes(false);
			applied = false;
		}

		@Override
		public void tick() {
			if (!applied) {
				mc.setHitboxes(true);
				applied = true;
			}
		}
	}

	public static final class Scoreboard extends Module {
		public final Setting.Bool hide = add(new Setting.Bool("hide", "Ocultar por completo", "Esconde la tabla lateral.", false));
		public final Setting.Bool numbers = add(new Setting.Bool("numbers", "Ocultar números rojos", "Quita los puntos de la derecha.", true));

		public Scoreboard() {
			super("scoreboard", "Tabla de puntos", "Ajusta la tabla lateral de los servidores.", Icon.HUD, false, Category.SERVER, Category.VISUAL);
		}
	}

	private Visuals() {
	}
}
