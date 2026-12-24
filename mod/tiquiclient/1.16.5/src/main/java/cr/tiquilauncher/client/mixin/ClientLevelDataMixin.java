package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cambiar hora: solo afecta lo que ves tú. */
@Mixin(ClientLevel.ClientLevelData.class)
public class ClientLevelDataMixin {
	@Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
	private void tiqui$time(CallbackInfoReturnable<Long> cir) {
		if (Modules.TIME.enabled()) cir.setReturnValue(Modules.TIME.time.get().longValue());
	}
}
