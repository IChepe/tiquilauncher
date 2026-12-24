package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;

/** Dibujo con GuiGraphics (Minecraft 1.21.11): todo se anota en GuiRenderState y el juego lo dibuja al final del cuadro. */
public final class McGfx implements Gfx {
	private static final FontDescription[] FONTS = new FontDescription[Face.values().length];

	private final GuiGraphics g;
	private final Minecraft mc = Minecraft.getInstance();

	public McGfx(GuiGraphics g) {
		this.g = g;
	}

	static Component comp(String s, Face face) {
		FontDescription f = FONTS[face.ordinal()];
		if (f == null) f = FONTS[face.ordinal()] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("tiquiclient", face.id));
		FontDescription font = f;
		return Component.literal(s).withStyle(st -> st.withFont(font));
	}

	/** Rectángulos con coordenadas decimales. uv: {u0, v0, u1, v1} de todos, o null si no llevan textura. */
	private record Quads(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2fc pose, float[] xy, float[] uv, int color,
	                     ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer vc) {
			for (int i = 0; i < xy.length; i += 4) {
				vertex(vc, xy[i], xy[i + 1], 0, 1);
				vertex(vc, xy[i], xy[i + 3], 0, 3);
				vertex(vc, xy[i + 2], xy[i + 3], 2, 3);
				vertex(vc, xy[i + 2], xy[i + 1], 2, 1);
			}
		}

		private void vertex(VertexConsumer vc, float x, float y, int u, int v) {
			vc.addVertexWith2DPose(pose, x, y);
			if (uv != null) vc.setUv(uv[u], uv[v]);
			vc.setColor(color);
		}
	}

	private void submit(RenderPipeline pipeline, TextureSetup texture, float[] xy, float[] uv, int argb) {
		if (xy.length == 0 || argb >>> 24 == 0) return;
		float x0 = xy[0], y0 = xy[1], x1 = xy[2], y1 = xy[3];
		for (int i = 4; i < xy.length; i += 4) {
			x0 = Math.min(x0, xy[i]);
			y0 = Math.min(y0, xy[i + 1]);
			x1 = Math.max(x1, xy[i + 2]);
			y1 = Math.max(y1, xy[i + 3]);
		}
		Matrix3x2f pose = new Matrix3x2f(g.pose());
		int l = (int) Math.floor(x0), t = (int) Math.floor(y0);
		ScreenRectangle b = new ScreenRectangle(l, t, (int) Math.ceil(x1) - l, (int) Math.ceil(y1) - t).transformMaxBounds(pose);
		ScreenRectangle clip = g.scissorStack.peek();
		if (clip != null) b = clip.intersection(b);
		if (b == null) return;
		g.guiRenderState.submitGuiElement(new Quads(pipeline, texture, pose, xy, uv, argb, clip, b));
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
		g.pose().pushMatrix();
	}

	@Override
	public void pop() {
		g.pose().popMatrix();
	}

	@Override
	public void translate(float x, float y) {
		g.pose().translate(x, y);
	}

	@Override
	public void scale(float s) {
		g.pose().scale(s, s);
	}

	@Override
	public void above() {
		g.nextStratum();
	}

	@Override
	public void quads(float[] q, int n, int argb) {
		submit(RenderPipelines.GUI, TextureSetup.noTexture(), Arrays.copyOf(q, n * 4), null, argb);
	}

	@Override
	public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
		g.fillGradient(x0, y0, x1, y1, top, bottom);
	}

	@Override
	public void image(Image img, float x, float y, float w, float h, float u, float v, float uw, float vh, int argb) {
		var texture = mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath("tiquiclient", img.path));
		TextureSetup setup = TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		submit(RenderPipelines.GUI_TEXTURED, setup, new float[]{x, y, x + w, y + h},
				new float[]{u / img.w, v / img.h, (u + uw) / img.w, (v + vh) / img.h}, argb);
	}

	@Override
	public void picture(Object texture, int tw, int th, float x, float y, float w, float h, boolean smooth, int argb) {
		var t = mc.getTextureManager().getTexture(McGame.id(texture));
		TextureSetup setup = TextureSetup.singleTexture(t.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST));
		submit(RenderPipelines.GUI_TEXTURED, setup, new float[]{x, y, x + w, y + h}, new float[]{0, 0, 1, 1}, argb);
	}

	/** Como InventoryScreen.renderEntityInInventoryFollowsMouse, pero con el giro que se pida. */
	@Override
	public void player(int x0, int y0, int x1, int y1, float size, float yaw) {
		if (mc.player == null) return;
		EntityRenderer<? super LocalPlayer, ?> renderer = mc.getEntityRenderDispatcher().getRenderer(mc.player);
		EntityRenderState state = renderer.createRenderState(mc.player, 1f);
		state.lightCoords = 15728880;
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.nameTag = null;
		if (state instanceof LivingEntityRenderState living) {
			living.bodyRot = 180 + yaw;
			living.yRot = 0;
			living.xRot = 0;
			living.scale = 1;
		}
		// El centro del rectángulo queda a 1,2 bloques del suelo: caben los pies y un sombrero alto.
		g.submitEntityRenderState(state, size, new Vector3f(0, 1.2f, 0), new Quaternionf().rotateZ((float) Math.PI), null, x0, y0, x1, y1);
	}

	@Override
	public void text(String s, Face face, float x, float y, int argb, boolean shadow) {
		if (face == Face.MC) {
			g.drawString(mc.font, s, Math.round(x), Math.round(y), argb, shadow);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.drawString(mc.font, comp(s, face), 0, 0, argb, shadow);
		g.pose().popMatrix();
	}

	@Override
	public void item(Object handle, int x, int y) {
		g.renderItem((ItemStack) handle, x, y);
	}

	@Override
	@SuppressWarnings("unchecked")
	public void effect(Object handle, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite((Holder<MobEffect>) handle), x, y, 18, 18);
	}

	@Override
	public void scissor(int x0, int y0, int x1, int y1) {
		// Desde la 1.21 el recorte pasa por la matriz actual; aquí las medidas ya son de la interfaz.
		g.pose().pushMatrix();
		g.pose().identity();
		g.enableScissor(x0, y0, x1, y1);
		g.pose().popMatrix();
	}

	@Override
	public void endScissor() {
		g.disableScissor();
	}

	@Override
	public void panorama(float partialTick) {
		mc.gameRenderer.getPanorama().render(g, width(), height(), true);
	}

	@Override
	public void blur(float partialTick) {
		g.nextStratum();
		g.blurBeforeThisStratum();
	}
}
