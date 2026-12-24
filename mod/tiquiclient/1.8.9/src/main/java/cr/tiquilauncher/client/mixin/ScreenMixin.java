package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.mc.McGfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuera de un mundo, las pantallas de Minecraft usan el panorama en lugar de la tierra. */
@Mixin(Screen.class)
public class ScreenMixin {
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void tiqui$panorama(int offset, CallbackInfo ci) {
		if (MinecraftClient.getInstance().world != null || !ClientSettings.CUSTOM_TITLE.on()) return;
		McGfx g = new McGfx();
		g.panorama(0);
		g.quads(new float[]{0, 0, g.width(), g.height()}, 1, 0x99000000);
		ci.cancel();
	}
}
