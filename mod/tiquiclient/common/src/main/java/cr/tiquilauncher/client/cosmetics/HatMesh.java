package cr.tiquilauncher.client.cosmetics;

import java.util.UUID;

/**
 * Geometría del sombrero en el espacio de la cabeza (después de aplicar la posición y rotación de la parte
 * "head" del modelo). Cada versión de Minecraft solo manda estos vértices a la pantalla.
 */
public final class HatMesh {
	/** Con casco puesto el sombrero crece un poco (desde el centro de la cabeza) para quedar por fuera. */
	private static final float OVER_HELMET = 1.17f, HEAD_CENTER = -4f / 16f;

	public static final class Part {
		public final boolean glow;
		/** Mismo formato que WingMesh: x, y, z, u, v, nx, ny, nz; cada 4 vértices son una cara. */
		public final float[] v;
		/** Vértices. */
		public final int n;

		Part(boolean glow, float[] v) {
			this.glow = glow;
			this.v = v;
			this.n = v.length / WingMesh.STRIDE;
		}
	}

	public final Object texture;
	public final Part[] parts;

	private HatMesh(Object texture, Part[] parts) {
		this.texture = texture;
		this.parts = parts;
	}

	/** Sombrero del jugador en este fotograma, o null si no tiene (o no ha cargado). */
	public static HatMesh build(UUID id, boolean helmet) {
		HatService.Loaded hat = HatService.hatFor(id);
		if (hat == null) return null;
		long now = System.currentTimeMillis();
		Part[] parts = new Part[hat.parts.length];
		for (int i = 0; i < parts.length; i++) parts[i] = new Part(hat.parts[i].glow, pose(hat.parts[i], now, helmet));
		return new HatMesh(hat.texture, parts);
	}

	private static float[] pose(HatService.Part p, long now, boolean helmet) {
		if (p.anim == HatService.NONE && !helmet) return p.v;
		float[] o = p.v.clone();
		if (p.anim != HatService.NONE) {
			double t = ((now % p.ms) / (double) p.ms + p.phase) % 1.0;
			double wave = Math.sin(t * Math.PI * 2);
			if (p.anim == HatService.BOB) {
				for (int i = 1; i < o.length; i += WingMesh.STRIDE) o[i] -= (float) (p.amp * wave / 16.0);
			} else {
				double a = p.anim == HatService.SPIN ? t * Math.PI * 2 : Math.toRadians(p.amp) * wave;
				// El modelo viene con +y arriba y +z al frente; aquí esos dos ejes están al revés.
				if (p.axis != 'x') a = -a;
				float s = (float) Math.sin(a), c = (float) Math.cos(a);
				for (int i = 0; i < o.length; i += WingMesh.STRIDE) {
					turn(o, i, p.axis, s, c, p.px, p.py, p.pz);
					turn(o, i + 5, p.axis, s, c, 0, 0, 0);
				}
			}
		}
		if (helmet)
			for (int i = 0; i < o.length; i += WingMesh.STRIDE) {
				o[i] *= OVER_HELMET;
				o[i + 1] = HEAD_CENTER + (o[i + 1] - HEAD_CENTER) * OVER_HELMET;
				o[i + 2] *= OVER_HELMET;
			}
		return o;
	}

	private static void turn(float[] o, int i, char axis, float s, float c, float px, float py, float pz) {
		float x = o[i] - px, y = o[i + 1] - py, z = o[i + 2] - pz;
		if (axis == 'x') {
			o[i + 1] = py + y * c - z * s;
			o[i + 2] = pz + y * s + z * c;
		} else if (axis == 'z') {
			o[i] = px + x * c - y * s;
			o[i + 1] = py + x * s + y * c;
		} else {
			o[i] = px + x * c + z * s;
			o[i + 2] = pz - x * s + z * c;
		}
	}
}
