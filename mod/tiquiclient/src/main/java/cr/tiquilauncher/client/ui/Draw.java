package cr.tiquilauncher.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Primitivas de dibujo con coordenadas decimales: rectángulos redondeados, anillos, íconos y texto Sora. */
public final class Draw {
	/** Opacidad global (animación de aparición del menú). */
	public static float alpha = 1f;

	public static final ResourceLocation REGULAR = new ResourceLocation("tiquiclient", "regular");
	public static final ResourceLocation SEMIBOLD = new ResourceLocation("tiquiclient", "semibold");
	public static final ResourceLocation BOLD = new ResourceLocation("tiquiclient", "bold");
	public static final ResourceLocation DISPLAY = new ResourceLocation("tiquiclient", "display");
	public static final ResourceLocation ICONS = new ResourceLocation("tiquiclient", "textures/gui/icons.png");
	public static final ResourceLocation LOGO = new ResourceLocation("tiquiclient", "textures/gui/logo.png");

	private static boolean filtered;

	private static int col(int c) {
		return Theme.fade(c, alpha);
	}

	public static float ease(float t) {
		t = Math.max(0, Math.min(1, t));
		float u = 1 - t;
		return 1 - u * u * u;
	}

	private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int c) {
		if (x1 <= x0 || y1 <= y0) return;
		float a = (c >>> 24 & 255) / 255f, r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
		vc.vertex(m, x0, y0, 0).color(r, g, b, a).endVertex();
		vc.vertex(m, x0, y1, 0).color(r, g, b, a).endVertex();
		vc.vertex(m, x1, y1, 0).color(r, g, b, a).endVertex();
		vc.vertex(m, x1, y0, 0).color(r, g, b, a).endVertex();
	}

	public static void rect(GuiGraphics g, float x, float y, float w, float h, int c) {
		c = col(c);
		if ((c >>> 24) == 0) return;
		quad(g.bufferSource().getBuffer(RenderType.gui()), g.pose().last().pose(), x, y, x + w, y + h, c);
		g.flush();
	}

	private static float inset(float yc, float h, float r) {
		float d;
		if (yc < r) d = r - yc;
		else if (yc > h - r) d = yc - (h - r);
		else return 0;
		return r - (float) Math.sqrt(Math.max(0, r * r - d * d));
	}

	public static void round(GuiGraphics g, float x, float y, float w, float h, float r, int c) {
		c = col(c);
		if ((c >>> 24) == 0 || w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = g.pose().last().pose();
		quad(vc, m, x, y + r, x + w, y + h - r, c);
		final float step = 0.5f;
		for (float dy = 0; dy < r; dy += step) {
			float s = Math.min(step, r - dy);
			float in = inset(dy + s / 2, h, r);
			quad(vc, m, x + in, y + dy, x + w - in, y + dy + s, c);
			quad(vc, m, x + in, y + h - dy - s, x + w - in, y + h - dy, c);
		}
		g.flush();
	}

	/** Borde de un rectángulo redondeado (grosor t hacia adentro). */
	public static void ring(GuiGraphics g, float x, float y, float w, float h, float r, float t, int c) {
		c = col(c);
		if ((c >>> 24) == 0 || w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		float ri = Math.max(0, r - t), iw = w - 2 * t, ih = h - 2 * t;
		VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = g.pose().last().pose();
		float band = Math.min(Math.max(r, t), h / 2);
		final float step = 0.5f;
		for (float dy = 0; dy < band; dy += step) {
			float s = Math.min(step, band - dy);
			float yc = dy + s / 2;
			float oi = inset(yc, h, r);
			for (int side = 0; side < 2; side++) {
				float y0 = side == 0 ? y + dy : y + h - dy - s;
				if (yc < t || ih <= 0) quad(vc, m, x + oi, y0, x + w - oi, y0 + s, c);
				else {
					float ii = t + inset(yc - t, ih, ri);
					quad(vc, m, x + oi, y0, x + ii, y0 + s, c);
					quad(vc, m, x + w - ii, y0, x + w - oi, y0 + s, c);
				}
			}
		}
		quad(vc, m, x, y + band, x + t, y + h - band, c);
		quad(vc, m, x + w - t, y + band, x + w, y + h - band, c);
		g.flush();
	}

	public static void circle(GuiGraphics g, float cx, float cy, float r, int c) {
		round(g, cx - r, cy - r, 2 * r, 2 * r, r, c);
	}

	private static void ensureFilter() {
		if (filtered) return;
		filtered = true;
		var tm = Minecraft.getInstance().getTextureManager();
		tm.getTexture(ICONS).setFilter(true, false);
		tm.getTexture(LOGO).setFilter(true, false);
	}

	private static void tinted(GuiGraphics g, int c) {
		c = col(c);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		g.setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, (c >>> 24) / 255f);
	}

	public static void icon(GuiGraphics g, Icon i, float x, float y, float size, int c) {
		if ((col(c) >>> 24) == 0) return;
		ensureFilter();
		tinted(g, c);
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(size / Icon.SIZE, size / Icon.SIZE, 1);
		g.blit(ICONS, 0, 0, Icon.SIZE, Icon.SIZE, i.ordinal() * Icon.SIZE, 0, Icon.SIZE, Icon.SIZE, Icon.ATLAS_W, Icon.SIZE);
		g.pose().popPose();
		g.setColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	public static void logo(GuiGraphics g, float x, float y, float size) {
		if (alpha <= 0.01f) return;
		ensureFilter();
		tinted(g, 0xFFFFFFFF);
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(size / 128f, size / 128f, 1);
		g.blit(LOGO, 0, 0, 128, 128, 0, 0, 128, 128, 128, 128);
		g.pose().popPose();
		g.setColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	public static Component comp(String s, ResourceLocation font) {
		return Component.literal(s).withStyle(st -> st.withFont(font));
	}

	public static float width(String s, ResourceLocation font, float size) {
		return Minecraft.getInstance().font.width(comp(s, font)) * size / 9f;
	}

	/** Dibuja texto con su esquina superior izquierda en (x, y). Devuelve el ancho. */
	public static float text(GuiGraphics g, String s, ResourceLocation font, float x, float y, float size, int c) {
		c = col(c);
		Component comp = comp(s, font);
		var f = Minecraft.getInstance().font;
		if ((c >>> 24) >= 8) {
			g.pose().pushPose();
			g.pose().translate(x, y, 0);
			g.pose().scale(size / 9f, size / 9f, 1);
			g.drawString(f, comp, 0, 0, c, false);
			g.pose().popPose();
		}
		return f.width(comp) * size / 9f;
	}

	public static void textCentered(GuiGraphics g, String s, ResourceLocation font, float cx, float y, float size, int c) {
		text(g, s, font, cx - width(s, font, size) / 2, y, size, c);
	}

	public static void textRight(GuiGraphics g, String s, ResourceLocation font, float right, float y, float size, int c) {
		text(g, s, font, right - width(s, font, size), y, size, c);
	}

	private Draw() {
	}
}
