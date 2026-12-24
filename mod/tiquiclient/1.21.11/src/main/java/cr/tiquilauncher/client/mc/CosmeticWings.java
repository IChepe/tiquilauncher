package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.client.cosmetics.WingMesh;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;

/** Dibuja las alas de TiquiLauncher en la espalda del jugador (la forma la hace WingMesh). */
public final class CosmeticWings extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticWings(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState s, float yRot, float xRot) {
		WingsState ws = (WingsState) s;
		if (s.isInvisible || s.isSpectator || ws.tiqui$uuid() == null) return;
		// Con élitra puesta no se ven (la élitra ocupa la espalda).
		if (s.chestEquipment.has(DataComponents.GLIDER)) return;
		WingMesh.Pose pose = new WingMesh.Pose();
		pose.crouching = s.isCrouching;
		pose.flying = ws.tiqui$flying();
		pose.gliding = s.isFallFlying;
		pose.onGround = ws.tiqui$onGround();
		pose.riding = s.isPassenger;
		pose.vy = ws.tiqui$vy();
		pose.walk = s.walkAnimationSpeed;
		WingMesh mesh = WingMesh.build(ws.tiqui$uuid(), pose);
		if (mesh == null) return;
		ps.pushPose();
		getParentModel().body.translateAndRotate(ps);
		collector.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(McGame.id(mesh.texture)), (at, vc) -> {
			for (WingMesh.Part part : mesh.parts) {
				float[] v = part.v;
				for (int i = 0; i < part.n * WingMesh.STRIDE; i += WingMesh.STRIDE)
					vc.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], v[i + 4])
							.setOverlay(OverlayTexture.NO_OVERLAY).setLight(part.glow ? LightTexture.FULL_BRIGHT : light)
							.setNormal(at, v[i + 5], v[i + 6], v[i + 7]);
			}
		});
		ps.popPose();
	}
}
