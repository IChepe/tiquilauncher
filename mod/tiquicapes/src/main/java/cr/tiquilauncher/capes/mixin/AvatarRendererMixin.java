package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.WingsLayer;
import cr.tiquilauncher.capes.WingsState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega la capa de las alas al dibujo del jugador y le pasa lo que necesita saber de él. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("TAIL"))
	private void tiquicapes$addWings(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		AvatarRenderer self = (AvatarRenderer) (Object) this;
		((LivingEntityRendererAccessor) (Object) this).tiquicapes$addLayer(new WingsLayer(self));
	}

	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL")
	)
	private void tiquicapes$wingsState(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		boolean flying = entity instanceof Player p && p.getAbilities().flying;
		((WingsState) state).tiqui$set(entity.getUUID(), flying, entity.onGround(), (float) entity.getDeltaMovement().y);
	}
}
