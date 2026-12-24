package cr.tiquilauncher.capes.mixin;

import cr.tiquilauncher.capes.EstadoJugador;
import java.util.UUID;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class EstadoMixin implements EstadoJugador {
	@Unique
	private UUID tiquicapes$uuid;
	@Unique
	private boolean tiquicapes$flying, tiquicapes$onGround;
	@Unique
	private float tiquicapes$vy;

	@Override
	public UUID tiquicapes$uuid() {
		return tiquicapes$uuid;
	}

	@Override
	public boolean tiquicapes$flying() {
		return tiquicapes$flying;
	}

	@Override
	public boolean tiquicapes$onGround() {
		return tiquicapes$onGround;
	}

	@Override
	public float tiquicapes$vy() {
		return tiquicapes$vy;
	}

	@Override
	public void tiquicapes$set(UUID uuid, boolean flying, boolean onGround, float vy) {
		tiquicapes$uuid = uuid;
		tiquicapes$flying = flying;
		tiquicapes$onGround = onGround;
		tiquicapes$vy = vy;
	}
}
