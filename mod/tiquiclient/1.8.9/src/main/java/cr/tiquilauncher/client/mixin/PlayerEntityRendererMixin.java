package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.mc.CosmeticHat;
import cr.tiquilauncher.client.mc.CosmeticPet;
import cr.tiquilauncher.client.mc.CosmeticWings;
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
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity> {
	private PlayerEntityRendererMixin() {
		super(null, null, 0);
	}

	@Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
	private void tiqui$wings(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
		addFeature(new CosmeticWings((PlayerEntityRenderer) (Object) this));
		addFeature(new CosmeticHat((PlayerEntityRenderer) (Object) this));
		addFeature(new CosmeticPet((PlayerEntityRenderer) (Object) this));
	}
}
