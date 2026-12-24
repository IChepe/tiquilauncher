package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vista libre: los nombres miran hacia la cámara, no hacia el jugador. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	@Redirect(method = "updateCamera(Lnet/minecraft/world/World;Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/client/option/GameOptions;F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;yaw:F"))
	private float tiqui$yaw(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.yaw : e.yaw;
	}

	@Redirect(method = "updateCamera(Lnet/minecraft/world/World;Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/client/option/GameOptions;F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevYaw:F"))
	private float tiqui$prevYaw(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.yaw : e.prevYaw;
	}

	@Redirect(method = "updateCamera(Lnet/minecraft/world/World;Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/client/option/GameOptions;F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;pitch:F"))
	private float tiqui$pitch(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.pitch : e.pitch;
	}

	@Redirect(method = "updateCamera(Lnet/minecraft/world/World;Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/client/option/GameOptions;F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevPitch:F"))
	private float tiqui$prevPitch(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.pitch : e.prevPitch;
	}
}
