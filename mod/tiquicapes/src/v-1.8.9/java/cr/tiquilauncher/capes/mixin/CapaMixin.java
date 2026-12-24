package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.cosmetics.CapeService;
import cr.tiquilauncher.capes.Juego;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si el jugador eligió una capa de TiquiLauncher, se usa esa. (En estos mapeos getSkinId devuelve la capa.) */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class CapaMixin {
	@Inject(method = "getSkinId()Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
	private void tiquicapes$cape(CallbackInfoReturnable<Identifier> cir) {
		Object cape = CapeService.capeFor(((AbstractClientPlayerEntity) (Object) this).getUuid());
		if (cape != null) cir.setReturnValue(Juego.id(cape));
	}
}
