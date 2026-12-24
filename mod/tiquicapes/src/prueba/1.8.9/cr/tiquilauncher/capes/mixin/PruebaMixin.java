package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Prueba;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class PruebaMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void tiquicapes$prueba(CallbackInfo ci) {
		Prueba.empezar();
	}
}
