package cr.tiquilauncher.capes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

final class Mundo {
	private static final Minecraft mc = Minecraft.getInstance();

	static boolean enMenu() {
		return mc.screen != null && mc.getOverlay() == null;
	}

	static void crear(String name) {
		mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
				new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(5, false, false),
				r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
	}

	static void mirar() {
		mc.player.setYRot(0); mc.player.setXRot(0);
	}

	static RemotePlayer nuevo(com.mojang.authlib.GameProfile g) {
		return new RemotePlayer(mc.level, g);
	}

	static void poner(RemotePlayer p, double x, double y, double z) {
		p.absMoveTo(x, y, z, 160, 0);
	}

	static void agregar(RemotePlayer p) {
		mc.level.addPlayer(p.getId(), p);
	}

	static void captura(String f) {
		Screenshot.grab(mc.gameDirectory, f, mc.getMainRenderTarget(), c -> {
		});
	}

	private Mundo() {
	}
}
