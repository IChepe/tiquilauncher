package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Mascota;
import cr.tiquilauncher.capes.Sombrero;
import cr.tiquilauncher.capes.Alas;
import cr.tiquilauncher.capes.EstadoJugador;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega las alas, el sombrero y la mascota al dibujo de los jugadores y les pasa lo que necesitan saber de cada uno. */
@Mixin(AvatarRenderer.class)
public abstract class JugadorMixin {
	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("TAIL"))
	private void tiquicapes$wings(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		((CapasAccessor) this).tiquicapes$addLayer(new Alas((AvatarRenderer) (Object) this));
		((CapasAccessor) this).tiquicapes$addLayer(new Sombrero((AvatarRenderer) (Object) this));
		((CapasAccessor) this).tiquicapes$addLayer(new Mascota((AvatarRenderer) (Object) this));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void tiquicapes$state(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		boolean flying = entity instanceof Player p && p.getAbilities().flying;
		((EstadoJugador) state).tiquicapes$set(entity.getUUID(), flying, entity.onGround(), (float) entity.getDeltaMovement().y);
	}
}
