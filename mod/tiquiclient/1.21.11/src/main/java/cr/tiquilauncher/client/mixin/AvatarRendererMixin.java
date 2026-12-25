package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.mc.CosmeticHat;
import cr.tiquilauncher.client.mc.CosmeticPet;
import cr.tiquilauncher.client.mc.CosmeticWings;
import cr.tiquilauncher.client.mc.WingsState;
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
public abstract class AvatarRendererMixin {
	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("TAIL"))
	private void tiqui$wings(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		((LivingEntityRendererAccessor) this).tiqui$addLayer(new CosmeticWings((AvatarRenderer) (Object) this));
		((LivingEntityRendererAccessor) this).tiqui$addLayer(new CosmeticHat((AvatarRenderer) (Object) this));
		((LivingEntityRendererAccessor) this).tiqui$addLayer(new CosmeticPet((AvatarRenderer) (Object) this));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void tiqui$state(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		boolean flying = entity instanceof Player p && p.getAbilities().flying;
		((WingsState) state).tiqui$set(entity.getUUID(), flying, entity.onGround(), (float) entity.getDeltaMovement().y);
	}
}
