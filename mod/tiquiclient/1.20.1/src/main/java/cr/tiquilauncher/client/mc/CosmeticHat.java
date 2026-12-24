package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cr.tiquilauncher.client.cosmetics.HatMesh;
import cr.tiquilauncher.client.cosmetics.WingMesh;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Dibuja el sombrero de TiquiLauncher en la cabeza del jugador (la forma la hace HatMesh). */
public final class CosmeticHat extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	public CosmeticHat(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbAmount,
	                   float partialTick, float age, float headYaw, float headPitch) {
		if (p.isInvisible() || p.isSpectator()) return;
		// Con una cabeza o un bloque puesto no se ve; con casco va por encima.
		ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
		boolean helmet = head.getItem() instanceof ArmorItem;
		if (!head.isEmpty() && !helmet) return;
		HatMesh mesh = HatMesh.build(p.getUUID(), helmet);
		if (mesh == null) return;
		ps.pushPose();
		getParentModel().head.translateAndRotate(ps);
		PoseStack.Pose at = ps.last();
		VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(McGame.id(mesh.texture)));
		for (HatMesh.Part part : mesh.parts) {
			float[] v = part.v;
			for (int i = 0; i < part.n * WingMesh.STRIDE; i += WingMesh.STRIDE)
				vc.vertex(at.pose(), v[i], v[i + 1], v[i + 2]).color(255, 255, 255, 255).uv(v[i + 3], v[i + 4])
						.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(part.glow ? LightTexture.FULL_BRIGHT : light)
						.normal(at.normal(), v[i + 5], v[i + 6], v[i + 7]).endVertex();
		}
		ps.popPose();
	}
}
