// Motor de sombreros: modelos hechos de cajas sobre la cabeza del jugador.
//
// Unidades: pixels del modelo de Minecraft. Origen en el cuello, +y arriba, +z hacia la cara.
// La cabeza ocupa x[-4,4] y[0,8] z[-4,4]; la segunda capa de la skin sobresale medio pixel,
// por eso lo que rodea la cabeza va a partir de 4,6.
import { createHash } from "node:crypto";

// ---------- Azar repetible ----------
export function rng(seed) {
  let h = 2166136261;
  for (const c of String(seed)) h = Math.imul(h ^ c.charCodeAt(0), 16777619);
  return () => {
    h = (h + 0x6d2b79f5) | 0;
    let t = Math.imul(h ^ (h >>> 15), 1 | h);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// ---------- Matrices afines 3×4 ----------
const I = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0];
function mul(a, b) {
  const o = new Array(12);
  for (let r = 0; r < 3; r++)
    for (let c = 0; c < 4; c++)
      o[r * 4 + c] = a[r * 4] * b[c] + a[r * 4 + 1] * b[4 + c] + a[r * 4 + 2] * b[8 + c] + (c === 3 ? a[r * 4 + 3] : 0);
  return o;
}
const move = (x, y, z) => [1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z];
const scale = (s) => [s, 0, 0, 0, 0, s, 0, 0, 0, 0, s, 0];
function rot(rx = 0, ry = 0, rz = 0) {
  const d = Math.PI / 180;
  const [cx, sx, cy, sy, cz, sz] = [Math.cos(rx * d), Math.sin(rx * d), Math.cos(ry * d), Math.sin(ry * d), Math.cos(rz * d), Math.sin(rz * d)];
  const X = [1, 0, 0, 0, 0, cx, -sx, 0, 0, sx, cx, 0];
  const Y = [cy, 0, sy, 0, 0, 1, 0, 0, -sy, 0, cy, 0];
  const Z = [cz, -sz, 0, 0, sz, cz, 0, 0, 0, 0, 1, 0];
  return mul(Y, mul(X, Z));
}
const apply = (m, p) => [0, 1, 2].map((r) => m[r * 4] * p[0] + m[r * 4 + 1] * p[1] + m[r * 4 + 2] * p[2] + m[r * 4 + 3]);

// ---------- Materiales: (cara, u, v, w, h, fotograma, azar) → [r,g,b,a] ----------
export const hex = (c) => (Array.isArray(c) ? c : [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)));
const lit = (c, k) => [...hex(c).map((v) => Math.max(0, Math.min(255, Math.round(k > 1 ? v + (255 - v) * (k - 1) : v * k)))), 255];
export const mix = (a, b, t) => hex(a).map((v, i) => Math.round(v + (hex(b)[i] - v) * t));

/** Color liso con grano y un degradado leve hacia abajo. */
export const flat = (c, n = 0.05, grad = 0.08) => (s, u, v, w, h, f, r) =>
  lit(c, 1 + (r() - 0.5) * 2 * n - (s === "top" ? -grad / 2 : (v / Math.max(1, h)) * grad));
/** Felpa blanca. */
export const fur = (c = "#f4f6fb") => (s, u, v, w, h, f, r) => lit(c, r() < 0.28 ? 0.9 : 1 - r() * 0.05);
/** Tejido: columnas de punto. */
export const knit = (c, c2) => (s, u, v, w, h, f, r) => {
  const p = (u + (v >> 1)) % 2;
  return lit(c2 && v % 4 === 0 ? c2 : c, (p ? 0.9 : 1.04) - r() * 0.04);
};
/** Rayas diagonales. run: avanzan con los fotogramas. */
export const candy = (a = "#e3262f", b = "#fbf7f2", period = 4, run = 0) => (s, u, v, w, h, f, r) =>
  lit((((u + v + f * run) % period) + period) % period < period / 2 ? a : b, 1 - r() * 0.05);
/** Bandas horizontales (de arriba a abajo). */
export const bands = (list) => (s, u, v, w, h, f, r) => lit(s === "top" ? list[0] : list[Math.min(list.length - 1, Math.floor((v / h) * list.length))], 1 - r() * 0.07);
/** Dibujo: filas de letras con su paleta ("." = base). Se repite a lo ancho; una letra puede ser material. */
export const art = (rows, pal, base, { tile = true, center = false } = {}) => (s, u, v, w, h, f, r) => {
  const row = rows[Math.min(rows.length - 1, Math.floor((v * rows.length) / Math.max(h, rows.length)))] ?? "";
  let x = center ? u - Math.floor((w - row.length) / 2) : u;
  if (tile) x = ((x % row.length) + row.length) % row.length;
  const k = pal[row[x]];
  if (!k) return typeof base === "function" ? base(s, u, v, w, h, f, r) : lit(base, 1 - r() * 0.07);
  return typeof k === "function" ? k(s, u, v, w, h, f, r) : lit(k, 1 - r() * 0.04);
};
/** Motas al azar sobre un material (fijas entre fotogramas). */
export const speck = (base, c, p = 0.12) => (s, u, v, w, h, f, r) => {
  const hit = r() < p;
  const b = base(s, u, v, w, h, f, r);
  return hit ? lit(c, 1) : b;
};
/** Hojas de pino: verde irregular con puntas claras. */
export const pine = (c = "#1f6b3a") => (s, u, v, w, h, f, r) => {
  const k = r();
  return lit(k < 0.2 ? mix(c, "#4fae62", 0.55) : k > 0.8 ? mix(c, "#0b2f1c", 0.45) : c, 1);
};
/** Bombillo que se enciende por turnos. */
export const bulb = (c, i, of = 3) => (s, u, v, w, h, f) => (f % of === i % of ? lit(mix(c, "#ffffff", 0.35), 1) : lit(c, 0.62));
/** Hielo: celeste con vetas claras. */
export const ice = (c = "#9fdcff") => (s, u, v, w, h, f, r) => lit(mix(c, "#ffffff", (u + v) % 5 === 0 ? 0.75 : r() * 0.3), 1);
export const gold = (c = "#f5b92e") => (s, u, v, w, h, f, r) => lit((u + v) % 4 === 0 ? mix(c, "#fff3b8", 0.7) : c, 1 - (v / Math.max(1, h)) * 0.22 - r() * 0.05);
/** Llama en dos o más fotogramas. */
export const flame = (i = 0) => (s, u, v, w, h, f, r) => lit((v + f + i) % 3 === 0 ? "#fff6b0" : v > h / 2 ? "#ff8a1f" : "#ffc93c", 1);
export const wood = (c) => (s, u, v, w, h, f, r) => lit(c, (v % 3 === 0 ? 0.86 : 1.02) - r() * 0.08);

// ---------- Modelo ----------
const FACES = {
  front: (a, b) => [[a[0], b[1], b[2]], [a[0], a[1], b[2]], [b[0], a[1], b[2]], [b[0], b[1], b[2]]],
  back: (a, b) => [[b[0], b[1], a[2]], [b[0], a[1], a[2]], [a[0], a[1], a[2]], [a[0], b[1], a[2]]],
  right: (a, b) => [[b[0], b[1], b[2]], [b[0], a[1], b[2]], [b[0], a[1], a[2]], [b[0], b[1], a[2]]],
  left: (a, b) => [[a[0], b[1], a[2]], [a[0], a[1], a[2]], [a[0], a[1], b[2]], [a[0], b[1], b[2]]],
  top: (a, b) => [[a[0], b[1], a[2]], [a[0], b[1], b[2]], [b[0], b[1], b[2]], [b[0], b[1], a[2]]],
  bottom: (a, b) => [[a[0], a[1], b[2]], [a[0], a[1], a[2]], [b[0], a[1], a[2]], [b[0], a[1], b[2]]],
};
const DIMS = { front: [0, 1], back: [0, 1], right: [2, 1], left: [2, 1], top: [0, 2], bottom: [0, 2] };

export class Hat {
  constructor(id, frames = 1) {
    this.id = id;
    this.frames = frames;
    this.m = I;
    this.opt = {};
    this.quads = []; // {p: 4 puntos, tw, th, px: [fotograma][pixel], key}
    this.rand = rng(id);
  }

  /** Dibuja fn con otra posición/giro/escala u opciones (glow, anim, density). */
  at({ pos = [0, 0, 0], r, s, ...opt }, fn) {
    const { m, opt: o } = this;
    this.m = mul(m, move(...pos));
    if (r) this.m = mul(this.m, rot(...r));
    if (s) this.m = mul(this.m, scale(s));
    this.opt = { ...o, ...opt };
    fn(this);
    this.m = m;
    this.opt = o;
    return this;
  }
  /** Lo mismo a la izquierda y a la derecha. fn(lado) con lado = 1 | -1. */
  both(fn) {
    fn(1);
    fn(-1);
    return this;
  }

  /**
   * Animación de lo que dibuje fn alrededor de un punto:
   * spin (gira), swing (se mece ±amp grados) o bob (sube y baja ±amp pixels).
   */
  anim(t, { axis = "y", pos = [0, 0, 0], ms = 4000, amp = 0, phase = 0 }, fn) {
    const p = apply(this.m, pos);
    return this.at({ anim: { t, axis, p, ms, amp, phase } }, fn);
  }

  /** Caja: centro en x,z y base en y. mat puede ser un material o {front, top, ..., all}. */
  box(x, y, z, w, h, d, mat, opt = {}) {
    const o = { ...this.opt, ...opt };
    const a = [x - w / 2, y, z - d / 2], b = [x + w / 2, y + h, z + d / 2], size = [w, h, d];
    const m = o.r ? mul(this.m, mul(move(...(o.pivot ?? [x, y, z])), mul(rot(...o.r), move(...(o.pivot ?? [x, y, z]).map((v) => -v))))) : this.m;
    for (const s of Object.keys(FACES)) {
      const k = typeof mat === "function" ? mat : (mat[s] ?? mat.all);
      if (!k) continue;
      const dens = o.density ?? 1;
      const [tw, th] = DIMS[s].map((i) => Math.max(1, Math.min(32, Math.round(size[i] * dens))));
      const seed = this.rand() * 1e9;
      const px = [];
      for (let f = 0; f < this.frames; f++) {
        const r = rng(seed);
        const img = [];
        for (let v = 0; v < th; v++) for (let u = 0; u < tw; u++) img.push(k(s, u, v, tw, th, f, r));
        px.push(img);
      }
      if (px.every((img) => img.every((c) => c[3] === 0))) continue;
      this.quads.push({ p: FACES[s](a, b).map((p) => apply(m, p)), tw, th, px, glow: !!o.glow, anim: o.anim ?? null });
    }
    return this;
  }

  /** Barra de sección t entre dos puntos. */
  bar(p, q, t, mat, opt = {}) {
    const d = [0, 1, 2].map((i) => q[i] - p[i]);
    const len = Math.hypot(...d);
    const rx = (Math.acos(Math.max(-1, Math.min(1, d[1] / len))) * 180) / Math.PI;
    const ry = (Math.atan2(d[0], d[2]) * 180) / Math.PI;
    return this.at({ pos: p, r: [rx, ry, 0] }, () => this.box(0, -t * 0.2, 0, t, len + t * 0.4, t, mat, opt));
  }
  /** Camino de barras que se va afinando. */
  path(pts, t0, t1, mat, opt) {
    for (let i = 1; i < pts.length; i++) this.bar(pts[i - 1], pts[i], t0 + ((t1 - t0) * (i - 1)) / Math.max(1, pts.length - 2), mat, opt);
    return this;
  }
  /**
   * Torre que se dobla: segmentos [ancho, alto, giroZ, giroX] uno encima del otro.
   * end(hat) dibuja lo que va en la punta.
   */
  droop(y, segs, mat, end) {
    const { m } = this;
    this.m = mul(this.m, move(0, y, 0));
    segs.forEach(([w, h, rz = 0, rx = 0, d = w], i) => {
      this.m = mul(this.m, rot(rx, 0, rz));
      this.box(0, i ? -0.6 : 0, 0, w, h + (i ? 0.6 : 0), d, typeof mat === "function" ? mat : mat[i % mat.length]);
      this.m = mul(this.m, move(0, h, 0));
    });
    end?.(this);
    this.m = m;
    return this;
  }
  /** Banda alrededor de la cabeza (sin tapa). */
  band(y, h, mat, { r = 4.75, t = 0.7, density = 1 } = {}) {
    const w = r * 2 + t;
    const o = { density };
    this.box(0, y, r, w, h, t, mat, o).box(0, y, -r, w, h, t, mat, o);
    this.box(r, y, 0, t, h, w - t * 2, mat, o).box(-r, y, 0, t, h, w - t * 2, mat, o);
    return this;
  }
  /** n puntos repartidos en un cuadrado de lado 2r alrededor de la cabeza: fn(x, z, i, giroY). */
  square(r, n, fn) {
    for (let i = 0; i < n; i++) {
      const t = ((i + 0.5) / n) * 4, side = Math.floor(t), k = (t - side) * 2 - 1;
      const [x, z] = [[k * r, r], [r, -k * r], [-k * r, -r], [-r, k * r]][side];
      fn(x, z, i, side * 90);
    }
    return this;
  }
  /** n puntos en círculo: fn(x, z, i, giroY). */
  circle(r, n, fn, off = 0) {
    for (let i = 0; i < n; i++) {
      const a = ((i + off) / n) * Math.PI * 2;
      fn(Math.sin(a) * r, Math.cos(a) * r, i, (a * 180) / Math.PI);
    }
    return this;
  }

  /** Empaca las caras en una textura y agrupa las cajas por brillo y animación. */
  bake() {
    const uniq = new Map();
    for (const q of this.quads) {
      const key = q.tw + "x" + q.th + ":" + q.px.map((i) => i.flat().join()).join("|");
      if (!uniq.has(key)) uniq.set(key, { tw: q.tw, th: q.th, px: q.px });
      q.t = uniq.get(key);
    }
    const list = [...uniq.values()].sort((a, b) => b.th - a.th || b.tw - a.tw);
    let W = 32, H;
    for (; ; W *= 2) {
      let x = 0, y = 0, row = 0;
      for (const t of list) {
        if (x + t.tw > W) (x = 0), (y += row), (row = 0);
        t.x = x;
        t.y = y;
        x += t.tw;
        row = Math.max(row, t.th);
      }
      H = y + row;
      if (H <= W) break;
    }
    H = 2 ** Math.ceil(Math.log2(H));
    if (W > 256 || H > 256) throw new Error(this.id + ": textura muy grande");
    const data = Buffer.alloc(W * H * this.frames * 4);
    for (const t of list)
      t.px.forEach((img, f) => img.forEach((c, i) => {
        const at = ((f * H + t.y + Math.floor(i / t.tw)) * W + t.x + (i % t.tw)) * 4;
        data[at] = c[0];
        data[at + 1] = c[1];
        data[at + 2] = c[2];
        data[at + 3] = c[3];
      }));
    const parts = new Map();
    const c = (v) => Math.round(v * 100);
    for (const q of this.quads) {
      const a = q.anim && { t: q.anim.t, axis: q.anim.axis, p: q.anim.p.map(c), ms: q.anim.ms, amp: q.anim.amp, phase: q.anim.phase };
      const key = JSON.stringify([q.glow, a]);
      if (!parts.has(key)) parts.set(key, { glow: q.glow, ...(a ? { anim: a } : {}), q: [] });
      const { x, y, tw, th } = q.t;
      const uv = [[x, y], [x, y + th], [x + tw, y + th], [x + tw, y]];
      q.p.forEach((p, i) => parts.get(key).q.push(...p.map(c), ...uv[i]));
    }
    return { w: W, h: H, frames: this.frames, data, parts: [...parts.values()], quads: this.quads.length };
  }
}

export const hash = (...bufs) => bufs.reduce((h, b) => h.update(b), createHash("sha256")).digest("hex").slice(0, 10);

// ---------- Vista previa (para las miniaturas) ----------
/** Dibuja modelos horneados en un cuadro transparente de size × size. */
export function render(models, { size = 192, yaw = 28, pitch = 14, zoom = 9, cy = 8, time = 0, frame = 0 } = {}) {
  const ss = 2, N = size * ss, buf = new Float32Array(N * N).fill(-1e9), out = Buffer.alloc(N * N * 4);
  const cam = mul(rot(pitch, 0, 0), rot(0, yaw, 0)); // la cámara mira desde +z
  const L = [-0.35, 0.8, 0.5], ln = Math.hypot(...L);
  for (const m of models)
    for (const part of m.parts) {
      const an = part.anim;
      let am = I;
      if (an) {
        const p = an.p.map((v) => v / 100), k = (time / an.ms + an.phase) % 1;
        const g = an.t === "spin" ? k * 360 : an.t === "swing" ? an.amp * Math.sin(k * Math.PI * 2) : 0;
        const R = an.axis === "x" ? rot(g) : an.axis === "z" ? rot(0, 0, g) : rot(0, g);
        am = an.t === "bob" ? move(0, an.amp * Math.sin(k * Math.PI * 2), 0) : mul(move(...p), mul(R, move(...p.map((v) => -v))));
      }
      for (let i = 0; i < part.q.length; i += 20) {
        const v = [0, 1, 2, 3].map((j) => {
          const q = part.q.slice(i + j * 5, i + j * 5 + 5);
          const w = apply(am, [q[0] / 100, q[1] / 100, q[2] / 100]);
          const s = apply(cam, [w[0], w[1] - cy, w[2]]);
          const per = 60 / (60 - s[2]);
          return { w, x: N / 2 + s[0] * zoom * per * ss, y: N / 2 - s[1] * zoom * per * ss, z: s[2], u: q[3], v: q[4] };
        });
        const e1 = [0, 1, 2].map((k) => v[1].w[k] - v[0].w[k]), e2 = [0, 1, 2].map((k) => v[2].w[k] - v[0].w[k]);
        const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
        const nl = Math.hypot(...n) || 1;
        const sh = part.glow ? 1.08 : 0.62 + 0.42 * Math.max(0, (n[0] * L[0] + n[1] * L[1] + n[2] * L[2]) / nl / ln);
        for (const [a, b, c] of [[v[0], v[1], v[2]], [v[0], v[2], v[3]]]) {
          const den = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
          if (Math.abs(den) < 1e-6) continue;
          const xs = [a.x, b.x, c.x], ys = [a.y, b.y, c.y];
          for (let y = Math.max(0, Math.floor(Math.min(...ys))); y <= Math.min(N - 1, Math.ceil(Math.max(...ys))); y++)
            for (let x = Math.max(0, Math.floor(Math.min(...xs))); x <= Math.min(N - 1, Math.ceil(Math.max(...xs))); x++) {
              const w0 = ((b.y - c.y) * (x + 0.5 - c.x) + (c.x - b.x) * (y + 0.5 - c.y)) / den;
              const w1 = ((c.y - a.y) * (x + 0.5 - c.x) + (a.x - c.x) * (y + 0.5 - c.y)) / den;
              const w2 = 1 - w0 - w1;
              if (w0 < -1e-4 || w1 < -1e-4 || w2 < -1e-4) continue;
              const z = w0 * a.z + w1 * b.z + w2 * c.z;
              if (z <= buf[y * N + x] + 1e-3) continue;
              const us = [a.u, b.u, c.u], vs = [a.v, b.v, c.v];
              const tu = Math.min(Math.max(...us) - 1, Math.max(Math.min(...us), Math.floor(w0 * a.u + w1 * b.u + w2 * c.u)));
              const tv = Math.min(Math.max(...vs) - 1, Math.max(Math.min(...vs), Math.floor(w0 * a.v + w1 * b.v + w2 * c.v)));
              const t = (((frame % m.frames) * m.h + tv) * m.w + tu) * 4;
              if (m.data[t + 3] < 26) continue;
              buf[y * N + x] = z;
              const o = (y * N + x) * 4;
              for (let k = 0; k < 3; k++) out[o + k] = Math.min(255, m.data[t + k] * sh);
              out[o + 3] = 255;
            }
        }
      }
    }
  const small = Buffer.alloc(size * size * 4);
  for (let y = 0; y < size; y++)
    for (let x = 0; x < size; x++) {
      const s = [0, 0, 0, 0];
      for (let j = 0; j < ss; j++)
        for (let i = 0; i < ss; i++) {
          const o = ((y * ss + j) * N + x * ss + i) * 4, a = out[o + 3] / 255;
          for (let k = 0; k < 3; k++) s[k] += out[o + k] * a;
          s[3] += a;
        }
      const o = (y * size + x) * 4;
      if (s[3]) for (let k = 0; k < 3; k++) small[o + k] = s[k] / s[3];
      small[o + 3] = (s[3] / (ss * ss)) * 255;
    }
  return small;
}
