package cr.tiquilauncher.client.mc;

import java.util.UUID;

/** Datos del jugador que necesitan las alas (se agregan a AvatarRenderState con un mixin). */
public interface WingsState {
	UUID tiqui$uuid();

	boolean tiqui$flying();

	boolean tiqui$onGround();

	float tiqui$vy();

	void tiqui$set(UUID uuid, boolean flying, boolean onGround, float vy);
}
