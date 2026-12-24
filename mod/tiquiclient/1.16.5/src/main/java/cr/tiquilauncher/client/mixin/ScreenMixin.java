package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.mc.McGfx;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuera del juego, las pantallas de Minecraft usan el mismo panorama que el inicio de TiquiClient en vez de tierra. */
@Mixin(Screen.class)
public class ScreenMixin {
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void tiqui$panorama(int offset, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null || !ClientSettings.CUSTOM_TITLE.on()) return;
		McGfx g = new McGfx(new PoseStack());
		g.panorama(mc.getDeltaFrameTime());
		g.quads(new float[]{0, 0, g.width(), g.height()}, 1, 0x99000000);
		ci.cancel();
	}
}
