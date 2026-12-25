package cr.tiquilauncher.client.cosmetics;

import java.util.UUID;

/**
 * Geometría de la mascota en el hombro del jugador, en el espacio del cuerpo (después de aplicar la posición y
 * rotación de la parte "body" del modelo). Cada versión de Minecraft solo manda estos vértices a la pantalla.
 *
 * La animación es la misma de cloudflare/capes/scripts/mascotas/motor.mjs y de src/lib/pets3d.ts.
 */
public final class PetMesh {
	private static final PetMesh[] NONE = {};
	private static final float SHOULDER = 0.3f, TURN = 10;

	public final Object texture;
	public final WingMesh.Part[] parts;

	private PetMesh(Object texture, WingMesh.Part[] parts) {
		this.texture = texture;
		this.parts = parts;
	}

	/** Mascota del jugador (y su accesorio) en este fotograma; vacío si no tiene o no ha cargado. */
	public static PetMesh[] build(UUID id, WingMesh.Pose pose) {
		PetService.Choice c = PetService.choiceFor(id);
		PetService.Loaded pet = c == null ? null : PetService.model(c.id);
		if (pet == null) return NONE;
		Object texture = PetService.texture(c.id, pet, c.color);
		if (texture == null) return NONE;
		PetService.Motion m = PetService.motion(id);
		move(m, pose);
		// Cada jugador va a su ritmo: dos mascotas iguales no parpadean a la vez.
		long ms = System.currentTimeMillis() + (id.hashCode() & 0xFFFF);

		float s = pet.scale * c.size, side = c.left ? 1 : -1, a = (float) Math.toRadians(TURN * side), cos = (float) Math.cos(a) * s, sin = (float) Math.sin(a) * s;
		// Si es más grande, también se aparta más de la cabeza.
		float x = side * (4.6f + (pet.x - 4.6f) * c.size);
		float[] root = {cos, 0, sin, x, 0, s, 0, SHOULDER, -sin, 0, cos, 0};
		float[][] bones = bones(pet.bones, ms, m, root);
		PetMesh body = new PetMesh(texture, faces(pet, bones));

		PetService.Loaded acc = c.acc == null ? null : PetService.model("acc/" + c.acc);
		PetService.Anchor at = acc == null || acc.place == null ? null : pet.anchors.get(acc.place);
		Object skin = at == null ? null : PetService.texture("acc/" + c.acc, acc, 0);
		if (skin == null) return new PetMesh[]{body};
		float[] on = mul(bones[at.bone], new float[]{at.s, 0, 0, at.x, 0, at.s, 0, at.y, 0, 0, at.s, at.z});
		return new PetMesh[]{body, new PetMesh(skin, faces(acc, bones(acc.bones, ms, m, on)))};
	}

	private static void move(PetService.Motion m, WingMesh.Pose p) {
		long now = System.nanoTime();
		float dt = m.last == 0 ? 1 : Math.min(0.2f, (now - m.last) / 1e9f), k = Math.min(1, dt * 7);
		m.last = now;
		boolean air = p.flying || p.gliding || !p.onGround && !p.riding;
		m.walk += ((air || p.crouching ? 0 : Math.min(1, p.walk * 1.4f)) - m.walk) * k;
		m.air += ((air ? 1 : 0) - m.air) * k;
		m.crouch += ((p.crouching && !air ? 1 : 0) - m.crouch) * k;
	}

	private static float[][] bones(PetService.Bone[] bones, long ms, PetService.Motion m, float[] root) {
		float[] weight = {1, Math.max(0, 1 - Math.max(m.walk, Math.max(m.air, m.crouch))), m.walk, m.air, m.crouch};
		float[][] out = new float[bones.length][];
		float[] v = new float[9];
		for (int i = 0; i < bones.length; i++) {
			PetService.Bone b = bones[i];
			for (int k = 0; k < 3; k++) {
				v[k] = b.r[k];
				v[k + 3] = 0;
				v[k + 6] = 1;
			}
			for (float[] c : b.ch) {
				float w = weight[(int) c[5]];
				if (w > 0.001f) v[(int) c[0]] += w * c[2] * wave((int) c[1], ms / (double) c[3] + c[4]);
			}
			double x = Math.toRadians(v[0]), y = Math.toRadians(v[1]), z = Math.toRadians(v[2]);
			float cx = (float) Math.cos(x), sx = (float) Math.sin(x), cy = (float) Math.cos(y), sy = (float) Math.sin(y), cz = (float) Math.cos(z), sz = (float) Math.sin(z);
			out[i] = mul(b.parent < 0 ? root : out[b.parent], new float[]{
					(cy * cz + sy * sx * sz) * v[6], (-cy * sz + sy * sx * cz) * v[7], sy * cx * v[8], b.p[0] + v[3],
					cx * sz * v[6], cx * cz * v[7], -sx * v[8], b.p[1] + v[4],
					(-sy * cz + cy * sx * sz) * v[6], (sy * sz + cy * sx * cz) * v[7], cy * cx * v[8], b.p[2] + v[5]});
		}
		return out;
	}

	private static float wave(int f, double t) {
		long n = (long) Math.floor(t);
		double k = t - n;
		switch (f) {
			case 0:
				return (float) Math.sin(k * Math.PI * 2);
			case 1:
				return (float) Math.abs(Math.sin(k * Math.PI));
			case 2: {
				double q = (k - 0.86) / 0.14;
				return k < 0.86 ? 0 : (float) (Math.sin(q * Math.PI * 4) * (1 - q));
			}
			case 3: {
				double s = Math.min(1, k / 0.13), e = s * s * (3 - 2 * s);
				return (float) (random((int) n - 1) * (1 - e) + random((int) n) * e);
			}
			case 4:
				return k < 0.955 ? 0 : 1;
			case 5:
				return (float) k * 360;
			default:
				return 1;
		}
	}

	private static float random(int n) {
		int h = (n ^ 0x5bd1e995) * 1103515245 + 12345;
		return (h >>> 16 & 0x7fff) / 16383.5f - 1;
	}

	private static float[] mul(float[] a, float[] b) {
		float[] o = new float[12];
		for (int r = 0; r < 12; r += 4)
			for (int c = 0; c < 4; c++) o[r + c] = a[r] * b[c] + a[r + 1] * b[4 + c] + a[r + 2] * b[8 + c] + (c == 3 ? a[r + 3] : 0);
		return o;
	}

	private static WingMesh.Part[] faces(PetService.Loaded l, float[][] bones) {
		WingMesh.Part[] out = new WingMesh.Part[l.parts.length];
		for (int i = 0; i < out.length; i++) {
			PetService.Part p = l.parts[i];
			WingMesh.Part o = out[i] = new WingMesh.Part(p.glow);
			float[] m = bones[p.bone], q = p.q, v = o.v = new float[q.length / 5 * WingMesh.STRIDE];
			o.n = q.length / 5;
			for (int k = 0, at = 0; k < q.length; k += 5, at += WingMesh.STRIDE) {
				// El modelo viene con +y arriba y +z al frente; en el juego esos dos ejes están al revés.
				v[at] = (m[0] * q[k] + m[1] * q[k + 1] + m[2] * q[k + 2] + m[3]) / 16f;
				v[at + 1] = -(m[4] * q[k] + m[5] * q[k + 1] + m[6] * q[k + 2] + m[7]) / 16f;
				v[at + 2] = -(m[8] * q[k] + m[9] * q[k + 1] + m[10] * q[k + 2] + m[11]) / 16f;
				v[at + 3] = q[k + 3];
				v[at + 4] = q[k + 4];
			}
			for (int k = 0; k < v.length; k += WingMesh.STRIDE * 4) HatService.normal(v, k);
		}
		return out;
	}
}
