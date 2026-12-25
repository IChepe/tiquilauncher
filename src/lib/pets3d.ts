// Mascotas en 3D para la vista previa (skinview3d / three.js). La animación es la misma de
// cloudflare/capes/scripts/mascotas/motor.mjs y de mod/tiquiclient/common/.../cosmetics/PetMesh.java.

import * as THREE from "three";
import type { PetChannel, PetModelData } from "./api";

/** Cómo se personalizó: se guarda como "id:color:accesorio:lado:tamaño". */
export type PetStyle = { id: string; color: number; acc: string | null; left: boolean; size: "chica" | "normal" | "grande" };
const SIZES = { chica: 0.8, normal: 1, grande: 1.2 };
const SHOULDER = 0.3, TURN = 10;

const PROPS = ["rx", "ry", "rz", "tx", "ty", "tz", "sx", "sy", "sz"];
const random = (n: number) => {
  const h = (Math.imul((n | 0) ^ 0x5bd1e995, 1103515245) + 12345) | 0;
  return ((h >>> 16) & 0x7fff) / 16383.5 - 1;
};
function wave(f: string, t: number) {
  const n = Math.floor(t), k = t - n;
  switch (f) {
    case "sin": return Math.sin(k * Math.PI * 2);
    case "beat": return Math.abs(Math.sin(k * Math.PI));
    case "flick": return k < 0.86 ? 0 : Math.sin(((k - 0.86) / 0.14) * Math.PI * 4) * (1 - (k - 0.86) / 0.14);
    case "blink": return k < 0.955 ? 0 : 1;
    case "spin": return k * 360;
    case "hold": {
      const s = Math.min(1, k / 0.13), e = s * s * (3 - 2 * s);
      return random(n - 1) * (1 - e) + random(n) * e;
    }
    default: return 1;
  }
}

/** Una mascota o un accesorio: un grupo por hueso. */
class Rig {
  readonly bones: THREE.Group[] = [];
  private moving: { bone: THREE.Group; p: number[]; r: number[]; ch: PetChannel[] }[] = [];
  private canvas = document.createElement("canvas");
  private map: THREE.CanvasTexture;
  private materials: THREE.Material[] = [];

  constructor(readonly data: PetModelData["model"], private strip: HTMLImageElement, parent: THREE.Object3D) {
    this.canvas.width = data.w;
    this.canvas.height = data.h;
    this.map = new THREE.CanvasTexture(this.canvas);
    this.map.magFilter = this.map.minFilter = THREE.NearestFilter;
    this.map.generateMipmaps = false;
    this.map.colorSpace = THREE.SRGBColorSpace;
    const material = (glow: boolean) => {
      const m = new THREE.MeshStandardMaterial({
        map: this.map, alphaTest: 0.1, side: THREE.DoubleSide,
        ...(glow ? { emissive: 0xffffff, emissiveMap: this.map, emissiveIntensity: 0.6 } : {}),
      });
      this.materials.push(m);
      return m;
    };
    const plain = material(false), bright = material(true);
    for (const b of data.huesos) {
      const g = new THREE.Group();
      g.rotation.order = "YXZ";
      (b.padre < 0 ? parent : this.bones[b.padre]).add(g);
      this.bones.push(g);
      this.moving.push({ bone: g, p: b.p, r: b.r ?? [0, 0, 0], ch: b.ch ?? [] });
    }
    for (const part of data.parts) this.bones[part.b].add(new THREE.Mesh(geometry(part.q, data.w, data.h), part.glow ? bright : plain));
    this.color(0);
  }

  color(row: number) {
    const { w, h } = this.data, ctx = this.canvas.getContext("2d")!;
    ctx.clearRect(0, 0, w, h);
    ctx.drawImage(this.strip, 0, (row < (this.data.colores ?? 1) ? row : 0) * h, w, h, 0, 0, w, h);
    this.map.needsUpdate = true;
  }

  /** walk: 0 quieto, 1 caminando. */
  update(ms: number, walk: number) {
    const weight = [1, 1 - walk, walk, 0, 0];
    for (const { bone, p, r, ch } of this.moving) {
      const v = [...r, 0, 0, 0, 1, 1, 1];
      for (const [prop, f, amp, per, phase = 0, state = 0] of ch) if (weight[state] > 0) v[PROPS.indexOf(prop)] += weight[state] * amp * wave(f, ms / per + phase);
      bone.rotation.set(v[0] * THREE.MathUtils.DEG2RAD, v[1] * THREE.MathUtils.DEG2RAD, v[2] * THREE.MathUtils.DEG2RAD);
      bone.position.set(p[0] + v[3], p[1] + v[4], p[2] + v[5]);
      // Una escala de 0 exacto rompe las normales.
      bone.scale.set(v[6] || 1e-4, v[7] || 1e-4, v[8] || 1e-4);
    }
  }

  dispose() {
    this.bones[0].removeFromParent();
    this.bones[0].traverse((o) => (o as THREE.Mesh).geometry?.dispose());
    this.map.dispose();
    this.materials.forEach((m) => m.dispose());
  }
}

function geometry(q: number[], w: number, h: number) {
  const n = q.length / 5, pos = new Float32Array(n * 3), uv = new Float32Array(n * 2), idx: number[] = [];
  for (let i = 0; i < n; i++) {
    for (let k = 0; k < 3; k++) pos[i * 3 + k] = q[i * 5 + k] / 100;
    uv[i * 2] = q[i * 5 + 3] / w;
    uv[i * 2 + 1] = 1 - q[i * 5 + 4] / h;
  }
  for (let i = 0; i < n; i += 4) idx.push(i, i + 1, i + 2, i, i + 2, i + 3);
  const g = new THREE.BufferGeometry();
  g.setAttribute("position", new THREE.BufferAttribute(pos, 3));
  g.setAttribute("uv", new THREE.BufferAttribute(uv, 2));
  g.setIndex(idx);
  g.computeVertexNormals();
  return g;
}

async function image(url: string) {
  const img = new Image();
  img.src = url;
  await img.decode();
  return img;
}

/** La mascota en el hombro. Va dentro de skin.body, cuyo origen es el centro del pecho. */
export class PetModel extends THREE.Group {
  private acc: Rig | null = null;
  private constructor(private pet: Rig, holder: THREE.Group) {
    super();
    this.name = "tiquipet";
    this.add(holder);
  }

  static async load(d: PetModelData) {
    const holder = new THREE.Group();
    return new PetModel(new Rig(d.model, await image(d.texture), holder), holder);
  }

  async accessory(d: PetModelData | null) {
    const img = d && (await image(d.texture));
    this.acc?.dispose();
    this.acc = null;
    const at = d?.model.lugar ? this.pet.data.anclas?.[d.model.lugar] : null;
    if (!d || !img || !at) return;
    const g = new THREE.Group();
    g.position.set(...at.p);
    g.scale.setScalar(at.s);
    this.pet.bones[at.b].add(g);
    this.acc = new Rig(d.model, img, g);
  }

  style(s: Pick<PetStyle, "color" | "left" | "size">) {
    const { s: scale = 0.5, x = 7 } = this.pet.data, k = SIZES[s.size], side = s.left ? 1 : -1;
    this.pet.color(s.color);
    this.position.set(side * (4.6 + (x - 4.6) * k), 6 + SHOULDER, 0);
    this.rotation.y = TURN * side * THREE.MathUtils.DEG2RAD;
    this.scale.setScalar(scale * k);
  }

  update(walk = 0) {
    const ms = Date.now();
    this.pet.update(ms, walk);
    this.acc?.update(ms, walk);
  }

  dispose() {
    this.acc?.dispose();
    this.pet.dispose();
  }
}

export const petValue = (s: PetStyle, colors: { id: string }[]) => [s.id, colors[s.color]?.id ?? "natural", s.acc ?? "-", s.left ? "i" : "d", s.size].join(":");
export function parsePet(v: string | null, colors: { id: string }[]): PetStyle | null {
  const p = v?.split(":");
  if (p?.length !== 5) return null;
  return { id: p[0], color: Math.max(0, colors.findIndex((c) => c.id === p[1])), acc: p[2] === "-" ? null : p[2], left: p[3] === "i", size: p[4] in SIZES ? (p[4] as PetStyle["size"]) : "normal" };
}
