package cr.tiquilauncher.client.mixin;

import cr.tiquilauncher.client.mc.WingsState;
import java.util.UUID;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements WingsState {
	@Unique
	private UUID tiqui$uuid;
	@Unique
	private boolean tiqui$flying, tiqui$onGround;
	@Unique
	private float tiqui$vy;

	@Override
	public UUID tiqui$uuid() {
		return tiqui$uuid;
	}

	@Override
	public boolean tiqui$flying() {
		return tiqui$flying;
	}

	@Override
	public boolean tiqui$onGround() {
		return tiqui$onGround;
	}

	@Override
	public float tiqui$vy() {
		return tiqui$vy;
	}

	@Override
	public void tiqui$set(UUID uuid, boolean flying, boolean onGround, float vy) {
		tiqui$uuid = uuid;
		tiqui$flying = flying;
		tiqui$onGround = onGround;
		tiqui$vy = vy;
	}
}
