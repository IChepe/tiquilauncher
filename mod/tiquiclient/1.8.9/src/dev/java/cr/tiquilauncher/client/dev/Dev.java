package cr.tiquilauncher.client.dev;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.entity.player.OtherClientPlayerEntity;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;

import java.util.UUID;

public final class Dev extends DevRun implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		start();
	}

	@Override
	protected void createWorld(String name) {
		MinecraftClient.getInstance().startIntegratedServer(name, name, new LevelInfo(5, LevelInfo.GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT).enableCommands());
	}

	@Override
	protected void command(String cmd) {
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.player.yaw = mc.player.prevYaw = 0;
		mc.player.pitch = mc.player.prevPitch = 0;
		mc.player.sendChatMessage("/" + cmd.replace("noon", "6000"));
	}

	@Override
	protected void fakePlayer(int n, UUID id, double x, double y, double z) {
		MinecraftClient mc = MinecraftClient.getInstance();
		OtherClientPlayerEntity p = new OtherClientPlayerEntity(mc.world, new GameProfile(id, "P" + (n + 1)));
		p.refreshPositionAndAngles(x, y, z, 160, 0);
		p.bodyYaw = p.prevBodyYaw = p.headYaw = p.prevHeadYaw = 160;
		mc.world.addEntity(900000 + n, p);
	}

	@Override
	protected void shot(String name) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ScreenshotUtils.saveScreenshot(mc.runDirectory, name + ".png", mc.width, mc.height, mc.getFramebuffer());
	}
}
