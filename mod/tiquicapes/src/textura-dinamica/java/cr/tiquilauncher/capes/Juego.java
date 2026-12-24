package cr.tiquilauncher.capes;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import cr.tiquilauncher.capes.platform.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;

public final class Juego extends Game {
	private record Tex(ClientAsset.ResourceTexture asset, DynamicTexture texture) {
	}

	public static Identifier id(Object texture) {
		return ((Tex) texture).asset.texturePath();
	}

	/** La misma textura como la pide PlayerSkin (capa y élitra). */
	public static ClientAsset.Texture asset(Object texture) {
		return ((Tex) texture).asset;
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
			for (int x = 0; x < w; x++, i++) img.setPixel(x, y, argb[i]);
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		NativeImage img = new NativeImage(w, h, false);
		fill(img, argb);
		Identifier id = Identifier.fromNamespaceAndPath("tiquicapes", name);
		DynamicTexture t = new DynamicTexture(() -> "tiquicapes/" + name, img);
		Minecraft.getInstance().getTextureManager().register(id, t);
		return new Tex(new ClientAsset.ResourceTexture(id, id), t);
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		DynamicTexture t = ((Tex) texture).texture;
		if (t.getPixels() == null) return;
		fill(t.getPixels(), argb);
		t.upload();
	}
}
