// Los 50 sombreros de la Navidad Update. Arte propio de TiquiLauncher.
// Cabeza: x[-4,4] y[0,8] z[-4,4] (ver motor.mjs). glow = brilla en la oscuridad.
import { Hat, art, bands, bulb, candy, flame, flat, fur, gold, hex, ice, knit, mix, pine, speck, wood } from "./motor.mjs";

const RED = "#c8202b", GREEN = "#1f7a3c", WHITE = "#f4f6fb", BROWN = "#6b4226", DARK = "#1b1d24";
const LIGHTS = ["#ff3b3b", "#ffd23b", "#39d353", "#3b9dff", "#ff6ad5"];
const G = { glow: true };

// ---------- Piezas que se repiten ----------
const pom = (mat = fur(), s = 3.2) => (h) => {
  h.box(0, -0.4, 0, s, s, s, mat).box(0, 0.1, 0, s + 0.8, s - 1, s - 1, mat).box(0, 0.1, 0, s - 1, s - 1, s + 0.8, mat).box(0, -0.8, 0, s - 1, s + 0.8, s - 1, mat);
};
const brim = (h, mat = fur(), y = 5.8, hh = 2.8) => h.box(0, y, 0, 11, hh, 11, mat).box(0, y + 0.4, 0, 11.6, hh - 0.8, 10, mat).box(0, y + 0.4, 0, 10, hh - 0.8, 11.6, mat);
const DROOP = [[9.6, 3], [8.2, 2.6, -14, -4], [6.6, 2.6, -24, -4], [5, 2.6, -30], [3.4, 2.4, -34], [2.2, 1.6, -20]];
const santa = (h, mat, trim = fur(), tip = pom(trim)) => {
  brim(h, trim);
  h.droop(8.2, DROOP, mat, tip);
};
const antler = (h, mat, { t = 1.1, o } = {}) =>
  h.both((s) => {
    h.path([[2.4 * s, 7.8, 0], [3.6 * s, 10.2, -0.4], [6.2 * s, 12, -0.6], [7.4 * s, 14.6, -0.4], [7 * s, 17, 0]], t * 1.25, t * 0.75, mat, o);
    h.path([[4 * s, 10.6, -0.4], [3.2 * s, 13, 0.6], [3.4 * s, 14.8, 0.8]], t, t * 0.7, mat, o);
    h.path([[6 * s, 11.9, -0.6], [8.6 * s, 12.2, 0.4], [10 * s, 13.8, 0.6]], t, t * 0.7, mat, o);
    h.path([[7.3 * s, 14.3, -0.4], [5.6 * s, 15.6, 0], [5.4 * s, 17, 0]], t * 0.9, t * 0.65, mat, o);
  });
const ears = (h, c, inner, y = 6.6) =>
  h.both((s) => h.at({ pos: [4.4 * s, y, 0], r: [0, 0, -62 * s] }, () => h.box(0, 0, 0, 2.6, 4, 1.2, flat(c)).box(0, 0.6, 0.5, 1.4, 2.6, 0.6, flat(inner))));
const holly = (h, x, y, z, { r = [0, 0, 0], s = 1 } = {}) =>
  h.at({ pos: [x, y, z], r, s }, () => {
    h.both((k) => h.at({ r: [0, 0, 62 * k] }, () => h.box(0, 0.6, 0, 1.8, 3.2, 0.5, flat("#1c8a42")).box(0, 1.2, 0, 2.6, 0.8, 0.5, flat("#17713a")).box(0, 2.4, 0, 2.4, 0.7, 0.5, flat("#17713a"))));
    h.box(-0.6, -0.4, 0.3, 1.1, 1.1, 1.1, flat("#e3262f")).box(0.6, -0.2, 0.3, 1.1, 1.1, 1.1, flat("#c8202b")).box(0, 0.6, 0.3, 1.1, 1.1, 1.1, flat("#ff4a4a"));
  });
const star = (h, mat, s = 1, o = G) =>
  h.at({ s }, () => {
    h.box(0, -1.2, 0, 2.4, 2.4, 1.2, mat, o);
    for (let i = 0; i < 5; i++) h.at({ r: [0, 0, i * 72] }, () => h.box(0, 0.8, 0, 1.6, 1.3, 1, mat, o).box(0, 2, 0, 0.8, 1.1, 0.8, mat, o));
  });
const flake = (h, mat, s = 1, o = G) =>
  h.at({ s }, () => {
    for (let i = 0; i < 3; i++)
      h.at({ r: [0, 0, i * 60] }, () => {
        h.box(0, -2.5, 0, 0.6, 5, 0.6, mat, o);
        h.both((k) => h.box(0, 1.4 * k - 0.25, 0, 1.7, 0.5, 0.55, mat, o));
      });
  });
const bell = (h, x, y, z, s = 1) =>
  h.at({ pos: [x, y, z], s }, () => h.box(0, -1, 0, 1.4, 1, 1.4, gold()).box(0, -2.4, 0, 2.2, 1.4, 2.2, gold()).box(0, -2.9, 0, 2.9, 0.6, 2.9, gold("#ffd45a")).box(0, -3.4, 0, 0.9, 0.6, 0.9, flat("#7a4d12")));
const bow = (h, c, s = 1, knot = c) =>
  h.at({ s }, () => {
    const m = flat(c, 0.04, 0.2), d = flat(mix(c, "#000000", 0.25));
    h.both((k) => {
      h.at({ r: [0, 0, 14 * k] }, () => h.box(2.6 * k, -1.4, 0, 3.4, 3.2, 1.8, m).box(4.4 * k, -1.9, 0, 1, 4.2, 2, m).box(2.4 * k, -0.5, 0.3, 1.8, 1.3, 1.5, d));
      h.at({ r: [0, 0, 24 * k] }, () => h.box(1 * k, -4.4, 0, 1.6, 3.6, 0.8, m));
    });
    h.box(0, -1.1, 0.1, 2, 2.4, 2.3, flat(knot));
  });
/** Cable con bombillos que cuelgan alrededor de la cabeza. */
const wire = (h, y, r, n, { big = 1, c = LIGHTS } = {}) => {
  h.square(r, n, (x, z, i, ry) =>
    h.at({ pos: [x, y - (i % 2) * 0.5, z], r: [0, ry, 0] }, () => {
      h.box(0, 0.4, 0, (r * 8) / n + 0.3, 0.5, 0.5, flat("#164a2a"), { r: [0, 0, i % 2 ? 9 : -9] });
      h.box(0, -0.2, 0, 0.8 * big, 0.7, 0.8 * big, flat("#20242c"));
      h.box(0, -1.7 * big, 0, 1.1 * big, 1.6 * big, 1.1 * big, bulb(c[i % c.length], i), G);
    }));
};
const candle = (h, x, y, z, i = 0, tall = 3.2) =>
  h.at({ pos: [x, y, z] }, () => h.box(0, 0, 0, 1.3, tall, 1.3, flat("#fbf3dc")).box(0, tall, 0, 0.3, 0.5, 0.3, flat(DARK)).box(0, tall + 0.3, 0, 0.9, 1.3, 0.9, flame(i), G).box(0, tall + 1.4, 0, 0.5, 0.7, 0.5, flame(i + 1), G));
const gift = (h, y, w, hh, paper, ribbon) => {
  const p = typeof paper === "function" ? paper : flat(paper);
  h.box(0, y, 0, w, hh, w, p).box(0, y + hh, 0, w + 0.9, 1.7, w + 0.9, p);
  h.box(0, y - 0.02, 0, 1.8, hh + 1.9, w + 1.2, flat(ribbon)).box(0, y - 0.02, 0, w + 1.2, hh + 1.9, 1.8, flat(ribbon));
};
/** Funda tejida: cubre la cabeza por arriba. */
const beanie = (h, mat, { y = 5.4, fold = mat, top = true } = {}) => {
  h.box(0, y, 0, 10.4, 2.6, 10.4, fold).box(0, y + 2.6, 0, 9.8, 1.6, 9.8, mat);
  if (top) h.box(0, y + 4.2, 0, 8.4, 1.4, 8.4, mat).box(0, y + 5.6, 0, 5.6, 0.9, 5.6, mat);
};
/** Capucha de animal: caja abierta en la cara. */
const hood = (h, mat, low = 1) => {
  h.box(0, 8.55, 0, 10.2, 1.2, 10.2, mat).box(0, low, -4.95, 10.2, 7.6, 0.9, mat);
  h.both((s) => h.box(4.95 * s, low, -0.6, 0.9, 7.6, 8.6, mat));
  h.box(0, 6.9, 4.85, 10.2, 1.9, 0.9, mat);
};
const eyes = (h, x, y, z, s = 1.1, c = DARK) => h.both((k) => h.box(x * k, y, z, s, s, 0.4, flat(c, 0)).box(x * k + 0.25, y + s * 0.55, z + 0.1, s * 0.4, s * 0.4, 0.4, flat("#ffffff", 0)));
const miniSanta = (h, w, trim = fur()) => h.at({ s: w / 11 }, () => h.box(0, 0, 0, 11, 2.6, 11, trim).droop(2.2, DROOP, flat(RED), pom()));

// ---------- Catálogo ----------
const L = [];
const add = (collection, id, name, nameEn, frames, frameMs, make) => L.push({ id, name, nameEn, collection, frames, frameMs, make });

// ===== Gorros de Santa =====
let C = "Gorros de Santa";
add(C, "santa_clasico", "Gorro de Santa", "Santa hat", 1, 200, (h) => santa(h, flat(RED)));
add(C, "santa_hielo", "Santa del Polo", "North Pole Santa", 1, 200, (h) => {
  santa(h, ice("#6fb8ef"), fur("#ffffff"), (k) => k.at({ s: 1.1 }, () => flake(k, ice("#d9f4ff"), 0.9)));
  h.square(5.4, 16, (x, z, i) => h.box(x, 5.9 - [2.4, 1.3, 1.9, 1][i % 4], z, 0.8, [2.4, 1.3, 1.9, 1][i % 4], 0.8, ice("#c9efff"), G));
});
add(C, "santa_torre", "Santa altísimo", "Extra-tall Santa", 1, 200, (h) => {
  brim(h);
  h.anim("swing", { axis: "z", pos: [0, 8, 0], ms: 3200, amp: 5 }, () =>
    h.droop(8.2, [[9.4, 2.4], [8.2, 2.4, 3], [7, 2.4, -5], [5.8, 2.4, 6], [4.6, 2.4, -7], [3.4, 2.4, 8], [2.2, 2, -8]], [flat(RED), flat("#f1ece4")], pom()));
});
add(C, "santa_luces", "Santa con luces", "Santa hat with lights", 6, 350, (h) => {
  santa(h, flat("#a8141f"));
  wire(h, 8.1, 6.1, 16);
});
add(C, "santa_estrellado", "Santa de medianoche", "Midnight Santa", 4, 400, (h) => {
  const night = flat("#1c2456");
  santa(h, (s, u, v, w, hh, f, r) => {
    const k = r(), b = night(s, u, v, w, hh, f, r);
    return k < 0.09 ? [...hex(Math.floor(k * 1000) % 4 === f ? "#ffffff" : "#8fa2ff"), 255] : b;
  }, fur("#c9d2f7"), (k) => star(k, gold("#ffd84a"), 1.1));
});
add(C, "santa_escoces", "Santa escocés", "Tartan Santa", 1, 200, (h) => {
  const plaid = (s, u, v, w, hh, f, r) => [...mix(mix("#a51d28", "#134a2a", u % 4 === 1 ? 0.65 : 0), v % 4 === 1 ? "#134a2a" : "#a51d28", v % 4 === 1 ? 0.55 : 0.1).map((c, i) => (u % 8 === 5 || v % 8 === 6 ? hex("#e8c64a")[i] : c)), 255];
  santa(h, plaid, fur("#f3ead7"));
  holly(h, 2.6, 7.4, 6.1, { s: 1.1 });
});
add(C, "elfo", "Ayudante del taller", "Workshop helper", 1, 200, (h) => {
  const g = flat("#23934a"), r = flat("#d42b34");
  h.square(5.3, 12, (x, z, i, ry) => h.at({ pos: [x, 6.2, z], r: [0, ry, 0] }, () => h.box(0, 0, 0, 3.6, 2.2, 1, i % 2 ? r : g).box(0, -1, 0, 2, 1.2, 1, i % 2 ? r : g)));
  h.box(0, 6.6, 0, 10.4, 2.4, 10.4, g);
  h.droop(8.6, [[9, 2.6, 0, -4], [7.6, 2.6, 0, -10], [6, 2.6, 0, -18], [4.4, 2.6, 0, -26], [3, 2.6, 0, -34], [2, 2, 0, 50], [1.4, 1.6, 0, 60]], [g, g, r, g, r, g, g], (k) => bell(k, 0, 1.4, 0, 0.8));
  h.both((s) => h.at({ pos: [4.6 * s, 3.4, 0], r: [0, 0, -70 * s] }, () => h.box(0, 0, 0, 2.6, 2, 1, flat("#e9b48c")).box(0, 1.8, 0, 1.6, 1.6, 0.9, flat("#e9b48c")).box(0, 3.2, 0, 0.8, 1.2, 0.8, flat("#dda07a"))));
});

// ===== Renos =====
C = "Renos";
add(C, "astas_reno", "Astas de reno", "Reindeer antlers", 1, 200, (h) => {
  antler(h, wood("#7a4b2c"));
  ears(h, "#8a5835", "#e2b89a");
  h.band(7.2, 1, flat("#4b2c19"));
});
add(C, "rodolfo", "Nariz roja", "Red-nosed reindeer", 6, 180, (h) => {
  antler(h, wood("#8a5a34"));
  ears(h, "#9a653c", "#f0c6a6");
  h.band(7.2, 1, flat("#5b3720"));
  const nose = (s, u, v, w, hh, f) => [...mix("#d3101c", "#ff7a6b", [0, 0.25, 0.6, 1, 0.6, 0.25][f] * (u + v < 2 ? 1 : 0.6)), 255];
  h.box(0, 1.5, 5.2, 2.6, 2.6, 2, nose, G).box(0, 1.9, 5.2, 3.2, 1.8, 1.6, nose, G);
});
add(C, "astas_luces", "Astas con luces", "Antlers with lights", 6, 300, (h) => {
  antler(h, wood("#6e4427"));
  ears(h, "#80512f", "#e2b89a");
  h.band(7.2, 1, flat("#4b2c19"));
  let i = 0;
  h.both((s) => {
    for (const [x, y, z] of [[3.2, 9.4, 0.7], [5, 11.4, 0.4], [7.2, 13.4, 0.4], [7.3, 16.6, 0.8], [3.2, 13.6, 1.4], [9.2, 13, 1.2], [5.4, 16.4, 0.8]])
      h.box(x * s, y - 1.4, z, 1.2, 1.5, 1.2, bulb(LIGHTS[i % 5], i++), G);
    h.path([[2.6 * s, 8.6, 0.9], [5 * s, 10.4, 0.2], [6.6 * s, 13.2, 0.4], [7.6 * s, 16, 0.6]], 0.4, 0.4, flat("#164a2a"));
  });
});
add(C, "astas_escarcha", "Astas de escarcha", "Frost antlers", 4, 260, (h) => {
  const m = (s, u, v, w, hh, f, r) => [...mix("#3f9fdc", "#ffffff", (v + f) % 4 === 0 ? 0.75 : r() * 0.25), 255];
  antler(h, m, { o: G });
  h.square(4.9, 12, (x, z, i, ry) => h.box(x, 7.2, z, 1.6, [2.4, 1.5, 3][i % 3], 1.2, ice("#7cc8f2"), { r: [0, ry, 0] }));
});
add(C, "reno_dormilon", "Reno dormilón", "Sleepy reindeer", 1, 200, (h) => {
  const f = speck(flat("#8b5a36"), "#a87147", 0.15);
  beanie(h, f, { y: 5.6 });
  h.box(0, 7, 5.8, 5.6, 3, 2, flat("#c99a72")).box(0, 8.6, 7, 2, 1.4, 1, flat("#2a1a14"));
  h.both((s) => h.box(2.6 * s, 10.3, 4.9, 1.9, 0.5, 0.4, flat(DARK)).box(3.6 * s, 10.7, 4.8, 0.5, 0.5, 0.4, flat(DARK)));
  ears(h, "#8b5a36", "#e8c1a2", 9.6);
  h.at({ pos: [0, 3.6, 0], s: 0.86 }, () => antler(h, wood("#5a3821")));
});
add(C, "reno_peluche", "Peluche de reno", "Reindeer plushie", 1, 200, (h) => {
  const b = speck(flat("#a06a3e"), "#b77f50", 0.12);
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, -0.5, 6, 4.6, 5.4, b).box(0, 0.6, 2.4, 4, 3.2, 0.6, flat("#d9b08c"));
    h.both((s) => h.box(3.6 * s, 0.2, 2, 2, 2, 4.4, b).box(3.6 * s, 0.2, 4.3, 2, 2, 0.6, flat("#4b2c19")).box(3.4 * s, 2.2, 1.4, 1.6, 1.8, 2.6, b));
    h.box(0, 4, 0, 6.8, 5, 6, b).box(0, 4.6, 3.4, 4, 2.4, 1.6, flat("#d9b08c")).box(0, 6, 4.4, 1.6, 1.2, 0.8, flat("#c8202b"));
    eyes(h, 1.9, 7, 3.1, 1);
    h.box(0, 3.6, 0, 7.2, 1.2, 6.4, candy());
    h.at({ pos: [0, 4, 0], s: 0.6 }, () => antler(h, wood("#5a3821"), { t: 1.4 }));
  });
});

// ===== Animales de invierno =====
C = "Criaturas de invierno";
add(C, "muneco_nieve", "Muñeco de nieve", "Snowman", 1, 200, (h) => {
  const s = fur("#fbfdff");
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 8, 4.6, 8, s).box(0, 4.4, 0, 6, 3.4, 6, s).box(0, 7.6, 0, 5, 4, 5, s);
    h.box(0, 7, 0, 6, 1.2, 6, candy()).box(1.6, 4.4, 3.4, 1.4, 3, 0.8, candy());
    eyes(h, 1.2, 9.6, 2.4, 0.9);
    h.bar([0, 9.2, 2.4], [0, 9, 5], 0.9, flat("#f08a24"));
    for (const y of [1.4, 3, 5.4]) h.box(-0.4, y, y > 4 ? 3 : 4, 0.9, 0.9, 0.6, flat(DARK));
    h.both((k) => h.path([[3 * k, 5.4, 0], [5.4 * k, 7.4, 0], [6.8 * k, 9.4, 0.4]], 0.6, 0.5, wood(BROWN)).bar([5.4 * k, 7.4, 0], [7.2 * k, 7.6, 0.6], 0.5, wood(BROWN)));
    h.box(0, 11.4, 0, 7.4, 0.8, 7.4, flat(DARK)).box(0, 12, 0, 5, 3.6, 5, flat("#262a35")).box(0, 12.2, 0, 5.3, 1, 5.3, flat(RED));
  });
});
add(C, "pinguino", "Pingüino con bufanda", "Penguin with a scarf", 1, 200, (h) => {
  const b = flat("#242b3d");
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0.5, 0, 7, 9.4, 6, b).box(0, 9.6, 0, 5.8, 0.9, 5, b);
    h.box(0, 0.8, 2.9, 5, 5.2, 0.7, fur("#f4f6fb")).box(0, 6.8, 2.9, 5.4, 2.2, 0.7, fur("#f4f6fb"));
    eyes(h, 1.6, 7.6, 3.2, 1);
    h.box(0, 6.6, 4, 2, 1.1, 2, flat("#ffab2e")).box(0, 5.4, 0, 7.6, 1.4, 6.8, knit("#d42b34", "#fbf3dc")).box(2.2, 2.8, 3.6, 1.7, 3, 0.8, knit("#d42b34", "#fbf3dc"));
    h.both((s) => {
      h.box(1.7 * s, 0, 2, 2.4, 0.8, 3.6, flat("#ffab2e"));
      h.anim("swing", { axis: "z", pos: [3.4 * s, 5.4, 0], ms: 1400, amp: 14, phase: s > 0 ? 0 : 0.5 }, () => h.at({ pos: [3.5 * s, 5.6, 0], r: [0, 0, 22 * s] }, () => h.box(0.4 * s, -4.6, 0, 1, 4.8, 3.6, b)));
    });
  });
});
add(C, "oso_polar", "Capucha de oso polar", "Polar bear hood", 1, 200, (h) => {
  const w = fur("#eef2f8");
  hood(h, w);
  h.both((s) => h.box(3.6 * s, 9.2, 0.4, 3, 2.6, 1.6, w).box(3.6 * s, 9.6, 1.1, 1.6, 1.4, 0.6, flat("#b9c3d6")));
  h.box(0, 7.4, 5.9, 4, 2.2, 1.8, w).box(0, 8.6, 6.8, 1.8, 1.1, 0.6, flat(DARK));
  eyes(h, 2.8, 8.4, 5.2, 0.9);
  h.both((s) => h.box(4.6 * s, -2, 3.6, 2, 4, 1.8, w).box(4.6 * s, -2.2, 4.4, 1.4, 1.2, 0.6, flat("#8e9ab3")));
});
add(C, "yeti", "Yeti del Chirripó", "Chirripó yeti", 1, 200, (h) => {
  const w = speck(fur("#dbe8f8"), "#a9c4e6", 0.18);
  hood(h, w, 0);
  h.square(5.2, 16, (x, z, i, ry) => (ry === 0 ? 0 : h.box(x, -1.6 - (i % 3) * 0.5, z, 2, 2.4 + (i % 3) * 0.5, 1, w)));
  h.box(0, 9.6, 0, 8, 1.6, 8, w).box(0, 7.6, 5.4, 9, 1.4, 1, w);
  h.both((s) => h.path([[3.8 * s, 9.4, 1], [6 * s, 10.4, 1.2], [6.8 * s, 12.6, 1.4]], 1.8, 1, wood("#e8d9b8")).box(2.4 * s, 9, 5.3, 1.8, 1.4, 0.6, flat("#ffffff")).box(2.2 * s, 9.2, 5.6, 0.8, 0.9, 0.4, flat("#2b7fd4")));
  h.both((s) => h.box(1.8 * s, 6.3, 5.6, 0.9, 1.4, 0.7, flat("#fffbe9")));
});
add(C, "buho_nevado", "Búho nevado", "Snowy owl", 1, 200, (h) => {
  const w = speck(fur("#f6f8fc"), "#8a93a8", 0.14);
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0.4, 0, 6.4, 6, 5.4, w).box(0, 6, 0, 7, 4.6, 6, fur("#fbfcff")).box(0, 0, -2.8, 3.4, 1.2, 3, w);
    h.both((s) => {
      h.box(1.7 * s, 7.2, 3, 2.4, 2.4, 0.5, flat("#ffc933")).box(1.6 * s, 7.8, 3.3, 1.1, 1.2, 0.3, flat(DARK));
      h.box(3.4 * s, 0.8, -0.2, 1, 4.8, 4.6, w).box(2.4 * s, 10.4, 0.6, 1.4, 1, 1.4, fur()).box(1.4 * s, 0, 2.6, 1.6, 0.7, 1.4, flat("#5b5148"));
    });
    h.box(0, 6.8, 3.4, 1, 1.4, 0.9, flat("#3a3430"));
    h.at({ pos: [0, 10.2, 0], s: 0.9 }, () => miniSanta(h, 6));
  });
});
add(C, "gato_regalo", "Gatito en su regalo", "Kitten in a gift box", 1, 200, (h) => {
  const c = speck(flat("#e8913a"), "#c76f22", 0.22);
  h.at({ pos: [0, 8.5, 0] }, () => {
    const p = art(["........", "..w.....", "........", "......w.", "........"], { w: "#ffffff" }, flat("#2a7fd0"));
    h.box(0, 0, 0, 9, 4.6, 9, { all: p, top: flat("#173e68") }).box(0, 0, 0, 1.8, 4.65, 9.4, flat("#ffd23b")).box(0, 0, 0, 9.4, 4.65, 1.8, flat("#ffd23b"));
    h.at({ pos: [0, 4.4, -4.7], r: [-68, 0, 0] }, () => h.box(0, 0, 0, 9.8, 9.4, 1, p));
    h.anim("bob", { ms: 2600, amp: 0.7 }, () => {
      h.box(0, 3.6, 0, 5.6, 5.2, 5, c).box(0, 5, 2.7, 2.6, 1.7, 0.7, fur("#fff3e2")).box(0, 6.2, 3, 0.8, 0.6, 0.5, flat("#f08a9a"));
      eyes(h, 1.6, 6.6, 2.5, 1.1, "#22521f");
      h.both((s) => h.box(1.9 * s, 8.6, 0.4, 1.6, 1.6, 1, c).box(1.9 * s, 8.7, 0.8, 0.8, 0.9, 0.5, flat("#f6b6a6")));
    });
    h.both((s) => h.box(2.4 * s, 4, 4.2, 1.7, 1.5, 1.8, c));
  });
});

// ===== Luces y adornos =====
C = "Luces y adornos";
add(C, "arbol", "Arbolito de Navidad", "Christmas tree", 6, 320, (h) => {
  const p = pine();
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 2.4, 2, 2.4, wood(BROWN)).box(0, 0, 0, 5, 0.9, 5, flat(RED));
    [[9.4, 1.8], [7.8, 3.6], [8, 5.2], [6.2, 6.8], [6.2, 8.2], [4.2, 9.8], [2.4, 11.2]].forEach(([w, y]) => h.box(0, y, 0, w, 1.9, w, p));
    let i = 0;
    for (const [r, y, n] of [[4.7, 2.2, 8], [4, 5.6, 8], [3.1, 8.6, 4]]) h.square(r, n, (x, z) => h.box(x, y + (i % 2) * 0.5, z, 1.1, 1.1, 1.1, bulb(LIGHTS[i % 5], i++), G));
    h.at({ pos: [0, 14.6, 0] }, () => star(h, gold("#ffe04a"), 0.85));
  });
});
add(C, "regalo", "Regalo sorpresa", "Surprise gift", 1, 200, (h) => {
  const p = art(["......", ".w....", "......", "....w.", "......", "......"], { w: "#ffd9d9" }, flat("#d0202c"));
  gift(h, 8.55, 8.6, 6.4, p, "#f8e7b0");
  h.at({ pos: [0, 17.8, 0] }, () => bow(h, "#f3d27a", 0.8));
});
add(C, "lazo_rojo", "Lazo gigante", "Giant bow", 1, 200, (h) => {
  h.at({ pos: [0, 10.6, 0] }, () => bow(h, "#d0202c", 1.35, "#a5131f"));
  h.box(0, 8.55, 0, 2.4, 0.6, 9.6, flat("#d0202c")).both((s) => h.box(0, 5.4, 4.8 * s, 2.4, 3.6, 0.6, flat("#d0202c")));
});
add(C, "esfera", "Esfera brillante", "Shiny ornament", 1, 200, (h) => {
  const m = (s, u, v, w, hh, f, r) => (s !== "top" && s !== "bottom" && Math.abs(v - hh / 2 + 0.5) < 1.1 ? gold()(s, u, v, w, hh, f, r) : flat(u === 2 && v < 4 ? "#ff9ba0" : "#d11f33", 0.03, 0.25)(s, u, v, w, hh, f, r));
  h.anim("swing", { axis: "z", pos: [0, 8.5, 0], ms: 3000, amp: 4 }, () =>
    h.at({ pos: [0, 8.6, 0] }, () => {
      h.box(0, 1, 0, 9, 7, 9, m).box(0, 0, 0, 6.4, 9, 6.4, m).box(0, 1.8, 0, 10.2, 5.4, 6.6, m).box(0, 1.8, 0, 6.6, 5.4, 10.2, m);
      h.box(0, 9, 0, 3, 1.4, 3, gold()).box(0, 10.4, 0, 1.8, 0.5, 0.6, gold()).box(0, 12, 0, 1.8, 0.5, 0.6, gold()).both((s) => h.box(0.8 * s, 10.4, 0, 0.5, 2, 0.6, gold()));
    }));
});
add(C, "luces", "Lucecitas", "Christmas lights", 6, 300, (h) => wire(h, 6.6, 5, 16, { big: 1.15 }));
add(C, "corona_adviento", "Corona de Adviento", "Advent wreath", 4, 160, (h) => {
  h.circle(5.6, 18, (x, z, i, a) => h.box(x, 8, z, 2.4, 2.2 + (i % 2) * 0.5, 2.4, pine(), { r: [0, a, i * 20] }));
  h.circle(5.6, 4, (x, z, i) => candle(h, x, 10, z, i, 3.4), 0.5);
  h.circle(6.4, 8, (x, z, i) => h.box(x, 9.4, z, 1.1, 1.1, 1.1, flat("#e3262f")));
  h.at({ pos: [0, 8.6, 6.8] }, () => bow(h, "#d0202c", 0.6));
});
add(C, "globo_nieve", "Globo de nieve", "Snow globe", 1, 200, (h) => {
  const glass = (s, u, v, w, hh) => {
    const edge = u === 0 || v === 0 || u === w - 1 || v === hh - 1;
    return edge ? [215, 240, 255, 255] : u === 1 && v < 4 ? [255, 255, 255, 255] : [0, 0, 0, 0];
  };
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 9.4, 1.4, 9.4, wood("#7a2a22")).box(0, 1.4, 0, 8.4, 1, 8.4, gold()).box(0, 2.4, 0, 7.6, 0.9, 7.6, fur("#ffffff"));
    h.box(0, 2.4, 0, 8.6, 8.6, 8.6, glass);
    [[4, 3.3], [3, 4.7], [2, 6.1], [1, 7.4]].forEach(([w, y]) => h.box(0.6, y, 0, w, 1.6, w, pine()));
    h.box(-2.4, 3.3, 1.2, 1.7, 1.5, 1.7, fur()).box(-2.4, 4.7, 1.2, 1.2, 1.2, 1.2, fur());
    for (let j = 0; j < 3; j++)
      h.anim("spin", { ms: 5000 + j * 1700, phase: j / 3 }, () => {
        for (let i = 0; i < 6; i++) {
          const a = i * 1.05 + j, r = 1.8 + ((i * 7 + j * 3) % 5) * 0.4;
          h.box(Math.sin(a) * r, 4 + ((i * 5 + j * 2) % 11) * 0.55, Math.cos(a) * r, 0.5, 0.5, 0.5, flat("#ffffff", 0), G);
        }
      });
  });
});
add(C, "estrella_belen", "Estrella de Belén", "Star of Bethlehem", 4, 220, (h) => {
  const m = (s, u, v, w, hh, f, r) => [...mix("#ffd23b", "#ffffff", (u + v + f) % 4 === 0 ? 0.9 : 0.15), 255];
  h.anim("spin", { ms: 6000 }, () =>
    h.at({ pos: [0, 15.6, 0] }, () => {
      h.box(0, -1.5, 0, 3, 3, 3, m, G);
      for (const [r, l, w] of [[0, 4.4, 1.5], [180, 6, 1.5], [90, 3.6, 1.5], [-90, 3.6, 1.5], [45, 2.2, 1], [-45, 2.2, 1], [135, 2.2, 1], [-135, 2.2, 1]])
        h.at({ r: [0, 0, r] }, () => h.box(0, 1.2, 0, w, l * 0.6, w, m, G).box(0, 1.2 + l * 0.6, 0, w * 0.55, l * 0.4, w * 0.55, m, G));
      h.both((s) => h.box(0, -0.6, 2.2 * s, 1.2, 1.2, 2, m, G));
    }));
});

// ===== Coronas =====
C = "Coronas";
add(C, "corona_hielo", "Corona de hielo", "Ice crown", 1, 200, (h) => {
  h.band(6.8, 1.6, ice("#7cc8f2"));
  h.square(4.9, 16, (x, z, i, ry) => {
    const k = i % 4 === 1 || i % 4 === 2 ? 5 : 3;
    h.at({ pos: [x, 8.2, z], r: [0, ry, 0] }, () => h.box(0, 0, 0, 1.8, k, 1, ice("#6fc0ee")).box(0, k, 0, 0.9, 1.6, 0.7, ice("#b5e6ff"), G));
  });
  h.at({ pos: [0, 8.6, 5.5] }, () => flake(h, ice("#ffffff"), 0.7));
});
add(C, "halo_copos", "Halo de copos", "Snowflake halo", 1, 200, (h) =>
  h.anim("spin", { ms: 9000 }, () => h.circle(6.6, 6, (x, z, i, a) => h.at({ pos: [x, i % 2 ? 10.4 : 9, z], r: [0, a, i * 15] }, () => flake(h, ice(i % 2 ? "#bfe9ff" : "#ffffff"), i % 2 ? 0.75 : 1)))));
add(C, "halo_caramelo", "Halo de bastón", "Candy cane halo", 4, 200, (h) =>
  h.anim("bob", { ms: 3000, amp: 0.6 }, () => h.circle(5.2, 16, (x, z, i, a) => h.box(x, 11, z, 2.3, 1.3, 1.3, (s, u, v, w, hh, f) => [...hex((i * 2 + u + f) % 4 < 2 ? "#ff3040" : "#ffffff"), 255], { r: [0, a, 0], glow: true }))));
add(C, "corona_acebo", "Corona de acebo", "Holly crown", 1, 200, (h) => {
  h.band(6.6, 0.9, wood("#5a3b22"));
  h.square(5.3, 12, (x, z, i, ry) => h.at({ pos: [x, 6.9, z], r: [-8, ry, 0] }, () => {
    if (i % 3 === 1) holly(h, 0, 0.2, 0.4, { s: 0.95 });
    else h.box(0, 0, 0, 1.4, 2.8, 0.6, flat("#1c8a42"), { r: [0, 0, i % 2 ? 40 : -40] }).box(0, 0, 0.1, 1.2, 2.4, 0.6, flat("#2fa556"), { r: [0, 0, i % 2 ? -30 : 34] });
  }));
});
add(C, "santa_lucia", "Corona de Santa Lucía", "Saint Lucia crown", 4, 150, (h) => {
  h.band(7, 1.2, pine("#2c7a43"), { r: 4.9, t: 1.2 });
  h.square(4.9, 8, (x, z, i) => candle(h, x, 8, z, i, 4.2 - (i % 2)));
  h.square(5.7, 8, (x, z, i) => h.box(x, 7.2, z, 0.9, 0.9, 0.9, flat("#e3262f")));
});
add(C, "rey_mago", "Corona de Rey Mago", "Wise king's crown", 1, 200, (h) => {
  h.band(6.4, 2, gold(), { r: 4.8, t: 1 });
  h.box(0, 6.9, 0, 9.2, 2.6, 9.2, flat("#5b1d7a")).box(0, 9.4, 0, 7, 1.4, 7, flat("#6e2792"));
  h.square(4.9, 8, (x, z, i, ry) => h.at({ pos: [x, 8.2, z], r: [0, ry, 0] }, () => {
    h.box(0, 0, 0, 2.2, 2.2, 1, gold()).box(0, 2.2, 0, 1.2, 1.4, 0.9, gold());
    h.box(0, 3.4, 0, 1.2, 1.2, 1.2, flat(["#e3262f", "#2fa9ff", "#2fc46a"][i % 3]), G).box(0, -1.2, 0.5, 1.1, 1.1, 0.6, flat(["#2fa9ff", "#2fc46a", "#e3262f"][i % 3]), G);
  }));
});

// ===== Dulces =====
C = "Dulces";
add(C, "bastones", "Cuernos de bastón", "Candy cane horns", 1, 200, (h) => {
  h.band(7.2, 1, flat("#1f7a3c"));
  h.both((s) => {
    const c = candy("#e3262f", "#ffffff", 4), o = { density: 1.4 };
    h.path([[2.8 * s, 8, 0], [3 * s, 12, 0], [3.6 * s, 14.4, 0], [5.2 * s, 15.8, 0], [7 * s, 15.2, 0], [7.6 * s, 13.2, 0]], 1.7, 1.7, c, o);
    h.at({ pos: [2.9 * s, 9.4, 1] }, () => bow(h, "#1f9a4a", 0.42));
  });
});
const ginger = "#b9713a", icing = flat("#fff8ec", 0.02, 0);
add(C, "galleta", "Galleta de jengibre", "Gingerbread man", 1, 200, (h) =>
  h.anim("swing", { axis: "z", pos: [0, 8.5, 0], ms: 1800, amp: 6 }, () =>
    h.at({ pos: [0, 8.5, 0] }, () => {
      const g = speck(flat(ginger), "#9c5a2a", 0.12);
      h.both((s) => {
        h.box(1.7 * s, 0, 0, 2.6, 3.4, 2.2, g).box(1.7 * s, 0.9, 1, 2.7, 0.6, 0.5, icing);
        h.at({ pos: [2.4 * s, 6, 0], r: [0, 0, -58 * s] }, () => h.box(0, 0, 0, 2.2, 4.4, 2, g).box(0, 3, 0.9, 2.3, 0.6, 0.5, icing));
      });
      h.box(0, 3, 0, 5.4, 4.2, 2.4, g).box(0, 7, 0, 6, 5.4, 2.6, g).box(0, 7.8, 0, 7, 3.8, 2.4, g);
      eyes(h, 1.5, 9.8, 1.3, 1);
      h.box(0, 8.4, 1.3, 2.4, 0.6, 0.4, icing).both((s) => h.box(1.5 * s, 8.9, 1.3, 0.7, 0.7, 0.4, icing));
      h.box(0, 5.6, 1.2, 1, 1, 0.6, flat("#e3262f")).box(0, 3.9, 1.2, 1, 1, 0.6, flat("#2fa556")).at({ pos: [0, 7, 1.6] }, () => bow(h, "#d0202c", 0.45));
    })));
add(C, "casa_jengibre", "Casita de jengibre", "Gingerbread house", 4, 420, (h) => {
  const wall = speck(flat(ginger), "#9c5a2a", 0.1);
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 11, 0.8, 11, fur("#ffffff")).box(0, 0.6, 0, 8, 5, 7.4, wall);
    [[8, 5.6], [5.6, 7], [3.2, 8.4], [1.4, 9.6]].forEach(([w, y]) => h.box(0, y, 0, w, 1.5, 7.2, wall));
    h.both((s) => h.at({ pos: [0.2 * s, 11.6, 0], r: [0, 0, 134 * -s] }, () => h.box(-0.4 * s, 0, 0, 1, 8.6, 9, art(["w.w.", ".r.g", "w.w."], { w: "#fff8ec", r: "#ff5a5a", g: "#59d07a" }, flat("#7a3f1d")))));
    const win = (s, u, v, w, hh, f) => [...mix("#ffb52e", "#fff0a0", f % 2 ? 0.7 : 0.2), 255];
    h.box(0, 0.6, 3.8, 2.2, 3.4, 0.6, flat("#6a2f16")).box(0.6, 1.9, 4.1, 0.5, 0.5, 0.4, icing);
    h.both((s) => h.box(2.8 * s, 2.2, 3.7, 1.6, 1.8, 0.4, win, G).box(4 * s, 2, 0, 0.4, 2, 2, win, G).box(4 * s, 0.6, 3.7, 0.9, 5, 0.9, candy()));
    h.box(0, 6.6, 3.7, 1.6, 1.6, 0.4, win, G).box(2.4, 8.6, -1.4, 1.8, 4, 1.8, flat("#8e2b22")).box(2.4, 12.4, -1.4, 2.3, 0.7, 2.3, fur());
  });
});
add(C, "chocolate", "Taza de chocolate", "Hot cocoa mug", 1, 200, (h) => {
  const m = art(["rrrrrr", "......", "..w...", ".www..", "..w...", "......", "rrrrrr"], { r: "#fbf3dc", w: "#ffffff" }, flat("#c8202b"));
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 8.4, 8, 8.4, { all: m, top: flat("#4a2413") }).box(0, 0.6, 0, 9, 6.6, 7, m).box(0, 0.6, 0, 7, 6.6, 9, m);
    h.path([[4.2, 6.4, 0], [6.8, 6.2, 0], [7.2, 3.6, 0], [6.4, 1.8, 0], [4.2, 1.6, 0]], 1.2, 1.2, flat("#c8202b"));
    for (const [x, z, y] of [[-1.8, 1.4, 7.6], [1, 1.8, 7.8], [0.4, -1.4, 7.5], [-2.2, -1.6, 7.7]]) h.box(x, y, z, 2, 1.5, 2, fur("#fff6f0"), { r: [0, x * 20, 6] });
    h.at({ pos: [2.4, 6, -1.8], r: [-12, 0, -18] }, () => h.path([[0, 0, 0], [0, 6, 0], [-0.8, 7.4, 0], [-2.4, 7.4, 0], [-3, 6.2, 0]], 1.1, 1.1, candy()));
    [0, 1, 2].forEach((i) => h.anim("bob", { ms: 2400, amp: 0.8, phase: i / 3 }, () => h.box([-2, 0.4, -0.6][i], 11 + i * 1.8, [0, 1, -1.6][i], 1.1, 1.3, 1.1, flat("#e9edf5", 0.02, 0)).box([-2, 0.4, -0.6][i] + 0.6, 12 + i * 1.8, [0, 1, -1.6][i], 0.8, 1, 0.8, flat("#ffffff", 0.02, 0))));
  });
});
add(C, "budin", "Budín navideño", "Christmas pudding", 1, 200, (h) => {
  const b = speck(speck(flat("#5a2f1a"), "#2f160c", 0.15), "#a0522d", 0.08), c = flat("#fff6e4", 0.03);
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 11, 0.7, 11, flat("#dfe6f2")).box(0, 0.7, 0, 9, 5.6, 9, b).box(0, 1.6, 0, 9.8, 3.6, 7.4, b).box(0, 1.6, 0, 7.4, 3.6, 9.8, b);
    h.box(0, 5.8, 0, 9.4, 1.4, 9.4, c).box(0, 7, 0, 7, 1.4, 7, c);
    h.square(4.8, 16, (x, z, i) => h.box(x, 5.9 - [2.4, 1, 1.8, 0.6][i % 4], z, 1.5, [2.6, 1.2, 2, 0.8][i % 4], 0.9, c));
    holly(h, 0, 8.8, 0, { s: 1.3 });
  });
});
add(C, "paletas", "Antenas de paleta", "Lollipop antennae", 4, 220, (h) => {
  h.band(7.2, 1, candy("#ff7ab8", "#ffffff"));
  const swirl = (a, b) => (s, u, v, w, hh, f) => {
    const x = u - w / 2 + 0.5, y = v - hh / 2 + 0.5, t = Math.atan2(y, x) / (Math.PI * 2) + Math.hypot(x, y) * 0.16 + f / 8;
    return [...hex((((t * 4) % 2) + 2) % 2 < 1 ? a : b), 255];
  };
  h.both((s) =>
    h.anim("swing", { axis: "z", pos: [2.6 * s, 8.5, 0], ms: 1600, amp: 7, phase: s > 0 ? 0 : 0.5 }, () => {
      h.bar([2.6 * s, 8, 0], [4.6 * s, 13, 0], 0.7, flat("#ffffff"));
      h.at({ pos: [5.4 * s, 15.4, 0], r: [0, 0, -20 * s], density: 2 }, () => h.box(0, -2.2, 0, 5.6, 4.4, 1.4, swirl(s > 0 ? "#e3262f" : "#1f9a4a", "#ffffff")).box(0, -2.8, 0, 4.2, 5.6, 1.3, swirl(s > 0 ? "#e3262f" : "#1f9a4a", "#ffffff")));
    }));
});

// ===== Abrigados =====
C = "Bien abrigados";
const nordic = ["wwwwwwww", "........", "w.......", ".w...w.w", "..w.w.w.", ".w...w.w", "w.......", "........"];
add(C, "gorro_lana", "Gorro nórdico", "Nordic beanie", 1, 200, (h) => {
  const k = knit("#1f3f7a"), n = art(["w..w..", ".ww.ww", "w..w.."], { w: "#ffffff" }, k);
  beanie(h, k, { fold: n });
  h.at({ pos: [0, 12, 0], s: 1.1 }, () => pom()(h));
  h.box(0, 7.9, 0, 10.6, 0.7, 10.6, knit("#d42b34"));
});
add(C, "orejeras", "Orejeras de peluche", "Fluffy earmuffs", 1, 200, (h) => {
  h.box(0, 8.7, 0, 10.6, 0.9, 1.6, flat("#e8edf6")).both((s) => {
    h.box(5.1 * s, 5.4, 0, 0.9, 3.8, 1.6, flat("#e8edf6"));
    h.box(5.5 * s, 1.4, 0, 1.8, 4.8, 4.8, fur("#ff9db0")).box(6 * s, 2, 0, 1.9, 3.6, 3.6, fur("#ffc0cc")).box(5.5 * s, 2, 0, 1.6, 3.6, 5.8, fur("#ff9db0"));
  });
});
add(C, "ushanka", "Gorro ushanka", "Ushanka", 1, 200, (h) => {
  const l = flat("#5a3826"), w = speck(fur("#cbb49a"), "#a88d70", 0.2);
  h.box(0, 6.8, 0, 9.8, 4.4, 9.8, l).box(0, 11, 0, 8, 0.8, 8, l);
  h.box(0, 6.2, 4.9, 10.4, 4.2, 1.6, w).box(0, 2, -5, 10, 7, 1.2, w).both((s) => h.box(5.3 * s, 0.4, -0.4, 1.4, 8.6, 5.6, w).box(5.1 * s, -1.4, 0, 0.5, 2, 0.6, flat("#3d2517")));
  h.at({ pos: [0, 8.4, 5.9] }, () => star(h, gold(), 0.62, {}));
});
add(C, "chalet", "Gorro con orejeras", "Earflap chullo", 1, 200, (h) => {
  const k = knit("#c8202b"), n = art(["w.....w.", ".w...w.w", "..w.w...", "...w....", "gggggggg"], { w: "#ffffff", g: "#1f7a3c" }, k);
  beanie(h, k, { fold: n, top: false });
  h.droop(9.4, [[8, 1.8], [5.6, 1.8], [3.4, 1.8]], [knit("#1f7a3c"), knit("#f4efe2"), k], pom(fur("#ffd23b"), 2.6));
  h.both((s) => h.box(4.95 * s, 2.4, 0, 0.8, 3.4, 5, n).box(4.95 * s, 1.2, 0, 0.8, 1.4, 3, k).anim("swing", { axis: "x", pos: [5 * s, 1.4, 0], ms: 1700, amp: 9 }, () => h.box(5 * s, -3, 0, 0.8, 4.4, 0.8, candy("#c8202b", "#ffffff", 2)).box(5 * s, -4.4, 0, 1.7, 1.7, 1.7, fur("#ffd23b"))));
});

// ===== Bandanas =====
C = "Bandanas";
const knot = (h, m) => {
  h.box(0, 5.2, -5.7, 2, 2, 1.4, m).both((s) => h.anim("swing", { axis: "x", pos: [0, 5.6, -5.8], ms: 2100, amp: 8, phase: s > 0 ? 0 : 0.3 }, () => h.at({ pos: [0.6 * s, 5.8, -6], r: [-14, 0, 26 * s] }, () => h.box(0, -5, 0, 1.7, 5, 0.5, m))));
};
add(C, "bandana_copos", "Bandana de copos", "Snowflake bandana", 1, 200, (h) => {
  const m = art(["..........", ".w.w....w.", "..w....www", ".w.w....w.", "..........", ".........."], { w: "#ffffff" }, flat("#1d4fa8"));
  h.band(4.9, 2.9, m, { density: 2 });
  knot(h, flat("#1d4fa8"));
});
add(C, "bandana_baston", "Bandana de bastón", "Candy cane bandana", 8, 120, (h) => {
  const m = candy("#d8232f", "#fffaf4", 8, 1);
  h.band(4.9, 2.9, m, { density: 2 });
  knot(h, flat("#d8232f"));
});

// ===== Navidad tica =====
C = "Navidad tica";
add(C, "santa_tico", "Santa tico", "Tico Santa", 1, 200, (h) => {
  brim(h);
  const [a, w, r] = ["#1b3a8c", "#f7f8fc", "#cf1f2e"].map((c) => flat(c));
  h.droop(8.2, [[9.6, 1.5], [9.4, 1.4], [8.4, 2.6, -14, -4], [6.8, 1.5, -20], [5.6, 1.5, -20], [4.2, 1.6, -26], [3, 1.6, -26]], [a, w, r, w, a, a, a], pom());
});
add(C, "chonete", "Chonete navideño", "Festive chonete", 6, 320, (h) => {
  const c = speck(flat("#efe6cf"), "#d9cdaf", 0.2);
  h.box(0, 6.6, 0, 9.9, 3.8, 9.9, c).box(0, 10.2, 0, 8.2, 0.8, 8.2, c);
  h.box(0, 6.3, 0, 15.6, 0.8, 11.6, c).box(0, 6.3, 0, 11.6, 0.8, 15.6, c).box(0, 6.35, 0, 14, 0.7, 14, c);
  h.box(0, 7, 0, 10.4, 1.3, 10.4, bands(["#1b3a8c", "#cf1f2e"]));
  wire(h, 9.7, 5.4, 12, { big: 0.85 });
});
add(C, "tamal", "Tamal navideño", "Christmas tamal", 1, 200, (h) => {
  const leaf = (s, u, v, w, hh, f, r) => [...mix("#3f7d35", u % 3 === 0 ? "#8fbf5a" : "#24551f", u % 3 === 0 ? 0.5 : r() * 0.35), 255], str = flat("#f3ead0");
  h.anim("bob", { ms: 2800, amp: 0.4 }, () =>
    h.at({ pos: [0, 8.6, 0], r: [0, 18, 0] }, () => {
      for (const y of [0, 3.8]) {
        h.box(0, y, 0, 10, 3.6, 7.4, leaf).box(0, y + 0.5, 0, 11, 2.6, 6, leaf);
        h.both((s) => h.box(2.6 * s, y - 0.05, 0, 0.7, 3.75, 7.7, str));
        h.box(0, y - 0.05, 0, 11.2, 3.75, 0.7, str);
      }
      h.at({ pos: [0, 7.9, 0] }, () => bow(h, "#f3ead0", 0.45));
      holly(h, 3.2, 7.8, 2, { r: [-60, 0, 0], s: 0.8 });
    }));
});
add(C, "rana_navidena", "Rana navideña", "Christmas frog", 1, 200, (h) => {
  const g = speck(flat("#4fc13a"), "#3aa22a", 0.12);
  h.at({ pos: [0, 8.5, 0] }, () => {
    h.box(0, 0, 0, 8.4, 4.4, 7.4, g).box(0, 0.3, 3.4, 7, 1.6, 0.8, flat("#f3e9a8")).box(0, 1.9, 3.7, 6.2, 0.4, 0.4, flat("#1f5a18"));
    h.both((s) => {
      h.box(2.9 * s, 3.8, 1.6, 2.8, 2.8, 2.8, g).box(3 * s, 4.2, 2.6, 2.1, 2, 1.4, flat("#e3262f")).box(3 * s, 4.2, 3.2, 0.7, 2, 0.5, flat(DARK, 0));
      h.box(4.3 * s, 0, 2.6, 2, 1, 3, flat("#ff8a2b")).box(4.6 * s, 0, -1.6, 2, 2.8, 4.6, g).box(4.4 * s, 1, 0.6, 0.5, 2, 3, flat("#2f7fe0"));
    });
    h.at({ pos: [0, 4.2, -1.6] }, () => miniSanta(h, 5.4));
  });
});

C = "Luces y adornos";
add(C, "trineo", "Trineo de regalos", "Sleigh full of gifts", 1, 200, (h) =>
  h.anim("swing", { axis: "x", pos: [0, 8.5, 0], ms: 2600, amp: 4 }, () =>
    h.at({ pos: [0, 8.7, 0] }, () => {
      h.both((s) => h.path([[3.4 * s, 0.4, -5], [3.4 * s, 0.4, 4.6], [3.4 * s, 1.6, 6.4], [3.4 * s, 3.2, 6]], 0.7, 0.7, gold()).box(3.4 * s, 0.6, -2.6, 0.6, 1.6, 0.6, gold()).box(3.4 * s, 0.6, 2.4, 0.6, 1.6, 0.6, gold()));
      const m = flat("#b51a26");
      h.box(0, 1.8, -0.4, 7.4, 0.9, 9, m).both((s) => h.box(3.5 * s, 2.4, -0.8, 0.8, 3, 8.4, m).box(3.5 * s, 5.3, -0.8, 1, 0.5, 8.6, gold()));
      h.box(0, 2.4, -4.8, 7.6, 5.4, 0.8, m).box(0, 7.7, -4.8, 7.8, 0.5, 1, gold()).box(0, 2.4, 3.6, 7.4, 2, 0.8, m);
      for (const [x, z, y, s, p, r] of [[-1.7, -2.4, 2.6, 0.42, "#2a7fd0", "#ffffff"], [1.7, -2, 2.6, 0.38, "#1f9a4a", "#ffd23b"], [0, 1.4, 2.6, 0.4, "#ffd23b", "#c8202b"], [0.2, -2.2, 6.4, 0.32, "#d0202c", "#ffffff"]])
        h.at({ pos: [x, y, z], s, r: [0, x * 8, 0] }, () => gift(h, 0, 7.6, 7, p, r));
    })));

export const HATS = L.map(({ make, ...info }) => {
  const h = new Hat(info.id, info.frames);
  make(h);
  return { ...info, model: h.bake() };
});
