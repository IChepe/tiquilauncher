package cr.tiquilauncher.capes;

import java.util.UUID;

/** Datos del jugador que necesitan las alas (se agregan a AvatarRenderState con un mixin). */
public interface EstadoJugador {
	UUID tiquicapes$uuid();

	boolean tiquicapes$flying();

	boolean tiquicapes$onGround();

	float tiquicapes$vy();

	void tiquicapes$set(UUID uuid, boolean flying, boolean onGround, float vy);
}
