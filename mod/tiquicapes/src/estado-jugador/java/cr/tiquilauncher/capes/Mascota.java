package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.PetMesh;
import cr.tiquilauncher.capes.cosmetics.WingMesh;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;

/** Dibuja la mascota de TiquiLauncher en el hombro del jugador (la forma la hace PetMesh). */
public final class Mascota extends RenderLayer<PlayerRenderState, PlayerModel> {
	public Mascota(RenderLayerParent<PlayerRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack ps, MultiBufferSource buffers, int light, PlayerRenderState s, float yRot, float xRot) {
		EstadoJugador e = (EstadoJugador) s;
		if (s.isInvisible || s.isSpectator || e.tiquicapes$uuid() == null) return;
		WingMesh.Pose pose = new WingMesh.Pose();
		pose.crouching = s.isCrouching;
		pose.flying = e.tiquicapes$flying();
		pose.gliding = s.isFallFlying;
		pose.onGround = e.tiquicapes$onGround();
		pose.riding = s.isPassenger;
		pose.vy = e.tiquicapes$vy();
		pose.walk = s.walkAnimationSpeed;
		for (PetMesh mesh : PetMesh.build(e.tiquicapes$uuid(), pose)) {
			ps.pushPose();
			getParentModel().body.translateAndRotate(ps);
			for (WingMesh.Part part : mesh.parts)
				V.quads(ps.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Juego.id(mesh.texture))), part.v, part.n, part.glow ? 0xF000F0 : light);
			ps.popPose();
		}
	}
}
