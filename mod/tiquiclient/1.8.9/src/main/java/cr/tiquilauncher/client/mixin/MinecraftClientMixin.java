package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.Config;
import cr.tiquilauncher.client.Core;
import cr.tiquilauncher.client.TiquiClient;
import cr.tiquilauncher.client.mc.HostScreen;
import cr.tiquilauncher.client.screen.TiquiTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ticks, tecla del menú y menú principal. */
@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
	@Shadow
	public ClientWorld world;

	@Inject(method = "tick", at = @At("HEAD"))
	private void tiqui$preTick(CallbackInfo ci) {
		Core.preTick();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void tiqui$tick(CallbackInfo ci) {
		Core.tick();
		while (TiquiClient.MENU.wasPressed()) Core.openMenu();
	}

	@Inject(method = "stop", at = @At("HEAD"))
	private void tiqui$save(CallbackInfo ci) {
		Config.save();
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen tiqui$title(Screen screen) {
		if (!ClientSettings.CUSTOM_TITLE.on()) return screen;
		if (screen == null && world == null) return HostScreen.of(new TiquiTitleScreen());
		if (screen != null && screen.getClass() == TitleScreen.class) return HostScreen.of(new TiquiTitleScreen());
		return screen;
	}
}
