package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.HatMesh;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;

/** Dibuja el sombrero en la cabeza del jugador (la forma la hace HatMesh). */
public final class Sombrero extends RenderLayer<PlayerRenderState, PlayerModel> {
	public Sombrero(RenderLayerParent<PlayerRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack ps, MultiBufferSource buffers, int light, PlayerRenderState s, float yRot, float xRot) {
		EstadoJugador e = (EstadoJugador) s;
		if (s.isInvisible || s.isSpectator || e.tiquicapes$uuid() == null) return;
		// Con una cabeza o un bloque puesto no se ve; con casco va por encima.
		if (s.wornHeadType != null || !s.headItem.isEmpty()) return;
		HatMesh mesh = HatMesh.build(e.tiquicapes$uuid(), !s.headEquipment.isEmpty());
		if (mesh == null) return;
		ps.pushPose();
		getParentModel().head.translateAndRotate(ps);
		for (HatMesh.Part part : mesh.parts)
			V.quads(ps.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Juego.id(mesh.texture))), part.v, part.n, part.glow ? 0xF000F0 : light);
		ps.popPose();
	}
}
