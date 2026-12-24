package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderEffect;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

import javax.imageio.ImageIO;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;

/** Dibujo con OpenGL directo (Minecraft 1.8.9). */
public final class McGfx implements Gfx {
	private static final Identifier INVENTORY = new Identifier("textures/gui/container/inventory.png");
	private static final NativeImageBackedTexture[] IMAGES = new NativeImageBackedTexture[Image.values().length];
	private static final long START = MinecraftClient.getTime();
	private static ShaderEffect blur;
	private static int blurW = -1, blurH = -1;
	private static boolean blurFailed;

	private final MinecraftClient mc = MinecraftClient.getInstance();
	private final int width, height, guiScale;
	/** Escala acumulada: sirve para dibujar las letras al tamaño real en pixeles. */
	private float scale = 1;
	private final Deque<Float> scales = new ArrayDeque<>();

	public McGfx() {
		Window w = new Window(mc);
		width = w.getWidth();
		height = w.getHeight();
		guiScale = w.getScaleFactor();
	}

	/** Mezcla normal y sin prueba de alfa (si no, las animaciones de aparición se cortan). */
	private static void begin(boolean texture) {
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(770, 771, 1, 0);
		GlStateManager.disableAlphaTest();
		GlStateManager.color(1, 1, 1, 1);
		if (texture) GlStateManager.enableTexture();
		else GlStateManager.disableTexture();
	}

	private static void end() {
		GlStateManager.enableTexture();
		GlStateManager.enableAlphaTest();
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return height;
	}

	@Override
	public void push() {
		GlStateManager.pushMatrix();
		scales.push(scale);
	}

	@Override
	public void pop() {
		GlStateManager.popMatrix();
		scale = scales.pop();
	}

	@Override
	public void translate(float x, float y) {
		GlStateManager.translate(x, y, 0f);
	}

	@Override
	public void scale(float s) {
		GlStateManager.scale(s, s, 1f);
		scale *= s;
	}

	@Override
	public void above() {
		GlStateManager.translate(0f, 0f, 400f);
	}

	@Override
	public void quads(float[] q, int n, int argb) {
		int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
		if (a == 0) return;
		begin(false);
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		vc.begin(7, VertexFormats.POSITION_COLOR);
		for (int i = 0; i < n * 4; i += 4) {
			vc.vertex(q[i], q[i + 3], 0).color(r, g, b, a).next();
			vc.vertex(q[i + 2], q[i + 3], 0).color(r, g, b, a).next();
			vc.vertex(q[i + 2], q[i + 1], 0).color(r, g, b, a).next();
			vc.vertex(q[i], q[i + 1], 0).color(r, g, b, a).next();
		}
		Tessellator.getInstance().draw();
		end();
	}

	@Override
	public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
		begin(false);
		GlStateManager.shadeModel(7425);
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		vc.begin(7, VertexFormats.POSITION_COLOR);
		vc.vertex(x1, y0, 0).color(top >> 16 & 255, top >> 8 & 255, top & 255, top >>> 24).next();
		vc.vertex(x0, y0, 0).color(top >> 16 & 255, top >> 8 & 255, top & 255, top >>> 24).next();
		vc.vertex(x0, y1, 0).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, bottom >>> 24).next();
		vc.vertex(x1, y1, 0).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, bottom >>> 24).next();
		Tessellator.getInstance().draw();
		GlStateManager.shadeModel(7424);
		end();
	}

	/** Las imágenes del cliente se leen del jar: sin Fabric API el juego no conoce los recursos de los mods. */
	private static NativeImageBackedTexture texture(Image img) {
		NativeImageBackedTexture t = IMAGES[img.ordinal()];
		if (t != null) return t;
		try (InputStream in = McGfx.class.getResourceAsStream("/assets/tiquiclient/" + img.path)) {
			t = new NativeImageBackedTexture(ImageIO.read(in));
		} catch (Exception e) {
			LogManager.getLogger("TiquiClient").warn("Imagen {} no disponible: {}", img.path, e.toString());
			t = new NativeImageBackedTexture(1, 1);
			t.upload();
		}
		GlStateManager.bindTexture(t.getGlId());
		t.setFilter(true, false);
		return IMAGES[img.ordinal()] = t;
	}

	@Override
	public void image(Image img, float x, float y, float w, float h, float u, float v, float uw, float vh, int argb) {
		quad(texture(img), x, y, w, h, u / img.w, v / img.h, (u + uw) / img.w, (v + vh) / img.h, argb);
	}

	private void quad(NativeImageBackedTexture t, float x, float y, float w, float h, double u0, double v0, double u1, double v1, int argb) {
		int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
		if (a == 0) return;
		begin(true);
		GlStateManager.bindTexture(t.getGlId());
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		vc.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
		vc.vertex(x, y + h, 0).texture(u0, v1).color(r, g, b, a).next();
		vc.vertex(x + w, y + h, 0).texture(u1, v1).color(r, g, b, a).next();
		vc.vertex(x + w, y, 0).texture(u1, v0).color(r, g, b, a).next();
		vc.vertex(x, y, 0).texture(u0, v0).color(r, g, b, a).next();
		Tessellator.getInstance().draw();
		end();
	}

	@Override
	public void picture(Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth, int argb) {
		NativeImageBackedTexture t = McGame.texture(texture);
		GlStateManager.bindTexture(t.getGlId());
		t.setFilter(smooth, false);
		quad(t, x, y, w, h, 0, 0, 1, 1, argb);
	}

	/** Como SurvivalInventoryScreen.renderEntity, pero con el giro que se pida. */
	@Override
	public void player(int x0, int y0, int x1, int y1, float size, float yaw) {
		ClientPlayerEntity p = mc.player;
		if (p == null) return;
		// Sin la profundidad de lo ya dibujado, el jugador no se mete dentro del panel ni tapa lo que viene después.
		GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.enableDepthTest();
		GlStateManager.enableColorMaterial();
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.translate((x0 + x1) / 2f, (y0 + y1) / 2f + size * 1.2f, -1550f);
		GlStateManager.scale(-size, size, size);
		GlStateManager.rotate(180f, 0f, 0f, 1f);
		// La luz viene de frente (y no de un lado como en el inventario): se ve igual de bien de espaldas.
		GlStateManager.rotate(180f, 0f, 1f, 0f);
		DiffuseLighting.enableNormally();
		GlStateManager.rotate(-180f, 0f, 1f, 0f);
		float body = p.bodyYaw, yRot = p.yaw, xRot = p.pitch, headO = p.prevHeadYaw, head = p.headYaw;
		p.bodyYaw = p.prevHeadYaw = p.headYaw = yaw;
		p.yaw = yaw;
		p.pitch = 0;
		EntityRenderDispatcher d = mc.getEntityRenderManager();
		d.setYaw(180f);
		d.setRenderShadows(false);
		d.render(p, 0, 0, 0, 0f, 1f);
		d.setRenderShadows(true);
		p.bodyYaw = body;
		p.yaw = yRot;
		p.pitch = xRot;
		p.prevHeadYaw = headO;
		p.headYaw = head;
		GlStateManager.popMatrix();
		DiffuseLighting.disable();
		GlStateManager.disableRescaleNormal();
		GlStateManager.activeTexture(GLX.lightmapTextureUnit);
		GlStateManager.disableTexture();
		GlStateManager.activeTexture(GLX.textureUnit);
		GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
		end();
	}

	@Override
	public void text(String s, Face face, float x, float y, int argb, boolean shadow) {
		if (argb >>> 24 < 4) return; // la fuente del juego toma un alfa casi 0 como opaco
		begin(true);
		if (face == Face.MC) mc.textRenderer.draw(s, Math.round(x), Math.round(y), argb, shadow);
		else SoraFont.get(face).draw(s, x, y, scale * guiScale, argb);
		end();
	}

	@Override
	public void item(Object handle, int x, int y) {
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableDepthTest();
		DiffuseLighting.enable();
		mc.getItemRenderer().renderInGuiWithOverrides((ItemStack) handle, x, y);
		DiffuseLighting.disable();
		GlStateManager.disableRescaleNormal();
		end();
	}

	/** handle: número del icono en la textura del inventario (-1 = no tiene). */
	@Override
	public void effect(Object handle, int x, int y) {
		int i = (Integer) handle;
		if (i < 0) return;
		begin(true);
		mc.getTextureManager().bindTexture(INVENTORY);
		DrawableHelper.drawTexture(x, y, i % 8 * 18, 198 + i / 8 * 18, 18, 18, 256, 256);
		end();
	}

	@Override
	public void scissor(int x0, int y0, int x1, int y1) {
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(x0 * guiScale, mc.height - y1 * guiScale, Math.max(0, x1 - x0) * guiScale, Math.max(0, y1 - y0) * guiScale);
	}

	@Override
	public void endScissor() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	/** El cubo del menú principal, a resolución completa como en las versiones nuevas. */
	@Override
	public void panorama(float partialTick) {
		float ticks = (MinecraftClient.getTime() - START) / 50f;
		GlStateManager.matrixMode(5889);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		Project.gluPerspective(85f, mc.width / (float) Math.max(1, mc.height), 0.05f, 10f);
		GlStateManager.matrixMode(5888);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.rotate(180f, 1f, 0f, 0f);
		begin(true);
		GlStateManager.disableBlend();
		GlStateManager.disableCull();
		GlStateManager.disableDepthTest();
		GlStateManager.depthMask(false);
		GlStateManager.rotate(MathHelper.sin(ticks * 0.001f) * 5f + 25f, 1f, 0f, 0f);
		GlStateManager.rotate(-ticks * 0.1f, 0f, 1f, 0f);
		float[][] turn = {{0, 0, 1, 0}, {90, 0, 1, 0}, {180, 0, 1, 0}, {-90, 0, 1, 0}, {90, 1, 0, 0}, {-90, 1, 0, 0}};
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		for (int k = 0; k < 6; k++) {
			GlStateManager.pushMatrix();
			GlStateManager.rotate(turn[k][0], turn[k][1], turn[k][2], turn[k][3]);
			mc.getTextureManager().bindTexture(new Identifier("textures/gui/title/background/panorama_" + k + ".png"));
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F); // GL_CLAMP_TO_EDGE: sin costuras
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
			vc.begin(7, VertexFormats.POSITION_TEXTURE);
			vc.vertex(-1, -1, 1).texture(0, 0).next();
			vc.vertex(1, -1, 1).texture(1, 0).next();
			vc.vertex(1, 1, 1).texture(1, 1).next();
			vc.vertex(-1, 1, 1).texture(0, 1).next();
			Tessellator.getInstance().draw();
			GlStateManager.popMatrix();
		}
		GlStateManager.matrixMode(5889);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(5888);
		GlStateManager.popMatrix();
		GlStateManager.depthMask(true);
		GlStateManager.enableCull();
		GlStateManager.enableDepthTest();
		end();
	}

	/** Shader de desenfoque de Minecraft (shaders/post/blur.json). */
	@Override
	public void blur(float partialTick) {
		if (blurFailed || !GLX.shadersSupported) return;
		try {
			if (blur == null) {
				blur = new ShaderEffect(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), new Identifier("shaders/post/blur.json"));
				blurW = blurH = -1;
			}
			if (mc.width != blurW || mc.height != blurH) {
				blur.setupDimensions(mc.width, mc.height);
				blurW = mc.width;
				blurH = mc.height;
			}
			GlStateManager.matrixMode(5890);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			blur.render(partialTick);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(5888);
		} catch (Exception e) {
			blurFailed = true;
			LogManager.getLogger("TiquiClient").warn("Desenfoque no disponible: {}", e.toString());
		}
		mc.getFramebuffer().bind(true);
		mc.gameRenderer.setupHudMatrixMode();
		GlStateManager.enableDepthTest();
		GlStateManager.depthMask(true);
		GlStateManager.depthFunc(515);
		end();
	}
}
