package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.mc.McGfx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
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
	private void tiqui$crosshair(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
		if (!Modules.CROSSHAIR.enabled()) return;
		ci.cancel();
		Minecraft mc = Minecraft.getInstance();
		if (!mc.options.getCameraType().isFirstPerson() || mc.debugEntries.isOverlayVisible()) return;
		if (mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SPECTATOR) return;
		Modules.CROSSHAIR.render(new McGfx(g));
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void tiqui$hideScoreboard(GuiGraphics g, Objective objective, CallbackInfo ci) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.hide.on()) ci.cancel();
	}

	@Redirect(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 2))
	private void tiqui$scoreNumbers(GuiGraphics g, Font font, Component text, int x, int y, int color, boolean shadow) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.numbers.on()) return;
		g.drawString(font, text, x, y, color, shadow);
	}
}
