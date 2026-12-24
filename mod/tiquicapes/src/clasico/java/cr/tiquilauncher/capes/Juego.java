package cr.tiquilauncher.capes;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import cr.tiquilauncher.capes.platform.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class Juego extends Game {
	private static final class Tex {
		final ResourceLocation id;
		final DynamicTexture texture;

		Tex(ResourceLocation id, DynamicTexture texture) {
			this.id = id;
			this.texture = texture;
		}
	}

	public static ResourceLocation id(Object texture) {
		return ((Tex) texture).id;
	}

	@Override
	public void execute(Runnable r) {
		Minecraft.getInstance().execute(r);
	}

	@Override
	public boolean onRenderThread() {
		return RenderSystem.isOnRenderThread();
	}

	private static void fill(NativeImage img, int[] argb) {
		int w = img.getWidth(), h = img.getHeight();
		for (int y = 0, i = 0; y < h; y++)
			for (int x = 0; x < w; x++, i++) {
				int c = argb[i]; // NativeImage guarda ABGR
				img.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
			}
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		NativeImage img = new NativeImage(w, h, false);
		fill(img, argb);
		ResourceLocation id = V.id(name);
		DynamicTexture t = new DynamicTexture(img);
		Minecraft.getInstance().getTextureManager().register(id, t);
		return new Tex(id, t);
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		DynamicTexture t = ((Tex) texture).texture;
		if (t.getPixels() == null) return;
		fill(t.getPixels(), argb);
		t.upload();
	}
}
