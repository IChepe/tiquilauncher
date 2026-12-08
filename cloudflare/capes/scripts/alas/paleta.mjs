// Saca la paleta de una capa (su cara de afuera, todos los fotogramas) para que las alas
// del mismo conjunto usen sus colores.

import { readFileSync, existsSync } from "node:fs";
import { join } from "node:path";
import { decodePng } from "../png.mjs";

const lum = ([r, g, b]) => 0.2126 * r + 0.7152 * g + 0.0722 * b;
const sat = ([r, g, b]) => {
  const mx = Math.max(r, g, b), mn = Math.min(r, g, b);
  return mx === 0 ? 0 : (mx - mn) / mx;
};
const dist = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1], a[2] - b[2]);
export const hex = (c) => "#" + c.slice(0, 3).map((v) => Math.round(v).toString(16).padStart(2, "0")).join("");

/** Pixels de la cara de afuera de la capa (todos los fotogramas). */
function facePixels(capesDir, cape) {
  const s = cape.scale ?? 1;
  const out = [];
  const anim = join(capesDir, `${cape.id}.anim.png`);
  if (cape.frames > 1 && existsSync(anim)) {
    const img = decodePng(readFileSync(anim));
    const step = Math.max(1, Math.floor(cape.frames / 8)); // unos 8 fotogramas bastan
    for (let f = 0; f < cape.frames; f += step)
      for (let y = 0; y < 16 * s; y++)
        for (let x = 0; x < 10 * s; x++) {
          const i = ((f * 16 * s + y) * img.w + x) * 4;
          if (img.data[i + 3] > 128) out.push([img.data[i], img.data[i + 1], img.data[i + 2]]);
        }
  } else {
    const img = decodePng(readFileSync(join(capesDir, `${cape.id}.hd.png`)));
    for (let y = s; y < 17 * s; y++)
      for (let x = s; x < 11 * s; x++) {
        const i = (y * img.w + x) * 4;
        if (img.data[i + 3] > 128) out.push([img.data[i], img.data[i + 1], img.data[i + 2]]);
      }
  }
  return out;
}

/** k-medias simple. */
function kmeans(px, k, iters = 12) {
  const sorted = [...px].sort((a, b) => lum(a) - lum(b));
  let cs = Array.from({ length: k }, (_, i) => [...sorted[Math.floor(((i + 0.5) / k) * sorted.length)]]);
  let counts = [];
  for (let it = 0; it < iters; it++) {
    const sum = cs.map(() => [0, 0, 0]);
    counts = cs.map(() => 0);
    for (const p of px) {
      let bi = 0, bd = Infinity;
      cs.forEach((c, i) => {
        const d = dist(p, c);
        if (d < bd) (bd = d), (bi = i);
      });
      sum[bi][0] += p[0], sum[bi][1] += p[1], sum[bi][2] += p[2];
      counts[bi]++;
    }
    cs = cs.map((c, i) => (counts[i] ? sum[i].map((v) => v / counts[i]) : c));
  }
  return cs.map((c, i) => ({ c, n: counts[i] })).filter((x) => x.n > 0);
}

/**
 * Paleta por papeles: dark (sombra), base, mid, light (brillo) y accent (el color más vivo).
 * Si la capa es casi gris, el acento sale del color más saturado que haya.
 */
export function capePalette(capesDir, cape) {
  const px = facePixels(capesDir, cape);
  const clusters = kmeans(px, 6).sort((a, b) => lum(a.c) - lum(b.c));
  const total = clusters.reduce((s, x) => s + x.n, 0);
  const main = clusters.filter((x) => x.n / total > 0.04);
  const pick = (t) => main[Math.min(main.length - 1, Math.round(t * (main.length - 1)))].c;
  const score = (x) => (lum(x.c) < 45 ? 0 : (sat(x.c) + 0.05) * Math.sqrt(x.n) * lum(x.c));
  const accent = [...kmeans(px, 10)].sort((a, b) => score(b) - score(a))[0].c;
  return {
    dark: hex(pick(0)),
    base: hex(pick(0.35)),
    mid: hex(pick(0.65)),
    light: hex(pick(1)),
    accent: hex(accent),
    all: clusters.map((x) => hex(x.c)),
  };
}
