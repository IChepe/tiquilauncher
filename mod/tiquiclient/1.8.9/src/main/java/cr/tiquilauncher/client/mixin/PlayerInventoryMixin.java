package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La rueda del ratón cambia el zoom mientras está activo. */
@Mixin(PlayerInventory.class)
public class PlayerInventoryMixin {
	@Shadow
	public PlayerEntity player;

	@Inject(method = "scrollInHotbar", at = @At("HEAD"), cancellable = true)
	private void tiqui$zoomScroll(int amount, CallbackInfo ci) {
		if (player == MinecraftClient.getInstance().player && Modules.ZOOM.active() && Modules.ZOOM.scroll.on() && amount != 0) {
			Modules.ZOOM.onScroll(amount > 0 ? 1 : -1);
			ci.cancel();
		}
	}
}
