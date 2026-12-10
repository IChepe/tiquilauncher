package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.module.Category;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Setting;
import cr.tiquilauncher.client.ui.Icon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Los widgets de HUD sencillos. */
public final class HudModules {

	public static final class Fps extends HudModule {
		public Fps() {
			super("fps", "Contador FPS", "Muestra los cuadros por segundo.", Icon.FPS, true, 0.006, 0.01, Category.HUD);
		}

		private String v() {
			return String.valueOf(mc.getFps());
		}

		@Override
		public int width() {
			return textBoxWidth("FPS:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "FPS:", v());
		}
	}

	public static final class Cps extends HudModule {
		final Setting.Bool showRight = add(new Setting.Bool("right", "Mostrar clic derecho", "Muestra también los clics derechos.", true));

		public Cps() {
			super("cps", "Contador CPS", "Clics por segundo.", Icon.CPS, true, 0.006, 0.045, Category.HUD, Category.PVP);
		}

		private String v() {
			return showRight.on() ? CpsTracker.left() + " | " + CpsTracker.right() : String.valueOf(CpsTracker.left());
		}

		@Override
		public int width() {
			return textBoxWidth("CPS:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "CPS:", v());
		}
	}

	public static final class Ping extends HudModule {
		public Ping() {
			super("ping", "Ping", "Latencia con el servidor.", Icon.PING, true, 0.006, 0.08, Category.HUD, Category.SERVER);
		}

		private String v() {
			if (mc.player == null || mc.getConnection() == null) return "— ms";
			var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info == null || mc.isLocalServer()) return "0 ms";
			return info.getLatency() + " ms";
		}

		@Override
		public int width() {
			return textBoxWidth("Ping:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "Ping:", v());
		}
	}

	public static final class Memory extends HudModule {
		public Memory() {
			super("memory", "Memoria", "RAM que está usando el juego.", Icon.MEMORY, false, 0.006, 0.115, Category.HUD);
		}

		private String v() {
			Runtime r = Runtime.getRuntime();
			long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
			return (used * 100 / Math.max(1, max)) + "% (" + used + " MB)";
		}

		@Override
		public int width() {
			return textBoxWidth("RAM:", v());
		}

		@Override
		public int height() {
			return 18;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			textBox(g, "RAM:", v());
		}
	}

	public static final class Clock extends HudModule {
		final Setting.Bool h24 = add(new Setting.Bool("24h", "Formato 24 horas", "13:00 en lugar de 1:00 p. m.", false));

		public Clock() {
			super("clock", "Reloj", "La hora de tu computadora.", Icon.CLOCK, false, 0.006, 0.15, Category.HUD);
		}

		private String v() {
			return LocalTime.now().format(DateTimeFormatter.ofPattern(h24.on() ? "HH:mm" : "h:mm a"));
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

	public static final class Coords extends HudModule {
		final Setting.Bool showDir = add(new Setting.Bool("direction", "Mostrar dirección", "Norte, Sur, Este u Oeste.", true));
		final Setting.Bool showBiome = add(new Setting.Bool("biome", "Mostrar bioma", "El bioma donde estás.", false));

		public Coords() {
			super("coords", "Coordenadas", "Tu posición X, Y, Z.", Icon.COORDS, true, 0.006, 0.26, Category.HUD);
		}

		private List<String[]> lines() {
			List<String[]> l = new ArrayList<>();
			var p = mc.player;
			if (p == null) {
				l.add(new String[]{"XYZ:", "128, 64, -340"});
				return l;
			}
			l.add(new String[]{"XYZ:", String.format("%d, %d, %d", p.getBlockX(), p.getBlockY(), p.getBlockZ())});
			if (showDir.on()) {
				Direction d = p.getDirection();
				String n = switch (d) {
					case NORTH -> "Norte (-Z)";
					case SOUTH -> "Sur (+Z)";
					case EAST -> "Este (+X)";
					default -> "Oeste (-X)";
				};
				l.add(new String[]{"Dir:", n});
			}
			if (showBiome.on() && mc.level != null) {
				var key = mc.level.getBiome(p.blockPosition()).unwrapKey();
				String b = key.map(k -> k.location().getPath().replace('_', ' ')).orElse("?");
				l.add(new String[]{"Bioma:", b});
			}
			return l;
		}

		@Override
		public int width() {
			int w = 0;
			for (String[] s : lines()) w = Math.max(w, textBoxWidth(s[0], s[1]));
			return w;
		}

		@Override
		public int height() {
			return 8 + 11 * lines().size();
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			if (background.on()) g.fill(0, 0, width(), height(), 0x6B000000);
			int y = 5;
			for (String[] s : lines()) {
				g.drawString(mc.font, s[0], 5, y, labelColor(), true);
				g.drawString(mc.font, s[1], 5 + mc.font.width(s[0]) + 3, y, 0xFFFFFFFF, true);
				y += 11;
			}
		}
	}

	public static final class Potions extends HudModule {
		public Potions() {
			super("potions", "Efectos de pociones", "Tus efectos activos y cuánto les queda.", Icon.POTION, false, 0.006, 0.4, Category.HUD);
		}

		private List<MobEffectInstance> effects() {
			List<MobEffectInstance> l = new ArrayList<>();
			if (mc.player != null) l.addAll(mc.player.getActiveEffects());
			return l;
		}

		@Override
		public int width() {
			int w = 90;
			for (var e : effects()) w = Math.max(w, 26 + mc.font.width(e.getEffect().getDisplayName()) + 12);
			return w;
		}

		@Override
		public int height() {
			int n = Math.max(effects().size(), 1);
			return 4 + n * 22;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			var list = effects();
			if (background.on()) g.fill(0, 0, width(), height(), 0x6B000000);
			if (list.isEmpty()) {
				g.drawString(mc.font, "Sin efectos", 5, 9, 0xFFAAAAAA, true);
				return;
			}
			int y = 4;
			var tex = mc.getMobEffectTextures();
			for (var e : list) {
				g.blit(4, y + 1, 0, 18, 18, tex.get(e.getEffect()));
				String name = e.getEffect().getDisplayName().getString();
				if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
				g.drawString(mc.font, name, 26, y + 1, labelColor(), true);
				g.drawString(mc.font, MobEffectUtil.formatDuration(e, 1.0f), 26, y + 11, 0xFFFFFFFF, true);
				y += 22;
			}
		}
	}

	public static final class Armor extends HudModule {
		final Setting.Choice mode = add(new Setting.Choice("durability", "Mostrar durabilidad", "Cómo mostrar lo que le queda a cada pieza.", 0, "Número", "Porcentaje", "Nada"));
		final Setting.Bool hand = add(new Setting.Bool("hand", "Mostrar ítem en mano", "Incluye lo que tienes en la mano.", true));

		public Armor() {
			super("armor", "Estado de armadura", "Tu armadura y su durabilidad.", Icon.ARMOR, true, 0.94, 0.72, Category.HUD);
		}

		private List<ItemStack> items(boolean preview) {
			List<ItemStack> l = new ArrayList<>();
			if (mc.player != null) {
				List<ItemStack> armor = new ArrayList<>();
				mc.player.getArmorSlots().forEach(armor::add);
				for (int i = armor.size() - 1; i >= 0; i--) if (!armor.get(i).isEmpty()) l.add(armor.get(i));
				if (hand.on() && !mc.player.getMainHandItem().isEmpty()) l.add(mc.player.getMainHandItem());
			}
			if (l.isEmpty() && preview) {
				l.add(new ItemStack(Items.DIAMOND_HELMET));
				l.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
				l.add(new ItemStack(Items.DIAMOND_LEGGINGS));
				l.add(new ItemStack(Items.DIAMOND_BOOTS));
			}
			return l;
		}

		private String dur(ItemStack s) {
			if (!s.isDamageableItem() || mode.get() == 2) return s.getCount() > 1 ? String.valueOf(s.getCount()) : "";
			int left = s.getMaxDamage() - s.getDamageValue();
			return mode.get() == 0 ? String.valueOf(left) : (left * 100 / s.getMaxDamage()) + "%";
		}

		@Override
		public int width() {
			int w = 20;
			for (ItemStack s : items(true)) w = Math.max(w, 22 + mc.font.width(dur(s)));
			return w + 4;
		}

		@Override
		public int height() {
			return Math.max(1, items(true).size()) * 18 + 2;
		}

		@Override
		public void render(GuiGraphics g, boolean preview) {
			var list = items(preview);
			if (background.on() && !list.isEmpty()) g.fill(0, 0, width(), height(), 0x6B000000);
			int y = 2;
			for (ItemStack s : list) {
				g.renderItem(s, 2, y);
				String d = dur(s);
				int col = 0xFFFFFFFF;
				if (s.isDamageableItem()) {
					float f = 1f - (float) s.getDamageValue() / s.getMaxDamage();
					col = f < 0.25f ? 0xFFFF5D5D : f < 0.6f ? 0xFFFFC45E : 0xFFFFFFFF;
				}
				g.drawString(mc.font, d, 21, y + 5, col, true);
				y += 18;
			}
		}
	}

	private HudModules() {
	}
}
