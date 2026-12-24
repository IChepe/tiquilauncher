package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	private float yRot;

	@Shadow
	private float xRot;

	@Redirect(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0))
	private void tiqui$freelook(Camera self, float y, float x) {
		if (Modules.FREELOOK.active()) setRotation(Modules.FREELOOK.yaw, Modules.FREELOOK.pitch);
		else setRotation(y, x);
	}
}
