package cr.tiquilauncher.capes;

import java.util.UUID;

/** Datos extra que las alas necesitan del jugador (se agregan a AvatarRenderState con un mixin). */
public interface WingsState {
	UUID tiqui$uuid();

	boolean tiqui$flying();

	boolean tiqui$onGround();

	float tiqui$vy();

	void tiqui$set(UUID uuid, boolean flying, boolean onGround, float vy);
}
