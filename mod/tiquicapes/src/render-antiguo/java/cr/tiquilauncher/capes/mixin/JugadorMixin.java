package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Alas;
import cr.tiquilauncher.capes.Mascota;
import cr.tiquilauncher.capes.Sombrero;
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
public abstract class JugadorMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private JugadorMixin() {
		super(null, null, 0);
	}

	@Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
	private void tiquicapes$capas(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
		addLayer(new Alas(this));
		addLayer(new Sombrero(this));
		addLayer(new Mascota(this));
	}
}
