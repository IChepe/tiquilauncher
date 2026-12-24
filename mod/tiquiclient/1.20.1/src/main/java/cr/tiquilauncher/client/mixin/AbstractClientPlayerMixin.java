package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.cosmetics.CapeService;
import cr.tiquilauncher.client.mc.McGame;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si el jugador eligió una capa de TiquiLauncher, se usa esa (también para la élitra). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = {"getCloakTextureLocation", "getElytraTextureLocation"}, at = @At("HEAD"), cancellable = true)
	private void tiqui$cape(CallbackInfoReturnable<ResourceLocation> cir) {
		Object cape = CapeService.capeFor(((AbstractClientPlayer) (Object) this).getUUID());
		if (cape != null) cir.setReturnValue(McGame.id(cape));
	}
}
