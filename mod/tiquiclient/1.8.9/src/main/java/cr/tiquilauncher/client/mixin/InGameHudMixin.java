package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Core;
import cr.tiquilauncher.client.Modules;
import cr.tiquilauncher.client.mc.McGfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.Window;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HUD del cliente, mira propia y marcador. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	@Shadow
	protected abstract boolean showCrosshair();

	/** Mientras dibujamos la nuestra, showCrosshair responde lo que diría el juego. */
	private boolean tiqui$asking;

	@Inject(method = "showCrosshair", at = @At("HEAD"), cancellable = true)
	private void tiqui$hideCrosshair(CallbackInfoReturnable<Boolean> cir) {
		if (!tiqui$asking && Modules.CROSSHAIR.enabled()) cir.setReturnValue(false);
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void tiqui$hud(float tickDelta, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		McGfx g = new McGfx();
		if (Modules.CROSSHAIR.enabled() && mc.options.perspective == 0) {
			tiqui$asking = true;
			boolean show = showCrosshair();
			tiqui$asking = false;
			if (show) Modules.CROSSHAIR.render(g);
		}
		Core.renderHud(g);
	}

	@Inject(method = "renderScoreboardObjective", at = @At("HEAD"), cancellable = true)
	private void tiqui$hideScoreboard(ScoreboardObjective objective, Window window, CallbackInfo ci) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.hide.on()) ci.cancel();
	}

	@Redirect(method = "renderScoreboardObjective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Ljava/lang/String;III)I", ordinal = 1))
	private int tiqui$scoreNumbers(TextRenderer font, String text, int x, int y, int color) {
		if (Modules.SCOREBOARD.enabled() && Modules.SCOREBOARD.numbers.on()) return 0;
		return font.draw(text, x, y, color);
	}
}
