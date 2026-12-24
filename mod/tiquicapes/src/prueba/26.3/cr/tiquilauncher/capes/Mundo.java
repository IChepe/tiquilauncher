package cr.tiquilauncher.capes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

final class Mundo {
	private static final Minecraft mc = Minecraft.getInstance();

	static boolean enMenu() {
		return mc.gui.screen() != null && mc.gui.overlay() == null;
	}

	static void crear(String name) {
		mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
				WorldDataConfiguration.DEFAULT), new WorldOptions(5, false, false),
				r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
	}

	static void mirar() {
		mc.player.setYRot(0); mc.player.setXRot(0);
	}

	static RemotePlayer nuevo(com.mojang.authlib.GameProfile g) {
		return new RemotePlayer(mc.level, g);
	}

	static void poner(RemotePlayer p, double x, double y, double z) {
		p.snapTo(x, y, z, 160, 0);
	}

	static void agregar(RemotePlayer p) {
		mc.level.addEntity(p);
	}

	static void captura(String f) {
		Screenshot.grab(mc.gameDirectory, f, mc.gameRenderer.mainRenderTarget(), 1, c -> {
		});
	}

	private Mundo() {
	}
}
