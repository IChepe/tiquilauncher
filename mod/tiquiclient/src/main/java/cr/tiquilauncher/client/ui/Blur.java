package cr.tiquilauncher.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/** Desenfoca el juego detrás del menú con el shader de Minecraft (shaders/post/blur.json). */
public final class Blur {
	private static PostChain chain;
	private static int w = -1, h = -1;
	private static boolean failed;

	public static boolean apply(float partialTick) {
		if (failed) return false;
		Minecraft mc = Minecraft.getInstance();
		try {
			if (chain == null) {
				chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
						new ResourceLocation("minecraft", "shaders/post/blur.json"));
				w = h = -1;
			}
			int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
			if (W != w || H != h) {
				chain.resize(W, H);
				w = W;
				h = H;
			}
			chain.process(partialTick);
			mc.getMainRenderTarget().bindWrite(false);
			return true;
		} catch (Exception e) {
			failed = true;
			LoggerFactory.getLogger("TiquiClient").warn("Desenfoque no disponible: {}", e.toString());
			return false;
		}
	}

	private Blur() {
	}
}
