package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.mc.HostScreen;
import cr.tiquilauncher.client.screen.TiquiTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Cambia el menú principal de Minecraft por el de TiquiClient. Cubre los dos caminos:
 * setScreen(new TitleScreen()) y setScreen(null) sin mundo (Minecraft crea el menú dentro del método).
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Shadow
	public ClientLevel level;

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen tiqui$title(Screen screen) {
		if (!ClientSettings.CUSTOM_TITLE.on()) return screen;
		if (screen == null && level == null) return HostScreen.of(new TiquiTitleScreen());
		if (screen != null && screen.getClass() == TitleScreen.class) return HostScreen.of(new TiquiTitleScreen());
		return screen;
	}
}
