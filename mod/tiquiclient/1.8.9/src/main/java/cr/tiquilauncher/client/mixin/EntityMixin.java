package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El movimiento del ratón: vista libre y sensibilidad con zoom. */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "increaseTransforms", at = @At("HEAD"), cancellable = true)
	private void tiqui$freelook(float yaw, float pitch, CallbackInfo ci) {
		if ((Object) this == MinecraftClient.getInstance().player && Modules.FREELOOK.active()) {
			Modules.FREELOOK.turn(yaw, -pitch); // en 1.8.9 el eje vertical viene al revés
			MinecraftClient.getInstance().worldRenderer.scheduleTerrainUpdate();
			ci.cancel();
		}
	}

	@ModifyVariable(method = "increaseTransforms", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float tiqui$zoomYaw(float v) {
		return (Object) this == MinecraftClient.getInstance().player ? (float) (v * Modules.ZOOM.mouseScale()) : v;
	}

	@ModifyVariable(method = "increaseTransforms", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float tiqui$zoomPitch(float v) {
		return (Object) this == MinecraftClient.getInstance().player ? (float) (v * Modules.ZOOM.mouseScale()) : v;
	}
}
