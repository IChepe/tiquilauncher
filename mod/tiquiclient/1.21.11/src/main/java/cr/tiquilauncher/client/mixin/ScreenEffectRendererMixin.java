package cr.tiquilauncher.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.client.Modules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuego bajo: baja la capa de fuego que se dibuja sobre la pantalla. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void tiqui$fireDown(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.pushPose();
		if (Modules.LOW_FIRE.enabled()) pose.translate(0, -Modules.LOW_FIRE.height.get() / 100.0, 0);
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void tiqui$fireRestore(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.popPose();
	}
}
