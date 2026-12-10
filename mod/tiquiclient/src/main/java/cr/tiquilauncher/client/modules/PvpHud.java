package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Widgets de HUD para PvP y servidores: alcance, combo, velocidad, flechas, servidor y día. */
public final class PvpHud {

	/** Recibe los golpes del jugador (AttackEntityCallback en TiquiClient). */
	public static void onAttack(Entity target) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Vec3 eye = mc.player.getEyePosition();
		double d = mc.hitResult instanceof EntityHitResult e && e.getEntity() == target
				? eye.distanceTo(e.getLocation())
				: Math.sqrt(target.getBoundingBox().distanceToSqr(eye));
		Reach.last = d;
		Reach.at = Util.getMillis();
		if (target instanceof LivingEntity) {
			long now = Util.getMillis();
			if (target.getId() == Combo.target && now - Combo.at < 2500) Combo.count++;
			else Combo.count = 1;
			Combo.target = target.getId();
			Combo.at = now;
		}
	}

	public static final class Reach extends HudModule {
		static double last = -1;
		static long at;
		final Setting.Slider keep = add(new Setting.Slider("keep", "Mostrar durante", "Segundos que se ve el último golpe.", 3, 1, 10, 1, " s"));

		public Reach() {
			super("reach", "Alcance", "Distancia a la que golpeaste por última vez.", Icon.SWORD, false, 0.006, 0.36, Category.HUD, Category.PVP);
		}

		private String v() {
			if (last < 0 || Util.getMillis() - at > keep.get() * 1000) return "—";
			return String.format(Locale.ROOT, "%.2f bloques", last);
		}

		@Override
		public int width() {
			return textBoxWidth("Alcance:", "0.00 bloques");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "Alcance:", preview && last < 0 ? "3.00 bloques" : v());
		}
	}

	public static final class Combo extends HudModule {
		static int count, target = -1;
		static long at;

		public Combo() {
			super("combo", "Contador de combo", "Golpes seguidos sin que te peguen.", Icon.SPARKLES, false, 0.006, 0.395, Category.HUD, Category.PVP);
		}

		@Override
		public void tick() {
			if (mc.player == null) return;
			if (mc.player.hurtTime > 0 || Util.getMillis() - at > 2500) count = 0;
		}

		private String v() {
			return count <= 1 ? "Sin combo" : count + " golpes";
		}

		@Override
		public int width() {
			return textBoxWidth("Combo:", "Sin combo");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "Combo:", preview && count <= 1 ? "4 golpes" : v());
		}
	}

	public static final class Speed extends HudModule {
		private double speed;

		public Speed() {
			super("speed", "Velocidad", "Bloques por segundo a los que te mueves.", Icon.SPEED, false, 0.006, 0.43, Category.HUD);
		}

		@Override
		public void tick() {
			if (mc.player == null) return;
			var p = mc.player;
			double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
			speed = Math.sqrt(dx * dx + dz * dz) * 20;
		}

		@Override
		public int width() {
			return textBoxWidth("Velocidad:", "00.00 b/s");
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "Velocidad:", String.format(Locale.ROOT, "%.2f b/s", speed));
		}
	}

	public static final class Arrows extends HudModule {
		public Arrows() {
			super("arrows", "Contador de flechas", "Flechas que llevas en el inventario.", Icon.CROSSHAIR, false, 0.006, 0.465, Category.HUD, Category.PVP);
		}

		private int count() {
			if (mc.player == null) return 0;
			int n = 0;
			var inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				if (s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)) n += s.getCount();
			}
			return n;
		}

		@Override
		public int width() {
			return 40;
		}

		@Override
		public int height() {
			return 20;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			if (background.on()) g.fill(0, 0, width(), height(), 0x6B000000);
			int n = preview && count() == 0 ? 64 : count();
			g.renderItem(new ItemStack(Items.ARROW), 2, 2);
			g.drawString(mc.font, String.valueOf(n), 20, 6, n == 0 ? 0xFFFF5555 : 0xFFFFFFFF, true);
		}
	}

	public static final class Server extends HudModule {
		public Server() {
			super("server", "Dirección del servidor", "Muestra a qué servidor estás conectado.", Icon.GLOBE, false, 0.006, 0.5, Category.HUD, Category.SERVER);
		}

		private String v() {
			if (mc.isLocalServer()) return "Un jugador";
			var d = mc.getCurrentServer();
			return d == null ? "—" : d.ip;
		}

		@Override
		public int width() {
			return textBoxWidth("", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "", v());
		}
	}

	public static final class Day extends HudModule {
		public Day() {
			super("day", "Contador de días", "Días que han pasado en el mundo.", Icon.SUN, false, 0.006, 0.535, Category.HUD);
		}

		private String v() {
			return mc.level == null ? "1" : String.valueOf(mc.level.getGameTime() / 24000L + 1);
		}

		@Override
		public int width() {
			return textBoxWidth("Día", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "Día", v());
		}
	}

	private PvpHud() {
	}
}
