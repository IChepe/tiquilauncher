// Piezas y cuerpos que comparten las mascotas. Cada animal les pasa sus medidas, dibujos y detalles.
import { hex, mix } from "../sombreros/motor.mjs";
import { Pet, fijo, fijoArte, pelo, soloFrente } from "./motor.mjs";

export const NEGRO = "#15171e", BLANCO = "#f6f4ee", ROSA = "#f2a0a8";
export const mat = (c) => (typeof c === "string" || Array.isArray(c) ? pelo(c) : c);
const osc = (c, k = 0.25) => (typeof c === "string" ? mix(c, "#000000", k) : c);
const G = { glow: true };

// ---------- Cara ----------
/**
 * Dos ojos en la cara de adelante, con párpados que se cierran.
 * x: separación desde el centro, y: base, z: dónde está la cara. c: pupila, iris, t: [ancho, alto].
 * fila: dibujo propio (se refleja). lado: ojos a los costados de la cabeza (aves, peces, conejos).
 */
export function ojos(p, { x = 2.4, y = 2, z, t = [2, 2], c = NEGRO, iris, brillo = "#ffffff", parpado, fila, glow, pal = {}, gr = 0.35, lado, n = "", ms = 4100 }) {
  const F = fila ?? (iris ? ["wc", "ic"] : ["wc", "cc"]), P = { w: brillo, c, i: iris ?? c, ...pal }, esp = (f) => f.map((r) => [...r].reverse().join("")), density = Math.max(1, F[0].length > 1 ? 1.6 / t[0] : 1, F.length > 1 ? 1.6 / t[1] : 1);
  p.both((s) => {
    const m = fijoArte(s > 0 ? F : esp(F), P), m2 = fijoArte(s > 0 ? esp(F) : F, P);
    if (lado) p.box((lado + gr / 2 - 0.05) * s, y, z, gr, t[1], t[0], { left: m, right: m2, top: fijo(c), bottom: fijo(c), front: fijo(c), back: fijo(c) }, { glow, density });
    else p.box(x * s, y, z + gr / 2 - 0.05, t[0], t[1], gr, { front: m, left: fijo(c), right: fijo(c), top: fijo(c), bottom: fijo(c) }, { glow, density });
  });
  if (parpado)
    p.hueso("parpado" + n, { p: [0, y + t[1] + 0.1, z], ch: [["sy", "on", -1, 1], ["sy", "blink", 1, ms, (x * 0.37) % 1]] }, () =>
      p.both((s) => (lado ? p.box((lado + gr / 2 + 0.05) * s, -t[1] - 0.2, 0, gr + 0.1, t[1] + 0.2, t[0] + 0.2, mat(parpado)) : p.box(x * s, -t[1] - 0.2, gr / 2, t[0] + 0.2, t[1] + 0.2, gr + 0.1, mat(parpado)))));
  return p;
}
export const cachetes = (p, x, y, z, c = "#f08a94", w = 1.4) => p.both((s) => p.box(x * s, y, z, w, 1, 0.24, fijo(c)));
export const nariz = (p, y, z, w = 1.6, h = 1, c = NEGRO) => p.box(0, y, z, w, h, 0.5, fijo(c));
/** Lengua que se asoma de vez en cuando. */
export const lengua = (p, y, z, c = "#f07a86", w = 1.4) => p.hueso("lengua", { p: [0, y, z], ch: [["sy", "on", -0.7, 1], ["sy", "hold", 0.5, 2600]] }, () => p.box(0, -2, 0, w, 2, 0.4, fijo(c)));

// ---------- Orejas (dentro del hueso de la cabeza): w = medio ancho, y = altura de arriba ----------
const FL = (s, ms = 5200) => [["rz", "flick", 16 * s, ms, s > 0 ? 0.2 : 0.65], ["rz", "sin", 3 * s, 2700, 0.2], ["rz", "on", 14 * s, 1, 0, 3]];
export const orejas = {
  punta: (p, { w, y, z = 0, c, i = ROSA, t = 1, a = 0 }) => p.both((s) => p.hueso("oreja" + (s > 0 ? "D" : "I"), { p: [w * s, y - 0.3, z], r: [0, 0, -a * s], ch: FL(s) }, () => {
    p.box(0, 0, 0, 3 * t, 1.6 * t, 1.4, mat(c)).box(0.25 * s, 1.6 * t, 0, 2 * t, 1.2 * t, 1.2, mat(c)).box(0.5 * s, 2.8 * t, 0, 1 * t, 0.9 * t, 1, mat(c));
    if (i) p.box(0.1 * s, 0.2, 0.66, 1.5 * t, 1.7 * t, 0.3, mat(i));
  })),
  redonda: (p, { w, y, z = 0, c, i = ROSA, t = 1, a = 20 }) => p.both((s) => p.hueso("oreja" + (s > 0 ? "D" : "I"), { p: [w * s, y - 0.5, z], r: [0, 0, -a * s], ch: FL(s) }, () => {
    p.box(0, 0, 0, 3 * t, 2.2 * t, 1.3, mat(c)).box(0, 2.2 * t, 0, 2 * t, 0.7 * t, 1.3, mat(c));
    if (i) p.box(0, 0.4 * t, 0.6, 1.7 * t, 1.5 * t, 0.3, mat(i));
  })),
  larga: (p, { w, y, z = 0, c, i = ROSA, l = 7, a = 8, dobla = 0 }) => p.both((s) => p.hueso("oreja" + (s > 0 ? "D" : "I"), { p: [w * s, y - 0.3, z], r: [-6, 0, -a * s], ch: [...FL(s), ["rx", "on", -26, 1, 0, 3], ["rx", "sin", 7, 420, 0, 2]] }, () => {
    p.box(0, 0, 0, 2.2, l * 0.6, 1.2, mat(c));
    if (i) p.box(0, 0.4, 0.5, 1.2, l * 0.6 - 0.4, 0.3, mat(i));
    p.hueso("punta" + (s > 0 ? "D" : "I"), { p: [0, l * 0.6, 0], r: [dobla && s < 0 ? dobla : 0, 0, 0], ch: [["rx", "sin", 5, 1900, s * 0.2]] }, () => {
      p.box(0, -0.2, 0, 2, l * 0.4, 1.1, mat(c));
      if (i) p.box(0, -0.2, 0.46, 1.1, l * 0.4 - 0.5, 0.3, mat(i));
    });
  })),
  caida: (p, { w, y, z = 0, c, l = 5, g = 3, a = 8 }) => p.both((s) => p.hueso("oreja" + (s > 0 ? "D" : "I"), { p: [w * s, y - 0.4, z], r: [0, 0, a * s], ch: [["rz", "flick", 14 * s, 4700, s * 0.3], ["rz", "sin", 4 * s, 2100, 0], ["rz", "beat", 26 * s, 420, 0, 2], ["rz", "on", 55 * s, 1, 0, 3]] }, () => {
    p.box(0.4 * s, -l, 0, 1.3, l + 0.4, g, mat(c)).box(0.5 * s, -l - 0.6, 0, 1.1, 0.8, g - 1, mat(c));
  })),
  lado: (p, { w, y, z = 0, c, i = ROSA, l = 4, g = 2, a = 0 }) => p.both((s) => p.hueso("oreja" + (s > 0 ? "D" : "I"), { p: [w * s, y, z], r: [0, 0, -a * s], ch: [["rz", "flick", 20 * s, 4300, s * 0.3], ["rz", "sin", 5 * s, 2300, 0]] }, () => {
    p.box((l / 2 - 0.2) * s, -g / 2, 0, l, g, 1.1, mat(c));
    if (i) p.box((l / 2 - 0.1) * s, -g / 2 + 0.4, 0.45, l - 1, g - 0.8, 0.4, mat(i));
  })),
};

/** Cuernos o astas: caminos de barras. */
export const cuernos = (p, { w, y, z = 0, pts, t = [1.2, 0.7], c = "#d9cdb4", glow }) => p.both((s) => p.path(pts.map(([a, b, d]) => [(w + a) * s, y + b, z + d]), t[0], t[1], mat(c), { glow }));

// ---------- Cola: segmentos [ancho, largo, alto, material] encadenados ----------
export function cola(p, { p: at, r = [0, 0, 0], segs, dobla = 0, amp = 14, ms = 1500, eje = "ry", n = "cola", rapida }) {
  const sigue = (i) => {
    if (i >= segs.length) return;
    const [w, l, h, c, o] = segs[i];
    p.hueso(n + (i || ""), {
      p: i ? [0, 0, -segs[i - 1][1] + 0.3] : at, r: i ? [dobla, 0, 0] : r,
      ch: [[eje, "sin", amp * (1 + i * 0.25), ms, -i * 0.12], [eje, "sin", amp * 0.9, rapida ?? 420, -i * 0.1, 2], ["rx", "on", i ? 0 : 18, 1, 0, 3]],
    }, () => {
      p.box(0, -h / 2, -l / 2, w, h, l + 0.3, mat(c), o);
      sigue(i + 1);
    });
  };
  sigue(0);
  return p;
}

/** Cabeza con giro propio: mira a los lados. fn dibuja con el origen en el cuello. */
export const cabeza = (p, at, fn, { ry = 24, rx = 7, r, ms = 4300 } = {}) =>
  p.hueso("cabeza", { p: at, r, ch: [["ry", "hold", ry, ms], ["rx", "hold", rx, ms * 0.83, 0.4], ["rz", "hold", 6, ms * 1.7, 0.2], ["ty", "sin", 0.22, 2400, 0.12], ["rx", "on", -10, 1, 0, 3]] }, fn);
const respira = [["sy", "sin", 0.025, 2400], ["sx", "sin", 0.012, 2400, 0.5]];

/** Cráneo con ojos, hocico y nariz. o.cab = [ancho, alto, fondo]. */
export function craneo(p, o) {
  const [w, h, d] = o.cab, z = d / 2 + (o.cz ?? 1.4), y0 = o.cy ?? -1.2, zc = o.cz ?? 1.4;
  p.box(0, y0, zc, w, h, d, soloFrente(o.mc) ?? mat(o.c));
  const H = o.hocico;
  if (H) {
    p.box(0, y0 + (H.y ?? 0.4), z + H.d / 2 - 0.1, H.w, H.h, H.d, H.m ?? mat(H.c ?? o.c));
    if (H.n !== null) nariz(p, y0 + (H.y ?? 0.4) + H.h - (H.nh ?? 1.1), z + H.d - 0.2, H.nw ?? 1.8, H.nh ?? 1.1, H.n ?? NEGRO);
    if (H.boca) p.box(0, y0 + (H.y ?? 0.4) + 0.5, z + H.d - 0.02, H.w * 0.5, 0.4, 0.2, fijo(H.boca));
  }
  if (o.ojo !== null) ojos(p, { x: w * 0.3, y: y0 + h * 0.42, z, parpado: typeof o.c === "string" ? o.c : o.cp ?? "#888888", ...o.ojo });
  const orj = o.orejas;
  if (orj) for (const [k, q] of Object.entries(orj)) orejas[k](p, { w: w * 0.36, y: y0 + h, z: zc - 0.6, c: o.c, ...q });
  p.ancla("cabeza", [0, y0 + h + (o.gorro ?? 0), zc], w / 8).ancla("ojos", [0, y0 + h * 0.42 + 1, z + 0.35], w / 8);
  o.cara?.(p, { w, h, d, z, y0, zc });
}

// ---------- Cuerpos ----------
/** Mamífero sentado sobre las patas de atrás. */
export function sentado(id, o) {
  const p = new Pet(id), [w, h, d] = o.cuerpo ?? [6.4, 6.6, 5.8], c = mat(o.c), pie = mat(o.pie ?? o.c), pata = mat(o.pata ?? o.c);
  p.hueso("cuerpo", { p: [0, 0, 0], ch: respira }, () => {
    p.box(0, 0.4, 0, w, h * 0.55, d, o.m ?? c).box(0, h * 0.5, 0.2, w - 1, h * 0.5, d - 1, o.m ?? c);
    if (o.b) p.box(0, 1.2, d / 2 - 0.2, w - 2.4, h - 1.6, 0.5, mat(o.b));
    if (o.brazos !== null) p.both((s) => p.hueso("brazo" + (s > 0 ? "D" : "I"), { p: [(w / 2 - 0.9) * s, h * 0.72, d / 2 - 0.6], r: [o.brazo ?? -14, 0, 4 * s], ch: [["rx", "sin", 4, 2400, s * 0.2], ["rx", "on", -60, 1, 0, 3], ["rx", "sin", 16, 420, s * 0.25, 2]] }, () => p.box(0, -h * 0.66, 0.4, 2, h * 0.7, 2, pata).box(0, -h * 0.72, 0.8, 2.2, 1.3, 2.7, pie)));
    p.both((s) => p.box((w / 2 - 0.2) * s, 0, 1, 2.2, 2.6, 4.2, pata).box((w / 2 - 0.1) * s, 0, d / 2 + 0.8, 2.3, 1.3, 2.4, pie));
    if (o.cola) cola(p, { p: [0, 1.4, -d / 2 + 0.3], ...o.cola });
    o.extra?.(p, { w, h, d });
    cabeza(p, [0, h + 0.2, 0.2], () => craneo(p, o), o.giro);
    p.ancla("cuello", [0, h - 0.4, 0.3], (w + 0.6) / 8);
  });
  return p;
}
/** Cuadrúpedo de pie. */
export function cuadrupedo(id, o) {
  const p = new Pet(id), [w, h, d] = o.cuerpo ?? [6.4, 5.4, 8.4], [pw, ph] = o.patas ?? [2.2, 3], c = mat(o.c), pata = mat(o.pata ?? o.c), pie = mat(o.pie ?? osc(o.pata ?? o.c, 0.35));
  p.hueso("cuerpo", { p: [0, ph, 0], ch: [...respira, ["tx", "sin", 0.12, 3300]] }, () => {
    p.box(0, 0, -0.6, w, h, d, o.m ?? c);
    if (o.b) p.box(0, -0.25, -0.6, w - 1, 0.6, d - 1, mat(o.b));
    for (const [sx, sz, k] of [[1, 1, 0], [-1, 1, 0.5], [1, -1, 0.5], [-1, -1, 0]])
      p.hueso(`pata${sx > 0 ? "D" : "I"}${sz > 0 ? "1" : "2"}`, { p: [(w / 2 - pw / 2) * sx, 0.6, -0.6 + (d / 2 - pw / 2 - 0.2) * sz], ch: [["rx", "sin", 28, 840, k, 2], ["rx", "on", 34 * sz, 1, 0, 3], ...(o.golpe && sx > 0 && sz > 0 ? [["rx", "flick", -34, 6100]] : [])] }, () => p.box(0, -ph - 0.6, 0, pw, ph + 0.8, pw, pata).box(0, -ph - 0.62, 0, pw + 0.2, 1.1, pw + 0.2, pie));
    if (o.cola) cola(p, { p: [0, h - 1, -0.6 - d / 2 + 0.2], ...o.cola });
    o.extra?.(p, { w, h, d, ph });
    const cu = o.cuello;
    if (cu) p.hueso("cuello", { p: [0, h - 1.4, d / 2 - 1.6], r: [cu.r ?? 18, 0, 0], ch: [["rx", "sin", 2.4, 2800]] }, () => { p.box(0, 0, 0, cu.w, cu.l, cu.d ?? cu.w, cu.m ?? c); cu.extra?.(p); p.ancla("cuello", [0, cu.l * 0.55, 0], (cu.w + 0.7) / 8); cabeza(p, [0, cu.l - 0.4, 0], () => craneo(p, o), { r: [-(cu.r ?? 18), 0, 0], ...o.giro }); });
    else { cabeza(p, [0, h * 0.62, d / 2 - 1.2], () => craneo(p, o), o.giro); p.ancla("cuello", [0, h * 0.5, d / 2 - 0.4], (w + 1) / 8); }
  });
  return p;
}
/** Ave posada. o.pico(p, z, y): dibuja el pico. */
export function ave(id, o) {
  const p = new Pet(id), [w, h, d] = o.cuerpo ?? [6, 6, 6.6], pl = o.patas ?? 2, c = mat(o.c), a = mat(o.ala ?? o.c);
  p.both((s) => p.hueso("pata" + (s > 0 ? "D" : "I"), { p: [1.5 * s, pl + 0.6, 0.2], ch: [["rx", "sin", 24, 840, s * 0.25, 2], ["rx", "on", 34, 1, 0, 3]] }, () => p.box(0, -pl - 0.6, 0, 0.8, pl + 1, 0.8, mat(o.pie ?? "#e59a2c")).box(0, -pl - 0.6, 0.6, 2, 0.6, 2.2, mat(o.pie ?? "#e59a2c"))));
  p.hueso("cuerpo", { p: [0, pl, 0], r: [o.inclina ?? -14, 0, 0], ch: [...respira, ["rx", "on", 16, 1, 0, 3]] }, () => {
    p.box(0, 0, 0, w, h, d, o.m ?? c);
    if (o.b) p.box(0, 0.4, d / 2 - 0.2, w - 1.2, h - 1, 0.5, mat(o.b));
    const [al, ah] = o.alaT ?? [d + 0.4, h - 1.4];
    p.both((s) => p.hueso("ala" + (s > 0 ? "D" : "I"), { p: [(w / 2) * s, h - 0.7, 0.6], ch: [["rz", "flick", 38 * s, 5400, 0.1], ["rz", "sin", 3 * s, 2400, 0.1], ["rz", "on", 78 * s, 1, 0, 3], ["rz", "sin", 42 * s, 260, 0, 3], ["rz", "beat", 12 * s, 420, 0, 2]] }, () => {
      p.box(0.55 * s, -ah, -0.4, 1.1, ah, al, a);
      p.hueso("pluma" + (s > 0 ? "D" : "I"), { p: [0.6 * s, -ah + 0.6, -al / 2], ch: [["rz", "sin", 18 * s, 260, -0.15, 3]] }, () => p.box(0, -1.4, 0.6, 0.9, 2.2, al * 0.72, mat(o.punta ?? osc(o.ala ?? o.c, 0.2))));
    }));
    const q = o.cola ?? {};
    p.hueso("cola", { p: [0, 1.2, -d / 2 + 0.4], r: [q.r ?? 26, 0, 0], ch: [["rx", "flick", 12, 4100, 0.4], ["rx", "sin", 3, 2000], ["rx", "on", -20, 1, 0, 3]] }, () => (q.f ? q.f(p) : p.box(0, 0, -(q.l ?? 4) / 2, q.w ?? 3.6, 0.9, q.l ?? 4, mat(q.c ?? o.punta ?? o.ala ?? o.c))));
    o.extra?.(p, { w, h, d });
    const cu = o.cuello ?? 0;
    const inc = -(o.inclina ?? -14);
    if (cu) p.at({ pos: [0, h - 0.8, d / 2 - 1.2] }, () => p.box(0, 0, 0, 1.9, cu + 0.6, 1.9, o.mcu ?? c));
    cabeza(p, cu ? [0, h - 0.8 + cu, d / 2 - 1.2] : [0, h - 0.4, 0.8], () => {
      const [hw, hh, hd] = o.cab ?? [6.2, 5.6, 5.8], y0 = -0.6;
      p.box(0, y0, 0.2, hw, hh, hd, soloFrente(o.mc) ?? c);
      o.pico?.(p, hd / 2 + 0.2, y0 + hh * 0.3);
      ojos(p, { z: o.ojo?.lado ? 1.1 : hd / 2 + 0.2, x: hw * 0.32, t: [1.7, 1.9], y: y0 + hh * 0.46, parpado: typeof o.c === "string" ? o.c : o.cp ?? "#888", ...o.ojo });
      p.ancla("cabeza", [0, y0 + hh, 0.2], hw / 8).ancla("ojos", [0, y0 + hh * 0.46 + 1, hd / 2 + 0.5], hw / 8);
      o.cara?.(p, { w: hw, h: hh, d: hd, z: hd / 2 + 0.2, y0 });
    }, { r: [inc, 0, 0], ry: 34, ms: 2900, ...o.giro });
    p.ancla("cuello", cu ? [0, h + cu * 0.4, d / 2 - 1.2] : [0, h - 0.6, 0.6], cu ? 0.34 : (w + 0.4) / 8);
  });
  return p;
}
export const picoCorto = (c, l = 1.8, w = 2, h = 1.6) => (p, z, y) => p.box(0, y, z + l / 2 - 0.1, w, h, l, fijo(c)).box(0, y + 0.1, z + l + 0.2, w * 0.55, h * 0.6, 0.8, fijo(c));
export const picoGancho = (c, l = 2.4, w = 2.2, h = 2.8) => (p, z, y) => p.box(0, y, z + l / 2 - 0.1, w, h, l, fijo(c)).box(0, y - 1, z + l - 0.4, w * 0.7, 1.4, 1, fijo(c)).box(0, y - 0.6, z + 0.7, w * 0.8, 0.8, 1.4, fijo(osc(c, 0.3)));

/** Pez o cetáceo que nada en el aire. */
export function pez(id, o) {
  const p = new Pet(id), [w, h, d] = o.cuerpo ?? [5.6, 6, 9], c = mat(o.c), al = mat(o.aleta ?? o.c);
  p.hueso("cuerpo", { p: [0, (o.alto ?? 2) + h / 2, 0], ch: [["ty", "sin", 0.9, 2600], ["ry", "sin", 6, 1700], ["rz", "sin", 4, 3400], ["rx", "sin", 4, 2600, 0.25], ["rx", "on", -16, 1, 0, 3]] }, () => {
    p.box(0, -h / 2, 0.6, w, h, d, o.m ?? c);
    if (o.b) p.box(0, -h / 2 - 0.2, 0.6, w - 0.8, h * 0.3, d - 0.8, mat(o.b));
    ojos(p, { lado: w / 2, z: d / 2 - 1.2 + 0.6, y: 0, parpado: typeof o.c === "string" ? o.c : o.cp ?? "#888", ...o.ojo });
    p.both((s) => p.hueso("aleta" + (s > 0 ? "D" : "I"), { p: [(w / 2 - 0.1) * s, -h * 0.2, 1.4], r: [0, 0, -28 * s], ch: [["rz", "sin", 16 * s, 900], ["ry", "sin", 12 * s, 900, 0.25]] }, () => (o.lateral ? o.lateral(p, s) : p.box(1.4 * s, -0.4, -0.6, 3, 0.8, 2.4, al))));
    p.hueso("lomo", { p: [0, h / 2, 0], ch: [["rz", "sin", 4, 1700, 0.2]] }, () => (o.dorsal ? o.dorsal(p) : p.box(0, -0.2, 0, 0.8, 2, 4, al).box(0, 1.6, -0.6, 0.8, 1, 2.4, al)));
    p.hueso("cola", { p: [0, 0, -d / 2 + 0.8], ch: [[o.vertical ? "rx" : "ry", "sin", 20, 850, -0.1]] }, () => {
      const [cw, ch, cl] = o.pedunculo ?? [w * 0.55, h * 0.55, 2.4];
      p.box(0, -ch / 2, -cl / 2 + 0.2, cw, ch, cl, o.mp ?? o.m ?? c);
      p.hueso("cola1", { p: [0, 0, -cl + 0.3], ch: [[o.vertical ? "rx" : "ry", "sin", 24, 850, -0.25]] }, () => (o.caudal ? o.caudal(p) : o.vertical ? p.box(0, -0.5, -1.2, 7, 0.9, 2.4, al).both((s) => p.box(2.6 * s, -0.5, -2.4, 2.4, 0.9, 1.4, al)) : p.box(0, -2.6, -1.2, 0.9, 5.2, 2.2, al).box(0, 1.2, -2.6, 0.9, 2, 1.4, al).box(0, -3.2, -2.6, 0.9, 2, 1.4, al)));
    });
    o.extra?.(p, { w, h, d, z: d / 2 + 0.6 });
    p.ancla("cabeza", [0, h / 2, d / 2 - 1.6], w / 8).ancla("ojos", [0, 1.2, d / 2 + 1], (w + 1.4) / 8).ancla("cuello", [0, 0, 1], (Math.max(w, h) + 0.6) / 8);
  });
  return p;
}
/** Personaje de dos patas. brazos: "zombi" (al frente), "abajo", null. */
export function bipedo(id, o) {
  const p = new Pet(id), [w, h, d] = o.cuerpo ?? [5, 4.6, 3.4], [pw, ph] = o.patas ?? [2.2, 2.6], c = mat(o.ropa ?? o.c), piel = mat(o.c), pa = mat(o.pantalon ?? o.ropa ?? o.c);
  p.both((s) => p.hueso("pata" + (s > 0 ? "D" : "I"), { p: [(w / 2 - pw / 2) * s, ph + 0.2, 0], ch: [["rx", "sin", 30, 840, s * 0.25, 2], ["rx", "on", 26 * s, 1, 0, 3]] }, () => p.box(0, -ph - 0.2, 0, pw, ph + 0.4, Math.min(pw, d), pa).box(0, -ph - 0.22, 0.2, pw + 0.1, 0.9, Math.min(pw, d) + 0.5, mat(o.zapato ?? osc(o.pantalon ?? o.ropa ?? o.c, 0.35)))));
  p.hueso("cuerpo", { p: [0, ph, 0], ch: [...respira, ["rz", "sin", 1.6, 3100]] }, () => {
    p.box(0, 0, 0, w, h, d, o.m ?? c);
    const bz = o.brazos === undefined ? "abajo" : o.brazos, [bw, bl] = o.brazo ?? [1.8, 4.6];
    if (bz) p.both((s) => p.hueso("brazo" + (s > 0 ? "D" : "I"), { p: [(w / 2 + bw / 2) * s, h - 0.6, 0], r: bz === "zombi" ? [-82, 0, 0] : [0, 0, 6 * s], ch: [["rx", "sin", 5, 2300, s * 0.25], ["rz", "sin", 3 * s, 2700], ["rx", "sin", 26, 840, -s * 0.25, 2], ["rz", "on", 80 * s, 1, 0, 3], ...(o.saluda && s > 0 ? [["rz", "flick", 0, 5000]] : [])] }, () => { p.box(0, -bl + 0.8, 0, bw, bl, bw, mat(o.manga ?? o.ropa ?? o.c)).box(0, -bl + 0.6, 0, bw + 0.05, 1.5, bw + 0.05, mat(o.mano ?? o.c)); o.enMano?.(p, s, bl); }));
    if (o.cola) cola(p, { p: [0, 0.8, -d / 2], ...o.cola });
    o.extra?.(p, { w, h, d });
    cabeza(p, [0, h, 0], () => craneo(p, { cab: [8, 7.4, 7], cz: 0, cy: -0.2, ...o }), o.giro);
    p.ancla("cuello", [0, h - 0.7, 0], (w + 1) / 8);
  });
  return p;
}
export { G, Pet, fijo, fijoArte, mix, osc, pelo };
