package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.client.cosmetics.HatMesh;
import cr.tiquilauncher.client.cosmetics.WingMesh;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dibuja el sombrero de TiquiLauncher en la cabeza del jugador (la forma la hace HatMesh). */
public final class CosmeticHat extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticHat(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState s, float yRot, float xRot) {
		WingsState ws = (WingsState) s;
		if (s.isInvisible || s.isSpectator || ws.tiqui$uuid() == null) return;
		// Con una cabeza o un bloque puesto no se ve; con casco va por encima.
		if (s.wornHeadType != null || !s.headItem.isEmpty()) return;
		HatMesh mesh = HatMesh.build(ws.tiqui$uuid(), !s.headEquipment.isEmpty());
		if (mesh == null) return;
		ps.pushPose();
		getParentModel().head.translateAndRotate(ps);
		collector.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(McGame.id(mesh.texture)), (at, vc) -> {
			for (HatMesh.Part part : mesh.parts) {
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
