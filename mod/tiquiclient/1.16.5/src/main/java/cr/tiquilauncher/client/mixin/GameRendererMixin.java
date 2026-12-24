package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.mojang.blaze3d.vertex.PoseStack;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void tiqui$zoom(Camera camera, float partialTicks, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
		if (!useFovSetting) return;
		double f = Modules.ZOOM.factor();
		double fov = cir.getReturnValue();
		// Nunca devolver un FOV inválido: la cámara del juego se rompe (y Minecraft se congela).
		if (f != 1.0 && !Double.isNaN(f) && !Double.isInfinite(f) && f >= 1.0 && fov > 0) cir.setReturnValue(fov / f);
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void tiqui$noHurtCam(PoseStack pose, float pt, CallbackInfo ci) {
		if (Modules.NO_HURT_CAM.enabled()) ci.cancel();
	}
}
