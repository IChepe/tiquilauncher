package cr.tiquilauncher.client.dev;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

import java.util.UUID;

public final class Dev extends DevRun implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		start();
	}

	@Override
	protected void createWorld(String name) {
		RegistryAccess.RegistryHolder r = RegistryAccess.builtin();
		Registry<DimensionType> dims = r.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
		Registry<Biome> biomes = r.registryOrThrow(Registry.BIOME_REGISTRY);
		WorldGenSettings gen = new WorldGenSettings(5, false, false, WorldGenSettings.withOverworld(dims,
				DimensionType.defaultDimensions(dims, biomes, r.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 5),
				new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(biomes))));
		Minecraft.getInstance().createLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
				new GameRules(), DataPackConfig.DEFAULT), r, gen);
	}

	@Override
	protected void command(String cmd) {
		Minecraft.getInstance().player.yRot = 0;
		Minecraft.getInstance().player.xRot = 0;
		Minecraft.getInstance().player.chat("/" + cmd);
	}

	@Override
	protected void fakePlayer(int n, UUID id, double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(id, "P" + (n + 1)));
		p.setId(900000 + n);
		p.setNoGravity(true);
		p.absMoveTo(x, y, z, 160, 0);
		p.setYBodyRot(160);
		p.setYHeadRot(160);
		p.yBodyRotO = p.yHeadRotO = 160;
		mc.level.addPlayer(p.getId(), p);
	}

	@Override
	protected void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), c -> {
		});
	}
}
