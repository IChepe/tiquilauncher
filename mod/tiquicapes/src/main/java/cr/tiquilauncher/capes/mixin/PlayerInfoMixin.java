package cr.tiquilauncher.capes.mixin;

import com.mojang.authlib.GameProfile;
import cr.tiquilauncher.capes.CapeService;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si el jugador eligió una capa de TiquiLauncher, se usa esa (también para la élitra). */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
	@Shadow
	public abstract GameProfile getProfile();

	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void tiquicapes$useCape(CallbackInfoReturnable<PlayerSkin> cir) {
		ClientAsset.Texture cape = CapeService.capeFor(getProfile().id());
		if (cape == null) return;
		PlayerSkin skin = cir.getReturnValue();
		if (skin == null) return;
		cir.setReturnValue(new PlayerSkin(skin.body(), cape, cape, skin.model(), skin.secure()));
	}
}
