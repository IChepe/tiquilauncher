package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El ratón gira al jugador con Entity.turn: Freelook lo desvía a la cámara y Zoom lo frena. */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void tiqui$freelook(double yRot, double xRot, CallbackInfo ci) {
		if ((Object) this == Minecraft.getInstance().player && Modules.FREELOOK.active()) {
			Modules.FREELOOK.turn(yRot, xRot);
			ci.cancel();
		}
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double tiqui$zoomYaw(double v) {
		return (Object) this == Minecraft.getInstance().player ? v * Modules.ZOOM.mouseScale() : v;
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double tiqui$zoomPitch(double v) {
		return (Object) this == Minecraft.getInstance().player ? v * Modules.ZOOM.mouseScale() : v;
	}
}
