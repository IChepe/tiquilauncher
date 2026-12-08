// Mini lienzo de pixel art para dibujar alas: polígonos, líneas, curvas, sombreado y contorno.

export function rng(seed) {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** Ruido 0..1 estable por coordenada. */
export function hash2(x, y, seed = 0) {
  let h = Math.imul(x | 0, 374761393) + Math.imul(y | 0, 668265263) + Math.imul(seed | 0, 2147483647);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
}

/** Ruido suave (value noise) 0..1. */
export function noise(x, y, seed = 0) {
  const xi = Math.floor(x), yi = Math.floor(y);
  const fx = x - xi, fy = y - yi;
  const s = (t) => t * t * (3 - 2 * t);
  const a = hash2(xi, yi, seed), b = hash2(xi + 1, yi, seed);
  const c = hash2(xi, yi + 1, seed), d = hash2(xi + 1, yi + 1, seed);
  const u = s(fx), v = s(fy);
  return a * (1 - u) * (1 - v) + b * u * (1 - v) + c * (1 - u) * v + d * u * v;
}

export const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
export const lerp = (a, b, t) => a + (b - a) * t;

export function rgb(hex) {
  const h = hex.replace("#", "");
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), 255];
}
export function mix(c1, c2, t) {
  t = clamp(t);
  return [0, 1, 2].map((i) => Math.round(lerp(c1[i], c2[i], t))).concat(255);
}
export const shade = (c, f) => mix(c, f < 0 ? [0, 0, 0] : [255, 255, 255], Math.abs(f));

/** Rampa de colores: t 0..1 recorre la lista. */
export function ramp(colors, t) {
  const cs = colors.map((c) => (typeof c === "string" ? rgb(c) : c));
  t = clamp(t) * (cs.length - 1);
  const i = Math.min(cs.length - 2, Math.floor(t));
  return mix(cs[i], cs[i + 1], t - i);
}

export class Canvas {
  constructor(w, h) {
    this.w = w;
    this.h = h;
    this.data = new Uint8ClampedArray(w * h * 4);
    /** Etiqueta de pieza por pixel (para contornos entre plumas). */
    this.tag = new Int32Array(w * h).fill(-1);
  }
  inside(x, y) {
    return x >= 0 && y >= 0 && x < this.w && y < this.h;
  }
  get(x, y) {
    if (!this.inside(x, y)) return null;
    const i = (y * this.w + x) * 4;
    return [this.data[i], this.data[i + 1], this.data[i + 2], this.data[i + 3]];
  }
  alpha(x, y) {
    return this.inside(x, y) ? this.data[(y * this.w + x) * 4 + 3] : 0;
  }
  set(x, y, c, tag = -1) {
    x = Math.round(x);
    y = Math.round(y);
    if (!this.inside(x, y) || !c) return;
    const i = (y * this.w + x) * 4;
    this.data[i] = c[0];
    this.data[i + 1] = c[1];
    this.data[i + 2] = c[2];
    this.data[i + 3] = c[3] ?? 255;
    if (tag >= 0) this.tag[y * this.w + x] = tag;
  }
  clear(x, y) {
    if (!this.inside(x, y)) return;
    this.data.fill(0, (y * this.w + x) * 4, (y * this.w + x) * 4 + 4);
    this.tag[y * this.w + x] = -1;
  }

  /** Rellena un polígono; color puede ser una función (x, y) → color. */
  poly(points, color, tag = -1) {
    const ys = points.map((p) => p[1]);
    const y0 = Math.max(0, Math.floor(Math.min(...ys))), y1 = Math.min(this.h - 1, Math.ceil(Math.max(...ys)));
    for (let y = y0; y <= y1; y++) {
      const cy = y + 0.5;
      const xs = [];
      for (let i = 0; i < points.length; i++) {
        const [ax, ay] = points[i], [bx, by] = points[(i + 1) % points.length];
        if ((ay <= cy && by > cy) || (by <= cy && ay > cy)) xs.push(ax + ((cy - ay) / (by - ay)) * (bx - ax));
      }
      xs.sort((a, b) => a - b);
      for (let k = 0; k + 1 < xs.length; k += 2) {
        for (let x = Math.ceil(xs[k] - 0.5); x <= Math.floor(xs[k + 1] - 0.5); x++) {
          const c = typeof color === "function" ? color(x, y) : color;
          if (c) this.set(x, y, c, tag);
        }
      }
    }
  }

  /** Línea con grosor; color puede depender de t (0..1 a lo largo). */
  line(x0, y0, x1, y1, color, width = 1, tag = -1) {
    const n = Math.max(1, Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 2));
    const r = (width - 1) / 2;
    for (let i = 0; i <= n; i++) {
      const t = i / n;
      const x = lerp(x0, x1, t), y = lerp(y0, y1, t);
      const c = typeof color === "function" ? color(t) : color;
      for (let dy = -Math.ceil(r); dy <= Math.ceil(r); dy++)
        for (let dx = -Math.ceil(r); dx <= Math.ceil(r); dx++)
          if (dx * dx + dy * dy <= r * r + 0.3) this.set(Math.floor(x + dx), Math.floor(y + dy), c, tag);
    }
  }

  /** Polilínea por puntos (por ejemplo una curva muestreada). */
  path(points, color, width = 1, tag = -1) {
    const total = points.length - 1;
    for (let i = 0; i < total; i++) {
      const c = typeof color === "function" ? (t) => color((i + t) / total) : color;
      this.line(points[i][0], points[i][1], points[i + 1][0], points[i + 1][1], c, width, tag);
    }
  }

  /** Distancia (en pixels, 4 vecinos) de cada pixel opaco al borde transparente. */
  distanceToEdge() {
    const { w, h } = this;
    const d = new Float32Array(w * h).fill(Infinity);
    const q = [];
    for (let y = 0; y < h; y++)
      for (let x = 0; x < w; x++) {
        if (!this.alpha(x, y)) continue;
        const edge = [[1, 0], [-1, 0], [0, 1], [0, -1]].some(([dx, dy]) => !this.alpha(x + dx, y + dy));
        if (edge) {
          d[y * w + x] = 0;
          q.push([x, y]);
        }
      }
    for (let qi = 0; qi < q.length; qi++) {
      const [x, y] = q[qi];
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const nx = x + dx, ny = y + dy;
        if (!this.alpha(nx, ny)) continue;
        const v = d[y * w + x] + 1;
        if (v < d[ny * w + nx]) {
          d[ny * w + nx] = v;
          q.push([nx, ny]);
        }
      }
    }
    return (x, y) => d[y * w + x];
  }

  /** Oscurece los pixels del borde exterior (y entre piezas con distinta etiqueta). */
  outline(amount = 0.45, between = 0.25) {
    const out = [];
    for (let y = 0; y < this.h; y++)
      for (let x = 0; x < this.w; x++) {
        if (!this.alpha(x, y)) continue;
        const t = this.tag[y * this.w + x];
        let f = 0;
        for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
          if (!this.alpha(x + dx, y + dy)) f = Math.max(f, amount);
          else if (between && t >= 0) {
            const o = this.tag[(y + dy) * this.w + x + dx];
            // solo un lado de cada frontera (el de la pieza de "abajo") para no engrosar
            if (o >= 0 && o > t && dy >= 0) f = Math.max(f, between);
          }
        }
        if (f) out.push([x, y, f]);
      }
    for (const [x, y, f] of out) this.set(x, y, shade(this.get(x, y), -f));
  }

  /** Copia este lienzo en otro, en (ox, oy), con escala entera. */
  blit(dst, ox, oy, scale = 1) {
    for (let y = 0; y < this.h; y++)
      for (let x = 0; x < this.w; x++) {
        const c = this.get(x, y);
        if (!c[3]) continue;
        for (let sy = 0; sy < scale; sy++) for (let sx = 0; sx < scale; sx++) dst.set(ox + x * scale + sx, oy + y * scale + sy, c);
      }
  }
}

/** Curva de Bézier cuadrática/cúbica muestreada. */
export function bezier(pts, n = 24) {
  const out = [];
  for (let i = 0; i <= n; i++) {
    const t = i / n;
    let p = pts.map((q) => [...q]);
    while (p.length > 1) p = p.slice(1).map((q, k) => [lerp(p[k][0], q[0], t), lerp(p[k][1], q[1], t)]);
    out.push(p[0]);
  }
  return out;
}

/** Punto de una curva muestreada en t (0..1). */
export function at(curve, t) {
  const f = clamp(t) * (curve.length - 1);
  const i = Math.min(curve.length - 2, Math.floor(f));
  return [lerp(curve[i][0], curve[i + 1][0], f - i), lerp(curve[i][1], curve[i + 1][1], f - i)];
}

/** Curva suave que pasa por los puntos (Catmull-Rom), cerrada o abierta. */
export function smooth(points, closed = true, n = 8) {
  const out = [];
  const len = points.length;
  const P = (i) => (closed ? points[(i + len) % len] : points[clamp(i, 0, len - 1)]);
  const segs = closed ? len : len - 1;
  for (let i = 0; i < segs; i++) {
    const p0 = P(i - 1), p1 = P(i), p2 = P(i + 1), p3 = P(i + 2);
    for (let k = 0; k < n; k++) {
      const t = k / n, t2 = t * t, t3 = t2 * t;
      out.push([0, 1].map((j) =>
        0.5 * (2 * p1[j] + (-p0[j] + p2[j]) * t + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * t2 + (-p0[j] + 3 * p1[j] - 3 * p2[j] + p3[j]) * t3),
      ));
    }
  }
  if (!closed) out.push(points[len - 1]);
  return out;
}
