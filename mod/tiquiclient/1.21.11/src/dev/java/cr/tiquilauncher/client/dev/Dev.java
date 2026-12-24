package cr.tiquilauncher.client.dev;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.UUID;

public final class Dev extends DevRun implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		start();
	}

	@Override
	protected void createWorld(String name) {
		Minecraft mc = Minecraft.getInstance();
		mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
				new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT), new WorldOptions(5, false, false),
				WorldPresets::createFlatWorldDimensions, mc.screen);
	}

	@Override
	protected void command(String cmd) {
		Minecraft.getInstance().player.setYRot(0);
		Minecraft.getInstance().player.setXRot(0);
		Minecraft.getInstance().player.connection.sendCommand(cmd);
	}

	@Override
	protected void fakePlayer(int n, UUID id, double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(id, "P" + (n + 1)));
		p.setId(900000 + n);
		p.setNoGravity(true);
		p.snapTo(x, y, z, 160, 0);
		p.setYBodyRot(160);
		p.setYHeadRot(160);
		p.yBodyRotO = p.yHeadRotO = 160;
		mc.level.addEntity(p);
	}

	@Override
	protected void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), 1, c -> {
		});
	}
}
