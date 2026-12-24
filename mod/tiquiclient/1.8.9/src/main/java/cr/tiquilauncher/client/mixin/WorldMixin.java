package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.world.World;
import net.minecraft.world.level.LevelProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hora y clima elegidos: solo cambian lo que se ve en el cliente. */
@Mixin(World.class)
public class WorldMixin {
	@Shadow
	@org.spongepowered.asm.mixin.Final
	public boolean isClient;

	@Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
	private void tiqui$rain(float offset, CallbackInfoReturnable<Float> cir) {
		if (isClient && Modules.WEATHER.enabled()) cir.setReturnValue(0f);
	}

	@Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
	private void tiqui$thunder(float offset, CallbackInfoReturnable<Float> cir) {
		if (isClient && Modules.WEATHER.enabled()) cir.setReturnValue(0f);
	}

	@Redirect(method = {"getSkyAngle", "getMoonPhase", "getMoonSize"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelProperties;getTimeOfDay()J"))
	private long tiqui$time(LevelProperties p) {
		return isClient && Modules.TIME.enabled() ? Modules.TIME.time.get().longValue() : p.getTimeOfDay();
	}
}
