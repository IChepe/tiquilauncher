package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Prueba;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class PruebaMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void tiquicapes$prueba(CallbackInfo ci) {
		Prueba.empezar();
	}
}
