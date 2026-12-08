package cr.tiquilauncher.capes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * Dibuja las alas en la espalda del jugador. Van aparte de la capa: se pueden usar las dos juntas.
 *
 * Cada ala es la textura extruida un pixel de grosor (como los ítems en la mano) y está partida en
 * dos tramos (adentro y afuera de la "articulación"), así el aleteo se dobla como un ala de verdad.
 */
public final class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final float TAU = (float) (Math.PI * 2);

	public WingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		if (state.isInvisible || state.isSpectator) return;
		if (!(state instanceof WingsState ws)) return;
		UUID id = ws.tiqui$uuid();
		WingService.Loaded wings = WingService.wingsFor(id);
		if (wings == null) return;
		// Con élitra puesta no se ven (la élitra ocupa la espalda).
		if (state.chestEquipment != null && state.chestEquipment.has(DataComponents.GLIDER)) return;

		WingService.Info info = wings.info;
		WingService.Motion m = WingService.motion(id);
		animate(m, info, state, ws);

		RenderType type = RenderTypes.entityCutout(wings.location);
		float k = info.size() * 0.42f / 16f; // tamaño de un pixel de la textura

		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0f, 4f / 16f, 3.2f / 16f); // detrás de la capa
		// Cada capa de profundidad va un poco más afuera y aletea con un pelito de retraso:
		// así el ala se ve con volumen y las plumas de encima "siguen" a las de abajo.
		for (int layer = 0; layer < info.layers(); layer++) {
			float ph = (m.phase - layer * 0.035f) * TAU;
			float sweep = m.spread + m.amp * (float) Math.sin(ph);
			float lift = 6f + m.amp * 0.35f * (float) Math.cos(ph);
			float bend = m.fold * 0.5f + m.amp * 0.55f * (float) Math.sin(ph - 0.9f);
			int lit = info.glows(layer) ? LightCoordsUtil.FULL_BRIGHT : light;
			int[] edges = wings.edges(layer).clone();
			float dz = layer * k * 1.5f;
			for (int side = 0; side < 2; side++) {
				poseStack.pushPose();
				if (side == 1) poseStack.scale(-1f, 1f, 1f);
				poseStack.translate(1f / 16f, 0f, dz);
				poseStack.rotateDegrees(Axis.YP, -sweep);
				poseStack.rotateDegrees(Axis.ZP, -lift);
				// tramo de adentro
				submitPart(poseStack, collector, type, info, layer, edges, k, 0, info.joint(), lit);
				// tramo de afuera, doblado en la articulación
				poseStack.translate((info.joint() - info.rootX()) * k, 0f, 0f);
				poseStack.rotateDegrees(Axis.YP, -bend);
				poseStack.translate(-(info.joint() - info.rootX()) * k, 0f, 0f);
				submitPart(poseStack, collector, type, info, layer, edges, k, info.joint(), info.w(), lit);
				poseStack.popPose();
			}
		}
		poseStack.popPose();
	}

	/** Calcula hacia dónde va el aleteo según lo que hace el jugador, y lo suaviza. */
	private static void animate(WingService.Motion m, WingService.Info info, AvatarRenderState s, WingsState ws) {
		float dt = WingService.tick(m);
		boolean flying = ws.tiqui$flying() || s.isFallFlying;
		boolean air = !ws.tiqui$onGround() && !s.isPassenger;
		float walk = Math.min(1f, s.walkAnimationSpeed);

		float speed, amp, spread, fold = 0f;
		if (s.isCrouching) {
			speed = 0.2f; amp = 2f; spread = 62f; fold = 40f; // plegadas
		} else if (flying) {
			speed = 1.5f; amp = 34f; spread = 12f;
		} else if (air) {
			speed = ws.tiqui$vy() < -0.3f ? 0.6f : 1.25f; // cayendo: planean
			amp = ws.tiqui$vy() < -0.3f ? 10f : 30f;
			spread = ws.tiqui$vy() < -0.3f ? 4f : 16f;
		} else {
			speed = 0.32f + walk * 0.55f; amp = 9f + walk * 8f; spread = 28f - walk * 6f;
		}
		switch (info.flap()) {
			case "flutter" -> { speed *= 3.2f; amp *= 0.75f; }
			case "hover" -> { speed *= 0.55f; amp *= 0.45f; spread += 6f; }
			case "bat" -> { fold += 10f; }
			default -> {}
		}
		float a = dt == 0f ? 1f : Math.min(1f, dt * 4f);
		m.speed += (speed - m.speed) * a;
		m.amp += (amp - m.amp) * a;
		m.spread += (spread - m.spread) * a;
		m.fold += (fold - m.fold) * a;
		m.phase = (m.phase + m.speed * dt) % 1f;
	}

	/** Manda un tramo del ala: las caras de adelante/atrás (un solo cuadro) y sus bordes. */
	private static void submitPart(PoseStack ps, SubmitNodeCollector c, RenderType type, WingService.Info info,
	                               int layer, int[] edges, float k, int x0, int x1, int light) {
		final float w = info.w(), h = info.h(), rx = info.rootX(), ry = info.rootY();
		final float half = k * 0.5f;
		// la textura trae las capas una al lado de la otra
		final float tw = w * info.layers(), uo = layer * w;
		c.submitCustomGeometry(ps, type, (pose, vc) -> {
			Matrix4f mat = pose.pose();
			float ax = (x0 - rx) * k, bx = (x1 - rx) * k;
			float ay = (0 - ry) * k, by = (h - ry) * k;
			float u0 = (uo + x0) / tw, u1 = (uo + x1) / tw;
			// atrás (lo que se ve desde detrás del jugador)
			quad(vc, pose, mat, light, 0, 0, 1,
				ax, ay, half, u0, 0, bx, ay, half, u1, 0, bx, by, half, u1, 1, ax, by, half, u0, 1);
			// adelante
			quad(vc, pose, mat, light, 0, 0, -1,
				ax, by, -half, u0, 1, bx, by, -half, u1, 1, bx, ay, -half, u1, 0, ax, ay, -half, u0, 0);
			for (int i = 0; i < edges.length; i += 3) {
				int px = edges[i], py = edges[i + 1], d = edges[i + 2];
				if (px < x0 || px >= x1) continue;
				float u = (uo + px + 0.5f) / tw, v = (py + 0.5f) / h;
				float lx = (px - rx) * k, rxx = (px + 1 - rx) * k;
				float ty = (py - ry) * k, byy = (py + 1 - ry) * k;
				switch (d) {
					case 0 -> quad(vc, pose, mat, light, -1, 0, 0,
						lx, ty, -half, u, v, lx, ty, half, u, v, lx, byy, half, u, v, lx, byy, -half, u, v);
					case 1 -> quad(vc, pose, mat, light, 1, 0, 0,
						rxx, byy, -half, u, v, rxx, byy, half, u, v, rxx, ty, half, u, v, rxx, ty, -half, u, v);
					case 2 -> quad(vc, pose, mat, light, 0, -1, 0,
						lx, ty, -half, u, v, rxx, ty, -half, u, v, rxx, ty, half, u, v, lx, ty, half, u, v);
					default -> quad(vc, pose, mat, light, 0, 1, 0,
						lx, byy, half, u, v, rxx, byy, half, u, v, rxx, byy, -half, u, v, lx, byy, -half, u, v);
				}
			}
		});
	}

	private static void quad(VertexConsumer vc, PoseStack.Pose pose, Matrix4f mat, int light, float nx, float ny, float nz,
	                         float x1, float y1, float z1, float u1, float v1,
	                         float x2, float y2, float z2, float u2, float v2,
	                         float x3, float y3, float z3, float u3, float v3,
	                         float x4, float y4, float z4, float u4, float v4) {
		vertex(vc, pose, mat, light, nx, ny, nz, x1, y1, z1, u1, v1);
		vertex(vc, pose, mat, light, nx, ny, nz, x2, y2, z2, u2, v2);
		vertex(vc, pose, mat, light, nx, ny, nz, x3, y3, z3, u3, v3);
		vertex(vc, pose, mat, light, nx, ny, nz, x4, y4, z4, u4, v4);
	}

	private static void vertex(VertexConsumer vc, PoseStack.Pose pose, Matrix4f mat, int light, float nx, float ny, float nz,
	                           float x, float y, float z, float u, float v) {
		Vector3f p = mat.transformPosition(x, y, z, new Vector3f());
		vc.addVertex(p.x, p.y, p.z)
			.setColor(-1)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, nx, ny, nz);
	}
}
