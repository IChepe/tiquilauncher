package cr.tiquilauncher.capes;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import cr.tiquilauncher.capes.platform.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;

/** Desde la 26.4 ya no existe DynamicTexture: se hace como los mapas del juego (MapTextureManager). */
public final class Juego extends Game {
	private record Tex(ClientAsset.ResourceTexture asset, GpuTexture texture, int w, int h) {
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

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		Identifier id = Identifier.fromNamespaceAndPath("tiquicapes", name);
		GpuDevice device = RenderSystem.getDevice();
		GpuTexture texture = device.createTexture(() -> "tiquicapes/" + name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
				GpuFormat.RGBA8_UNORM, w, h, 1, 1);
		Tex t = new Tex(new ClientAsset.ResourceTexture(id, id), texture, w, h);
		updateTexture(t, argb);
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(new TextureResources(
				texture, device.createTextureView(texture), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST))));
		return t;
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		Tex t = (Tex) texture;
		try (NativeImage img = new NativeImage(t.w, t.h, false)) {
			for (int y = 0, i = 0; y < t.h; y++)
				for (int x = 0; x < t.w; x++, i++) img.setPixel(x, y, argb[i]);
			img.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), t.texture);
		}
	}
}
