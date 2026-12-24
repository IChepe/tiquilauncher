package cr.tiquilauncher.capes;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.entity.player.OtherClientPlayerEntity;

import java.util.UUID;

final class PruebaJuego {
	private static final MinecraftClient mc = MinecraftClient.getInstance();

	static void ejecutar(Runnable r) {
		mc.submit(r);
	}

	static boolean enMenu() {
		return mc.currentScreen != null;
	}

	static boolean enMundo() {
		return mc.player != null && mc.world != null;
	}

	static UUID yo() {
		return mc.player.getUuid();
	}

	static void camara(int n) {
		mc.player.yaw = mc.player.prevYaw = mc.player.pitch = mc.player.prevPitch = 0;
		mc.options.perspective = n;
	}

	static void jugador(int n, UUID id, double x, double y, double z) {
		OtherClientPlayerEntity p = new OtherClientPlayerEntity(mc.world, new GameProfile(id, "P" + (n + 1)));
		p.refreshPositionAndAngles(mc.player.x + x, mc.player.y + y, mc.player.z + z, 160, 0);
		p.bodyYaw = p.prevBodyYaw = p.headYaw = p.prevHeadYaw = 160;
		mc.world.addEntity(900000 + n, p);
	}

	static void captura(String nombre) {
		ScreenshotUtils.saveScreenshot(mc.runDirectory, nombre + ".png", mc.width, mc.height, mc.getFramebuffer());
	}

	static void salir() {
		mc.scheduleStop();
	}

	private PruebaJuego() {
	}
}
