package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import cr.tiquilauncher.client.cosmetics.HatMesh;
import cr.tiquilauncher.client.cosmetics.WingMesh;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;

/** Dibuja el sombrero de TiquiLauncher en la cabeza del jugador (la forma la hace HatMesh). */
public final class CosmeticHat implements FeatureRenderer<AbstractClientPlayerEntity> {
	private final PlayerEntityRenderer renderer;

	public CosmeticHat(PlayerEntityRenderer renderer) {
		this.renderer = renderer;
	}

	@Override
	public void render(AbstractClientPlayerEntity p, float limbAngle, float limbDistance, float tickDelta, float age, float headYaw, float headPitch, float unit) {
		if (p.isInvisible() || p.isSpectator()) return;
		// Con una cabeza o un bloque puesto no se ve; con casco va por encima.
		ItemStack head = p.inventory.armor[3];
		boolean helmet = head != null && head.getItem() instanceof ArmorItem;
		if (head != null && !helmet) return;
		HatMesh mesh = HatMesh.build(p.getUuid(), helmet);
		if (mesh == null) return;
		renderer.bindTexture(McGame.id(mesh.texture));
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.pushMatrix();
		if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
		renderer.getModel().head.preRender(unit);
		GlStateManager.disableCull();
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		int light = p.getLightmapCoordinates(tickDelta);
		for (HatMesh.Part part : mesh.parts) {
			float[] v = part.v;
			if (part.glow) GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, 240f, 240f);
			else GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, light % 65536, light / 65536);
			vc.begin(7, VertexFormats.POSITION_TEXTURE_NORMAL);
			for (int i = 0; i < part.n * WingMesh.STRIDE; i += WingMesh.STRIDE)
				vc.vertex(v[i], v[i + 1], v[i + 2]).texture(v[i + 3], v[i + 4]).normal(v[i + 5], v[i + 6], v[i + 7]).next();
			Tessellator.getInstance().draw();
		}
		GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, light % 65536, light / 65536);
		GlStateManager.enableCull();
		GlStateManager.popMatrix();
	}

	@Override
	public boolean combineTextures() {
		return true;
	}
}
