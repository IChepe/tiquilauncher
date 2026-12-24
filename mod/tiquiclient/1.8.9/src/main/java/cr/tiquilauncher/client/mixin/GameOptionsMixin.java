package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.TiquiClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.apache.commons.lang3.ArrayUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega la tecla del menú a los controles antes de leer options.txt. */
@Mixin(GameOptions.class)
public class GameOptionsMixin {
	@Shadow
	public KeyBinding[] allKeys;

	@Inject(method = "load", at = @At("HEAD"))
	private void tiqui$keys(CallbackInfo ci) {
		if (!ArrayUtils.contains(allKeys, TiquiClient.MENU)) allKeys = ArrayUtils.add(allKeys, TiquiClient.MENU);
	}
}
