// Alas en 3D para la vista previa (skinview3d / three.js). Hace lo mismo que el mod TiquiCapes
// (mod/tiquicapes/.../WingsLayer.java): cada capa de profundidad del ala es su textura extruida un
// pixel, partida en dos tramos que se doblan en la articulación, y su espejo del otro lado. Las
// capas van una detrás de otra (la 0 pegada a la espalda) y aletean con un pelito de retraso.

import * as THREE from "three";
import type { TiquiWing } from "./api";

type Edge = [number, number, number]; // x, y, lado (0 izq, 1 der, 2 arriba, 3 abajo)

/** Geometría de un tramo [x0, x1) de una capa. Unidades: pixels del modelo (k por texel). */
function partGeometry(w: TiquiWing, layer: number, edges: Edge[], x0: number, x1: number, k: number) {
  const pos: number[] = [], uv: number[] = [], nrm: number[] = [], idx: number[] = [];
  const half = k / 2;
  const tw = w.w * w.layers, uo = layer * w.w;
  const X = (px: number) => (px - w.rootX) * k;
  const Y = (py: number) => -(py - w.rootY) * k; // la textura va hacia abajo; three.js hacia arriba
  const quad = (n: [number, number, number], vs: [number, number, number, number, number][]) => {
    const base = pos.length / 3;
    for (const [x, y, z, u, v] of vs) {
      pos.push(x, y, z);
      uv.push(u, 1 - v);
      nrm.push(...n);
    }
    idx.push(base, base + 1, base + 2, base, base + 2, base + 3);
  };
  const u0 = (uo + x0) / tw, u1 = (uo + x1) / tw;
  // atrás (-z, lo que se ve desde detrás del jugador) y adelante (+z)
  quad([0, 0, -1], [[X(x0), Y(0), -half, u0, 0], [X(x0), Y(w.h), -half, u0, 1], [X(x1), Y(w.h), -half, u1, 1], [X(x1), Y(0), -half, u1, 0]]);
  quad([0, 0, 1], [[X(x0), Y(0), half, u0, 0], [X(x1), Y(0), half, u1, 0], [X(x1), Y(w.h), half, u1, 1], [X(x0), Y(w.h), half, u0, 1]]);
  for (const [px, py, d] of edges) {
    if (px < x0 || px >= x1) continue;
    const u = (uo + px + 0.5) / tw, v = (py + 0.5) / w.h;
    const l = X(px), r = X(px + 1), t = Y(py), b = Y(py + 1);
    if (d === 0) quad([-1, 0, 0], [[l, t, -half, u, v], [l, b, -half, u, v], [l, b, half, u, v], [l, t, half, u, v]]);
    else if (d === 1) quad([1, 0, 0], [[r, t, -half, u, v], [r, t, half, u, v], [r, b, half, u, v], [r, b, -half, u, v]]);
    else if (d === 2) quad([0, 1, 0], [[l, t, -half, u, v], [l, t, half, u, v], [r, t, half, u, v], [r, t, -half, u, v]]);
    else quad([0, -1, 0], [[l, b, -half, u, v], [r, b, -half, u, v], [r, b, half, u, v], [l, b, half, u, v]]);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute("position", new THREE.Float32BufferAttribute(pos, 3));
  g.setAttribute("uv", new THREE.Float32BufferAttribute(uv, 2));
  g.setAttribute("normal", new THREE.Float32BufferAttribute(nrm, 3));
  g.setIndex(idx);
  return g;
}

function frameEdges(data: Uint8ClampedArray, w: TiquiWing, f: number, layer: number): Edge[] {
  const tw = w.w * w.layers;
  const solid = (x: number, y: number) =>
    x >= 0 && y >= 0 && x < w.w && y < w.h && data[((f * w.h + y) * tw + layer * w.w + x) * 4 + 3] > 16;
  const out: Edge[] = [];
  const dirs = [[-1, 0], [1, 0], [0, -1], [0, 1]];
  for (let y = 0; y < w.h; y++)
    for (let x = 0; x < w.w; x++) {
      if (!solid(x, y)) continue;
      dirs.forEach(([dx, dy], d) => {
        if (!solid(x + dx, y + dy)) out.push([x, y, d]);
      });
    }
  return out;
}

type Part = { geos: { inner: THREE.BufferGeometry; outer: THREE.BufferGeometry }[]; inner: THREE.Group[]; outer: THREE.Group[]; meshes: THREE.Mesh[] };

export class WingsModel extends THREE.Group {
  private parts: Part[] = [];
  private materials: THREE.MeshStandardMaterial[] = [];
  private frameCanvas: HTMLCanvasElement;
  private texture: THREE.CanvasTexture;
  private shown = -1;
  private phase = 0;

  private constructor(private wing: TiquiWing, private strip: HTMLImageElement, data: Uint8ClampedArray) {
    super();
    this.name = "tiquiwings";
    const layers = Math.max(1, wing.layers || 1);
    this.frameCanvas = document.createElement("canvas");
    this.frameCanvas.width = wing.w * layers;
    this.frameCanvas.height = wing.h;
    this.texture = new THREE.CanvasTexture(this.frameCanvas);
    this.texture.magFilter = THREE.NearestFilter;
    this.texture.minFilter = THREE.NearestFilter;
    this.texture.colorSpace = THREE.SRGBColorSpace;
    const k = 0.42 * wing.size;
    const jx = (wing.joint - wing.rootX) * k;
    for (let layer = 0; layer < layers; layer++) {
      const glow = ((wing.glowMask ?? 0) >> layer) & 1;
      const material = new THREE.MeshStandardMaterial({
        map: this.texture,
        alphaTest: 0.5,
        side: THREE.DoubleSide,
        ...(glow ? { emissive: 0xffffff, emissiveMap: this.texture, emissiveIntensity: 0.6 } : {}),
      });
      this.materials.push(material);
      const part: Part = { geos: [], inner: [], outer: [], meshes: [] };
      for (let f = 0; f < wing.frames; f++) {
        const e = frameEdges(data, wing, f, layer);
        part.geos.push({ inner: partGeometry(wing, layer, e, 0, wing.joint, k), outer: partGeometry(wing, layer, e, wing.joint, wing.w, k) });
      }
      for (const sign of [1, -1]) {
        const side = new THREE.Group();
        // espalda, 4 pixels bajo el cuello, detrás de la capa; cada capa un poco más afuera
        side.position.set(sign, 2, -3.2 - layer * k * 1.5);
        side.scale.x = sign;
        const inner = new THREE.Group();
        const innerMesh = new THREE.Mesh(part.geos[0].inner, material);
        const hinge = new THREE.Group();
        hinge.position.x = jx;
        const outerMesh = new THREE.Mesh(part.geos[0].outer, material);
        outerMesh.position.x = -jx;
        hinge.add(outerMesh);
        inner.add(innerMesh, hinge);
        side.add(inner);
        this.add(side);
        part.inner.push(inner);
        part.outer.push(hinge);
        part.meshes.push(innerMesh, outerMesh);
      }
      this.parts.push(part);
    }
    this.update(0);
  }

  static async load(wing: TiquiWing): Promise<WingsModel> {
    const img = new Image();
    img.src = wing.dataUrl;
    await img.decode();
    const c = document.createElement("canvas");
    c.width = img.width;
    c.height = img.height;
    const ctx = c.getContext("2d")!;
    ctx.drawImage(img, 0, 0);
    const data = ctx.getImageData(0, 0, img.width, img.height).data;
    return new WingsModel(wing, img, data);
  }

  /** Avanza la animación dt segundos (aleteo tranquilo, como caminando). */
  update(dt: number) {
    const w = this.wing;
    let speed = 0.6, amp = 13, spread = 25, fold = 0;
    if (w.flap === "flutter") { speed *= 3.2; amp *= 0.75; }
    else if (w.flap === "hover") { speed *= 0.55; amp *= 0.45; spread += 6; }
    else if (w.flap === "bat") fold += 10;
    this.phase = (this.phase + speed * dt) % 1;
    const rad = THREE.MathUtils.degToRad;
    this.parts.forEach((p, layer) => {
      const a = (this.phase - layer * 0.035) * Math.PI * 2;
      const sweep = spread + amp * Math.sin(a);
      const lift = 6 + amp * 0.35 * Math.cos(a);
      const bend = fold * 0.5 + amp * 0.55 * Math.sin(a - 0.9);
      for (const g of p.inner) g.rotation.set(0, rad(sweep), rad(lift), "YZX");
      for (const g of p.outer) g.rotation.set(0, rad(bend), 0);
    });

    const frame = w.frames > 1 ? Math.floor(Date.now() / w.frameMs) % w.frames : 0;
    if (frame !== this.shown) {
      this.shown = frame;
      const cw = this.frameCanvas.width;
      const ctx = this.frameCanvas.getContext("2d")!;
      ctx.clearRect(0, 0, cw, w.h);
      ctx.drawImage(this.strip, 0, frame * w.h, cw, w.h, 0, 0, cw, w.h);
      this.texture.needsUpdate = true;
      for (const p of this.parts)
        p.meshes.forEach((m, i) => (m.geometry = i % 2 ? p.geos[frame].outer : p.geos[frame].inner));
    }
  }

  dispose() {
    for (const p of this.parts) p.geos.forEach((g) => (g.inner.dispose(), g.outer.dispose()));
    this.texture.dispose();
    this.materials.forEach((m) => m.dispose());
  }
}
