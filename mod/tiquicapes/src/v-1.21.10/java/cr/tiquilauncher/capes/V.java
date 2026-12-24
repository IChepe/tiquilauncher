package cr.tiquilauncher.capes;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Lo que cambia de nombre entre versiones parecidas. */
final class V {
	static RenderType tipo(ResourceLocation textura) {
		return RenderType.entityCutoutNoCull(textura);
	}

	private V() {
	}
}
