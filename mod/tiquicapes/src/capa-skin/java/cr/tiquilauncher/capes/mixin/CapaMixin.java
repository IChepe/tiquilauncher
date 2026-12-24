package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Juego;
import cr.tiquilauncher.capes.cosmetics.CapeService;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si el jugador eligió una capa de TiquiLauncher, se usa esa (también para la élitra). */
@Mixin(AbstractClientPlayer.class)
public abstract class CapaMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void tiquicapes$capa(CallbackInfoReturnable<PlayerSkin> cir) {
		Object cape = CapeService.capeFor(((AbstractClientPlayer) (Object) this).getUUID());
		PlayerSkin s = cir.getReturnValue();
		if (cape == null || s == null) return;
		ResourceLocation t = Juego.id(cape);
		cir.setReturnValue(new PlayerSkin(s.texture(), s.textureUrl(), t, t, s.model(), s.secure()));
	}
}
