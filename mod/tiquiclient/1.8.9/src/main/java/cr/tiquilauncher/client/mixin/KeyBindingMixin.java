package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.modules.CpsTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cuenta los clics (los botones del ratón son códigos desde -100). */
@Mixin(KeyBinding.class)
public class KeyBindingMixin {
	@Inject(method = "onKeyPressed", at = @At("HEAD"))
	private static void tiqui$cps(int code, CallbackInfo ci) {
		if (code < 0 && MinecraftClient.getInstance().currentScreen == null) CpsTracker.click(code + 100);
	}
}
