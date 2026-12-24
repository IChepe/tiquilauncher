package cr.tiquilauncher.client.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import cr.tiquilauncher.client.Modules;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuego bajo. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
	@Inject(method = "renderFireOverlay", at = @At("HEAD"))
	private void tiqui$fireDown(float tickDelta, CallbackInfo ci) {
		GlStateManager.pushMatrix();
		if (Modules.LOW_FIRE.enabled()) GlStateManager.translate(0.0, -Modules.LOW_FIRE.height.get() / 100.0, 0.0);
	}

	@Inject(method = "renderFireOverlay", at = @At("RETURN"))
	private void tiqui$fireRestore(float tickDelta, CallbackInfo ci) {
		GlStateManager.popMatrix();
	}
}
