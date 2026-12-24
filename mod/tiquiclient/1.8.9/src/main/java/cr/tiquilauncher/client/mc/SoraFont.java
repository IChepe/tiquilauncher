package cr.tiquilauncher.client.mc;

import cr.tiquilauncher.client.platform.Face;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.apache.logging.log4j.LogManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Minecraft 1.8.9 no sabe leer fuentes TTF: las letras se dibujan con Java en una textura por tamaño en pantalla,
 * con la misma métrica que usan las versiones nuevas (9 unidades de alto).
 */
final class SoraFont {
	private static final SoraFont[] FONTS = new SoraFont[Face.values().length];
	private static final FontRenderContext CTX = new FontRenderContext(null, true, true);

	private final Font font;
	/** Unidades de interfaz por em, y línea base medida desde arriba. */
	private final float em, baseline;
	private final Map<Character, Float> advances = new HashMap<>();
	private final Map<Integer, Atlas> atlases = new HashMap<>();
	private final TreeSet<Character> chars = new TreeSet<>();

	static SoraFont get(Face face) {
		SoraFont f = FONTS[face.ordinal()];
		return f != null ? f : (FONTS[face.ordinal()] = new SoraFont(face));
	}

	private SoraFont(Face face) {
		Font f;
		try (InputStream in = SoraFont.class.getResourceAsStream("/assets/tiquiclient/font/" + face.file)) {
			f = Font.createFont(Font.TRUETYPE_FONT, in);
		} catch (Exception e) {
			LogManager.getLogger("TiquiClient").warn("Fuente {} no disponible: {}", face.file, e.toString());
			f = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
		}
		font = f.deriveFont(1000f);
		LineMetrics m = font.getLineMetrics("Ag", CTX);
		em = 9000f / (m.getAscent() + m.getDescent());
		baseline = m.getAscent() / 1000f * em - 1;
		for (char c = ' '; c < 127; c++) chars.add(c);
	}

	private float advance(char c) {
		Float a = advances.get(c);
		if (a == null) advances.put(c, a = font.createGlyphVector(CTX, new char[]{c}).getGlyphMetrics(0).getAdvanceX() / 1000f * em);
		return a;
	}

	float width(String s) {
		float w = 0;
		for (int i = 0; i < s.length(); i++) w += advance(s.charAt(i));
		return w;
	}

	/** Dibuja en la matriz actual. pixels: cuántos pixeles de pantalla mide una unidad. */
	void draw(String s, float x, float y, float pixels, int argb) {
		for (int i = 0; i < s.length(); i++)
			if (chars.add(s.charAt(i))) {
				for (Atlas a : atlases.values()) a.texture.clearGlId();
				atlases.clear();
			}
		// Tamaños en escalera (×1,2): durante las animaciones no se crea una textura por cuadro.
		double want = Math.max(6, Math.min(110, em * pixels));
		int size = (int) Math.round(6 * Math.pow(1.2, Math.ceil(Math.log(want / 6) / Math.log(1.2) - 0.02)));
		Atlas atlas = atlases.get(size);
		if (atlas == null) atlases.put(size, atlas = new Atlas(size));
		com.mojang.blaze3d.platform.GlStateManager.bindTexture(atlas.texture.getGlId());
		int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
		float k = em / size; // unidades por pixel de la textura
		BufferBuilder vc = Tessellator.getInstance().getBuffer();
		vc.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			int[] cell = atlas.cells.get(c);
			if (cell != null) {
				float x0 = x - atlas.pad * k, y0 = y + baseline - atlas.up * k, x1 = x0 + cell[2] * k, y1 = y0 + atlas.cellH * k;
				double u0 = cell[0] / (double) atlas.w, v0 = cell[1] / (double) atlas.h;
				double u1 = (cell[0] + cell[2]) / (double) atlas.w, v1 = (cell[1] + atlas.cellH) / (double) atlas.h;
				vc.vertex(x0, y1, 0).texture(u0, v1).color(r, g, b, a).next();
				vc.vertex(x1, y1, 0).texture(u1, v1).color(r, g, b, a).next();
				vc.vertex(x1, y0, 0).texture(u1, v0).color(r, g, b, a).next();
				vc.vertex(x0, y0, 0).texture(u0, v0).color(r, g, b, a).next();
			}
			x += advance(c);
		}
		Tessellator.getInstance().draw();
	}

	private final class Atlas {
		final Map<Character, int[]> cells = new HashMap<>();
		final NativeImageBackedTexture texture;
		final int pad, up, cellH, w, h;

		Atlas(int size) {
			pad = 2 + size / 6;
			up = Math.round(size * 1.1f) + 1;
			cellH = up + Math.round(size * 0.4f) + 2;
			int side = 128;
			while (!layout(size, side)) side *= 2;
			w = h = side;
			BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = img.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.setColor(Color.WHITE);
			for (Map.Entry<Character, int[]> e : cells.entrySet()) {
				AffineTransform t = AffineTransform.getTranslateInstance(e.getValue()[0] + pad, e.getValue()[1] + up);
				t.scale(size / 1000.0, size / 1000.0);
				g.fill(t.createTransformedShape(font.createGlyphVector(CTX, new char[]{e.getKey()}).getOutline()));
			}
			g.dispose();
			texture = new NativeImageBackedTexture(img.getWidth(), img.getHeight());
			// Blanco también donde es transparente: si no, el filtro lineal deja un borde oscuro.
			int[] p = img.getRGB(0, 0, w, h, texture.getPixels(), 0, w);
			for (int i = 0; i < p.length; i++) p[i] |= 0xFFFFFF;
			texture.upload();
			com.mojang.blaze3d.platform.GlStateManager.bindTexture(texture.getGlId());
			texture.setFilter(true, false);
		}

		private boolean layout(int size, int side) {
			cells.clear();
			int x = 0, y = 0;
			for (char c : chars) {
				int cw = (int) Math.ceil(advance(c) / em * size) + pad * 2;
				if (x + cw > side) {
					x = 0;
					y += cellH;
				}
				if (cw > side || y + cellH > side) return false;
				cells.put(c, new int[]{x, y, cw});
				x += cw;
			}
			return true;
		}
	}
}
