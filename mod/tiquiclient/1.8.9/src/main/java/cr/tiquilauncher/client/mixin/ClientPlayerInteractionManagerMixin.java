package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.modules.PvpHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avisa de cada golpe (combo y alcance). */
@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
	@Inject(method = "attackEntity", at = @At("HEAD"))
	private void tiqui$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
		Vec3d eye = new Vec3d(player.x, player.y + player.getEyeHeight(), player.z);
		BlockHitResult r = MinecraftClient.getInstance().result;
		Vec3d at = r != null && r.entity == target && r.pos != null ? r.pos : new Vec3d(target.x, target.y + target.height / 2, target.z);
		PvpHud.onAttack(target.getEntityId(), eye.distanceTo(at), target instanceof LivingEntity);
	}
}
