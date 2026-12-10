package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.modules.CpsTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onPress", at = @At("HEAD"))
	private void tiqui$cps(long window, int button, int action, int mods, CallbackInfo ci) {
		if (action == GLFW.GLFW_PRESS && Minecraft.getInstance().screen == null) CpsTracker.click(button);
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void tiqui$zoomScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		if (Minecraft.getInstance().screen == null && Modules.ZOOM.active() && Modules.ZOOM.scroll.on() && yOffset != 0) {
			Modules.ZOOM.onScroll(yOffset);
			ci.cancel();
		}
	}
}
