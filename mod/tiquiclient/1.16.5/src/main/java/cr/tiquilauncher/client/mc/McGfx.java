package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;

/** Dibujo con PoseStack (Minecraft 1.16.5). */
public final class McGfx implements Gfx {
	private static final PanoramaRenderer PANORAMA = new PanoramaRenderer(TitleScreen.CUBE_MAP);
	private static final ResourceLocation[] IMAGES = new ResourceLocation[Image.values().length];
	private static PostChain blur;
	private static int blurW = -1, blurH = -1;
	private static boolean blurFailed;

	private final PoseStack g;
	private final Minecraft mc = Minecraft.getInstance();

	public McGfx(PoseStack g) {
		this.g = g;
	}

	static Component comp(String s, Face face) {
		return new TextComponent(s).withStyle(st -> st.withFont(new ResourceLocation("tiquiclient", face.id)));
	}

	@Override
	public int width() {
		return mc.getWindow().getGuiScaledWidth();
	}

	@Override
	public int height() {
		return mc.getWindow().getGuiScaledHeight();
	}

	@Override
	public void push() {
		g.pushPose();
	}

	@Override
	public void pop() {
		g.popPose();
	}

	@Override
	public void translate(float x, float y) {
		g.translate(x, y, 0);
	}

	@Override
	public void scale(float s) {
		g.scale(s, s, 1);
	}

	@Override
	public void above() {
		g.translate(0, 0, 400);
	}

	@Override
	public void quads(float[] q, int n, int argb) {
		int a = argb >>> 24, r = argb >> 16 & 255, gr = argb >> 8 & 255, b = argb & 255;
		if (a == 0) return;
		Matrix4f m = g.last().pose();
		RenderSystem.enableBlend();
		RenderSystem.disableTexture();
		RenderSystem.defaultBlendFunc();
		BufferBuilder vc = Tesselator.getInstance().getBuilder();
		vc.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i < n * 4; i += 4) {
			vc.vertex(m, q[i], q[i + 3], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i + 2], q[i + 3], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i + 2], q[i + 1], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i], q[i + 1], 0).color(r, gr, b, a).endVertex();
		}
		Tesselator.getInstance().end();
		RenderSystem.enableTexture();
		RenderSystem.disableBlend();
	}

	@Override
	public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
		// de abajo hacia arriba en 32 franjas: evita depender del método protegido de GuiComponent
		int n = 32;
		for (int i = 0; i < n; i++) {
			float k = (i + 0.5f) / n;
			quads(new float[]{x0, y0 + (y1 - y0) * i / (float) n, x1, y0 + (y1 - y0) * (i + 1) / (float) n}, 1, cr.tiquilauncher.client.ui.Theme.mix(top, bottom, k));
		}
	}

	@Override
	public void image(Image img, float x, float y, float w, float h, float u, float v, float uw, float vh, int argb) {
		ResourceLocation id = IMAGES[img.ordinal()];
		if (id == null) {
			id = IMAGES[img.ordinal()] = new ResourceLocation("tiquiclient", img.path);
			mc.getTextureManager().bind(id);
			mc.getTextureManager().getTexture(id).setFilter(true, false);
		}
		mc.getTextureManager().bind(id);
		blit(x, y, w, h, u, v, uw, vh, img.w, img.h, argb);
	}

	private void blit(float x, float y, float w, float h, float u, float v, float uw, float vh, int tw, int th, int argb) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableAlphaTest();
		RenderSystem.alphaFunc(GL11.GL_GREATER, 0f);
		RenderSystem.color4f((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		g.pushPose();
		g.translate(x, y, 0);
		g.scale(w / uw, h / vh, 1);
		GuiComponent.blit(g, 0, 0, (int) uw, (int) vh, u, v, (int) uw, (int) vh, tw, th);
		g.popPose();
		RenderSystem.color4f(1, 1, 1, 1);
		RenderSystem.defaultAlphaFunc();
		RenderSystem.disableBlend();
	}

	@Override
	public void picture(Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth, int argb) {
		ResourceLocation id = McGame.id(texture);
		mc.getTextureManager().bind(id);
		mc.getTextureManager().getTexture(id).setFilter(smooth, false);
		blit(x, y, w, h, 0, 0, tw, th, tw, th, argb);
	}

	/** Como InventoryScreen.renderEntityInInventory, pero con el giro que se pida. */
	@Override
	public void player(int x0, int y0, int x1, int y1, float size, float yaw) {
		LocalPlayer p = mc.player;
		if (p == null) return;
		// Sin la profundidad de lo ya dibujado, el jugador no se mete dentro del panel ni tapa lo que viene después.
		RenderSystem.clear(256, Minecraft.ON_OSX);
		RenderSystem.enableDepthTest();
		RenderSystem.color4f(1, 1, 1, 1);
		RenderSystem.pushMatrix();
		RenderSystem.translatef((x0 + x1) / 2f, (y0 + y1) / 2f + size * 1.2f, 1050);
		RenderSystem.scalef(1, 1, -1);
		PoseStack s = new PoseStack();
		s.translate(0, 0, 1000);
		s.scale(size, size, size);
		s.mulPose(Vector3f.ZP.rotationDegrees(180));
		float body = p.yBodyRot, yRot = p.yRot, xRot = p.xRot, headO = p.yHeadRotO, head = p.yHeadRot;
		p.yBodyRot = p.yHeadRotO = p.yHeadRot = 180 + yaw;
		p.yRot = 180 + yaw;
		p.xRot = 0;
		EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
		d.overrideCameraOrientation(new Quaternion(0, 0, 0, 1));
		d.setRenderShadow(false);
		MultiBufferSource.BufferSource b = mc.renderBuffers().bufferSource();
		RenderSystem.runAsFancy(() -> d.render(p, 0, 0, 0, 0, 1, s, b, 15728880));
		b.endBatch();
		d.setRenderShadow(true);
		p.yBodyRot = body;
		p.yRot = yRot;
		p.xRot = xRot;
		p.yHeadRotO = headO;
		p.yHeadRot = head;
		RenderSystem.popMatrix();
		RenderSystem.clear(256, Minecraft.ON_OSX);
	}

	@Override
	public void text(String s, Face face, float x, float y, int argb, boolean shadow) {
		if (face == Face.MC) {
			if (shadow) mc.font.drawShadow(g, s, Math.round(x), Math.round(y), argb);
			else mc.font.draw(g, s, Math.round(x), Math.round(y), argb);
			return;
		}
		g.pushPose();
		g.translate(x, y, 0);
		mc.font.draw(g, comp(s, face), 0, 0, argb);
		g.popPose();
	}

	@Override
	public void item(Object handle, int x, int y) {
		// ItemRenderer usa la matriz global de OpenGL, no el PoseStack.
		RenderSystem.pushMatrix();
		RenderSystem.multMatrix(g.last().pose());
		mc.getItemRenderer().renderAndDecorateItem((ItemStack) handle, x, y);
		RenderSystem.popMatrix();
		RenderSystem.disableLighting();
	}

	@Override
	public void effect(Object handle, int x, int y) {
		TextureAtlasSprite s = mc.getMobEffectTextures().get((MobEffect) handle);
		mc.getTextureManager().bind(s.atlas().location());
		RenderSystem.color4f(1, 1, 1, 1);
		RenderSystem.enableBlend();
		GuiComponent.blit(g, x, y, 0, 18, 18, s);
	}

	@Override
	public void scissor(int x0, int y0, int x1, int y1) {
		double s = mc.getWindow().getGuiScale();
		RenderSystem.enableScissor((int) (x0 * s), (int) (mc.getWindow().getHeight() - y1 * s), (int) ((x1 - x0) * s), (int) ((y1 - y0) * s));
	}

	@Override
	public void endScissor() {
		RenderSystem.disableScissor();
	}

	@Override
	public void panorama(float partialTick) {
		PANORAMA.render(partialTick, 1f);
	}

	/** Shader de desenfoque de Minecraft (shaders/post/blur.json). */
	@Override
	public void blur(float partialTick) {
		if (blurFailed) return;
		try {
			if (blur == null) {
				blur = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
						new ResourceLocation("minecraft", "shaders/post/blur.json"));
				blurW = blurH = -1;
			}
			int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
			if (w != blurW || h != blurH) {
				blur.resize(w, h);
				blurW = w;
				blurH = h;
			}
			RenderSystem.disableBlend();
			RenderSystem.disableDepthTest();
			RenderSystem.disableAlphaTest();
			RenderSystem.enableTexture();
			RenderSystem.matrixMode(GL11.GL_TEXTURE);
			RenderSystem.pushMatrix();
			RenderSystem.loadIdentity();
			blur.process(partialTick);
			RenderSystem.popMatrix();
			RenderSystem.matrixMode(GL11.GL_MODELVIEW);
			mc.getMainRenderTarget().bindWrite(true);
			RenderSystem.enableAlphaTest();
			RenderSystem.enableDepthTest();
		} catch (Exception e) {
			blurFailed = true;
			LogManager.getLogger("TiquiClient").warn("Desenfoque no disponible: {}", e.toString());
		}
	}
}
