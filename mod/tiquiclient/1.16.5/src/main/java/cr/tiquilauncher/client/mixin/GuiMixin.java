package cr.tiquilauncher.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.mc.McGfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void tiqui$crosshair(PoseStack g, CallbackInfo ci) {
		if (!Modules.CROSSHAIR.enabled()) return;
		ci.cancel();
		Minecraft mc = Minecraft.getInstance();
		if (!mc.options.getCameraType().isFirstPerson() || mc.options.renderDebug) return;
		if (mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SPECTATOR) return;
		Modules.CROSSHAIR.render(new McGfx(g));
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void tiqui$hideScoreboard(PoseStack g, Objective objective, CallbackInfo ci) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.hide.on()) ci.cancel();
	}

	@Redirect(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Font;draw(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/lang/String;FFI)I"))
	private int tiqui$scoreNumbers(Font font, PoseStack g, String text, float x, float y, int color) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.numbers.on()) return 0;
		return font.draw(g, text, x, y, color);
	}
}
