package cr.tiquilauncher.capes;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Lo que cambia de nombre entre versiones parecidas. */
final class V {
	static RenderType tipo(Identifier textura) {
		return RenderTypes.entityCutoutNoCull(textura);
	}

	private V() {
	}
}
