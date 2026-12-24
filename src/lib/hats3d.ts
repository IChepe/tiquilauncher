// Sombreros en 3D para la vista previa (skinview3d / three.js). Hace lo mismo que TiquiClient
// (mod/tiquiclient/common/.../cosmetics/HatMesh.java) con el mismo modelo: origen en el cuello,
// +y arriba y +z hacia la cara, que son también los ejes de la cabeza de skinview3d.

import * as THREE from "three";
import type { HatModelData, HatPart } from "./api";

function geometry(part: HatPart, w: number, h: number) {
  const n = part.q.length / 5, off = part.anim && part.anim.t !== "bob" ? part.anim.p : [0, 0, 0];
  const pos = new Float32Array(n * 3), uv = new Float32Array(n * 2), idx: number[] = [];
  for (let i = 0; i < n; i++) {
    for (let k = 0; k < 3; k++) pos[i * 3 + k] = (part.q[i * 5 + k] - off[k]) / 100;
    uv[i * 2] = part.q[i * 5 + 3] / w;
    uv[i * 2 + 1] = 1 - part.q[i * 5 + 4] / h;
  }
  for (let i = 0; i < n; i += 4) idx.push(i, i + 1, i + 2, i, i + 2, i + 3);
  const g = new THREE.BufferGeometry();
  g.setAttribute("position", new THREE.BufferAttribute(pos, 3));
  g.setAttribute("uv", new THREE.BufferAttribute(uv, 2));
  g.setIndex(idx);
  g.computeVertexNormals(); // las caras no comparten vértices: quedan planas
  return g;
}

export class HatModel extends THREE.Group {
  private canvas = document.createElement("canvas");
  private map: THREE.CanvasTexture;
  private materials: THREE.Material[] = [];
  private moving: { mesh: THREE.Mesh; part: HatPart }[] = [];
  private shown = -1;

  private constructor(private data: HatModelData["model"], private strip: HTMLImageElement) {
    super();
    this.name = "tiquihat";
    this.canvas.width = data.w;
    this.canvas.height = data.h;
    this.map = new THREE.CanvasTexture(this.canvas);
    this.map.magFilter = this.map.minFilter = THREE.NearestFilter;
    this.map.generateMipmaps = false;
    this.map.colorSpace = THREE.SRGBColorSpace;
    const make = (glow: boolean) => {
      const m = new THREE.MeshStandardMaterial({
        map: this.map,
        alphaTest: 0.1,
        side: THREE.DoubleSide,
        ...(glow ? { emissive: 0xffffff, emissiveMap: this.map, emissiveIntensity: 0.6 } : {}),
      });
      this.materials.push(m);
      return m;
    };
    const plain = make(false), bright = make(true);
    for (const part of data.parts) {
      const mesh = new THREE.Mesh(geometry(part, data.w, data.h), part.glow ? bright : plain);
      if (part.anim) {
        if (part.anim.t !== "bob") mesh.position.set(part.anim.p[0] / 100, part.anim.p[1] / 100, part.anim.p[2] / 100);
        this.moving.push({ mesh, part });
      }
      this.add(mesh);
    }
    this.update();
  }

  static async load(d: HatModelData) {
    const img = new Image();
    img.src = d.texture;
    await img.decode();
    return new HatModel(d.model, img);
  }

  /** Pone el fotograma y la posición que tocan según el reloj. */
  update() {
    const now = Date.now(), { w, h, frames, frameMs } = this.data;
    const frame = Math.floor(now / frameMs) % frames;
    if (frame !== this.shown) {
      this.shown = frame;
      const ctx = this.canvas.getContext("2d")!;
      ctx.clearRect(0, 0, w, h);
      ctx.drawImage(this.strip, 0, frame * h, w, h, 0, 0, w, h);
      this.map.needsUpdate = true;
    }
    for (const { mesh, part } of this.moving) {
      const a = part.anim!, k = ((now % a.ms) / a.ms + a.phase) % 1, wave = Math.sin(k * Math.PI * 2);
      if (a.t === "bob") mesh.position.y = a.amp * wave;
      else mesh.rotation[a.axis] = a.t === "spin" ? k * Math.PI * 2 : THREE.MathUtils.degToRad(a.amp) * wave;
    }
  }

  dispose() {
    for (const c of this.children) (c as THREE.Mesh).geometry.dispose();
    this.map.dispose();
    this.materials.forEach((m) => m.dispose());
  }
}
