package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Alas;
import cr.tiquilauncher.capes.EstadoJugador;
import cr.tiquilauncher.capes.Mascota;
import cr.tiquilauncher.capes.Sombrero;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega las alas, el sombrero y la mascota al dibujo de los jugadores y les pasa lo que necesitan saber de cada uno. */
@Mixin(PlayerRenderer.class)
public abstract class JugadorMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void tiquicapes$capas(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		((CapasAccessor) this).tiquicapes$addLayer(new Alas((PlayerRenderer) (Object) this));
		((CapasAccessor) this).tiquicapes$addLayer(new Sombrero((PlayerRenderer) (Object) this));
		((CapasAccessor) this).tiquicapes$addLayer(new Mascota((PlayerRenderer) (Object) this));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V", at = @At("TAIL"))
	private void tiquicapes$state(AbstractClientPlayer p, PlayerRenderState state, float partialTick, CallbackInfo ci) {
		((EstadoJugador) state).tiquicapes$set(p.getUUID(), p.getAbilities().flying, p.onGround(), (float) p.getDeltaMovement().y);
	}
}
