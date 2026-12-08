package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.WingsState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.UUID;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements WingsState {
	@Unique private UUID tiqui$uuid;
	@Unique private boolean tiqui$flying;
	@Unique private boolean tiqui$onGround = true;
	@Unique private float tiqui$vy;

	@Override public UUID tiqui$uuid() { return tiqui$uuid; }
	@Override public boolean tiqui$flying() { return tiqui$flying; }
	@Override public boolean tiqui$onGround() { return tiqui$onGround; }
	@Override public float tiqui$vy() { return tiqui$vy; }

	@Override
	public void tiqui$set(UUID uuid, boolean flying, boolean onGround, float vy) {
		this.tiqui$uuid = uuid;
		this.tiqui$flying = flying;
		this.tiqui$onGround = onGround;
		this.tiqui$vy = vy;
	}
}
