package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom, vista libre, golpes sin sacudida y brillo máximo. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void tiqui$zoom(float tickDelta, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		if (!useFovSetting) return;
		double f = Modules.ZOOM.factor();
		float fov = cir.getReturnValue();
		// Nunca devolver un FOV inválido.
		if (f > 1.0 && f < 1000.0 && fov > 0) cir.setReturnValue((float) (fov / f));
	}

	@Inject(method = "bobViewWhenHurt", at = @At("HEAD"), cancellable = true)
	private void tiqui$noHurtCam(float tickDelta, CallbackInfo ci) {
		if (Modules.NO_HURT_CAM.enabled()) ci.cancel();
	}

	@Redirect(method = "updateLightmap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameOptions;gamma:F"))
	private float tiqui$gamma(GameOptions options) {
		return Modules.FULLBRIGHT.enabled() ? 15f : options.gamma;
	}

	@Redirect(method = "transformCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;yaw:F"))
	private float tiqui$yaw(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.yaw : e.yaw;
	}

	@Redirect(method = "transformCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevYaw:F"))
	private float tiqui$prevYaw(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.yaw : e.prevYaw;
	}

	@Redirect(method = "transformCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;pitch:F"))
	private float tiqui$pitch(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.pitch : e.pitch;
	}

	@Redirect(method = "transformCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevPitch:F"))
	private float tiqui$prevPitch(Entity e) {
		return Modules.FREELOOK.active() ? Modules.FREELOOK.pitch : e.prevPitch;
	}
}
