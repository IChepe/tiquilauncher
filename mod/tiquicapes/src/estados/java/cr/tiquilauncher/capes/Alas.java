package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.WingMesh;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;

/** Dibuja las alas de TiquiLauncher en la espalda del jugador (la forma la hace WingMesh). */
public final class Alas extends RenderLayer<AvatarRenderState, PlayerModel> {
	public Alas(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState s, float yRot, float xRot) {
		EstadoJugador ws = (EstadoJugador) s;
		if (s.isInvisible || s.isSpectator || ws.tiquicapes$uuid() == null) return;
		// Con élitra puesta no se ven (la élitra ocupa la espalda).
		if (s.chestEquipment.has(DataComponents.GLIDER)) return;
		WingMesh.Pose pose = new WingMesh.Pose();
		pose.crouching = s.isCrouching;
		pose.flying = ws.tiquicapes$flying();
		pose.gliding = s.isFallFlying;
		pose.onGround = ws.tiquicapes$onGround();
		pose.riding = s.isPassenger;
		pose.vy = ws.tiquicapes$vy();
		pose.walk = s.walkAnimationSpeed;
		WingMesh mesh = WingMesh.build(ws.tiquicapes$uuid(), pose);
		if (mesh == null) return;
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
