// Motor de alas TiquiWings v2.
//
// Cada ala (la derecha vista desde atrás; la raíz a la izquierda) se dibuja en CAPAS de
// profundidad, como las alas con volumen:
//   capa 0: lo de atrás (plumas largas, membrana, pétalos grandes…)
//   capa 1: lo del medio (cobertoras, huesos, ala de adelante…)
//   capa 2: detalles y efectos (adornos, brillos, partículas)
// El mod y la vista previa ponen cada capa a otra distancia de la espalda, con un pequeño
// retraso en el aleteo, así el ala se ve con relieve.

import { Canvas, at, bezier, clamp, hash2, lerp, mix, noise, ramp, rgb, rng, shade, smooth } from "./raster.mjs";

export const W = 64;
export const H = 64;
export const LAYERS = 3;
/** Pixel donde el ala se une a la espalda. */
export const ROOT = [2, 34];
/** Columna donde se dobla el ala. */
export const JOINT = 24;

const TAU = Math.PI * 2;
const col = (c) => (typeof c === "string" ? rgb(c) : c);

// ---------- Forma del brazo del ala ----------

function armCurve(d) {
  const s = d.span ?? 1;
  const tipX = lerp(34, 52, s);
  if (d.arm === "low")
    return bezier([ROOT, [10, 18], [26, 10], [tipX - 8, 8], [tipX, 12]], 64);
  return bezier([ROOT, [5, 12], [18, 1], [tipX * 0.72, -1], [tipX, 2]], 64);
}

/** Dirección (ángulo desde "hacia abajo", positivo = hacia afuera) y largo de una pluma en t. */
function featherDir(t, d) {
  const fan = d.fan ?? 1.05;
  const ang = lerp(-0.18, fan, Math.pow(t, 1.25));
  const L = (t < 0.48 ? lerp(25, 33, t / 0.48) : lerp(33, 15, (t - 0.48) / 0.52)) * (d.length ?? 1);
  return [ang, L];
}

/** Contorno de una pluma/pétalo/hoja. tip: round | point | split | heart | leaf */
function featherPts(ax, ay, ang, L, w, tip = "round") {
  const dx = Math.sin(ang), dy = Math.cos(ang);
  const px = -dy, py = dx;
  const P = (a, b) => [ax + dx * a + px * b, ay + dy * a + py * b];
  const hw = w / 2;
  switch (tip) {
    case "point":
      return [P(0, hw), P(L * 0.62, hw * 1.08), P(L * 0.9, hw * 0.55), P(L + 1.2, 0), P(L * 0.9, -hw * 0.55), P(L * 0.62, -hw * 1.08), P(0, -hw)];
    case "split":
      return [P(0, hw), P(L * 0.7, hw * 1.1), P(L + 0.8, hw * 0.75), P(L * 0.86, 0), P(L + 0.8, -hw * 0.75), P(L * 0.7, -hw * 1.1), P(0, -hw)];
    case "heart": // pétalo de cerezo: ancho con muesca
      return [P(0, hw * 0.35), P(L * 0.35, hw * 1.2), P(L * 0.8, hw * 1.25), P(L + 0.5, hw * 0.7), P(L * 0.84, 0), P(L + 0.5, -hw * 0.7), P(L * 0.8, -hw * 1.25), P(L * 0.35, -hw * 1.2), P(0, -hw * 0.35)];
    case "leaf":
      return [P(0, 0.6), P(L * 0.25, hw * 1.1), P(L * 0.6, hw * 1.0), P(L + 1, 0), P(L * 0.6, -hw * 1.0), P(L * 0.25, -hw * 1.1), P(0, -0.6)];
    default:
      return [P(0, hw), P(L * 0.7, hw * 1.08), P(L * 0.92, hw * 0.78), P(L + 0.6, hw * 0.25), P(L + 0.6, -hw * 0.25), P(L * 0.92, -hw * 0.78), P(L * 0.7, -hw * 1.08), P(0, -hw)];
  }
}

/** Color de una pluma según el nivel de detalle. */
function featherShader(ax, ay, ang, L, c0, c1, opts) {
  const dx = Math.sin(ang), dy = Math.cos(ang);
  const px = -dy, py = dx;
  const det = opts.det ?? 2;
  return (x, y) => {
    const along = clamp(((x - ax) * dx + (y - ay) * dy) / (L + 1));
    const across = (x - ax) * px + (y - ay) * py;
    let c = opts.ramp ? ramp(opts.ramp, along) : mix(c0, c1, along);
    if (det >= 2) {
      if (Math.abs(across) < 0.6 && along > 0.06 && along < 0.86) c = shade(c, opts.shaft ?? 0.16);
      else if (across > 0) c = shade(c, -0.08);
    }
    if (det >= 3) {
      // barbas: rayas finas en diagonal
      if (Math.floor(along * L * 1.15 + Math.abs(across) * 1.6) % 3 === 0 && Math.abs(across) > 0.8) c = shade(c, -0.1);
      if (opts.band && along > 0.78) c = mix(c, opts.band, 0.75);
      if (opts.spots && hash2(Math.round(x), Math.round(y), 9) > 0.9 && along > 0.2) c = mix(c, opts.spots, 0.7);
    } else if (opts.band && det === 2 && along > 0.84) c = mix(c, opts.band, 0.6);
    return c;
  };
}

// ---------- Patrones (para abanicos y telas) ----------

const PATTERNS = {
  seigaiha: (x, y) => {
    const cy = Math.floor(y / 4), ox = cy % 2 ? 4 : 0;
    const cx = Math.floor((x + ox) / 8) * 8 - ox + 4;
    const r = Math.hypot(x - cx, y - cy * 4 - 4);
    return Math.floor(r) % 2 === 0 && r < 4.5;
  },
  asanoha: (x, y) => (x + y) % 6 === 0 || (x - y + 60) % 6 === 0 || x % 6 === 0,
  ajedrez: (x, y) => (Math.floor(x / 3) + Math.floor(y / 3)) % 2 === 0,
  hex: (x, y) => {
    const r = Math.floor(y / 4), ox = r % 2 ? 3 : 0;
    return y % 4 === 0 || (x + ox) % 6 === 0;
  },
  sashiko: (x, y) => (y % 4 === 0 && x % 3 !== 0) || (x % 4 === 0 && y % 3 === 1),
  madera: (x, y) => Math.floor(y + Math.sin(x / 3) * 1.5 + noise(x / 6, y / 2, 3) * 3) % 4 === 0,
  escamas: (x, y) => {
    const r = Math.floor(y / 3), ox = r % 2 ? 2 : 0;
    const cx = Math.floor((x + ox) / 4) * 4 - ox + 2;
    return Math.hypot(x - cx, (y % 3) - 0) > 1.6 && Math.hypot(x - cx, (y % 3) - 0) < 2.6;
  },
  bambu: (x, y) => x % 5 === 0 || (y % 9 === 0 && x % 5 !== 0),
  nubes: (x, y) => {
    const n = noise(x / 5, y / 5, 7);
    return n > 0.5 && n < 0.56;
  },
  damasco: (x, y) => {
    const cx = Math.floor(x / 8) * 8 + 4, cy = Math.floor(y / 8) * 8 + 4;
    const a = Math.atan2(y - cy, x - cx), r = Math.hypot(x - cx, y - cy);
    return r < 3.5 && r > 1.2 + Math.abs(Math.sin(a * 2.5)) * 1.8;
  },
  rayas: (x, y) => (x + y) % 5 < 2,
  puntos: (x, y) => x % 4 === 1 && y % 4 === 1,
};

// ---------- Familias ----------
// Cada familia recibe ctx = { L: [Canvas ×3], d, P (papeles de color), f, F, ph, det }

function plumas(ctx) {
  const { L, d, P, det } = ctx;
  const arm = armCurve(d);
  const n = d.count ?? (det === 1 ? 8 : det === 2 ? 11 : 14);
  const tip = d.tip ?? "round";
  const rows = [
    { layer: 0, len: 1, w: det === 1 ? 6 : 5, c: d.pri ?? [P.mid, P.dark], band: d.band ?? (det >= 2 ? P.accent : null) },
    { layer: 1, len: 0.56, w: 5, c: d.cov ?? [P.light, P.mid] },
    { layer: 2, len: 0.27, w: 4.2, c: d.mar ?? [P.light, P.light] },
  ];
  for (const row of rows) {
    if (det === 1 && row.layer === 2) continue;
    const m = row.layer === 2 ? Math.round(n * 0.8) : n;
    for (let i = m - 1; i >= 0; i--) {
      const t = i / (m - 1);
      const [ax, ay] = at(arm, lerp(0.03, 0.97, t));
      const [ang, Lf] = featherDir(t, d);
      let len = Lf * row.len;
      if (ctx.fx.flicker && row.layer === 0) len *= 0.86 + 0.24 * noise(i * 1.7, ctx.ph * 5, 3);
      const w = row.w * lerp(1.05, 0.85, t);
      const pts = featherPts(ax, ay, ang, len, w, row.layer === 0 ? tip : "round");
      const c0 = col(row.c[0]), c1 = col(row.c[1]);
      L[row.layer].poly(pts, featherShader(ax, ay, ang, len, c0, c1, {
        det,
        band: row.band ? col(row.band) : null,
        ramp: row.layer === 0 && d.ramp ? d.ramp.map(col) : null,
        spots: d.spots ? col(d.spots) : null,
      }), row.layer * 100 + i);
    }
  }
  // hueso del ala: borde de ataque
  const bone = col(d.bone ?? P.light);
  L[1].path(arm, (t) => mix(shade(bone, -0.15), bone, t), det === 1 ? 3 : 2.6, 999);
  if (det >= 3 && d.trim) L[2].path(arm.slice(4, -2), col(d.trim), 1, 998);
}

function petalos(ctx) {
  const { L, d, P, det } = ctx;
  const arm = armCurve(d);
  const n = d.count ?? (det === 1 ? 7 : 10);
  const tip = d.tip ?? "heart";
  const rows = [
    { layer: 0, len: 0.95, w: 9, c: d.pri ?? [P.mid, P.light] },
    { layer: 1, len: 0.6, w: 8, c: d.cov ?? [P.light, P.mid] },
    { layer: 2, len: 0.3, w: 6, c: d.mar ?? [P.accent, P.light] },
  ];
  for (const row of rows) {
    if (det === 1 && row.layer === 2) continue;
    for (let i = n - 1; i >= 0; i--) {
      const t = i / (n - 1);
      const [ax, ay] = at(arm, lerp(0.04, 0.96, t + (row.layer === 1 ? 0.04 : 0)));
      const [ang, Lf] = featherDir(t, d);
      const len = Lf * row.len;
      const pts = featherPts(ax, ay, ang, len, row.w * lerp(1.1, 0.8, t), tip);
      const c0 = col(row.c[0]), c1 = col(row.c[1]);
      const dx = Math.sin(ang), dy = Math.cos(ang);
      L[row.layer].poly(pts, (x, y) => {
        const along = clamp(((x - ax) * dx + (y - ay) * dy) / (len + 1));
        let c = mix(c0, c1, along);
        if (det >= 2 && along < 0.25) c = mix(c, col(P.accent), 0.35); // centro más intenso
        if (det >= 3) c = shade(c, (noise(x / 2, y / 2, i) - 0.5) * 0.12); // vetas
        return c;
      }, row.layer * 100 + i);
    }
  }
  const stem = col(d.bone ?? P.dark);
  L[1].path(arm, stem, 2, 999);
  if (det >= 2) {
    // estambres en la base de los pétalos
    for (let i = 0; i < 9; i++) {
      const [x, y] = at(arm, 0.08 + i * 0.1);
      L[2].set(x, y + 3, col(d.stamen ?? P.accent));
      L[2].set(x + 1, y + 4, shade(col(d.stamen ?? P.accent), 0.3));
    }
  }
}

function membrana(ctx) {
  const { L, d, P, det } = ctx;
  const s = d.span ?? 1;
  const wrist = [lerp(18, 24, s), 2];
  const tips = [
    [lerp(44, 62, s), lerp(14, 6, s)],
    [lerp(40, 58, s), lerp(32, 26, s)],
    [lerp(30, 42, s), lerp(52, 46, s)],
    [lerp(16, 22, s), 60],
  ];
  const base = [3, 54];
  const scallop = d.scallop ?? 0.3;
  const edge = [ROOT, [ROOT[0] + 4, ROOT[1] - 12], wrist, tips[0]];
  const chain = [...tips, base];
  for (let i = 0; i < chain.length - 1; i++) {
    const a = chain[i], b = chain[i + 1];
    const m = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
    const wave = ctx.fx.ripple ? Math.sin(ctx.ph * TAU + i) * 1.5 : 0;
    const pull = [lerp(m[0], wrist[0], scallop) + wave, lerp(m[1], wrist[1], scallop) + wave];
    edge.push(...bezier([a, pull, b], 12).slice(1));
  }
  const ragged = d.ragged ?? 0;
  const memb = (d.memb ?? [P.base, P.mid, P.dark]).map(col);
  L[0].poly(edge, (x, y) => {
    const r = Math.hypot(x - wrist[0], y - wrist[1]) / 56;
    let c = ramp(memb, r);
    if (det >= 2) c = shade(c, (noise(x / 3, y / 3, 5) - 0.5) * 0.2);
    if (det >= 3 && d.pattern && PATTERNS[d.pattern](x, y)) c = mix(c, col(P.accent), 0.35);
    if (ragged && hash2(x, y, 4) < ragged * clamp(r - 0.55) * 3) return null;
    return c;
  }, 1);
  const boneC = col(d.bone ?? P.light);
  const bw = det === 1 ? 2 : 1.8;
  for (const t of tips) L[1].line(wrist[0], wrist[1], t[0], t[1], (k) => mix(boneC, shade(boneC, -0.3), k), bw, 2);
  L[1].line(ROOT[0], ROOT[1], ROOT[0] + 4, ROOT[1] - 12, boneC, 2.8, 3);
  L[1].line(ROOT[0] + 4, ROOT[1] - 12, wrist[0], wrist[1], boneC, 2.6, 3);
  const claw = col(d.claw ?? P.light);
  L[2].line(wrist[0], wrist[1], wrist[0] - 2, wrist[1] - 3, claw, 1.3, 4);
  if (d.spikes) for (const t of tips) L[2].line(t[0], t[1], t[0] + 2, t[1] + 2, claw, 1, 4);
  if (d.veins && det >= 2) {
    // venas brillantes entre los dedos
    for (let i = 0; i < tips.length - 1; i++) {
      const a = tips[i], b = tips[i + 1];
      const m = [lerp(a[0], b[0], 0.5), lerp(a[1], b[1], 0.5)];
      const pts = bezier([wrist, [lerp(wrist[0], m[0], 0.5) + 3, lerp(wrist[1], m[1], 0.5)], [m[0] - 4, m[1] - 4]], 16);
      L[2].path(pts, col(d.veins), 1, 5);
    }
  }
  if (d.flames) {
    // llamas que suben desde el borde de arriba y se enroscan (animadas)
    const top = bezier([[ROOT[0] + 4, ROOT[1] - 12], wrist, tips[0]], 30);
    for (let i = 0; i < top.length; i += 3) {
      const [x, y] = top[i];
      const k = i / top.length;
      const h = (5 + 9 * Math.sin(Math.PI * k)) * (0.7 + 0.5 * noise(i, ctx.ph * 6, 8));
      const curl = Math.sin(ctx.ph * TAU + i * 0.7) * 3;
      const pts = [];
      for (let s2 = 0; s2 <= 8; s2++) {
        const u = s2 / 8;
        pts.push([x + curl * u * u + Math.sin(u * 3 + i) * 0.6, y - h * u]);
      }
      L[2].path(pts, (u) => ramp([col(d.flames[0]), col(d.flames[1]), col(d.flames[2] ?? d.flames[1])], u), lerp(3, 1, k), 6);
    }
  }
}

function insecto(ctx) {
  const { L, d, P, det } = ctx;
  const kind = d.kind ?? "mariposa";
  let fore, hind;
  if (kind === "libelula") {
    fore = smooth([[2, 30], [20, 22], [44, 16], [62, 16], [60, 22], [40, 28], [16, 34]]);
    hind = smooth([[2, 36], [18, 38], [42, 42], [58, 46], [54, 51], [34, 50], [14, 44]]);
  } else if (kind === "polilla") {
    fore = smooth([[2, 32], [10, 18], [30, 8], [56, 6], [62, 12], [50, 30], [24, 38], [6, 38]]);
    hind = smooth([[3, 38], [20, 38], [38, 44], [40, 56], [26, 62], [10, 56], [4, 46]]);
  } else {
    fore = smooth([[2, 30], [8, 14], [24, 4], [48, 2], [62, 6], [56, 22], [32, 32], [6, 36]]);
    hind = smooth([[3, 36], [20, 35], [36, 40], [42, 52], [32, 62], [16, 62], [5, 50]]);
  }
  const A = d.wing ?? [P.mid, P.light];
  L[0].poly(hind, (x, y) => ramp([col(A[0]), col(A[1])], clamp(Math.hypot(x - 2, y - 36) / 56)), 1);
  L[1].poly(fore, (x, y) => ramp([col(A[0]), col(A[1])], clamp(Math.hypot(x - 2, y - 30) / 60)), 2);
  // bordes y venas
  for (const ly of [L[0], L[1]]) {
    const dist = ly.distanceToEdge();
    for (let y = 0; y < H; y++)
      for (let x = 0; x < W; x++) {
        if (!ly.alpha(x, y)) continue;
        let c = ly.get(x, y);
        const e = dist(x, y);
        if (d.border && e < d.border) c = col(d.borderColor ?? P.dark);
        if (det >= 2 && d.border && e >= d.border && e < d.border + 1.2 && (x + y) % 4 === 0) c = col(d.dots ?? P.light);
        if (kind === "libelula" && det >= 2 && ((x * 3 + y * 5) % 7 === 0 || (x % 6 === 0))) c = shade(c, -0.25);
        ly.set(x, y, c);
      }
  }
  if (det >= 2) {
    // venas desde la raíz
    for (let i = 0; i < 6; i++) {
      const a = lerp(-1.2, 0.6, i / 5);
      L[2].line(2, 32, 2 + Math.cos(a) * 52, 32 + Math.sin(a) * 30, (k) => (k > 0.15 ? shade(col(d.veinColor ?? P.dark), 0.1) : null), 1, 10 + i);
    }
    // las venas solo donde hay ala
    clipTo(L[2], [L[0], L[1]]);
  }
  if (d.eyes && det >= 2) {
    // ocelos (ojos) en el ala de atrás y de adelante
    const eyes = [[44, 12, 4], [26, 52, 4], [18, 24, 3]];
    for (const [ex, ey, r] of eyes) disc(L[2], ex, ey, r, (dd) => (dd < r * 0.35 ? col(P.light) : dd < r * 0.65 ? col(d.eyes) : col(P.dark)), 20);
  }
}

function cristal(ctx) {
  const { L, d, P, det } = ctx;
  const arm = armCurve(d);
  const pal = [col(P.dark), col(P.mid), col(P.light), rgb("#ffffff")];
  const rows = [
    { layer: 0, n: det === 1 ? 6 : 8, len: 1, w: 6 },
    { layer: 1, n: det === 1 ? 5 : 8, len: 0.62, w: 5 },
    { layer: 2, n: det === 1 ? 0 : 10, len: 0.32, w: 3.5 },
  ];
  for (const row of rows)
    for (let i = row.n - 1; i >= 0; i--) {
      const t = i / Math.max(1, row.n - 1);
      const [ax, ay] = at(arm, lerp(0.04, 0.96, t));
      const [ang, Lf] = featherDir(t, d);
      const len = Lf * row.len * (0.85 + 0.3 * hash2(i, row.layer, 7));
      const dx = Math.sin(ang), dy = Math.cos(ang), px = -dy, py = dx;
      const w = row.w;
      const P2 = (a, b) => [ax + dx * a + px * b, ay + dy * a + py * b];
      const pts = [P2(0, w * 0.35), P2(len * 0.55, w * 0.55), P2(len + 1.5, 0), P2(len * 0.55, -w * 0.55), P2(0, -w * 0.35)];
      L[row.layer].poly(pts, (x, y) => {
        const side = (x - ax) * px + (y - ay) * py;
        const along = clamp(((x - ax) * dx + (y - ay) * dy) / (len + 1));
        const c = side > 0 ? ramp([pal[1], pal[2]], along) : ramp([pal[0], pal[1], pal[2]], along * 0.9);
        return Math.abs(side) < 0.5 ? mix(c, pal[3], 0.55) : c;
      }, row.layer * 100 + i);
    }
  L[1].path(arm, col(P.light), 2, 999);
  if (det >= 2) {
    // carámbanos colgando del borde de abajo
    const mask = union([L[0], L[1]]);
    for (let x = 4; x < W; x += det === 3 ? 3 : 5) {
      let yb = -1;
      for (let y = H - 1; y >= 0; y--) if (mask(x, y)) { yb = y; break; }
      if (yb < 0) continue;
      const len = 2 + Math.floor(hash2(x, 1, 3) * (det === 3 ? 7 : 4));
      for (let k = 1; k <= len && yb + k < H; k++) L[2].set(x, yb + k, k === len ? pal[3] : mix(pal[2], pal[3], k / len), 30);
    }
  }
}

function abanico(ctx) {
  const { L, d, P, det } = ctx;
  const n = d.count ?? 9;
  const R = d.radius ?? 58;
  const pat = PATTERNS[d.pattern ?? "seigaiha"];
  const fabric = (d.fabric ?? [P.base, P.mid]).map(col);
  const ink = col(d.ink ?? P.light);
  for (let i = 0; i < n; i++) {
    const a0 = lerp(-1.5, 0.35, i / n), a1 = lerp(-1.5, 0.35, (i + 1) / n);
    const layer = i % 2;
    const r = R * (layer ? 0.9 : 1) * (det >= 2 ? 1 - 0.05 * Math.sin(i * 1.7) : 1);
    const pts = [ROOT];
    for (let k = 0; k <= 6; k++) {
      const a = lerp(a0 - 0.02, a1 + 0.02, k / 6);
      const rr = r - (det >= 2 ? Math.abs(Math.sin((k / 6) * Math.PI)) * -2 : 0);
      pts.push([ROOT[0] + Math.cos(a) * rr, ROOT[1] + Math.sin(a) * rr * 0.95]);
    }
    L[layer].poly(pts, (x, y) => {
      const rr = Math.hypot(x - ROOT[0], y - ROOT[1]) / r;
      let c = mix(fabric[0], fabric[1], rr);
      if (det >= 2 && pat(x, y)) c = mix(c, ink, det === 3 ? 0.8 : 0.5);
      if (rr > 0.9) c = mix(c, col(P.accent), 0.6); // borde
      if (rr < 0.25) c = shade(c, -0.2);
      return c;
    }, layer * 100 + i);
  }
  // varillas del abanico
  const rib = col(d.rib ?? P.dark);
  for (let i = 0; i <= n; i++) {
    const a = lerp(-1.5, 0.35, i / n);
    L[2].line(ROOT[0], ROOT[1], ROOT[0] + Math.cos(a) * R * 0.98, ROOT[1] + Math.sin(a) * R * 0.93, (k) => (k < 0.3 || det === 3 ? rib : null), 1, 40 + i);
  }
  disc(L[2], ROOT[0] + 1, ROOT[1], 3, () => col(P.accent), 60);
  if (d.tassel && det >= 2) {
    // borla colgando
    const tx = ROOT[0] + 3;
    for (let y = ROOT[1] + 3; y < ROOT[1] + 16; y++) L[2].set(tx + Math.round(Math.sin(y / 2 + ctx.ph * TAU) * 0.6), y, col(d.tassel), 61);
    for (let k = -2; k <= 2; k++) for (let y = ROOT[1] + 16; y < ROOT[1] + 22; y++) L[2].set(tx + k, y, shade(col(d.tassel), -Math.abs(k) * 0.12), 61);
  }
}

function aleta(ctx) {
  const { L, d, P, det, ph } = ctx;
  const arm = armCurve(d);
  const fin = (d.fin ?? [P.accent, P.light]).map(col);
  const n = d.count ?? 7;
  const rayC = col(d.ray ?? P.mid);
  // lóbulos anchos que ondulan como aletas de pez
  for (let i = n - 1; i >= 0; i--) {
    const t = i / (n - 1);
    const [ax, ay] = at(arm, lerp(0.05, 0.95, t));
    const [ang, Lf] = featherDir(t, d);
    const len = Lf * 1.05;
    const dx = Math.sin(ang), dy = Math.cos(ang), px = -dy, py = dx;
    const w = (d.lobe ?? 11) * lerp(1.1, 0.8, t);
    const pts = [];
    const steps = 14;
    const wave = (u) => Math.sin(u * 5 - ph * TAU + i * 0.9) * u * (d.wave ?? 2.2);
    for (let s = 0; s <= steps; s++) {
      const u = s / steps;
      const hw = (w / 2) * (0.35 + 0.65 * Math.sin(Math.PI * Math.min(1, 0.2 + u * 0.9)));
      pts.push([ax + dx * len * u + px * (hw + wave(u)), ay + dy * len * u + py * (hw + wave(u))]);
    }
    for (let s = steps; s >= 0; s--) {
      const u = s / steps;
      const hw = (w / 2) * (0.35 + 0.65 * Math.sin(Math.PI * Math.min(1, 0.2 + u * 0.9)));
      pts.push([ax + dx * len * u - px * (hw - wave(u)), ay + dy * len * u - py * (hw - wave(u))]);
    }
    const layer = i % 2;
    L[layer].poly(pts, (x, y) => {
      const along = clamp(((x - ax) * dx + (y - ay) * dy) / len);
      let c = ramp(fin, along);
      if (det >= 2 && d.dither && along > 0.82 && (x + y) % 2 === 0) return null; // orilla transparente
      if (det >= 3) c = shade(c, Math.sin(along * 18 - ph * TAU) * 0.05);
      return c;
    }, layer * 100 + i);
    // radios de la aleta
    if (det >= 2)
      for (const k of [-0.25, 0, 0.25]) {
        const ray = [];
        for (let s = 1; s <= 10; s++) {
          const u = s / 10;
          ray.push([ax + dx * len * u * 0.9 + px * (k * w + wave(u)), ay + dy * len * u * 0.9 + py * (k * w + wave(u))]);
        }
        L[layer].path(ray, (u) => (u > 0.1 ? mix(rayC, fin[1], u) : null), 1, layer * 100 + i);
      }
  }
  L[1].path(arm, col(d.bone ?? P.mid), 2.4, 999);
  if (d.scales && det >= 2) {
    // escamas a lo largo del brazo (koi, carpa, nautilo)
    for (let k = 0; k < 18; k++) {
      const [x, y] = at(arm, 0.05 + k * 0.05);
      disc(L[2], x, y + 1.5, 1.7, (dd) => (dd > 1.1 ? col(P.dark) : col(d.scales)), 50 + k);
    }
  }
}

function hojas(ctx) {
  const { L, d, P, det } = ctx;
  const arm = armCurve(d);
  const leaf = d.leaf ?? "helecho";
  const green = (d.leafCol ?? [P.mid, P.light]).map(col);
  const stem = col(d.bone ?? P.dark);
  // con respaldo: un ala oscura de plumas detrás y las hojas por encima (Herbario de sombra)
  const o = d.backing ? 1 : 0;
  const Ly = (k) => L[Math.min(2, k + o)];
  if (d.backing) {
    const { all, dist } = silhouette(ctx, { count: 10 });
    const b0 = col(P.dark), b1 = shade(col(P.dark), 0.12), edge = shade(green[0], -0.35);
    for (let y = 0; y < H; y++)
      for (let x = 0; x < W; x++)
        if (all.alpha(x, y)) L[0].set(x, y, dist(x, y) < 1 || (det >= 2 && seam(all, x, y)) ? edge : mix(b0, b1, hash2(x >> 1, y >> 1, 3)), 1);
  }
  Ly(1).path(arm, stem, 2, 999);
  const n = d.count ?? 11;
  for (let i = n - 1; i >= 0; i--) {
    const t = i / (n - 1);
    const [ax, ay] = at(arm, lerp(0.04, 0.97, t));
    const [ang, Lf] = featherDir(t, d);
    const len = Lf * 0.95;
    const dx = Math.sin(ang), dy = Math.cos(ang), px = -dy, py = dx;
    const sway = Math.sin(ctx.ph * TAU + i * 0.8) * (d.sway ?? 0.05);
    const a = ang + sway;
    if (leaf === "helecho" || leaf === "espiga") {
      // tallito con hojitas a los lados
      const ex = ax + Math.sin(a) * len, ey = ay + Math.cos(a) * len;
      Ly(0).line(ax, ay, ex, ey, stem, 1, 100 + i);
      const step = leaf === "espiga" ? 2 : 3;
      for (let k = 2; k < len; k += step) {
        const u = k / len;
        const cx = ax + Math.sin(a) * k, cy = ay + Math.cos(a) * k;
        const ll = (leaf === "espiga" ? 3 : 6) * Math.sin(Math.PI * (0.15 + u * 0.85)) * (det === 1 ? 0.8 : 1);
        const c = mix(green[0], green[1], u);
        for (const sgn of [1, -1]) {
          const bx = cx + (px * sgn * ll) + Math.sin(a) * ll * 0.6, by = cy + (py * sgn * ll) + Math.cos(a) * ll * 0.6;
          Ly(leaf === "espiga" ? 1 : 0).line(cx, cy, bx, by, c, leaf === "espiga" ? 2 : 1.5, 100 + i);
        }
      }
    } else if (leaf === "ginkgo") {
      // hojas en abanico
      const k = len * 0.75;
      const cx = ax + Math.sin(a) * k, cy = ay + Math.cos(a) * k;
      Ly(0).line(ax, ay, cx, cy, stem, 1, 100 + i);
      const fan = [];
      fan.push([cx, cy]);
      for (let s = 0; s <= 8; s++) {
        const aa = a + lerp(-0.9, 0.9, s / 8);
        const r = 9 - (s === 4 && det >= 2 ? 3 : 0);
        fan.push([cx + Math.sin(aa) * r, cy + Math.cos(aa) * r]);
      }
      Ly(i % 2).poly(fan, (x, y) => mix(green[0], green[1], clamp(Math.hypot(x - cx, y - cy) / 9)), 100 + i);
    } else if (leaf === "diente") {
      // plumitas de diente de león / algodón: tallo y una bola de pelusa
      const k = len * 0.85;
      const cx = ax + Math.sin(a) * k, cy = ay + Math.cos(a) * k;
      Ly(0).line(ax, ay, cx, cy, stem, 1, 100 + i);
      for (let s = 0; s < 10; s++) {
        const aa = (s / 10) * TAU;
        Ly(1).line(cx, cy, cx + Math.cos(aa) * 4, cy + Math.sin(aa) * 4, (kk) => (kk > 0.3 ? mix(green[0], green[1], kk) : null), 1, 200 + i);
      }
    } else {
      // hoja normal (hiedra, cardo…)
      const pts = featherPts(ax, ay, a, len, d.leafW ?? 8, "leaf");
      Ly(i % 2).poly(pts, (x, y) => {
        const along = clamp(((x - ax) * dx + (y - ay) * dy) / (len + 1));
        const across = (x - ax) * px + (y - ay) * py;
        let c = mix(green[0], green[1], along);
        if (det >= 2 && Math.abs(across) < 0.6) c = shade(c, -0.25); // nervio
        if (det >= 3 && Math.floor(along * 10) % 2 === 0 && Math.abs(across) > 1 && Math.abs(across) < 1.8) c = shade(c, -0.15);
        return c;
      }, 100 + i);
    }
  }
}

function hueso(ctx) {
  const { L, d, P, det } = ctx;
  const arm = armCurve(d);
  const bone = col(d.bone ?? P.light);
  const n = d.count ?? 10;
  // plumas fantasma (solo contorno) detrás
  if (det >= 2) {
    for (let i = n - 1; i >= 0; i--) {
      const t = i / (n - 1);
      const [ax, ay] = at(arm, lerp(0.03, 0.97, t));
      const [ang, Lf] = featherDir(t, d);
      const pts = featherPts(ax, ay, ang, Lf, 5, "point");
      L[0].poly(pts, (x, y) => mix(col(P.dark), col(P.mid), hash2(x >> 1, y >> 1, i) * 0.4), 100 + i);
    }
  }
  // huesos: brazo grueso con nudos, y una "pluma de hueso" por dedo
  L[1].path(arm, bone, 3, 999);
  for (const t of [0, 0.32, 0.62]) disc(L[1], ...at(arm, t), 2.2, () => shade(bone, 0.1), 998);
  for (let i = 0; i < n; i += det === 1 ? 2 : 1) {
    const t = i / (n - 1);
    const [ax, ay] = at(arm, lerp(0.03, 0.97, t));
    const [ang, Lf] = featherDir(t, d);
    const ex = ax + Math.sin(ang) * Lf * 0.92, ey = ay + Math.cos(ang) * Lf * 0.92;
    L[1].line(ax, ay, ex, ey, (k) => mix(bone, shade(bone, -0.35), k), 1.2, 900 + i);
    disc(L[1], ex, ey, 1, () => shade(bone, -0.2), 900 + i);
  }
  if (d.charm) charm(L[2], d.charm, col(d.charmColor ?? P.light), ctx);
}

/** Dijes que cuelgan del ala (Relicario de plata). */
function charm(cv, kind, c, ctx) {
  const x0 = 26, y0 = 34, Z = 2;
  const swing = Math.round(Math.sin(ctx.ph * TAU) * 1.2);
  const dk = shade(c, -0.4), lt = shade(c, 0.35);
  // cadenita desde el brazo
  for (let y = 4; y < y0; y += 2) cv.set(x0 + Math.round(((y - 4) / (y0 - 4)) * swing), y, y % 4 ? dk : c, 70);
  const X = x0 + swing;
  const S = {
    llave: ["..ccc..", ".c...c.", ".c...c.", "..ccc..", "...c...", "...c...", "...cc..", "...c...", "...cc.."],
    campana: ["...c...", "..ccc..", ".clccc.", ".clccc.", ".clccc.", "ccccccc", "...d..."],
    reloj: ["..ccc..", ".cllld.", "clldlld", "clldddc", "cllllld", ".cllld.", "..ccc.."],
    brujula: ["...c...", "..cdc..", ".cclcc.", "cllcllc", ".ccdcc.", "..cdc..", "...c..."],
    espejo: ["..ccc..", ".cllld.", ".clllc.", ".clldc.", "..ccc..", "...c...", "...c...", "..ccc.."],
    caliz: ["ccccccc", ".clllc.", "..cld..", "...c...", "...c...", "..ccc..", ".ccccc."],
    vela: ["...l...", "..lll..", "...d...", "..ccc..", "..clc..", "..clc..", "..clc..", ".ccccc."],
    corona: ["c..c..c", "cc.c.cc", "ccccccc", "clclclc", "ccccccc"],
    libro: ["ccccccc", "clllllc", "cllclld", "clllllc", "cllclld", "ccccccc"],
    arena: ["ccccccc", ".clllc.", "..cld..", "...l...", "..cdc..", ".cdddc.", "ccccccc"],
    cadena: ["..ccc..", ".c...c.", "..ccc..", ".c...c.", "..ccc..", ".c...c.", "..ccc.."],
  }[kind];
  if (!S) return;
  S.forEach((row, yy) =>
    [...row].forEach((ch, xx) => {
      if (ch === ".") return;
      for (let zy = 0; zy < Z; zy++) for (let zx = 0; zx < Z; zx++) cv.set(X - 3 * Z + xx * Z + zx, y0 + yy * Z + zy, ch === "c" ? c : ch === "l" ? lt : dk, 71);
    }),
  );
}

function glitch(ctx) {
  const { L, d, P, det, f } = ctx;
  const tmp = [new Canvas(W, H), new Canvas(W, H), new Canvas(W, H)];
  plumas({ ...ctx, L: tmp, d: { ...d, tip: "point" }, det: 2 });
  const r = rng(1000 + f * 31 + (d.seed ?? 0));
  const shifts = new Map();
  for (let k = 0; k < (det === 3 ? 5 : 3); k++) shifts.set(Math.floor(r() * H / 2) * 2, Math.floor((r() - 0.5) * 8));
  const B = det === 1 ? 3 : 2;
  for (let li = 0; li < 2; li++)
    for (let y = 0; y < H; y += B)
      for (let x = 0; x < W; x += B) {
        const sx = x - (shifts.get(y) ?? shifts.get(y - 1) ?? 0);
        const c = tmp[li].get(clamp(sx, 0, W - 1), y);
        if (!c || !c[3]) continue;
        let cc = c;
        if (Math.floor(y / B) % 3 === 0) cc = shade(cc, -0.25); // líneas de barrido
        for (let yy = 0; yy < B; yy++) for (let xx = 0; xx < B; xx++) L[li].set(x + xx, y + yy, cc, li * 100 + (x >> 3));
      }
  // separación de colores en el borde y bloques sueltos
  const ac = col(d.glitch ?? P.accent);
  const mask = union([L[0], L[1]]);
  for (let y = 0; y < H; y++)
    for (let x = 0; x < W; x++) if (mask(x, y) && !mask(x + 1, y) && (y + f) % 3 !== 0) L[2].set(x + 1, y, ac, 80);
  for (let k = 0; k < (det === 3 ? 14 : 7); k++) {
    const x = Math.floor(r() * W), y = Math.floor(r() * H);
    if (!nearMask(mask, x, y, 4)) continue;
    for (let yy = 0; yy < 2; yy++) for (let xx = 0; xx < 2; xx++) L[2].set(x + xx, y + yy, r() > 0.5 ? ac : col(P.light), 81);
  }
}

/** Silueta de ala de plumas (para rellenarla con humo o fuego): máscara, distancia al borde y piezas. */
function silhouette(ctx, extra = {}) {
  const tmp = [new Canvas(W, H), new Canvas(W, H), new Canvas(W, H)];
  plumas({ ...ctx, L: tmp, d: { ...ctx.d, tip: "point", ...extra }, det: 2, fx: {} });
  const all = new Canvas(W, H);
  for (const cv of tmp) for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (cv.alpha(x, y)) all.set(x, y, cv.get(x, y), cv.tag[y * W + x]);
  return { tmp, all, mask: (x, y) => all.alpha(x, y), dist: all.distanceToEdge() };
}

/** ¿Este pixel es el borde entre dos plumas? */
function seam(cv, x, y) {
  const t = cv.tag[y * W + x];
  for (const [dx, dy] of [[1, 0], [0, 1]]) if (cv.alpha(x + dx, y + dy) && cv.tag[(y + dy) * W + x + dx] !== t) return true;
  return false;
}

function humo(ctx) {
  const { L, d, P, det, ph } = ctx;
  // ala de plumas hecha de humo: degradado suave, vetas largas que fluyen hacia arriba,
  // las puntas se deshacen y salen jirones por encima
  const { tmp, mask, dist } = silhouette(ctx, { count: det === 3 ? 12 : 10 });
  const c0 = col(d.smoke?.[0] ?? P.mid), c1 = col(d.smoke?.[1] ?? P.light), c2 = col(d.smoke?.[2] ?? shade(col(P.light), 0.3));
  const flow = (x, y) => noise(x / 4 + Math.sin(y / 6) * 0.8, y / 11 + ph * 2, 11) * 0.65 + noise(x / 2.5, y / 5 + ph * 4, 12) * 0.35;
  for (let y = 0; y < H; y++)
    for (let x = 0; x < W; x++) {
      const n = flow(x, y);
      if (!mask(x, y)) {
        // jirones que suben desde el borde de arriba del ala
        for (let k = 1; k <= 6; k++)
          if (mask(x, y + k)) {
            if (n > 0.45 + k * 0.07) L[2].set(x, y, mix(c1, c2, 0.5), 3);
            break;
          }
        continue;
      }
      const e = dist(x, y);
      const tipZone = y > ROOT[1] + 4;
      if (tipZone && e < 2.5 && n < 0.5) continue; // las puntas se deshacen
      const li = tmp[0].alpha(x, y) && !tmp[1].alpha(x, y) ? 0 : 1;
      let c = mix(c0, c1, clamp(0.25 + (n - 0.5) * 1.1 + (li ? 0.25 : 0)));
      if (det >= 2 && seam(li ? tmp[1] : tmp[0], x, y)) c = shade(c, -0.18);
      if (n > 0.62) c = mix(c, c2, clamp((n - 0.62) * 3.5));
      L[li].set(x, y, c, li + 1);
      if (det >= 3 && n > 0.7 && hash2(x, y, 4) > 0.6) L[2].set(x, y, c2, 4);
    }
  if (det >= 2 && d.eyesGlow) {
    for (const [x, y] of [[20, 20], [24, 20]]) {
      L[2].set(x, y, col(d.eyesGlow), 5);
      L[2].set(x, y + 1, shade(col(d.eyesGlow), -0.3), 5);
    }
  }
}

function llamas(ctx) {
  const { L, d, P, det, ph } = ctx;
  // ala de fuego: la silueta de plumas arde (más caliente por dentro) y suelta lenguas hacia arriba
  const { tmp, mask, dist } = silhouette(ctx, { count: det === 1 ? 9 : 12 });
  const fire = (d.fire ?? [P.accent, P.light]).map(col);
  const core = col(d.core ?? "#ffffff");
  const deep = shade(fire[0], -0.45);
  const pal = [deep, fire[0], fire[1], core];
  const flick = (x, y) => noise(x / 3 + Math.sin(y / 5 + ph * TAU) * 0.6, y / 7 + ph * 3, 21) * 0.7 + noise(x / 1.8, y / 3.5 + ph * 6, 22) * 0.3;
  for (let y = 0; y < H; y++)
    for (let x = 0; x < W; x++) {
      const n = flick(x, y);
      if (!mask(x, y)) {
        for (let k = 1; k <= 9; k++)
          if (mask(x, y + k)) {
            const h = n * 10 - k * 1.05;
            if (h > 2.6) L[2].set(x, y, ramp(pal, clamp(0.25 + h / 14)), 3);
            break;
          }
        continue;
      }
      const e = dist(x, y);
      if (y > ROOT[1] && e < 2 && n < 0.38) continue; // las puntas titilan
      const li = tmp[0].alpha(x, y) && !tmp[1].alpha(x, y) ? 0 : 1;
      let c = ramp(pal, clamp(0.12 + (e / 6) * 0.55 + (n - 0.4) * 0.9));
      if (det >= 2 && seam(li ? tmp[1] : tmp[0], x, y)) c = mix(c, deep, 0.3);
      L[li].set(x, y, c, li + 1);
    }
  if (det >= 2) L[2].path(armCurve(d), (t) => mix(core, fire[1], t), 1, 999);
}

const FAMILIES = { plumas, petalos, membrana, insecto, cristal, abanico, aleta, humo, hojas, hueso, glitch, llamas };

// ---------- Utilidades ----------

function disc(cv, cx, cy, r, colorFn, tag) {
  for (let y = Math.floor(cy - r); y <= Math.ceil(cy + r); y++)
    for (let x = Math.floor(cx - r); x <= Math.ceil(cx + r); x++) {
      const dd = Math.hypot(x - cx, y - cy);
      if (dd <= r) cv.set(x, y, colorFn(dd), tag);
    }
}

/** ¿Hay pixel en alguna de estas capas? */
function union(layers) {
  const m = new Uint8Array(W * H);
  for (const ly of layers) for (let i = 0; i < W * H; i++) if (ly.data[i * 4 + 3]) m[i] = 1;
  return (x, y) => x >= 0 && y >= 0 && x < W && y < H && m[y * W + x] === 1;
}

function nearMask(mask, x, y, r) {
  for (let dy = -r; dy <= r; dy++) for (let dx = -r; dx <= r; dx++) if (mask(x + dx, y + dy)) return true;
  return false;
}

function clipTo(cv, layers) {
  const m = union(layers);
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (cv.alpha(x, y) && !m(x, y)) cv.clear(x, y);
}

// ---------- Partículas y efectos (capa 2) ----------

function particles(ctx) {
  const { L, d, P, ph } = ctx;
  const G = L[3];
  const p = d.part;
  if (!p) return;
  const mask = union([L[0], L[1]]);
  const c = col(p.color ?? P.accent);
  const c2 = shade(c, 0.4);
  const n = p.n ?? 14;
  const r = rng(77 + (d.seed ?? 0));
  for (let i = 0; i < n; i++) {
    const bx = r() * W, by = r() * H, off = r(), sp = 0.6 + r() * 0.8;
    let x = bx, y = by, on = true, big = false;
    const u = (ph * sp + off) % 1;
    switch (p.type) {
      case "brasa": // suben
        y = H - ((H + 10) * u + (H - by)) % (H + 10);
        x = bx + Math.sin(u * TAU * 2 + i) * 2;
        big = i % 4 === 0;
        break;
      case "petalo":
      case "hoja":
      case "nieve": // caen meciéndose
        y = ((by + u * (H + 10)) % (H + 10)) - 5;
        x = bx + Math.sin(u * TAU * 1.5 + i) * 3;
        big = p.type !== "nieve" || i % 3 === 0;
        break;
      case "luciernaga": // vagan y parpadean
        x = bx + Math.sin(u * TAU + i) * 4;
        y = by + Math.cos(u * TAU * 0.7 + i) * 3;
        on = Math.sin(ph * TAU * 2 + i * 1.9) > -0.2;
        big = on && Math.sin(ph * TAU * 2 + i * 1.9) > 0.6;
        break;
      case "burbuja":
        y = H - ((u * (H + 8) + (H - by)) % (H + 8));
        x = bx + Math.sin(u * TAU * 2) * 1.5;
        big = true;
        break;
      case "pixel":
        on = hash2(i, Math.floor(ph * 8), 5) > 0.4;
        big = i % 2 === 0;
        break;
      default: // chispa / estrella: fijas, titilan
        on = Math.sin((ph + off) * TAU * (p.type === "estrella" ? 1 : 2)) > 0.1;
        big = Math.sin((ph + off) * TAU * 2) > 0.75;
    }
    x = Math.round(x);
    y = Math.round(y);
    if (!on || !nearMask(mask, x, y, p.spread ?? 5)) continue;
    const tag = 300 + i;
    if (p.type === "petalo" || p.type === "hoja") {
      G.set(x, y, c, tag);
      G.set(x + 1, y, c2, tag);
      if (big) G.set(x, y + 1, shade(c, -0.2), tag);
    } else if (p.type === "burbuja") {
      for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0]]) G.set(x + dx, y + dy, c, tag);
      G.set(x, y, c2, tag);
    } else if (big && p.type !== "pixel") {
      // estrellita en cruz
      G.set(x, y, rgb("#ffffff"), tag);
      for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0]]) G.set(x + dx, y + dy, c, tag);
    } else if (p.type === "pixel") {
      G.set(x, y, c, tag);
      if (big) G.set(x + 1, y, c, tag), G.set(x, y + 1, c, tag), G.set(x + 1, y + 1, c, tag);
    } else G.set(x, y, big ? rgb("#ffffff") : c, tag);
  }
}

/** Efectos sobre los pixels de las capas (brillos, reflejos, estrellas…). */
function surfaceFx(ctx) {
  const { L, d, P, ph, F } = ctx;
  const fx = ctx.fx;
  for (let li = 0; li < 3; li++) {
    const cv = L[li];
    const dist = fx.edgeGlow ? cv.distanceToEdge() : null;
    for (let y = 0; y < H; y++)
      for (let x = 0; x < W; x++) {
        if (!cv.alpha(x, y)) continue;
        let c = cv.get(x, y);
        if (fx.shimmer && li < 2) {
          const band = ((x + y * 0.7) / (W * 1.6) - ph + 3) % 1;
          c = mix(c, col(fx.shimmer), Math.max(0, 1 - Math.abs(band - 0.5) * 8) * 0.55);
        }
        if (fx.nebula && li === 0) {
          const n = noise(x / 7 + ph * 2, y / 7, 3) * 0.6 + noise(x / 3, y / 3 - ph * 2, 4) * 0.4;
          c = mix(c, col(fx.nebula), clamp((n - 0.45) * 1.8) * 0.7);
        }
        if (fx.stars && li === 0 && hash2(x, y, 13) > 0.94) {
          const tw = F > 1 ? 0.5 + 0.5 * Math.sin((ph + hash2(x, y, 2) * 7) * TAU) : 1;
          c = mix(c, col(fx.stars), 0.4 + 0.6 * tw);
        }
        if (fx.pulse && li === 1) c = mix(c, col(fx.pulse), (0.5 + 0.5 * Math.sin(ph * TAU)) * 0.35);
        if (dist && dist(x, y) < 1 && li < 2) c = mix(c, col(fx.edgeGlow), 0.55 + 0.25 * Math.sin(ph * TAU * 2));
        cv.set(x, y, c);
      }
  }
}

/** Estilo "negativo" de KASANE Umbral: relleno oscuro y líneas claras. */
function negativo(ctx) {
  const { L, P } = ctx;
  const ink = shade(col(ctx.d.ink ?? P.light), 0.35), fill = col(P.dark), fill2 = col(P.mid);
  for (let li = 0; li < 2; li++) {
    const cv = L[li];
    const dist = cv.distanceToEdge();
    const out = [];
    for (let y = 0; y < H; y++)
      for (let x = 0; x < W; x++) {
        if (!cv.alpha(x, y)) continue;
        const t = cv.tag[y * W + x];
        const e = dist(x, y);
        let border = e < 1;
        if (!border) for (const [dx, dy] of [[1, 0], [0, 1]]) {
          const o = cv.tag[(y + dy) * W + x + dx];
          if (cv.alpha(x + dx, y + dy) && o !== t) border = true;
        }
        const lit = cv.get(x, y);
        const l = (lit[0] + lit[1] + lit[2]) / 765;
        out.push([x, y, border ? (li === 1 ? ink : shade(ink, -0.25)) : mix(fill, fill2, l * 0.6)]);
      }
    for (const [x, y, c] of out) cv.set(x, y, c);
  }
}

// ---------- Render completo ----------

/** Paleta de papeles a partir de la de la capa y los cambios del diseño. */
function roles(d) {
  const p = { ...d.palette, ...(d.colors ?? {}) };
  return p;
}

/**
 * Dibuja un diseño: devuelve { frames: [[Canvas ×3], …] }.
 * d: { family, det (1-3), palette, frames?, fx?, part?, negativo?, … }
 */
export function render(d) {
  const animated = !!(d.part || d.fx || ["llamas", "humo", "glitch", "aleta"].includes(d.family) || d.flames || d.ripple);
  const F = d.frames ?? (animated ? 8 : 1);
  const P = roles(d);
  const out = [];
  for (let f = 0; f < F; f++) {
    const L = [new Canvas(W, H), new Canvas(W, H), new Canvas(W, H), new Canvas(W, H)];
    const ctx = { L, d, P, f, F, ph: f / F, det: d.det ?? 2, fx: { ...(d.fx ?? {}), ripple: d.ripple } };
    FAMILIES[d.family](ctx);
    if (d.negativo) negativo(ctx);
    surfaceFx(ctx);
    L.slice(0, 3).forEach((cv, i) => cv.outline(d.negativo ? 0.1 : i === 2 ? 0.3 : 0.42, d.negativo ? 0 : 0.2));
    particles(ctx);
    out.push(L);
  }
  return out;
}

/** Une las capas en una sola imagen (vista desde atrás: la capa 2 encima). */
export function flatten(layers) {
  const cv = new Canvas(W, H);
  for (const ly of layers)
    for (let y = 0; y < H; y++)
      for (let x = 0; x < W; x++) {
        const c = ly.get(x, y);
        if (c[3]) cv.set(x, y, c);
      }
  return cv;
}
