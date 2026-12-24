package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clima despejado: en el cliente la lluvia y los truenos valen 0. */
@Mixin(Level.class)
public class LevelMixin {
	@Shadow
	@Final
	public boolean isClientSide;

	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void tiqui$rain(float pt, CallbackInfoReturnable<Float> cir) {
		if (isClientSide && Modules.WEATHER.enabled()) cir.setReturnValue(0f);
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void tiqui$thunder(float pt, CallbackInfoReturnable<Float> cir) {
		if (isClientSide && Modules.WEATHER.enabled()) cir.setReturnValue(0f);
	}
}
