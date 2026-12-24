package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fullbright: al calcular la luz, el gamma vale 15 (sin tocar el valor guardado en options.txt). */
@Mixin(LightTexture.class)
public class LightTextureMixin {
	@Redirect(method = "updateLightTexture", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;gamma:D"))
	private double tiqui$gamma(Options options) {
		return Modules.FULLBRIGHT.enabled() ? 15.0 : options.gamma;
	}
}
