package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fullbright: al calcular la luz, el gamma vale 15 (sin tocar el valor guardado en options.txt). */
@Mixin(LightTexture.class)
public class LightTextureMixin {
	@Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
	private Object tiqui$gamma(OptionInstance<?> option) {
		if (Modules.FULLBRIGHT.enabled() && option == Minecraft.getInstance().options.gamma()) return 15.0;
		return option.get();
	}
}
