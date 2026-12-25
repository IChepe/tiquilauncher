package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.Mascota;
import cr.tiquilauncher.capes.Sombrero;
import cr.tiquilauncher.capes.Alas;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrega las alas, el sombrero y la mascota al dibujo de los jugadores. */
@Mixin(PlayerEntityRenderer.class)
public abstract class JugadorMixin extends LivingEntityRenderer<AbstractClientPlayerEntity> {
	private JugadorMixin() {
		super(null, null, 0);
	}

	@Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
	private void tiquicapes$wings(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
		addFeature(new Alas((PlayerEntityRenderer) (Object) this));
		addFeature(new Sombrero((PlayerEntityRenderer) (Object) this));
		addFeature(new Mascota((PlayerEntityRenderer) (Object) this));
	}
}
