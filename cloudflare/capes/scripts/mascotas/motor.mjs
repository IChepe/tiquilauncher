// Motor de mascotas: modelos de cajas con huesos que se animan solos.
//
// Unidades: "pixels de mascota" (en el juego se escalan con ESCALA). Origen entre las patas,
// +y arriba, +z hacia donde mira. Cada hueso tiene un punto de giro y canales de animación:
//   [propiedad, onda, amplitud, ms, fase, estado]
// propiedad: rx ry rz (grados) · tx ty tz (pixels) · sx sy sz (se suma a la escala 1)
// onda: sin · beat (|sin|) · flick (tirón corto de vez en cuando) · hold (mira a otro lado y se queda)
//       · blink (0 casi siempre, 1 un instante) · spin (vueltas) · on (fijo mientras dure el estado)
// estado: 0 siempre · 1 quieto · 2 caminando · 3 en el aire · 4 agachado
// Lo mismo está escrito en mod/tiquiclient/common/.../cosmetics/PetMesh.java y en src/lib/pets3d.ts.
import { Hat, hex, rng } from "../sombreros/motor.mjs";

export const ESCALA = 0.64;
export const ONDAS = ["sin", "beat", "flick", "hold", "blink", "spin", "on"];
export const PROPS = ["rx", "ry", "rz", "tx", "ty", "tz", "sx", "sy", "sz"];

const I = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0];
export const mul = (a, b) => {
  const o = new Array(12);
  for (let r = 0; r < 3; r++)
    for (let c = 0; c < 4; c++) o[r * 4 + c] = a[r * 4] * b[c] + a[r * 4 + 1] * b[4 + c] + a[r * 4 + 2] * b[8 + c] + (c === 3 ? a[r * 4 + 3] : 0);
  return o;
};
export const apply = (m, p) => [0, 1, 2].map((r) => m[r * 4] * p[0] + m[r * 4 + 1] * p[1] + m[r * 4 + 2] * p[2] + m[r * 4 + 3]);

/** Valor de una onda; t en ciclos (ms / periodo + fase). */
export function onda(f, t) {
  const n = Math.floor(t), k = t - n;
  switch (f) {
    case "sin": return Math.sin(k * Math.PI * 2);
    case "beat": return Math.abs(Math.sin(k * Math.PI));
    case "flick": return k < 0.86 ? 0 : Math.sin(((k - 0.86) / 0.14) * Math.PI * 4) * (1 - (k - 0.86) / 0.14);
    case "blink": return k < 0.955 ? 0 : 1;
    case "spin": return k;
    case "on": return 1;
    case "hold": {
      const s = Math.min(1, k / 0.13), e = s * s * (3 - 2 * s);
      return azar(n - 1) * (1 - e) + azar(n) * e;
    }
  }
  return 0;
}
const azar = (n) => {
  const h = (Math.imul((n | 0) ^ 0x5bd1e995, 1103515245) + 12345) | 0;
  return ((h >>> 16) & 0x7fff) / 16383.5 - 1;
};

/** Matriz de cada hueso. st: { caminar, aire, agachado } de 0 a 1; mira: giro extra de la cabeza. */
export function pose(huesos, ms, st = {}, extra = {}) {
  const w = [1, Math.max(0, 1 - Math.max(st.caminar ?? 0, st.aire ?? 0, st.agachado ?? 0)), st.caminar ?? 0, st.aire ?? 0, st.agachado ?? 0];
  const out = [];
  for (const b of huesos) {
    const v = [...(b.r ?? [0, 0, 0]), 0, 0, 0, 1, 1, 1];
    for (const [p, f, a, per, fase = 0, e = 0] of b.ch ?? []) v[PROPS.indexOf(p)] += w[e] * a * (f === "spin" ? 360 : 1) * onda(f, ms / per + fase);
    const x = extra[b.n];
    if (x) x.forEach((k, i) => (v[i] += k));
    const d = Math.PI / 180, [cx, sx, cy, sy, cz, sz] = [0, 1, 2].flatMap((i) => [Math.cos(v[i] * d), Math.sin(v[i] * d)]);
    // R = Y · X · Z, después escala
    const m = [
      (cy * cz + sy * sx * sz) * v[6], (-cy * sz + sy * sx * cz) * v[7], sy * cx * v[8], b.p[0] + v[3],
      cx * sz * v[6], cx * cz * v[7], -sx * v[8], b.p[1] + v[4],
      (-sy * cz + cy * sx * sz) * v[6], (sy * sz + cy * sx * cz) * v[7], cy * cx * v[8], b.p[2] + v[5],
    ];
    out.push(b.padre < 0 ? m : mul(out[b.padre], m));
  }
  return out;
}

// ---------- Materiales extra ----------
const luz = (c, k) => [...hex(c).map((v) => Math.max(0, Math.min(255, Math.round(k > 1 ? v + (255 - v) * (k - 1) : v * k)))), 255];
/** Un color que no cambia con las variantes (ojos, nariz, lengua…): alfa 254. */
export const fijo = (c) => () => [...hex(c), 254];
export const fijoArte = (filas, pal) => (s, u, v, w, h) => {
  const f = filas[Math.min(filas.length - 1, Math.floor((v * filas.length) / h))], c = pal[f[Math.min(f.length - 1, Math.floor((u * f.length) / w))]];
  return c ? [...hex(c), 254] : [0, 0, 0, 0];
};
/** Pelo o plumas: grano suave, más claro arriba y más oscuro abajo. */
export const pelo = (c, n = 0.07) => (s, u, v, w, h, f, r) => luz(c, 1.03 - (s === "bottom" ? 0.14 : s === "top" ? -0.02 : (v / Math.max(1, h)) * 0.1) + (r() - 0.5) * 2 * n);
/** Lomo de un color y panza de otro. corte: desde dónde empieza la panza (0 a 1). */
export const panza = (c, b, corte = 0.6) => (s, u, v, w, h, f, r) => (s === "bottom" || (s !== "top" && v / h >= corte) ? pelo(b) : pelo(c))(s, u, v, w, h, f, r);
/** Rayas: a lo largo ("z": se ven de lado y arriba) o a lo alto ("y"). */
export const rayas = (c, c2, per = 3, dir = "z", grosor = 1) => (s, u, v, w, h, f, r) => {
  const k = dir === "y" ? v : s === "top" || s === "bottom" ? v : s === "front" || s === "back" ? -9 : u;
  return pelo(k >= 0 && k % per < grosor ? c2 : c)(s, u, v, w, h, f, r);
};
/** Rayas quebradas de felino. */
export const atigrado = (c, c2) => (s, u, v, w, h, f, r) => {
  const k = s === "top" ? v : u, l = s === "top" ? u : v;
  return pelo((k + ((l >> 1) & 1)) % 3 === 0 && r() < 0.86 && s !== "bottom" ? c2 : c)(s, u, v, w, h, f, r);
};
/** Rosetas o manchas. */
export const manchas = (c, c2, p = 0.24, c3) => (s, u, v, w, h, f, r) => {
  const k = r();
  return pelo(s !== "bottom" && k < p ? c2 : c3 && k < p * 1.5 ? c3 : c)(s, u, v, w, h, f, r);
};
/** Escamas alternadas. */
export const escamas = (c, c2) => (s, u, v, w, h, f, r) => pelo((u + (v & 1)) % 2 ? c : c2, 0.04)(s, u, v, w, h, f, r);
/** De un color arriba a otro abajo, con escalones. */
export const degrade = (...cs) => (s, u, v, w, h, f, r) => {
  const t = (s === "top" ? 0 : s === "bottom" ? 1 : v / Math.max(1, h - 1)) * (cs.length - 1), i = Math.min(cs.length - 2, Math.floor(t + (r() - 0.5) * 0.3)) || 0, k = Math.max(0, i);
  const a = hex(cs[k]), b = hex(cs[Math.min(cs.length - 1, k + 1)]), q = Math.max(0, Math.min(1, t - k));
  return luz(a.map((x, j) => Math.round(x + (b[j] - x) * q)), 1 + (r() - 0.5) * 0.1);
};
/** Cara con dibujo: letras → color (lo demás, base). Se centra y se estira si hace falta. */
export const dibujo = (filas, pal, base) => {
  const B = typeof base === "function" ? base : pelo(base), col = (k) => { const c = pal[k]; return c ? (typeof c === "function" ? c : pelo(c, 0.04)) : B; };
  const f = (s, u, v, w, h, fr, r) => { const fila = filas[Math.min(filas.length - 1, Math.floor((v * filas.length) / h))] ?? ""; return col(fila[Math.floor((u * fila.length) / w)])(s, u, v, w, h, fr, r); };
  // Lo que sigue por los lados, atrás y arriba cuando el dibujo es una cara.
  f.orilla = (s, u, v, w, h, fr, r) => col(s === "top" ? filas[0][0] : s === "bottom" ? filas.at(-1)[0] : (filas[Math.min(filas.length - 1, Math.floor((v * filas.length) / h))] ?? "")[0])(s, u, v, w, h, fr, r);
  return f;
};
export const soloFrente = (m) => (m?.orilla ? { front: m, all: m.orilla } : m);

// ---------- Colores que se pueden elegir ----------
const mapa = (o, m, c) => (l) => { const t = l < 0.5 ? l * 2 : l * 2 - 1, a = hex(l < 0.5 ? o : m), b = hex(l < 0.5 ? m : c); return a.map((x, i) => Math.round(x + (b[i] - x) * t)); };
const hsl = (h, s, l) => [0, 8, 4].map((n) => { const k = (n + h / 30) % 12; return Math.round(255 * (l - s * Math.min(l, 1 - l) * Math.max(-1, Math.min(k - 3, 9 - k, 1)))); });
export const COLORES = [
  { id: "natural", name: "Natural", nameEn: "Natural", muestra: "#c99b6a" },
  { id: "dorado", name: "Dorado", nameEn: "Golden", muestra: "#f5b92e", f: mapa("#6e3b06", "#f2ae22", "#fff6c4") },
  { id: "hielo", name: "Hielo", nameEn: "Ice", muestra: "#5cc0f0", f: mapa("#143c74", "#57b8ee", "#f3fdff") },
  { id: "chicle", name: "Chicle", nameEn: "Bubblegum", muestra: "#ff7ac8", f: mapa("#7d1f60", "#ff78c6", "#fff1fa") },
  { id: "menta", name: "Menta", nameEn: "Mint", muestra: "#3fd6a0", f: mapa("#0c4a3c", "#3ccf9b", "#ecfff6") },
  { id: "sombra", name: "Sombra", nameEn: "Shadow", muestra: "#4a3578", f: mapa("#0c0816", "#40306a", "#b79bff") },
  { id: "arcoiris", name: "Arcoíris", nameEn: "Rainbow", muestra: "arcoiris" },
];

export class Pet extends Hat {
  constructor(id) {
    super("pet:" + id);
    this.id = id;
    this.huesos = [];
    this.actual = -1;
    this.anclas = {};
    this.hueso("raiz", { ch: [["ty", "beat", 0.9, 420, 0, 2], ["rz", "sin", 3, 840, 0, 2], ["sy", "on", -0.16, 1, 0, 4], ["ty", "beat", 0.5, 300, 0, 3]] }, () => {});
    this.actual = 0;
  }
  /** Todo lo que dibuje fn cuelga de este hueso; sus coordenadas parten del punto de giro. */
  hueso(n, { p = [0, 0, 0], r, ch = [] } = {}, fn) {
    if (this.huesos.some((b) => b.n === n)) throw new Error(`${this.id}: hueso repetido ${n}`);
    for (const c of ch) if (!PROPS.includes(c[0]) || !ONDAS.includes(c[1]) || !(c[3] > 0)) throw new Error(`${this.id}/${n}: canal inválido ${c}`);
    const antes = this.actual, m = this.m;
    this.huesos.push({ n, padre: antes, p, ...(r ? { r } : {}), ch });
    this.actual = this.huesos.length - 1;
    this.m = I;
    fn(this);
    this.actual = antes;
    this.m = m;
    return this;
  }
  /** Dónde se pone un accesorio: cabeza (arriba), ojos (al frente) o cuello. s = tamaño (1 = cabeza de 8). */
  ancla(tipo, p, s = 1) {
    this.anclas[tipo] = { b: this.actual, p, s };
    return this;
  }
  box(...a) {
    const n = this.quads.length;
    super.box(...a);
    for (let i = n; i < this.quads.length; i++) this.quads[i].b = this.actual;
    return this;
  }

  hornear(variantes = COLORES) {
    const uniq = new Map(), quieto = pose(this.huesos, 0);
    let y0 = 1e9, y1 = -1e9, x1 = 0;
    for (const q of this.quads) {
      q.w = q.p.map((p) => apply(quieto[q.b], p));
      for (const p of q.w) (y0 = Math.min(y0, p[1])), (y1 = Math.max(y1, p[1])), (x1 = Math.max(x1, Math.abs(p[0])));
    }
    // luminancia para teñir: de 0 (lo más oscuro del animal) a 1
    let l0 = 1, l1 = 0;
    const lum = (c) => (c[0] * 0.3 + c[1] * 0.59 + c[2] * 0.11) / 255;
    for (const q of this.quads) for (const c of q.px[0]) if (c[3] === 255) (l0 = Math.min(l0, lum(c))), (l1 = Math.max(l1, lum(c)));
    const rango = Math.max(0.35, l1 - l0), centro = (l0 + l1) / 2;
    for (const q of this.quads) {
      const alto = Math.max(...q.w.map((p) => p[1])), bajo = Math.min(...q.w.map((p) => p[1]));
      q.vs = variantes.map((v) => q.px[0].map((c, i) => {
        if (c[3] !== 255 || v.id === "natural") return c[3] ? [c[0], c[1], c[2], 255] : c;
        const l = Math.max(0, Math.min(1, 0.54 + ((lum(c) - centro) / rango) * 0.9)) ** 0.85;
        if (v.f) return [...v.f(l), 255];
        const y = alto - ((Math.floor(i / q.tw) + 0.5) / q.th) * (alto - bajo);
        return [...hsl(330 - ((y - y0) / (y1 - y0)) * 330, 0.86, 0.3 + l * 0.42), 255];
      }));
      const k = q.tw + "x" + q.th + ":" + q.vs.map((i) => i.flat().join()).join("|");
      if (!uniq.has(k)) uniq.set(k, { tw: q.tw, th: q.th, vs: q.vs });
      q.t = uniq.get(k);
    }
    const list = [...uniq.values()].sort((a, b) => b.th - a.th || b.tw - a.tw);
    let W = 32, H;
    for (; ; W *= 2) {
      let x = 0, y = 0, fila = 0;
      for (const t of list) {
        if (x + t.tw > W) (x = 0), (y += fila), (fila = 0);
        (t.x = x), (t.y = y), (x += t.tw), (fila = Math.max(fila, t.th));
      }
      H = y + fila;
      if (H <= W) break;
    }
    H = 2 ** Math.ceil(Math.log2(H));
    if (W > 256) throw new Error(this.id + ": textura muy grande");
    const data = Buffer.alloc(W * H * variantes.length * 4);
    for (const t of list) t.vs.forEach((img, v) => img.forEach((c, i) => data.set(c, ((v * H + t.y + Math.floor(i / t.tw)) * W + t.x + (i % t.tw)) * 4)));
    const parts = new Map(), c = (v) => Math.round(v * 100);
    for (const q of this.quads) {
      const k = q.b + (q.glow ? "g" : "");
      if (!parts.has(k)) parts.set(k, { b: q.b, ...(q.glow ? { glow: true } : {}), q: [] });
      const { x, y, tw, th } = q.t, uv = [[x, y], [x, y + th], [x + tw, y + th], [x + tw, y]];
      q.p.forEach((p, i) => parts.get(k).q.push(...p.map(c), ...uv[i]));
    }
    return {
      w: W, h: H, data, parts: [...parts.values()], quads: this.quads.length, anclas: this.anclas, medio: +x1.toFixed(2), alto: +y1.toFixed(2),
      huesos: this.huesos.map(({ n, padre, p, r, ch }) => ({ n, padre, p, ...(r ? { r } : {}), ...(ch.length ? { ch } : {}) })),
    };
  }
}

// ---------- Vista previa ----------
/** Modelos: [{ m: horneado, v: variante, pos, giro, s, ms, st, extra }] → RGBA de size × size (o w × h). */
export function dibujar(lista, { w = 192, h = w, yaw = 28, pitch = 14, zoom = 9, c = [0, 6, 0], fondo } = {}) {
  const ss = 2, W = w * ss, H = h * ss, buf = new Float32Array(W * H).fill(-1e9), out = Buffer.alloc(W * H * 4), d = Math.PI / 180;
  const [cy, sy, cp, sp] = [Math.cos(yaw * d), Math.sin(yaw * d), Math.cos(pitch * d), Math.sin(pitch * d)];
  const cam = (p) => { const x = p[0] * cy + p[2] * sy, z = -p[0] * sy + p[2] * cy; return [x, p[1] * cp - z * sp, p[1] * sp + z * cp]; };
  const L = [-0.4, 0.8, 0.55], ln = Math.hypot(...L);
  for (const { m, v: va = 0, pos = [0, 0, 0], giro = 0, s = 1, ms = 0, st, extra, base } of lista) {
    const B = base ?? pose(m.huesos, ms, st, extra), cg = Math.cos(giro * d), sg = Math.sin(giro * d);
    const R = [cg * s, 0, sg * s, pos[0], 0, s, 0, pos[1], -sg * s, 0, cg * s, pos[2]];
    for (const part of m.parts) {
      const M = mul(R, B[part.b ?? 0]);
      for (let i = 0; i < part.q.length; i += 20) {
        const V = [0, 1, 2, 3].map((j) => {
          const q = part.q.slice(i + j * 5, i + j * 5 + 5), wp = apply(M, [q[0] / 100, q[1] / 100, q[2] / 100]), k = cam([wp[0] - c[0], wp[1] - c[1], wp[2] - c[2]]), per = 90 / (90 - k[2]);
          return { w: wp, x: W / 2 + k[0] * zoom * per * ss, y: H / 2 - k[1] * zoom * per * ss, z: k[2], u: q[3], v: q[4] };
        });
        const e1 = [0, 1, 2].map((k) => V[1].w[k] - V[0].w[k]), e2 = [0, 1, 2].map((k) => V[2].w[k] - V[0].w[k]);
        const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]], nl = Math.hypot(...n) || 1;
        const sh = part.glow ? 1.1 : 0.66 + 0.4 * Math.max(0, (n[0] * L[0] + n[1] * L[1] + n[2] * L[2]) / nl / ln);
        for (const [a, b, e] of [[V[0], V[1], V[2]], [V[0], V[2], V[3]]]) {
          const den = (b.y - e.y) * (a.x - e.x) + (e.x - b.x) * (a.y - e.y);
          if (Math.abs(den) < 1e-6) continue;
          const xs = [a.x, b.x, e.x], ys = [a.y, b.y, e.y], us = V.map((k) => k.u), vs = V.map((k) => k.v);
          const u0 = Math.min(...us), u1 = Math.max(...us) - 1, v0 = Math.min(...vs), v1 = Math.max(...vs) - 1;
          for (let y = Math.max(0, Math.floor(Math.min(...ys))); y <= Math.min(H - 1, Math.ceil(Math.max(...ys))); y++)
            for (let x = Math.max(0, Math.floor(Math.min(...xs))); x <= Math.min(W - 1, Math.ceil(Math.max(...xs))); x++) {
              const w0 = ((b.y - e.y) * (x + 0.5 - e.x) + (e.x - b.x) * (y + 0.5 - e.y)) / den, w1 = ((e.y - a.y) * (x + 0.5 - e.x) + (a.x - e.x) * (y + 0.5 - e.y)) / den, w2 = 1 - w0 - w1;
              if (w0 < -1e-4 || w1 < -1e-4 || w2 < -1e-4) continue;
              const z = w0 * a.z + w1 * b.z + w2 * e.z;
              if (z <= buf[y * W + x] + 1e-3) continue;
              const tu = Math.min(u1, Math.max(u0, Math.floor(w0 * a.u + w1 * b.u + w2 * e.u))), tv = Math.min(v1, Math.max(v0, Math.floor(w0 * a.v + w1 * b.v + w2 * e.v)));
              const t = ((va * m.h + tv) * m.w + tu) * 4;
              if (m.data[t + 3] < 26) continue;
              buf[y * W + x] = z;
              const o = (y * W + x) * 4;
              for (let k = 0; k < 3; k++) out[o + k] = Math.min(255, m.data[t + k] * sh);
              out[o + 3] = 255;
            }
        }
      }
    }
  }
  const peq = Buffer.alloc(w * h * 4);
  for (let y = 0; y < h; y++)
    for (let x = 0; x < w; x++) {
      const s = [0, 0, 0, 0];
      for (let j = 0; j < ss; j++) for (let i = 0; i < ss; i++) { const o = ((y * ss + j) * W + x * ss + i) * 4, a = out[o + 3] / 255; for (let k = 0; k < 3; k++) s[k] += out[o + k] * a; s[3] += a; }
      const o = (y * w + x) * 4, al = s[3] / (ss * ss);
      for (let k = 0; k < 3; k++) peq[o + k] = (s[3] ? s[k] / s[3] : 0) * (fondo ? al : 1) + (fondo ? fondo[k] * (1 - al) : 0);
      peq[o + 3] = fondo ? 255 : al * 255;
    }
  return peq;
}
export { rng };
