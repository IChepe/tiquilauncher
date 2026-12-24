package cr.tiquilauncher.capes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

final class Mundo {
	private static final Minecraft mc = Minecraft.getInstance();

	static boolean enMenu() {
		return mc.screen != null && mc.getOverlay() == null;
	}

	static void crear(String name) {
		RegistryAccess.RegistryHolder r = RegistryAccess.builtin();
		Registry<DimensionType> dims = r.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
		Registry<Biome> biomes = r.registryOrThrow(Registry.BIOME_REGISTRY);
		mc.createLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), DataPackConfig.DEFAULT), r,
				new WorldGenSettings(5, false, false, WorldGenSettings.withOverworld(dims, DimensionType.defaultDimensions(dims, biomes,
						r.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 5), new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(biomes)))));
	}

	static void mirar() {
		mc.player.yRot = 0; mc.player.xRot = 0;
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
		Screenshot.grab(mc.gameDirectory, f, mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), c -> {
		});
	}

	private Mundo() {
	}
}
