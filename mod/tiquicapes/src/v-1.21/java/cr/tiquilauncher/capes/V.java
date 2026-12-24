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
		return ResourceLocation.fromNamespaceAndPath("tiquicapes", name);
	}

	static boolean flying(AbstractClientPlayer p) {
		return p.getAbilities().flying;
	}

	static boolean onGround(AbstractClientPlayer p) {
		return p.onGround();
	}

	static void quads(PoseStack.Pose at, VertexConsumer vc, float[] v, int n, int light) {
		for (int i = 0; i < n * WingMesh.STRIDE; i += WingMesh.STRIDE)
			vc.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], v[i + 4])
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, v[i + 5], v[i + 6], v[i + 7]);
	}

	private V() {
	}
}
