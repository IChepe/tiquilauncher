// Exclusivos del staff de TiquiLauncher. Arte propio. Los entrega TiquiBot con /staff (ver src/staff.js).
// Cabeza: x[-4,4] y[0,8] z[-4,4] (ver motor.mjs). glow = brilla en la oscuridad.
import { Hat, hex, mix } from "./motor.mjs";

const G = { glow: true };
/** Plástico pulido: color parejo, un poco más claro arriba, casi sin ruido. */
const liso = (c, k = 1) => (s, u, v, w, h, f, r) => [...hex(c).map((x) => Math.max(0, Math.min(255, Math.round(x * k * (1 - (v / Math.max(1, h)) * 0.05 + (r() - 0.5) * 0.02))))), 255];
const NEGRO = liso("#23252e"), GRIS = liso("#3a3d4a"), NARANJA = liso("#ff6a1f"), PLATA = liso("#dfe5ee");

/** Sin la cara de abajo, que nunca se ve en las capas apiladas. */
const sinBase = (m) => ({ front: m, back: m, left: m, right: m, top: m });

/** Caja con las esquinas redondeadas (cuatro cajas en cruz). */
const redonda = (h, y, W, H, D, mat, opt) => [[1, 0.56], [0.93, 0.78], [0.8, 0.92], [0.6, 1]].forEach(([a, b], i) => h.box(0, y, 0, W * a, H - i * 0.02, D * b, mat, opt));

const Y0 = 7, ALTO = 6.1, RX = 5.7, RZ = 6.1;
/** Medio ancho y medio fondo de la cúpula a una altura. */
const corte = (y) => { const k = Math.sqrt(Math.max(0, 1 - ((y - Y0) / ALTO) ** 2.3)); return [RX * k, RZ * k]; };

const casco = (h) => {
  // Cúpula: capas finas que siguen una curva, más claras hacia arriba
  const N = 9, paso = (ALTO - 0.25) / N;
  for (let i = 0; i < N; i++) {
    const y = Y0 + i * paso, [x, z] = corte(y + paso * 0.45), t = i / (N - 1);
    const am = liso(mix("#f2a50a", "#ffd84a", t).reduce((s, v) => s + v.toString(16).padStart(2, "0"), "#")), ne = liso(mix("#ffb71c", "#ffe887", t).reduce((s, v) => s + v.toString(16).padStart(2, "0"), "#"));
    redonda(h, y, x * 2, paso + 0.02, z * 2, sinBase(am));
    // Nervios: uno ancho al centro y dos a los lados
    h.box(0, y, 0, 2, paso + 0.42, z * 2 + 0.7, sinBase(ne));
    if (x > 3.6) h.both((s) => h.box(2.75 * s, y, 0, 0.9, paso + 0.3, 2 * z * Math.sqrt(1 - (2.75 / x) ** 2) + 0.9, sinBase(ne)));
  }
  // Ala fina con filo negro y visera que baja
  const ala = liso("#ffb71c"), borde = liso("#e2930a");
  h.at({ pos: [0, 0, 0.1] }, () => { redonda(h, 6.5, 12.3, 0.55, 13, ala); redonda(h, 6.2, 11.9, 0.35, 12.6, borde); });
  h.at({ pos: [0, 6.75, 6.1], r: [13, 0, 0] }, () => h.box(0, -0.3, 0.7, 10, 0.55, 1.6, ala).box(0, -0.3, 1.6, 9, 0.55, 1.6, ala).box(0, -0.3, 2.3, 7.2, 0.55, 1.5, ala).box(0, -0.55, 1.4, 8.6, 0.3, 2.2, borde));
  // Correa de la lámpara, con una línea reflectante
  const [cx, cz] = corte(8.4);
  redonda(h, 7.7, cx * 2 + 0.75, 1.3, cz * 2 + 1, NEGRO);
  redonda(h, 8.15, cx * 2 + 0.95, 0.4, cz * 2 + 1.2, PLATA, G);
  // Lámpara
  h.at({ pos: [0, 8.4, cz + 0.7] }, () => {
    h.box(0, -1.35, 0, 4, 2.7, 1, NEGRO).box(0, -1.75, 0, 3, 3.5, 1, NEGRO).box(0, -1.35, 0.7, 3, 2.7, 0.9, NARANJA).box(0, -1.05, 0.9, 2.4, 2.1, 0.9, GRIS);
    const luz = (s, u, v, w, H, f) => [...mix("#ffe89a", "#ffffff", 0.55 + 0.45 * Math.sin((f / 4) * Math.PI * 2)), 255];
    h.box(0, -0.85, 1.1, 1.9, 1.7, 0.8, luz, G);
  });
  // Orejeras de protección
  h.both((s) => {
    h.box(5.5 * s, 4.6, 0, 0.6, 3, 1.3, GRIS).box(5.75 * s, 6.2, 0, 1, 1.3, 1.9, NEGRO);
    h.box(4.75 * s, 1.5, 0, 0.9, 4.2, 3.6, NEGRO).box(4.75 * s, 1.9, 0, 0.9, 3.4, 4.4, NEGRO);
    h.box(5.6 * s, 1.7, 0, 1.2, 3.8, 3.4, NARANJA).box(5.6 * s, 2.1, 0, 1.2, 3, 4, NARANJA).box(6.2 * s, 2.3, 0, 0.7, 2.6, 2.6, NEGRO).box(6.45 * s, 2.95, 0, 0.4, 1.3, 1.3, PLATA);
  });
};

export const STAFF = [{ id: "x_casco_staff", name: "Casco del Staff", nameEn: "Staff hard hat", collection: "Staff", frames: 4, frameMs: 360, make: casco }].map(({ make, ...info }) => {
  const h = new Hat(info.id, info.frames);
  make(h);
  return { ...info, model: h.bake() };
});
