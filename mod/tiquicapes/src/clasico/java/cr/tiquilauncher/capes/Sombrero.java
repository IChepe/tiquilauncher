package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.HatMesh;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Dibuja el sombrero en la cabeza del jugador (la forma la hace HatMesh). */
public final class Sombrero extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	public Sombrero(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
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
		for (HatMesh.Part part : mesh.parts)
			V.quads(ps.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Juego.id(mesh.texture))), part.v, part.n, part.glow ? 0xF000F0 : light);
		ps.popPose();
	}
}
