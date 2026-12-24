package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vista libre: las partículas miran hacia la cámara, no hacia el jugador. */
@Mixin(Camera.class)
public class CameraMixin {
	@Redirect(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;yaw:F"))
	private static float tiqui$yaw(PlayerEntity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.yaw : e.yaw;
	}

	@Redirect(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;pitch:F"))
	private static float tiqui$pitch(PlayerEntity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.pitch : e.pitch;
	}
}
