package cr.tiquilauncher.client.cosmetics;

import java.util.Arrays;
import java.util.UUID;

/**
 * Geometría de las alas en la espalda del jugador, en el espacio del cuerpo (después de aplicar la posición
 * y rotación de la parte "body" del modelo). Cada versión de Minecraft solo manda estos vértices a la pantalla.
 *
 * Cada ala es la textura extruida un pixel de grosor (como los ítems en la mano) y está partida en
 * dos tramos (adentro y afuera de la "articulación"), así el aleteo se dobla como un ala de verdad.
 */
public final class WingMesh {
	/** Números por vértice: x, y, z, u, v, nx, ny, nz. Cada 4 vértices son una cara. */
	public static final int STRIDE = 8;
	private static final float TAU = (float) (Math.PI * 2);

	/** Lo que está haciendo el jugador. */
	public static final class Pose {
		public boolean crouching, flying, gliding, onGround, riding;
		public float vy, walk;
	}

	/** Una capa de profundidad de las dos alas. glow: se dibuja con brillo máximo. */
	public static final class Part {
		public final boolean glow;
		public float[] v = new float[STRIDE * 512];
		/** Vértices. */
		public int n;

		Part(boolean glow) {
			this.glow = glow;
		}
	}

	public final Object texture;
	public final Part[] parts;

	private WingMesh(Object texture, Part[] parts) {
		this.texture = texture;
		this.parts = parts;
	}

	/** Alas del jugador en este fotograma, o null si no tiene (o no han cargado). */
	public static WingMesh build(UUID id, Pose p) {
		WingService.Loaded wings = WingService.wingsFor(id);
		if (wings == null) return null;
		WingService.Info info = wings.info;
		WingService.Motion m = WingService.motion(id);
		animate(m, info, p);

		float k = info.size * 0.42f / 16f; // tamaño de un pixel de la textura
		Part[] parts = new Part[info.layers];
		// Cada capa de profundidad va un poco más afuera y aletea con un pelito de retraso:
		// así el ala se ve con volumen y las plumas de encima "siguen" a las de abajo.
		for (int layer = 0; layer < info.layers; layer++) {
			Part part = parts[layer] = new Part(info.glows(layer));
			float ph = (m.phase - layer * 0.035f) * TAU;
			float sweep = m.spread + m.amp * (float) Math.sin(ph);
			float lift = 6f + m.amp * 0.35f * (float) Math.cos(ph);
			float bend = m.fold * 0.5f + m.amp * 0.55f * (float) Math.sin(ph - 0.9f);
			int[] edges = wings.edges[wings.shown][layer];
			float hinge = (info.joint - info.rootX) * k;
			for (int side = 0; side < 2; side++) {
				Mat t = new Mat();
				t.translate(0f, 4f / 16f, 3.2f / 16f); // detrás de la capa
				if (side == 1) t.mirrorX();
				t.translate(1f / 16f, 0f, layer * k * 1.5f);
				t.rotateY(-sweep);
				t.rotateZ(-lift);
				piece(part, t, info, layer, edges, k, 0, info.joint);
				// tramo de afuera, doblado en la articulación
				t.translate(hinge, 0f, 0f);
				t.rotateY(-bend);
				t.translate(-hinge, 0f, 0f);
				piece(part, t, info, layer, edges, k, info.joint, info.w);
			}
		}
		return new WingMesh(wings.texture, parts);
	}

	/** Calcula hacia dónde va el aleteo según lo que hace el jugador, y lo suaviza. */
	private static void animate(WingService.Motion m, WingService.Info info, Pose p) {
		float dt = m.tick();
		boolean air = !p.onGround && !p.riding;
		float walk = Math.min(1f, p.walk);
		float speed, amp, spread, fold = 0f;
		if (p.crouching) { // plegadas
			speed = 0.2f;
			amp = 2f;
			spread = 62f;
			fold = 40f;
		} else if (p.flying || p.gliding) {
			speed = 1.5f;
			amp = 34f;
			spread = 12f;
		} else if (air) {
			boolean falling = p.vy < -0.3f; // cayendo: planean
			speed = falling ? 0.6f : 1.25f;
			amp = falling ? 10f : 30f;
			spread = falling ? 4f : 16f;
		} else {
			speed = 0.32f + walk * 0.55f;
			amp = 9f + walk * 8f;
			spread = 28f - walk * 6f;
		}
		if (info.flap.equals("flutter")) {
			speed *= 3.2f;
			amp *= 0.75f;
		} else if (info.flap.equals("hover")) {
			speed *= 0.55f;
			amp *= 0.45f;
			spread += 6f;
		} else if (info.flap.equals("bat")) {
			fold += 10f;
		}
		float a = dt == 0f ? 1f : Math.min(1f, dt * 4f);
		m.speed += (speed - m.speed) * a;
		m.amp += (amp - m.amp) * a;
		m.spread += (spread - m.spread) * a;
		m.fold += (fold - m.fold) * a;
		m.phase = (m.phase + m.speed * dt) % 1f;
	}

	/** Un tramo del ala: las caras de adelante/atrás (un solo cuadro) y sus bordes. */
	private static void piece(Part o, Mat t, WingService.Info info, int layer, int[] edges, float k, int x0, int x1) {
		float w = info.w, h = info.h, rx = info.rootX, ry = info.rootY, half = k * 0.5f;
		// la textura trae las capas una al lado de la otra
		float tw = w * info.layers, uo = layer * w;
		float ax = (x0 - rx) * k, bx = (x1 - rx) * k, ay = -ry * k, by = (h - ry) * k;
		float u0 = (uo + x0) / tw, u1 = (uo + x1) / tw;
		// atrás (lo que se ve desde detrás del jugador)
		quad(o, t, 0, 0, 1, ax, ay, half, u0, 0, bx, ay, half, u1, 0, bx, by, half, u1, 1, ax, by, half, u0, 1);
		// adelante
		quad(o, t, 0, 0, -1, ax, by, -half, u0, 1, bx, by, -half, u1, 1, bx, ay, -half, u1, 0, ax, ay, -half, u0, 0);
		for (int i = 0; i < edges.length; i += 3) {
			int px = edges[i], py = edges[i + 1], d = edges[i + 2];
			if (px < x0 || px >= x1) continue;
			float u = (uo + px + 0.5f) / tw, v = (py + 0.5f) / h;
			float l = (px - rx) * k, r = (px + 1 - rx) * k, a = (py - ry) * k, b = (py + 1 - ry) * k;
			if (d == 0) quad(o, t, -1, 0, 0, l, a, -half, u, v, l, a, half, u, v, l, b, half, u, v, l, b, -half, u, v);
			else if (d == 1) quad(o, t, 1, 0, 0, r, b, -half, u, v, r, b, half, u, v, r, a, half, u, v, r, a, -half, u, v);
			else if (d == 2) quad(o, t, 0, -1, 0, l, a, -half, u, v, r, a, -half, u, v, r, a, half, u, v, l, a, half, u, v);
			else quad(o, t, 0, 1, 0, l, b, half, u, v, r, b, half, u, v, r, b, -half, u, v, l, b, -half, u, v);
		}
	}

	private static void quad(Part o, Mat t, float nx, float ny, float nz, float... p) {
		if ((o.n + 4) * STRIDE > o.v.length) o.v = Arrays.copyOf(o.v, o.v.length * 2);
		for (int i = 0; i < 20; i += 5) {
			int at = o.n++ * STRIDE;
			t.point(p[i], p[i + 1], p[i + 2], o.v, at);
			o.v[at + 3] = p[i + 3];
			o.v[at + 4] = p[i + 4];
			t.normal(nx, ny, nz, o.v, at + 5);
		}
	}

	/** Matriz afín mínima: cada operación se aplica antes que las anteriores, como PoseStack. */
	private static final class Mat {
		private float a = 1, b, c, d, e = 1, f, g, h, i = 1, x, y, z;

		void translate(float tx, float ty, float tz) {
			x += a * tx + b * ty + c * tz;
			y += d * tx + e * ty + f * tz;
			z += g * tx + h * ty + i * tz;
		}

		void mirrorX() {
			a = -a;
			d = -d;
			g = -g;
		}

		void rotateY(float deg) {
			float s = (float) Math.sin(Math.toRadians(deg)), k = (float) Math.cos(Math.toRadians(deg));
			float na = a * k - c * s, nd = d * k - f * s, ng = g * k - i * s;
			c = a * s + c * k;
			f = d * s + f * k;
			i = g * s + i * k;
			a = na;
			d = nd;
			g = ng;
		}

		void rotateZ(float deg) {
			float s = (float) Math.sin(Math.toRadians(deg)), k = (float) Math.cos(Math.toRadians(deg));
			float na = a * k + b * s, nd = d * k + e * s, ng = g * k + h * s;
			b = b * k - a * s;
			e = e * k - d * s;
			h = h * k - g * s;
			a = na;
			d = nd;
			g = ng;
		}

		void point(float px, float py, float pz, float[] o, int at) {
			o[at] = a * px + b * py + c * pz + x;
			o[at + 1] = d * px + e * py + f * pz + y;
			o[at + 2] = g * px + h * py + i * pz + z;
		}

		void normal(float px, float py, float pz, float[] o, int at) {
			o[at] = a * px + b * py + c * pz;
			o[at + 1] = d * px + e * py + f * pz;
			o[at + 2] = g * px + h * py + i * pz;
		}
	}
}
