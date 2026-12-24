package cr.tiquilauncher.client.mixin;

import com.mojang.authlib.GameProfile;
import cr.tiquilauncher.client.cosmetics.CapeService;
import cr.tiquilauncher.client.mc.McGame;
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
	private void tiqui$cape(CallbackInfoReturnable<PlayerSkin> cir) {
		Object cape = CapeService.capeFor(getProfile().id());
		PlayerSkin skin = cir.getReturnValue();
		if (cape == null || skin == null) return;
		ClientAsset.Texture t = McGame.asset(cape);
		cir.setReturnValue(new PlayerSkin(skin.body(), t, t, skin.model(), skin.secure()));
	}
}
