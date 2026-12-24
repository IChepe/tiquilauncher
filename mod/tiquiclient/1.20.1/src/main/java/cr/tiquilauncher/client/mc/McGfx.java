package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

/** Dibujo con GuiGraphics (Minecraft 1.20.1). */
public final class McGfx implements Gfx {
	private static final PanoramaRenderer PANORAMA = new PanoramaRenderer(TitleScreen.CUBE_MAP);
	private static final ResourceLocation[] IMAGES = new ResourceLocation[Image.values().length];
	private static PostChain blur;
	private static int blurW = -1, blurH = -1;
	private static boolean blurFailed;

	private final GuiGraphics g;
	private final Minecraft mc = Minecraft.getInstance();

	public McGfx(GuiGraphics g) {
		this.g = g;
	}

	static Component comp(String s, Face face) {
		return Component.literal(s).withStyle(st -> st.withFont(new ResourceLocation("tiquiclient", face.id)));
	}

	@Override
	public int width() {
		return g.guiWidth();
	}

	@Override
	public int height() {
		return g.guiHeight();
	}

	@Override
	public void push() {
		g.pose().pushPose();
	}

	@Override
	public void pop() {
		g.pose().popPose();
	}

	@Override
	public void translate(float x, float y) {
		g.pose().translate(x, y, 0);
	}

	@Override
	public void scale(float s) {
		g.pose().scale(s, s, 1);
	}

	@Override
	public void above() {
		g.pose().translate(0, 0, 400);
	}

	@Override
	public void quads(float[] q, int n, int argb) {
		VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = g.pose().last().pose();
		int a = argb >>> 24, r = argb >> 16 & 255, gr = argb >> 8 & 255, b = argb & 255;
		for (int i = 0; i < n * 4; i += 4) {
			vc.vertex(m, q[i], q[i + 1], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i], q[i + 3], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i + 2], q[i + 3], 0).color(r, gr, b, a).endVertex();
			vc.vertex(m, q[i + 2], q[i + 1], 0).color(r, gr, b, a).endVertex();
		}
		g.flush();
	}

	@Override
	public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
		g.fillGradient(x0, y0, x1, y1, top, bottom);
	}

	@Override
	public void image(Image img, float x, float y, float w, float h, float u, float v, float uw, float vh, int argb) {
		ResourceLocation id = IMAGES[img.ordinal()];
		if (id == null) {
			id = IMAGES[img.ordinal()] = new ResourceLocation("tiquiclient", img.path);
			mc.getTextureManager().getTexture(id).setFilter(true, false);
		}
		blit(id, x, y, w, h, u, v, uw, vh, img.w, img.h, argb);
	}

	private void blit(ResourceLocation id, float x, float y, float w, float h, float u, float v, float uw, float vh, int tw, int th, int argb) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(w / uw, h / vh, 1);
		g.blit(id, 0, 0, (int) uw, (int) vh, u, v, (int) uw, (int) vh, tw, th);
		g.pose().popPose();
		g.setColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	@Override
	public void picture(Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth, int argb) {
		ResourceLocation id = McGame.id(texture);
		mc.getTextureManager().getTexture(id).setFilter(smooth, false);
		blit(id, x, y, w, h, 0, 0, tw, th, tw, th, argb);
	}

	/** Como InventoryScreen.renderEntityInInventoryFollowsMouse, pero con el giro que se pida. */
	@Override
	public void player(int x0, int y0, int x1, int y1, float size, float yaw) {
		LocalPlayer p = mc.player;
		if (p == null) return;
		g.flush();
		// Sin la profundidad de lo ya dibujado, el jugador no se mete dentro del panel ni tapa lo que viene después.
		RenderSystem.clear(256, Minecraft.ON_OSX);
		g.pose().pushPose();
		g.pose().last().pose().identity();
		g.pose().last().normal().identity();
		g.pose().translate(0, 0, 400);
		float body = p.yBodyRot, yRot = p.getYRot(), xRot = p.getXRot(), headO = p.yHeadRotO, head = p.yHeadRot;
		p.yBodyRot = p.yHeadRotO = p.yHeadRot = 180 + yaw;
		p.setYRot(180 + yaw);
		p.setXRot(0);
		InventoryScreen.renderEntityInInventory(g, (x0 + x1) / 2, Math.round((y0 + y1) / 2f + size * 1.2f), Math.round(size), new Quaternionf().rotateZ((float) Math.PI), null, p);
		p.yBodyRot = body;
		p.setYRot(yRot);
		p.setXRot(xRot);
		p.yHeadRotO = headO;
		p.yHeadRot = head;
		g.pose().popPose();
		RenderSystem.clear(256, Minecraft.ON_OSX);
	}

	@Override
	public void text(String s, Face face, float x, float y, int argb, boolean shadow) {
		if (face == Face.MC) {
			g.drawString(mc.font, s, Math.round(x), Math.round(y), argb, shadow);
			return;
		}
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.drawString(mc.font, comp(s, face), 0, 0, argb, shadow);
		g.pose().popPose();
	}

	@Override
	public void item(Object handle, int x, int y) {
		g.renderItem((ItemStack) handle, x, y);
	}

	@Override
	public void effect(Object handle, int x, int y) {
		g.blit(x, y, 0, 18, 18, mc.getMobEffectTextures().get((MobEffect) handle));
	}

	@Override
	public void scissor(int x0, int y0, int x1, int y1) {
		g.enableScissor(x0, y0, x1, y1);
	}

	@Override
	public void endScissor() {
		g.disableScissor();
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
			blur.process(partialTick);
			mc.getMainRenderTarget().bindWrite(false);
		} catch (Exception e) {
			blurFailed = true;
			LoggerFactory.getLogger("TiquiClient").warn("Desenfoque no disponible: {}", e.toString());
		}
	}
}
