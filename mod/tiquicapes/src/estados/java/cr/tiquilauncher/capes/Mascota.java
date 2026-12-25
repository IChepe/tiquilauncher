package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.PetMesh;
import cr.tiquilauncher.capes.cosmetics.WingMesh;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dibuja la mascota de TiquiLauncher en el hombro del jugador (la forma la hace PetMesh). */
public final class Mascota extends RenderLayer<AvatarRenderState, PlayerModel> {
	public Mascota(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState s, float yRot, float xRot) {
		EstadoJugador ws = (EstadoJugador) s;
		if (s.isInvisible || s.isSpectator || ws.tiquicapes$uuid() == null) return;
		WingMesh.Pose pose = new WingMesh.Pose();
		pose.crouching = s.isCrouching;
		pose.flying = ws.tiquicapes$flying();
		pose.gliding = s.isFallFlying;
		pose.onGround = ws.tiquicapes$onGround();
		pose.riding = s.isPassenger;
		pose.vy = ws.tiquicapes$vy();
		pose.walk = s.walkAnimationSpeed;
		for (PetMesh mesh : PetMesh.build(ws.tiquicapes$uuid(), pose)) {
			ps.pushPose();
			getParentModel().body.translateAndRotate(ps);
			collector.submitCustomGeometry(ps, V.tipo(Juego.id(mesh.texture)), (at, vc) -> {
				for (WingMesh.Part part : mesh.parts) {
					float[] v = part.v;
					for (int i = 0; i < part.n * WingMesh.STRIDE; i += WingMesh.STRIDE)
						vc.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], v[i + 4])
								.setOverlay(OverlayTexture.NO_OVERLAY).setLight(part.glow ? 0xF000F0 : light)
								.setNormal(at, v[i + 5], v[i + 6], v[i + 7]);
				}
			});
			ps.popPose();
		}
	}
}
