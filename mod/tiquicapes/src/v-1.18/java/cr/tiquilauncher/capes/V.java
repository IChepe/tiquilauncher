package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cr.tiquilauncher.capes.cosmetics.WingMesh;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Lo que cambia de nombre entre versiones parecidas. */
final class V {
	static ResourceLocation id(String name) {
		return new ResourceLocation("tiquicapes", name);
	}

	static boolean flying(AbstractClientPlayer p) {
		return p.getAbilities().flying;
	}

	static boolean onGround(AbstractClientPlayer p) {
		return p.isOnGround();
	}

	static void quads(PoseStack.Pose at, VertexConsumer vc, float[] v, int n, int light) {
		for (int i = 0; i < n * WingMesh.STRIDE; i += WingMesh.STRIDE)
			vc.vertex(at.pose(), v[i], v[i + 1], v[i + 2]).color(255, 255, 255, 255).uv(v[i + 3], v[i + 4])
					.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), v[i + 5], v[i + 6], v[i + 7]).endVertex();
	}

	private V() {
	}
}
