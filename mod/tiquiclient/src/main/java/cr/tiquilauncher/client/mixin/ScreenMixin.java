package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuera del juego, las pantallas de Minecraft usan el mismo panorama que el inicio de TiquiClient en vez de tierra. */
@Mixin(Screen.class)
public class ScreenMixin {
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void tiqui$panorama(GuiGraphics g, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null || !ClientSettings.CUSTOM_TITLE.on()) return;
		TiquiScreen.PANORAMA.render(mc.getDeltaFrameTime(), 1f);
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x99000000);
		ci.cancel();
	}
}
