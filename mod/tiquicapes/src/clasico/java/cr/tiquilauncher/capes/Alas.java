package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import cr.tiquilauncher.capes.cosmetics.WingMesh;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

/** Dibuja las alas en la espalda del jugador (la forma la hace WingMesh). */
public final class Alas extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	public Alas(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbAmount,
	                   float partialTick, float age, float headYaw, float headPitch) {
		if (p.isInvisible() || p.isSpectator()) return;
		// Con élitra puesta no se ven (la élitra ocupa la espalda).
		if (p.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) return;
		WingMesh.Pose pose = new WingMesh.Pose();
		pose.crouching = p.isCrouching();
		pose.flying = V.flying(p);
		pose.gliding = p.isFallFlying();
		pose.onGround = V.onGround(p);
		pose.riding = p.isPassenger();
		pose.vy = (float) p.getDeltaMovement().y;
		pose.walk = limbAmount;
		WingMesh mesh = WingMesh.build(p.getUUID(), pose);
		if (mesh == null) return;
		ps.pushPose();
		getParentModel().body.translateAndRotate(ps);
		for (WingMesh.Part part : mesh.parts)
			V.quads(ps.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Juego.id(mesh.texture))), part.v, part.n, part.glow ? 0xF000F0 : light);
		ps.popPose();
	}
}
