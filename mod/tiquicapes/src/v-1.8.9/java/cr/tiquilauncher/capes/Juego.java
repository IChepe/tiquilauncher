package cr.tiquilauncher.capes;

import cr.tiquilauncher.capes.platform.Game;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class Juego extends Game {
	private static final class Tex {
		final Identifier id;
		final NativeImageBackedTexture texture;

		Tex(Identifier id, NativeImageBackedTexture texture) {
			this.id = id;
			this.texture = texture;
		}
	}

	public static Identifier id(Object texture) {
		return ((Tex) texture).id;
	}

	@Override
	public void execute(Runnable r) {
		MinecraftClient.getInstance().submit(r);
	}

	@Override
	public boolean onRenderThread() {
		return MinecraftClient.getInstance().isOnThread();
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		Tex t = new Tex(new Identifier("tiquicapes", name), new NativeImageBackedTexture(w, h));
		updateTexture(t, argb);
		MinecraftClient.getInstance().getTextureManager().loadTexture(t.id, t.texture);
		return t;
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		NativeImageBackedTexture t = ((Tex) texture).texture;
		System.arraycopy(argb, 0, t.getPixels(), 0, t.getPixels().length);
		t.upload();
	}
}
