package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.mc.CosmeticHat;
import cr.tiquilauncher.client.mc.CosmeticPet;
import cr.tiquilauncher.client.mc.CosmeticWings;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega las alas, el sombrero y la mascota al dibujo de los jugadores. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private PlayerRendererMixin() {
		super(null, null, 0);
	}

	@Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
	private void tiqui$wings(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
		addLayer(new CosmeticWings(this));
		addLayer(new CosmeticHat(this));
		addLayer(new CosmeticPet(this));
	}
}
