// 50 mascotas inspiradas en los mobs. Modelos y texturas propios: no se usa nada de Mojang.
import { BLANCO, G, NEGRO, ROSA, ave, bipedo, cabeza, cola, cuadrupedo, cuernos, fijo, fijoArte, mat, mix, ojos, orejas, osc, pelo, pez, sentado, Pet } from "./cuerpos.mjs";
import { atigrado, degrade, dibujo, escamas, manchas, panza, rayas } from "./motor.mjs";

const L = [];
const add = (col, id, name, nameEn, make) => L.push({ id, name, nameEn, collection: col, make });
const flota = (a = 0.8, ms = 2600) => [["ty", "sin", a, ms], ["rz", "sin", 3, ms * 1.4], ["rx", "on", -10, 1, 0, 3]];
const PAC = "Mobs pacíficos", HOS = "Mobs hostiles", NET = "Nether y End";

// ---------- Pacíficos ----------
add(PAC, "vaquita", "Vaquita", "Little cow", () => cuadrupedo("vaquita", {
  c: "#5b3f2e", m: manchas("#5b3f2e", "#ece8e0", 0.22), b: "#d9b3a6", cab: [7.4, 7, 6], pie: "#2c2320",
  mc: dibujo(["cccwwccc", "cccwwccc", "cccwwccc", "cccwwccc", "ccccwccc", "cccccccc", "cccccccc"], { w: "#ece8e0" }, "#5b3f2e"),
  hocico: { w: 5.4, h: 2.8, d: 1.4, y: 0.1, c: "#d9b3a6", n: "#7d5148", nw: 3.4, nh: 0.7, boca: "#8f6155" }, ojo: { x: 2.4, y: 2.2 },
  orejas: { lado: { w: 3.5, y: 4.2, l: 2.8 } }, cara: (p, k) => cuernos(p, { w: 3.2, y: k.y0 + k.h - 0.6, z: k.zc, pts: [[0, 0, 0], [1.3, 0.8, 0.2], [1.6, 2.4, 0.4]], c: "#d8d2c4" }),
  cola: { r: [-68, 0, 0], segs: [[0.9, 4, 0.9, "#5b3f2e"], [1.7, 1.8, 1.7, "#2c2320"]] },
}));
add(PAC, "champivaca", "Champivaca", "Mushroom cow", () => cuadrupedo("champivaca", {
  c: "#a51d1f", m: manchas("#a51d1f", "#dcdcdc", 0.2), b: "#cfcfcf", cab: [7.4, 7, 6], pie: "#3a2423",
  hocico: { w: 5.4, h: 2.8, d: 1.4, y: 0.1, c: "#d3d0cd", n: "#6b6462", nw: 3.4, nh: 0.7 }, orejas: { lado: { w: 3.5, y: 4.2, l: 2.8 } },
  cola: { r: [-68, 0, 0], segs: [[0.9, 4, 0.9, "#a51d1f"], [1.7, 1.8, 1.7, "#dcdcdc"]] },
  extra: (p, k) => { for (const [i, x, z, s] of [[0, 1.4, 0.2, 1], [1, -1.5, -2.8, 0.8]]) p.hueso("hongo" + i, { p: [x, k.h, z], ch: [["rz", "sin", 5, 1900, i * 0.4], ["sy", "beat", 0.08, 1100, i * 0.3]] }, () => hongo(p, s)); },
  cara: (p, k) => p.hueso("hongo2", { p: [0, k.y0 + k.h, k.zc], ch: [["rz", "sin", 6, 1700]] }, () => hongo(p, 1.1)),
}));
const hongo = (p, s = 1, c = "#d8262b") => p.box(0, 0, 0, 1.2 * s, 2 * s, 1.2 * s, mat("#e9e2d2")).box(0, 1.8 * s, 0, 4 * s, 1.6 * s, 4 * s, manchas(c, "#f7efe6", 0.2)).box(0, 3.4 * s, 0, 2.6 * s, 0.7 * s, 2.6 * s, manchas(c, "#f7efe6", 0.2));
add(PAC, "cerdito", "Cerdito", "Piglet", () => cuadrupedo("cerdito", {
  c: "#efa3a4", cab: [7.8, 6.8, 6.2], pie: "#a96a6c", hocico: { w: 3.8, h: 2.6, d: 1.3, y: 0.8, m: dibujo(["cccc", "ncco", "cccc"].map((r) => r.replace("o", "n")), { n: "#8f4b50" }, "#e58a8e"), n: null },
  ojo: { x: 2.6, y: 2.2 }, orejas: { caida: { w: 3.4, l: 2.4, g: 2.6, a: 34, c: "#e58a8e" } }, cola: { r: [40, 0, 0], segs: [[0.9, 1.4, 0.9, "#e58a8e"], [0.9, 1.4, 0.9, "#e58a8e"], [0.9, 1.2, 0.9, "#e58a8e"]], dobla: 70, amp: 24, ms: 700 },
}));
add(PAC, "ovejita", "Ovejita", "Little sheep", () => cuadrupedo("ovejita", {
  c: "#eeebe4", m: pelo("#f3f1ec", 0.12), cab: [6, 6, 5.6], mc: pelo("#cbb49c"), cp: "#cbb49c", pata: "#cbb49c", cuerpo: [8, 7, 9], patas: [2, 2.6], ojo: { x: 1.8, parpado: "#cbb49c" },
  hocico: { w: 3, h: 1.8, d: 0.8, c: "#d9c4ae", n: "#a0705f", nw: 1.4, nh: 0.7 }, orejas: { lado: { w: 3, y: 3.6, l: 2.4, c: "#cbb49c", a: -16 } },
  cola: { segs: [[2.4, 1.6, 2.4, "#f3f1ec"]] },
  cara: (p, k) => p.box(0, k.y0 + k.h - 1.4, k.zc - 0.5, k.w + 1.4, 2.8, k.d, pelo("#f3f1ec", 0.12)).box(0, k.y0 + k.h + 1.2, k.zc - 0.8, k.w - 1, 1, k.d - 2, pelo("#f3f1ec", 0.12)),
}));
add(PAC, "pollito", "Pollito", "Chick", () => ave("pollito", {
  c: "#f4f1e8", punta: "#d9d5c8", pie: "#e8a33a", cab: [6, 6, 5], pico: (p, z, y) => p.box(0, y + 0.3, z + 0.8, 3, 1.5, 1.8, fijo("#e8a33a")).box(0, y - 1.1, z + 0.4, 1.4, 1.6, 0.9, fijo("#d2322d")),
  cara: (p, k) => p.hueso("cresta", { p: [0, k.y0 + k.h, 0], ch: [["rz", "sin", 7, 1300]] }, () => p.box(0, -0.2, 0.6, 1, 1.6, 1.4, mat("#d2322d")).box(0, -0.2, -0.8, 1, 1.1, 1.4, mat("#d2322d"))), cola: { l: 2.2, w: 3, r: 55, c: "#f4f1e8" },
}));
add(PAC, "lobito", "Lobito", "Wolf pup", () => sentado("lobito", {
  c: "#cfcbc6", m: panza("#bdb8b2", "#efe9e1", 0.7), b: "#efe9e1", pie: "#efe9e1", cab: [7.6, 6.4, 6], mc: dibujo(["ssssssss", "ssssssss", "ssssssss", "ccssssscc", "cccsscccc", "ccccccccc"], { s: "#a9a39d" }, "#e4ded6"),
  hocico: { w: 3.4, h: 2.6, d: 2.2, c: "#e4ded6", n: NEGRO, nw: 1.6 }, ojo: { iris: "#6b4a2c" }, orejas: { punta: { c: "#a9a39d", i: "#e8c8bd", t: 0.9 } },
  extra: (p, k) => p.box(0, k.h - 1.2, 0.2, k.w - 0.2, 1.1, k.d - 0.4, fijo("#c8262c")), cola: { r: [38, 0, 0], segs: [[2, 2.6, 2, "#bdb8b2"], [2.4, 2.8, 2.4, "#cfcbc6"], [1.6, 1.4, 1.6, "#efe9e1"]], amp: 26, ms: 620 },
}));
add(PAC, "ocelotito", "Ocelotito", "Little ocelot", () => sentado("ocelotito", {
  c: "#e7c36b", m: manchas("#e7c36b", "#7d5320", 0.22), mc: manchas("#e7c36b", "#7d5320", 0.13), b: "#f6ead0", pie: "#f6ead0", cab: [7.6, 6, 6], hocico: { w: 3, h: 1.9, d: 1, c: "#f6ead0", n: "#c97a78", nw: 1.2, nh: 0.7 }, ojo: { iris: "#3fae5c" },
  orejas: { punta: { t: 0.75 } }, cola: { r: [30, 0, 0], dobla: 26, segs: [[1.4, 3, 1.4, "#e7c36b"], [1.4, 3, 1.4, "#7d5320"], [1.4, 2.8, 1.4, "#e7c36b"], [1.4, 1.4, 1.4, "#7d5320"]] },
}));
add(PAC, "conejito_nieve", "Conejito nevado", "Snow bunny", () => sentado("conejito_nieve", {
  c: "#f3f1ee", cuerpo: [6, 5.4, 6.4], cab: [6.6, 6, 6], hocico: { w: 2.6, h: 1.8, d: 0.8, c: "#ffffff", n: "#e88f98", nw: 1.1, nh: 0.7 }, ojo: { c: "#a3202c", iris: "#d23a46", x: 2.1 }, orejas: { larga: { l: 7.6, a: 7 } }, cola: { segs: [[2.4, 2, 2.4, "#ffffff"]], amp: 8, ms: 500 }, brazo: -20,
}));
add(PAC, "zorrito_taiga", "Zorrito de la taiga", "Taiga fox", () => sentado("zorrito_taiga", {
  c: "#e27c21", b: "#f4efe7", pata: "#3a2a24", pie: "#2a1e1a", cab: [8.4, 6.2, 6], mc: dibujo(["cccccccc", "cccccccc", "cccccccc", "wccccccw", "wwccccww", "wwwccwww"], { w: "#f4efe7" }, "#e27c21"), hocico: { w: 3, h: 1.9, d: 2, y: 0.2, c: "#f4efe7", nw: 1.3, nh: 0.9 },
  ojo: { x: 2.9 }, orejas: { punta: { c: "#e27c21", i: "#3a2a24", t: 0.95 } }, cola: { r: [26, 0, 0], dobla: 16, segs: [[2.6, 2.6, 2.6, "#e27c21"], [3.6, 3.4, 3.6, "#e27c21"], [2.8, 2.2, 2.8, "#f4efe7"]] },
}));
const ajolote = (id, c, branq) => {
  const p = new Pet(id);
  p.hueso("cuerpo", { p: [0, 2.6, 0], ch: flota(0.7, 2800) }, () => {
    p.box(0, 0, -1, 5.4, 3.6, 7, mat(c)).box(0, 3.4, -1.6, 0.8, 1.2, 6, mat(branq));
    for (const [s, z, k] of [[1, 1.4, 0], [-1, 1.4, 0.5], [1, -3.2, 0.5], [-1, -3.2, 0]]) p.hueso(`pata${s}${z}`, { p: [2.6 * s, 0.8, z], r: [0, 0, 26 * s], ch: [["ry", "sin", 22, 1500, k], ["rz", "sin", 12, 1500, k + 0.2]] }, () => p.box(1 * s, -0.5, 0, 2.4, 0.9, 1.2, mat(c)));
    cola(p, { p: [0, 1.8, -4.2], segs: [[1, 3.4, 3.4, branq], [0.9, 2.4, 2.4, branq]], amp: 22, ms: 1300 });
    cabeza(p, [0, 1, 2.2], () => {
      p.box(0, -1.4, 2.4, 8, 5, 5, mat(c)); ojos(p, { x: 3, y: 1.1, z: 4.9, t: [1.6, 1.6], parpado: c }); p.box(0, 0.4, 4.9, 2.2, 0.4, 0.3, fijo(osc(branq, 0.35)));
      p.both((s) => { for (let i = 0; i < 3; i++) p.hueso(`branq${s}${i}`, { p: [3.8 * s, 0.4 + i * 1.6, 0.6], r: [0, 24 * s, (i - 1) * 24 * s], ch: [["rz", "sin", 11 * s, 1700, i * 0.16], ["ry", "sin", 10 * s, 1700, i * 0.16 + 0.25]] }, () => p.box(1.7 * s, -0.4, 0, 3.6, 0.9, 0.7, mat(branq)).box(2.6 * s, 0.4, 0, 1.6, 0.7, 0.7, mat(branq))); });
      p.ancla("cabeza", [0, 3.6, 2.2], 1).ancla("ojos", [0, 1.8, 5.1], 1);
    }, { ry: 18 });
    p.ancla("cuello", [0, 1.6, 1.6], 0.8);
  });
  return p;
};
add(PAC, "ajolotito", "Ajolotito rosado", "Pink axolotl", () => ajolote("ajolotito", "#fbc1e3", "#e4548f"));
add(PAC, "ajolotito_azul", "Ajolotito azul", "Blue axolotl", () => ajolote("ajolotito_azul", "#a7aef0", "#e58a2c"));
add(PAC, "abejita", "Abejita", "Little bee", () => {
  const p = new Pet("abejita");
  p.hueso("cuerpo", { p: [0, 2.6, 0], ch: [...flota(1, 1500), ["ry", "sin", 8, 3700]] }, () => {
    p.box(0, 0, 0, 7, 6.6, 9, { all: rayas("#edb42b", "#4a2c16", 3, "z", 1), front: mat("#f3c33c"), back: mat("#4a2c16") });
    ojos(p, { x: 2.5, y: 2.6, z: 4.5, t: [1.8, 2.6], fila: ["wc", "cc", "cc"], pal: { w: "#bfe9f2" }, parpado: "#f3c33c" });
    p.both((s) => {
      p.hueso("antena" + s, { p: [1.6 * s, 6.4, 4], r: [24, 0, -10 * s], ch: [["rx", "sin", 12, 900, s * 0.2]] }, () => p.box(0, 0, 0, 0.6, 2.6, 0.6, mat("#4a2c16")).box(0, 2.4, 0.3, 0.9, 0.9, 0.9, mat("#4a2c16")));
      p.hueso("ala" + s, { p: [1.6 * s, 6.5, 0], r: [0, -14 * s, 24 * s], ch: [["rz", "sin", 34 * s, 120]] }, () => p.box(2.9 * s, 0, -0.8, 5.6, 0.4, 4.2, mat("#dff4f8")));
      for (const z of [2, 0, -2]) p.box(1.6 * s, -1.2, z, 0.7, 1.3, 0.7, mat("#3a2210"));
    });
    p.box(0, 2.6, -5, 0.7, 0.7, 1.6, mat("#3a2210"));
    p.ancla("cabeza", [0, 6.6, 2], 0.85).ancla("ojos", [0, 3.8, 4.7], 0.85).ancla("cuello", [0, 2.6, 2.6], 0.95);
  });
  return p;
});
add(PAC, "espiritu_azul", "Espíritu ayudante", "Helper spirit", () => {
  const p = new Pet("espiritu_azul"), c = "#4fc3f0", o = "#2a92d0";
  p.hueso("cuerpo", { p: [0, 3, 0], ch: [...flota(1.1, 2100), ["ry", "sin", 10, 4200]] }, () => {
    p.box(0, 0.6, 0, 3.4, 4, 2.4, degrade(o, c), G).box(0, -0.8, 0, 2.6, 1.6, 1.8, mat(c), G);
    p.both((s) => {
      p.hueso("brazo" + s, { p: [1.8 * s, 3.8, 0], r: [-46, 0, 10 * s], ch: [["rx", "sin", 12, 2100, s * 0.2]] }, () => p.box(0.3 * s, -3, 0, 1.1, 3.2, 1.1, mat(c), G));
      p.hueso("ala" + s, { p: [0.8 * s, 3.6, -1.2], r: [0, 30 * s, 0], ch: [["ry", "sin", 26 * s, 260]] }, () => p.box(2.4 * s, -2.4, 0, 4.4, 4.4, 0.4, mat("#a5e6fb"), G));
    });
    cabeza(p, [0, 4.4, 0], () => { p.box(0, 0, 0, 6.4, 5.6, 6, mat(c), G); ojos(p, { x: 1.9, y: 1.8, z: 3, t: [1.8, 2.2], brillo: "#dffaff", c: "#0f3f66", parpado: c }); p.ancla("cabeza", [0, 5.6, 0], 0.8).ancla("ojos", [0, 3, 3.2], 0.8); });
    p.ancla("cuello", [0, 3.8, 0], 0.55);
  });
  return p;
});
add(PAC, "perico_jungla", "Perico de la jungla", "Jungle parakeet", () => ave("perico_jungla", { c: "#4fb322", ala: "#2f8f1c", punta: "#1a6b3a", cuerpo: [5, 6.4, 5.4], cab: [5.2, 5, 5], pico: (p, z, y) => p.box(0, y, z + 0.6, 1.6, 2.2, 1.4, fijo("#4a4a4f")), cola: { l: 7, w: 2.2, c: "#2f8f1c" }, pie: "#6a6a70", cara: (p, k) => p.hueso("copete", { p: [0, k.y0 + k.h, -0.6], r: [-28, 0, 0], ch: [["rx", "flick", 24, 3700]] }, () => p.box(0, 0, 0, 0.9, 3, 1.4, mat("#8ed63c"))), ojo: { t: [1.6, 1.6] } }));
add(PAC, "pandita", "Pandita", "Little panda", () => sentado("pandita", {
  c: "#f1f0ea", m: dibujo(["n", "w", "w", "w"].map((x) => x.repeat(4)), { n: "#24242a" }, "#f1f0ea"), pata: "#24242a", pie: "#24242a", cuerpo: [7.4, 6.8, 6.4], cab: [9, 7, 6.4], hocico: { w: 3.4, h: 2, d: 0.9, c: "#ffffff", nw: 1.6, nh: 0.8 },
  mc: dibujo(["wwwwwwwww", "wwwwwwwww", "wwwwwwwww", "wnnwwwnnw", "wnnwwwnnw", "wnwwwwwnw", "wwwwwwwww"], { n: "#24242a" }, "#f1f0ea"), ojo: { x: 2.6, fila: ["wc", "cc"], c: "#08080c" }, cp: "#24242a", orejas: { redonda: { c: "#24242a", i: null } },
  extra: (p, k) => p.hueso("bambu", { p: [2.4, 2.6, k.d / 2 + 1.2], r: [16, 0, -28], ch: [["ty", "beat", 0.5, 520]] }, () => p.box(0, -2, 0, 0.9, 7, 0.9, rayas("#6fae3a", "#4a7f26", 3, "y")).box(0.9, 3.4, 0, 1.8, 0.5, 1, mat("#4f9a30"))), cola: { segs: [[2, 1.4, 2, "#f1f0ea"]] },
}));
add(PAC, "ranita_pantano", "Ranita del pantano", "Swamp frog", () => rana("ranita_pantano", { c: "#c9743d", b: "#efd9b8", pie: "#a55a2c" }));
export const rana = (id, o) => {
  const p = new Pet(id), c = mat(o.c);
  p.hueso("cuerpo", { p: [0, 0.4, 0], ch: [["sy", "sin", 0.03, 1900], ["ty", "beat", 1.6, 420, 0, 2], ["ty", "flick", 1.6, 7300], ["rx", "on", -20, 1, 0, 3]] }, () => {
    p.box(0, 0.4, -0.4, o.w ?? 7.4, 4, 7.4, o.m ?? { all: c, bottom: mat(o.b) }).box(0, 0.2, 3.1, (o.w ?? 7.4) - 1.4, 2, 0.6, mat(o.b));
    p.box(0, 4.2, 0.4, o.w ?? 7.4, 1.6, 5.6, o.mt ?? c);
    p.both((s) => {
      p.hueso("ojo" + s, { p: [2.5 * s, 5.6, 1.4], ch: [["sy", "blink", -0.55, 3300, 0.1], ["ty", "hold", 0.25, 2700]] }, () => { p.box(0, 0, 0, 2.7, 2.5, 2.7, c); ojos2(p, s, o.ojo ?? "#e9b13a"); });
      p.hueso("anca" + s, { p: [3.5 * s, 1.8, -2], r: [0, 18 * s, 0], ch: [["rx", "on", 50, 1, 0, 3]] }, () => p.box(0.6 * s, -1.6, 0, 2.2, 3, 4.6, o.anca ? mat(o.anca) : c).box(0.9 * s, -2.1, 2.4, 2.6, 0.8, 3.2, mat(o.pie ?? o.c)));
      p.hueso("mano" + s, { p: [2.9 * s, 2, 2.8], ch: [["rx", "sin", 4, 1900, s * 0.2]] }, () => p.box(0, -2, 0.2, 1.5, 2.6, 1.5, o.anca ? mat(o.anca) : c).box(0.1 * s, -2.1, 0.9, 2.2, 0.7, 2.2, mat(o.pie ?? o.c)));
    });
    p.hueso("papada", { p: [0, 1.6, 3.2], ch: [["sz", "beat", 0.8, 900], ["sx", "beat", 0.1, 900]] }, () => p.box(0, -1.2, 0.4, 4, 2, 1, mat(o.b)));
    p.box(0, 3.4, 3.35, (o.w ?? 7.4) - 1.6, 0.4, 0.2, fijo(osc(o.c, 0.45)));
    o.extra?.(p);
    p.ancla("cabeza", [0, 5.8, 0], 0.9).ancla("ojos", [0, 6.8, 2.9], 0.95).ancla("cuello", [0, 1.8, 0.2], 0.98);
  });
  return p;
};
const ojos2 = (p, s, iris) => p.box(0, 0.4, 1.36, 1.9, 1.7, 0.3, { front: fijoArte(["ww", "cc"].map((r, i) => (i ? "ci" : "wi")).map((r) => (s > 0 ? r : [...r].reverse().join(""))), { w: "#ffffff", c: NEGRO, i: iris }) }).box(1.36 * s, 0.4, 0, 0.3, 1.7, 1.7, { left: fijoArte(["ii", "ci"], { c: NEGRO, i: iris }), right: fijoArte(["ii", "ic"], { c: NEGRO, i: iris }) });
add(PAC, "camellito", "Camellito", "Little camel", () => cuadrupedo("camellito", {
  c: "#dfa24a", cuerpo: [6.4, 5, 8.4], patas: [1.8, 4.6], pie: "#8a5a28", cab: [5.2, 5, 5.4], cz: 1.2, hocico: { w: 3.6, h: 2.4, d: 1.8, y: 0, c: "#eab968", n: "#7d4b22", nw: 1.8, nh: 0.7 }, ojo: { x: 1.8, y: 2 }, orejas: { redonda: { t: 0.6, c: "#dfa24a", i: null } },
  cuello: { w: 3, l: 5, r: 20 }, extra: (p, k) => p.box(0, k.h - 0.1, -1, 4, 2.2, 4.4, mat("#c98a36")).box(0, k.h + 1.9, -1, 2.6, 1, 2.8, mat("#b87a2c")).box(0, k.h - 1, 1.2, 6.8, 1.4, 1.2, rayas("#b5302c", "#f0c54a", 2, "z")), cola: { r: [-60, 0, 0], segs: [[0.8, 3, 0.8, "#dfa24a"], [1.3, 1.4, 1.3, "#8a5a28"]] },
}));
add(PAC, "olfatin", "Olfatín", "Sniffy", () => cuadrupedo("olfatin", {
  c: "#a5321f", m: dibujo(["gggggggg", "gmmmgmmg", "mmmmmmmm", "mmmmmmmm"], { g: "#4d8a3a" }, "#a5321f"), cuerpo: [9, 6.6, 10], patas: [2.2, 1.8], pata: "#8d2618", b: "#d8b26a", cab: [7.4, 6, 5.4], hocico: { w: 6, h: 3.2, d: 2.4, y: -0.2, c: "#e8c56a", n: "#d98c96", nw: 5, nh: 1.2 }, ojo: { x: 3.1, y: 3, t: [1.4, 1.6] }, cp: "#a5321f",
  orejas: { caida: { l: 4, g: 2.8, c: "#8d2618" } }, extra: (p, k) => p.box(0, k.h - 0.2, -0.6, 8, 1, 9, manchas("#4d8a3a", "#6fae4a", 0.3)), giro: { rx: 16 }, cola: { segs: [[2, 1.6, 2, "#8d2618"]] },
}));
add(PAC, "cabrita", "Cabrita montés", "Mountain goat", () => cuadrupedo("cabrita", {
  c: "#e6e0d3", cuerpo: [6.4, 6, 8.4], pata: "#cfc7b8", pie: "#6b655c", cab: [5.8, 6.2, 6], hocico: { w: 3.6, h: 2.6, d: 1.4, y: 0, c: "#f0ebe0", n: "#7d6a62", nw: 1.6, nh: 0.7 }, ojo: { x: 1.9, iris: "#d6a23a" }, orejas: { lado: { w: 2.7, y: 4, l: 2.4, a: -10 } }, golpe: 1,
  cara: (p, k) => { cuernos(p, { w: 1.2, y: k.y0 + k.h - 0.2, z: k.zc - 0.6, pts: [[0, 0, 0], [0.4, 2.6, -0.8], [0.6, 4, -2.6]], t: [1.3, 0.9], c: "#8f877a" }); p.box(0, k.y0 - 1.8, k.z - 0.4, 1.4, 2, 1, mat("#f7f3ea")); }, cola: { r: [30, 0, 0], segs: [[1.6, 1.8, 1.4, "#f0ebe0"]], ms: 500 },
}));
add(PAC, "tortuguita_playa", "Tortuguita de playa", "Beach turtle", () => tortuga("tortuguita_playa", { c: "#5aa552", concha: "#3f7a35", dibujo: "#8fb95a", b: "#e6d79a" }));
export const tortuga = (id, o) => {
  const p = new Pet(id), c = mat(o.c);
  p.hueso("cuerpo", { p: [0, 1.6, 0], ch: o.nada ? flota(0.9, 3000) : [["sy", "sin", 0.02, 2600]] }, () => {
    p.box(0, 0, -0.6, 8, 1.4, 9, mat(o.b)).box(0, 1.2, -0.6, 9, 2.4, 10, { all: mat(o.concha), top: escamas(o.concha, o.dibujo) }).box(0, 3.5, -0.6, 7, 1.5, 7.6, o.mt ?? { all: mat(o.concha), top: escamas(o.dibujo, o.concha) });
    p.both((s) => {
      p.hueso("aletaD" + s, { p: [4 * s, 0.8, 2.6], r: [0, -20 * s, 12 * s], ch: [["rz", "sin", (o.nada ? 30 : 10) * s, o.nada ? 2200 : 3000], ["ry", "sin", 14 * s, o.nada ? 2200 : 3000, 0.25], ["ry", "sin", 26 * s, 840, s * 0.25, 2]] }, () => (o.nada ? p.box(2.6 * s, -0.4, -0.4, 6, 0.8, 2.4, c).box(5.4 * s, -0.4, -1.6, 2, 0.8, 2, c) : p.box(1 * s, -2, 0, 2.4, 2.6, 2.4, c)));
      p.hueso("aletaT" + s, { p: [3.6 * s, 0.8, -4.2], r: [0, 24 * s, 8 * s], ch: [["rz", "sin", 10 * s, 2600, 0.3]] }, () => (o.nada ? p.box(1.4 * s, -0.3, -0.6, 3, 0.7, 2, c) : p.box(0.8 * s, -2, 0, 2.2, 2.6, 2.2, c)));
    });
    p.box(0, 0.4, -6, 1.2, 1, 1.6, c);
    cabeza(p, [0, 1.6, 4], () => {
      p.box(0, -0.8, 2.6, 5.4, 4.8, 5.2, o.mc ?? c); ojos(p, { lado: 2.7, z: 3.2, y: 1.2, t: [1.7, 1.9], iris: o.iris, parpado: o.c, ...o.ojo }); p.box(0, 0.2, 5.2, 2.6, 0.4, 0.2, fijo(osc(o.c, 0.4)));
      p.ancla("cabeza", [0, 4, 2.6], 0.68).ancla("ojos", [0, 2, 5.4], 0.68);
    }, { ry: 26, rx: 12 });
    p.ancla("cuello", [0, 1.8, 4.6], 0.7);
    o.extra?.(p);
  });
  return p;
};
add(PAC, "golem_hierro", "Golencito de hierro", "Iron golem buddy", () => bipedo("golem_hierro", {
  c: "#d5cfc6", ropa: "#cfc8be", m: manchas("#cfc8be", "#7f9a55", 0.12), cuerpo: [7.6, 5.6, 4], patas: [2.4, 3], brazo: [2, 7], cab: [6, 6.6, 5.6], pantalon: "#bdb6ac", hocico: { w: 1.6, h: 3, d: 1.2, y: 0.4, c: "#b7a08e", n: null }, ojo: { x: 1.8, y: 3, t: [1.4, 1.2], fila: ["c"], c: "#c03a35" },
  cara: (p, k) => p.box(0, k.y0 + 4.4, k.z + 0.1, 4.8, 0.7, 0.4, mat("#8d857b")), enMano: (p, s, bl) => s > 0 && p.hueso("flor", { p: [0, -bl + 0.4, 0.8], ch: [["rz", "sin", 8, 1500]] }, () => p.box(0, 0, 0.8, 0.5, 3, 0.5, fijo("#4c9a3a")).box(0, 2.6, 0.8, 1.8, 1.4, 1.8, fijo("#d8262b"))),
}));
add(PAC, "golem_nieve", "Golencito de nieve", "Snow golem buddy", () => {
  const p = new Pet("golem_nieve"), n = pelo("#f4f8fa");
  p.hueso("cuerpo", { ch: [["rz", "sin", 2.5, 2600]] }, () => {
    p.box(0, 0, 0, 7.4, 5.4, 7.4, n).box(0, 5.2, 0, 6, 4, 6, n);
    p.both((s) => p.hueso("rama" + s, { p: [2.8 * s, 7.8, 0], r: [0, 0, -18 * s], ch: [["rz", "sin", 14 * s, 1300, s * 0.2], ["rz", "on", 40 * s, 1, 0, 3]] }, () => p.box(2.4 * s, -0.3, 0, 5, 0.7, 0.7, mat("#6d4a2b")).box(4 * s, 0.2, 0, 0.6, 1.8, 0.6, mat("#6d4a2b"))));
    cabeza(p, [0, 9, 0], () => { const c = "#e07a1c"; p.box(0, 0, 0, 7.4, 6.4, 7, { all: rayas(c, "#c26313", 2, "z"), front: dibujo(["cccccccc", "cccccccc", "cnnccnnc", "cnnccnnc", "ccccnccc", "cncnncnc", "ccnnnncc"].map((r) => r.slice(0, 8)), { n: "#3a1a08" }, c) }); p.box(0, 6.2, 0, 1.4, 1.4, 1.4, mat("#5c7a2c")); p.ancla("cabeza", [0, 6.4, 0], 0.92).ancla("ojos", [0, 4, 3.6], 0.92); });
    p.ancla("cuello", [0, 8.6, 0], 0.8);
  });
  return p;
});
add(PAC, "calamarcito", "Calamarcito brillante", "Glow squid", () => {
  const p = new Pet("calamarcito"), c = "#2fae9c";
  p.hueso("cuerpo", { p: [0, 4.6, 0], ch: [["ty", "sin", 1.1, 2000], ["sy", "sin", 0.07, 2000, 0.2], ["rz", "sin", 5, 3100]] }, () => {
    p.box(0, 0, 0, 6.4, 7.6, 6.4, manchas(c, "#8ff0d6", 0.16, "#1e7f78"), G); ojos(p, { x: 1.7, y: 2, z: 3.2, t: [2, 2.2], parpado: c, brillo: "#e6fff8", glow: true });
    for (let i = 0; i < 8; i++) { const a = (i / 8) * Math.PI * 2; p.hueso("t" + i, { p: [Math.sin(a) * 2.4, 0.2, Math.cos(a) * 2.4], ch: [["rx", "sin", 20 * Math.cos(a), 2000, 0.15], ["rz", "sin", -20 * Math.sin(a), 2000, 0.15], ["rx", "on", 14 * -Math.cos(a), 1], ["rz", "on", 14 * Math.sin(a), 1]] }, () => p.box(0, -4.6, 0, 1.1, 4.8, 1.1, mat("#23948a"), G)); }
    p.ancla("cabeza", [0, 7.6, 0], 0.8).ancla("ojos", [0, 3.2, 3.4], 0.8).ancla("cuello", [0, 0.8, 0], 0.85);
  });
  return p;
});

// ---------- Hostiles ----------
add(HOS, "creepercito", "Creepercito", "Mini creeper", () => {
  const p = new Pet("creepercito"), m = manchas("#58a944", "#8fd07a", 0.24, "#3d8433");
  for (const [x, z, k] of [[1.6, 1.8, 0], [-1.6, 1.8, 0.5], [1.6, -1.8, 0.5], [-1.6, -1.8, 0]]) p.hueso(`pata${x}${z}`, { p: [x, 2.4, z * 0.8], ch: [["rx", "sin", 28, 840, k, 2], ["rx", "on", 20 * Math.sign(z), 1, 0, 3]] }, () => p.box(0, -2.4, z * 0.2, 2.8, 2.8, 2.8, { all: m, bottom: mat("#2c3b2a") }));
  p.hueso("cuerpo", { p: [0, 2.4, 0], ch: [["sx", "sin", 0.02, 1800], ["sx", "flick", 0.16, 9000], ["sy", "flick", 0.1, 9000]] }, () => {
    p.box(0, 0, 0, 5, 6, 3.2, m);
    cabeza(p, [0, 5.8, 0], () => { p.box(0, 0, 0, 8.4, 8, 8, m); p.box(0, 0.8, 4, 6, 5.6, 0.3, { front: fijoArte(["nn..nn", "nw..wn", "..nn..", ".nnnn.", ".nnnn.", ".n..n."], { n: "#141a14", w: "#e8ffe0" }) }); p.ancla("cabeza", [0, 8, 0], 1.05).ancla("ojos", [0, 5.4, 4.2], 1.05); });
    p.ancla("cuello", [0, 5.2, 0], 0.75);
  });
  return p;
});
add(HOS, "zombicito", "Zombicito", "Mini zombie", () => bipedo("zombicito", { c: "#5f9b4c", ropa: "#2b9ea0", pantalon: "#40459b", zapato: "#4a4a52", brazos: "zombi", mc: manchas("#5f9b4c", "#4a7f3c", 0.16), hocico: { w: 2, h: 1, d: 0.5, y: 1.2, c: "#4a7f3c", n: null }, ojo: { c: "#14181a" } }));
add(HOS, "ahogadito", "Ahogadito", "Little drowned", () => bipedo("ahogadito", { c: "#5fae9c", ropa: "#7a8f5a", m: manchas("#7a8f5a", "#4f6b48", 0.3), pantalon: "#4a6a72", brazos: "zombi", mc: manchas("#5fae9c", "#3f8a7f", 0.2), ojo: { c: "#0e3a44", iris: "#5ff0e4", brillo: "#d9fffb", glow: true }, hocico: { w: 2, h: 1, d: 0.5, y: 1.2, c: "#3f8a7f", n: null }, cara: (p, k) => p.box(1, k.y0 + k.h - 0.1, 0, 5, 0.7, 5, mat("#4f8a48")).box(4.1, k.y0 + 3, 0.4, 0.4, 4.4, 2, mat("#4f8a48")) }));
const hueso = (id, c, o = {}) => bipedo(id, { c, ropa: c, cuerpo: [4.4, 4.8, 2.4], m: rayas(c, osc(c, 0.42), 2, "y"), patas: [1.3, 3.2], brazo: [1.3, 5], pantalon: c, zapato: osc(c, 0.15), mc: manchas(c, osc(c, 0.1), 0.2), ojo: { x: 2.1, y: 2.4, t: [2, 2], c: "#22242a", fila: ["cc", "cw"], brillo: "#5a5d66" }, cara: (p, k) => { p.box(0, k.y0 + 1.7, k.z + 0.05, 1.2, 1, 0.2, fijo("#3a3c43")).box(0, k.y0 + 0.5, k.z + 0.05, 5, 0.6, 0.2, fijo("#4a4c54")); o.cara?.(p, k); }, extra: o.extra, enMano: o.enMano });
const arco = (p, s, bl) => s > 0 && p.at({ pos: [0, -bl + 0.8, 1], r: [80, 0, 0] }, () => p.box(0, -2.8, 0.9, 0.7, 2, 0.7, mat("#7d5530"), { r: [-24, 0, 0] }).box(0, -1, 1.2, 0.7, 2.4, 0.7, mat("#8a5f38")).box(0, 1.2, 0.9, 0.7, 2, 0.7, mat("#7d5530"), { r: [24, 0, 0] }).box(0, -2.6, -0.1, 0.25, 5.6, 0.25, mat("#e6e2da")));
add(HOS, "esqueletito", "Esqueletito", "Mini skeleton", () => hueso("esqueletito", "#cfcfca", { enMano: arco }));
add(HOS, "esqueletito_hielo", "Esqueletito helado", "Frozen skeleton", () => hueso("esqueletito_hielo", "#a9bfc4", { enMano: arco, cara: (p, k) => p.box(0, k.y0 + k.h - 1.6, 0, 8.7, 2.1, 7.7, manchas("#5f7c86", "#4b656f", 0.3)).both((s) => p.box(4.1 * s, k.y0 + 2, -0.8, 0.6, 4, 5, mat("#5f7c86"))), extra: (p) => p.box(0, 1.4, 0, 5, 3.6, 3, manchas("#5f7c86", "#4b656f", 0.3)) }));
export const arana = (id, o) => {
  const p = new Pet(id);
  p.hueso("cuerpo", { p: [0, 2.6, 0], ch: [["ty", "sin", 0.3, 1700], ["ty", "beat", 0.7, 300, 0, 2]] }, () => {
    p.box(0, 0, -4.4, 7, 5, 7, o.m ?? mat(o.c)).box(0, 0.6, 0, 4, 3, 3, mat(o.c));
    for (let i = 0; i < 4; i++) p.both((s) => p.hueso(`pata${i}${s}`, { p: [1.8 * s, 2, 1 - i * 0.8], r: [0, (-34 + i * 24) * s, 24 * s], ch: [["rz", "sin", 5 * s, 1700, i * 0.2], ["ry", "sin", 18, 420, i * 0.25 + (s > 0 ? 0 : 0.5), 2], ["rz", "on", 26 * s, 1, 0, 3], ...(i === 0 && s > 0 ? [["rz", "flick", 22, 4100]] : [])] }, () => p.box(2.2 * s, -0.4, 0, 4.6, 0.9, 0.9, mat(o.pata ?? o.c)).at({ pos: [4.4 * s, 0, 0], r: [0, 0, -76 * s] }, () => p.box(2.2 * s, -0.4, 0, 4.8, 0.8, 0.8, mat(o.pata ?? o.c)))));
    cabeza(p, [0, 1.6, 1.2], () => { p.box(0, -1.6, 2.4, 6.4, 5, 5, mat(o.c)); o.ojos(p, 4.9); p.both((s) => p.hueso("colmillo" + s, { p: [1.2 * s, -1, 4.9], ch: [["rx", "sin", 14, 900, s * 0.25]] }, () => p.box(0, -1.4, 0, 0.8, 1.6, 0.8, fijo("#3a2a28")))); p.ancla("cabeza", [0, 3.4, 2.4], 0.8).ancla("ojos", [0, 1.8, 5.1], 0.8); });
    p.ancla("cuello", [0, 1.8, 1.2], 0.6);
  });
  return p;
};
const ojosArana = (p, z) => { ojos(p, { x: 1.3, y: 0.8, z, t: [1.7, 1.7], c: "#a30f17", iris: "#ff3b3b", brillo: "#ffd0c8", parpado: "#3b332e", glow: true }); for (const [x, y] of [[2.6, 1.6], [2.4, 0], [1, 2.8]]) p.both((s) => p.box(x * s, y, z + 0.1, 0.8, 0.8, 0.3, fijo("#e02a2a"), G)); };
add(HOS, "aranita", "Arañita", "Little spider", () => arana("aranita", { c: "#3b332e", m: manchas("#3b332e", "#5a4d44", 0.2), ojos: ojosArana }));
add(HOS, "endercito", "Endercito", "Little ender", () => {
  const p = new Pet("endercito"), c = "#15141a", o = "#24222c";
  p.both((s) => p.hueso("pata" + s, { p: [1 * s, 5.4, 0], ch: [["rx", "sin", 22, 840, s * 0.25, 2]] }, () => p.box(0, -5.4, 0, 1.2, 5.8, 1.2, mat(c))));
  p.hueso("cuerpo", { p: [0, 5.2, 0], ch: [["rz", "sin", 2, 2700], ["tx", "flick", 0.7, 5300]] }, () => {
    p.box(0, 0, 0, 4.4, 4.4, 2.4, mat(c));
    p.both((s) => p.hueso("brazo" + s, { p: [2.7 * s, 4, 0], r: [-38, 0, 0], ch: [["rx", "sin", 4, 2700, s * 0.2]] }, () => p.box(0, -6, 0, 1.1, 6.4, 1.1, mat(c))));
    p.hueso("bloque", { p: [0, -0.4, 4], ch: [["ry", "sin", 8, 2700], ["ty", "sin", 0.3, 2700]] }, () => p.box(0, 0, 0, 3.8, 3.8, 3.8, { all: mat("#8a5f3c"), top: mat("#6fae3f"), front: dibujo(["gggg", "gbgb", "bbbb", "bbbb"], { g: "#6fae3f" }, "#8a5f3c"), left: dibujo(["gggg", "bgbb", "bbbb", "bbbb"], { g: "#6fae3f" }, "#8a5f3c"), right: dibujo(["gggg", "bbgb", "bbbb", "bbbb"], { g: "#6fae3f" }, "#8a5f3c") }));
    cabeza(p, [0, 4.4, 0], () => { p.box(0, 0, 0, 7, 6.4, 6.6, mat(o)); ojos(p, { x: 2, y: 2.6, z: 3.3, t: [2.8, 1], fila: ["mpm"], pal: { m: "#e08cff", p: "#fbe4ff" }, c: "#b23bff", parpado: o, glow: true }); p.ancla("cabeza", [0, 6.4, 0], 0.88).ancla("ojos", [0, 3.2, 3.5], 0.88); });
    p.ancla("cuello", [0, 3.8, 0], 0.62);
  });
  p.hueso("chispas", { p: [0, 8, 0], ch: [["ry", "spin", 1, 5200], ["ty", "sin", 1.6, 2300]] }, () => { for (let i = 0; i < 4; i++) p.at({ r: [0, i * 90, 0] }, () => p.box(5.2, (i % 2) * 4 - 3, 0, 0.7, 0.7, 0.7, fijo(i % 2 ? "#d970ff" : "#8f2ad6"), G)); });
  return p;
});
const cubo = (id, c, dentro, o = {}) => {
  const p = new Pet(id);
  p.hueso("cuerpo", { ch: [["sy", "sin", 0.08, 1300], ["sx", "sin", 0.06, 1300, 0.5], ["sz", "sin", 0.06, 1300, 0.5], ["ty", "beat", 2.2, 520, 0, 2], ["sy", "on", 0.2, 1, 0, 3]] }, () => {
    p.box(0, 0.4, 0, 8.4, 8, 8.4, o.m ?? mat(c), o.g); if (o.m2) p.box(0, 2, 0, 8.7, 0.9, 8.7, o.m2, G).box(0, 5, 0, 8.7, 0.9, 8.7, o.m2, G);
    p.box(0, 0, 0, 7, 0.8, 7, mat(dentro));
    ojos(p, { x: 2.2, y: 3.8, z: 4.2, t: [2, 2.2], parpado: c, ...o.ojo }); p.hueso("boca", { p: [0.4, 2.6, 4.3], ch: [["sy", "hold", 0.5, 2100]] }, () => p.box(0, -0.6, 0, 2, 1.1, 0.3, fijo(osc(dentro, 0.5))));
    p.ancla("cabeza", [0, 8.4, 0], 1.05).ancla("ojos", [0, 5, 4.5], 1.05).ancla("cuello", [0, 1.4, 0], 1.12);
    o.extra?.(p);
  });
  return p;
};
add(HOS, "babosin", "Babosín", "Little slime", () => cubo("babosin", "#79c865", "#4c9a40", { m: manchas("#79c865", "#a4e48c", 0.2, "#62b050"), extra: (p) => { for (const [i, x, y, z] of [[0, 2.6, 8.2, 2], [1, -2.8, 8.2, -1]]) p.hueso("gota" + i, { p: [x, y, z], ch: [["sy", "sin", 0.5, 1300, i * 0.4]] }, () => p.box(0, 0, 0, 1.6, 0.9, 1.6, mat("#a4e48c"))); } }));
add(HOS, "brujita", "Brujita", "Little witch", () => bipedo("brujita", {
  c: "#c9a08a", ropa: "#5a2f78", pantalon: "#46245e", zapato: "#2b2230", mano: "#c9a08a", cab: [7, 7, 6.4], hocico: { w: 1.6, h: 2.6, d: 1.4, y: 0.8, c: "#b58873", n: "#6fae4a", nw: 0.8, nh: 0.8 }, ojo: { x: 2, y: 3, iris: "#a04fd6" }, saluda: 1,
  cara: (p, k) => { const m = mat("#352a45"); p.hueso("sombrero", { p: [0, k.y0 + k.h, 0], ch: [["rz", "sin", 3, 2300]] }, () => { p.box(0, -0.3, 0, 10.4, 1, 10, m).box(0, 0.5, 0, 6, 1.4, 6, mat("#4a9a46")).box(0, 1.8, 0, 6, 1.4, 6, m); p.droop(3, [[4.6, 2, 6, -6], [3.2, 2, 12, -10], [1.8, 1.8, 20, -14]], m); }); },
  enMano: (p, s, bl) => s > 0 && p.hueso("pocion", { p: [0, -bl + 0.4, 0.8], ch: [["rz", "sin", 9, 1200]] }, () => p.box(0, -0.6, 0.8, 2.2, 2.2, 2.2, fijo("#e84fb5"), G).box(0, 1.6, 0.8, 1, 1, 1, fijo("#d8e4ea"))),
}));
add(HOS, "fantasmin", "Fantasmín nocturno", "Night phantom", () => {
  const p = new Pet("fantasmin"), c = "#4a5fa5", d = "#36478a";
  p.hueso("cuerpo", { p: [0, 5, 0], ch: [["ty", "sin", 1.2, 1900], ["rx", "sin", 6, 1900, 0.2], ["rz", "sin", 6, 3700]] }, () => {
    p.box(0, 0, -1.4, 4, 2.6, 7, mat(c)).box(0, -0.4, -1.4, 2.8, 0.6, 6, rayas("#8fa0cf", "#6b7db5", 2, "z"));
    p.both((s) => p.hueso("ala" + s, { p: [2 * s, 1.8, -0.6], ch: [["rz", "sin", 24 * s, 1900, 0.05]] }, () => { p.box(2.2 * s, -0.3, 0, 4.8, 0.7, 5.4, mat(d)); p.hueso("ala2" + s, { p: [4.5 * s, 0, 0], ch: [["rz", "sin", 30 * s, 1900, -0.12]] }, () => p.box(2.4 * s, -0.3, -0.4, 5, 0.6, 4.4, mat(d)).box(5.2 * s, -0.3, -1.4, 1.6, 0.6, 2, mat("#8fa0cf"))); }));
    cola(p, { p: [0, 1.4, -4.8], segs: [[2.4, 3.4, 1.2, c], [1.2, 3.2, 0.9, d]], eje: "rx", amp: 16, ms: 1900 });
    cabeza(p, [0, 0.8, 1.8], () => { p.box(0, -1.2, 2, 6.4, 4, 5, mat(c)); ojos(p, { x: 2, y: 0.5, z: 4.5, t: [1.9, 1.2], fila: ["gw"], pal: { g: "#6dff5a", w: "#eaffd0" }, c: "#3fc72e", parpado: c, glow: true }); p.both((s) => p.box(2 * s, -2, 4, 0.7, 1, 0.7, fijo("#f1efe6"))); p.ancla("cabeza", [0, 2.8, 2], 0.8).ancla("ojos", [0, 1.1, 4.7], 0.8); });
    p.ancla("cuello", [0, 1.2, 1.6], 0.55);
  });
  return p;
});
add(HOS, "guardiancito", "Guardiancito", "Little guardian", () => {
  const p = new Pet("guardiancito"), c = "#5f9a8c";
  p.hueso("cuerpo", { p: [0, 2.4, 0], ch: [["ty", "sin", 0.9, 2400], ["ry", "sin", 9, 3600]] }, () => {
    p.box(0, 0, 0, 8, 8, 8, manchas(c, "#cfe3d2", 0.12, "#47796d")).box(0, -0.7, 0, 6.4, 9.4, 6.4, mat("#47796d"));
    p.hueso("ojo", { p: [0, 4, 4], ch: [["tx", "hold", 1.1, 1900], ["sy", "blink", -0.9, 3100]] }, () => p.box(0, -1.6, 0.1, 3.4, 3.2, 0.4, { front: fijoArte(["wppw", "pccp", "pccp", "wppw"], { w: "#f3efe2", p: "#d9693a", c: "#2a1210" }), all: fijo("#f3efe2") }));
    let i = 0;
    for (const [x, y, z, rx, rz] of [[0, 8.4, 0, 0, 0], [4, 7.6, 0, 0, -48], [-4, 7.6, 0, 0, 48], [4.2, 4, 0, 0, -90], [-4.2, 4, 0, 0, 90], [4, 0.6, 0, 0, -130], [-4, 0.6, 0, 0, 130], [0, 7.6, -4, -48, 0], [0, 0.6, -4, -130, 0], [0, -0.4, 0, 180, 0]]) p.hueso("pua" + i, { p: [x, y, z], r: [rx, 0, rz], ch: [["sy", "sin", 0.4, 2400, i++ * 0.11]] }, () => p.box(0, 0, 0, 1.2, 2.4, 1.2, mat("#d98c4a")));
    cola(p, { p: [0, 4, -4], segs: [[3, 2.6, 3, c], [2, 2.4, 2, c], [0.8, 2.4, 4, "#d98c4a"]], amp: 20, ms: 1200 });
    p.ancla("cabeza", [0, 8.4, 0], 1).ancla("ojos", [0, 4.4, 4.6], 1).ancla("cuello", [0, 1, 0], 1.08);
  });
  return p;
});
add(HOS, "guardasculk", "Guardián del eco", "Echo warden", () => bipedo("guardasculk", {
  c: "#0f4852", ropa: "#0c3a44", cuerpo: [8, 7, 4.6], m: dibujo(["dddddddd", "dbbbbbbd", "dbccccbd", "dbbbbbbd", "dbccccbd", "dbbbbbbd", "dddddddd"], { b: "#d6cba8", c: "#1fc0c8" }, "#0c3a44"), patas: [2.6, 3], brazo: [2.4, 8], mano: "#d6cba8", cab: [7.6, 7, 5.4], ojo: null, pantalon: "#0c3a44",
  cara: (p, k) => {
    p.box(0, k.y0 + 0.4, k.z + 0.1, 5, 1.4, 0.4, mat("#d6cba8")).box(0, k.y0 + 2.4, k.z + 0.05, 5.6, 2.6, 0.2, manchas("#0a2a33", "#12606b", 0.3));
    p.both((s) => p.hueso("cuerno" + s, { p: [3.4 * s, k.y0 + 5, -0.4], ch: [["rz", "flick", 14 * s, 2600, s * 0.2], ["rz", "sin", 4 * s, 1400]] }, () => p.box(1.8 * s, -0.6, 0, 3.6, 1.6, 0.9, mat("#1a8f98"), G).box(3 * s, 0.6, 0, 1.4, 3.4, 0.9, mat("#2fe0e6"), G).box(1.4 * s, 0.6, 0, 1, 1.6, 0.9, mat("#1a8f98"), G)));
  }, extra: (p, k) => p.hueso("latido", { p: [0, 3.6, k.d / 2], ch: [["sx", "beat", 0.35, 1100], ["sy", "beat", 0.35, 1100]] }, () => p.box(0, -1, 0.1, 2.2, 2, 0.4, fijo("#5ff6ff"), G)),
}));
add(HOS, "duendecillo", "Duendecillo travieso", "Naughty vex", () => {
  const p = new Pet("duendecillo"), c = "#9db7cf";
  p.hueso("cuerpo", { p: [0, 3.4, 0], ch: [...flota(1.3, 1500), ["rz", "hold", 14, 1900]] }, () => {
    p.box(0, 0.4, 0, 3.2, 3.8, 2.2, mat(c)).box(0, -1.2, 0, 2.2, 1.8, 1.6, mat(osc(c, 0.15)));
    p.both((s) => { p.hueso("ala" + s, { p: [0.8 * s, 3.2, -1.1], r: [0, 24 * s, 0], ch: [["ry", "sin", 32 * s, 200]] }, () => p.box(2.4 * s, -2, 0, 4.6, 4, 0.4, mat("#cfe0ec"))); p.hueso("brazo" + s, { p: [1.9 * s, 3.4, 0], r: [s > 0 ? -80 : -20, 0, 8 * s], ch: [["rx", "sin", 14, 900, s * 0.2]] }, () => { p.box(0, -2.8, 0, 1, 3, 1, mat(c)); if (s > 0) p.box(0, -3, 2.4, 0.5, 1, 4.6, mat("#c9d2da")).box(0, -3, 0.2, 0.7, 1.8, 0.7, mat("#7d5a34")); }); });
    cabeza(p, [0, 4, 0], () => { p.box(0, 0, 0, 6, 5.4, 5.6, mat(c)); ojos(p, { x: 1.7, y: 1.8, z: 2.8, t: [1.9, 1.6], c: "#7a1f28", iris: "#ff5a5a", parpado: c, glow: true }); p.box(0, 0.7, 2.8, 2.6, 0.5, 0.2, fijo("#4a5f78")); orejas.lado(p, { w: 2.9, y: 2.8, z: 0, c, l: 2, g: 1.4, a: 24 }); p.ancla("cabeza", [0, 5.4, 0], 0.75).ancla("ojos", [0, 2.8, 3], 0.75); });
    p.ancla("cuello", [0, 3.4, 0], 0.5);
  });
  return p;
});
add(HOS, "brisita", "Brisita", "Little breeze", () => {
  const p = new Pet("brisita"), c = "#8f9ce0";
  p.hueso("cuerpo", { p: [0, 0, 0], ch: flota(0.7, 1700) }, () => {
    for (const [i, y, r, ms] of [[0, 0.4, 2.4, 900], [1, 2.4, 3.6, 1200], [2, 4.6, 4.8, 1500]]) p.hueso("viento" + i, { p: [0, y, 0], ch: [["ry", "spin", 1, ms], ["tx", "sin", 0.6, 1100, i * 0.3]] }, () => { for (let k = 0; k < 4; k++) p.at({ r: [0, k * 90, 0] }, () => p.box(0, 0, r, r * 1.3, 1.3, 0.5, mat(i % 2 ? "#dfe6ff" : "#b9c4f5"), G)); });
    p.hueso("varas", { p: [0, 5.6, 0], ch: [["ry", "spin", -1, 2600]] }, () => { for (let k = 0; k < 3; k++) p.at({ r: [0, k * 120, 0] }, () => p.box(0, -2.4, 2.8, 1.2, 4, 1.2, rayas("#5b6ad0", "#8fa2ff", 2, "y"), G)); });
    cabeza(p, [0, 7.4, 0], () => { p.box(0, 0, 0, 7.4, 6.4, 7, dibujo(["dddddddd", "dddddddd", "dccccccd", "cccccccc", "cccccccc", "cccccccc"], { d: "#4a55a8" }, c)); ojos(p, { x: 2, y: 2, z: 3.5, t: [2.2, 1.6], brillo: "#ffffff", c: "#1f2a7a", iris: "#cfe2ff", parpado: c, glow: true }); p.ancla("cabeza", [0, 6.4, 0], 0.92).ancla("ojos", [0, 3, 3.7], 0.92); });
    p.ancla("cuello", [0, 6.8, 0], 0.85);
  });
  return p;
});
add(HOS, "crujidor", "Crujidorcito", "Little creaker", () => bipedo("crujidor", {
  c: "#5c5456", ropa: "#5c5456", m: rayas("#5c5456", "#3f3a3d", 2, "z"), cuerpo: [4.6, 6, 3.4], patas: [1.7, 3.8], brazo: [1.4, 7], mano: "#8a8280", cab: [6.6, 7.6, 5.6], mc: rayas("#6b6264", "#463f43", 3, "z"), ojo: { x: 1.6, y: 3.4, t: [1.6, 1.6], c: "#ff8a1f", iris: "#ffc04a", brillo: "#fff1b8", glow: true }, cp: "#5c5456",
  cara: (p, k) => { p.path([[-1.8, k.y0 + k.h, 0], [-2.6, k.y0 + k.h + 2.4, 0.2], [-4.4, k.y0 + k.h + 3.4, 0]], 1.1, 0.8, mat("#463f43")); p.path([[1.6, k.y0 + k.h, 0], [1.8, k.y0 + k.h + 1.8, -0.4], [3.4, k.y0 + k.h + 3.6, -0.4]], 1.1, 0.8, mat("#463f43")); p.box(0, k.y0 + 1.4, k.z + 0.05, 3, 1, 0.2, fijo("#1e1b1d")); }, extra: (p, k) => p.box(0.4, 3, k.d / 2 + 0.1, 1.4, 1.6, 0.4, fijo("#ff9a2e"), G), giro: { ms: 2100, ry: 34 },
}));
add(HOS, "lepismita", "Pececillo de piedra", "Silverfish", () => {
  const p = new Pet("lepismita");
  p.hueso("cuerpo", { p: [0, 0.4, 0], ch: [["ry", "sin", 8, 900]] }, () => {
    const m = rayas("#8f9296", "#6c6f74", 2, "z");
    p.box(0, 0, 0.6, 6.4, 4.4, 4, m).box(0, 4.2, 0.4, 4, 1.4, 2.4, mat("#a4a7ab"));
    cola(p, { p: [0, 2, -1.2], segs: [[5.2, 2.8, 3.6, m], [3.6, 2.6, 2.8, "#8f9296"], [2.2, 2.4, 1.8, "#7d8085"], [1.2, 1.8, 1.2, "#6c6f74"]], amp: 16, ms: 900 });
    cabeza(p, [0, 1.4, 2.4], () => { p.box(0, -1.4, 1.6, 6, 4, 3.6, mat("#a4a7ab")); ojos(p, { x: 1.8, y: 0.4, z: 3.4, t: [1.6, 1.8], parpado: "#a4a7ab" }); p.both((s) => p.hueso("antena" + s, { p: [1.4 * s, 2.4, 3], r: [30, 0, -20 * s], ch: [["rx", "sin", 18, 500, s * 0.2]] }, () => p.box(0, 0, 0, 0.5, 3, 0.5, mat("#6c6f74")))); p.ancla("cabeza", [0, 2.6, 1.6], 0.75).ancla("ojos", [0, 1.4, 3.6], 0.75); });
    p.ancla("cuello", [0, 1.8, 1.8], 0.8);
  });
  return p;
});

// ---------- Nether y End ----------
const gast = (id, c, o = {}) => {
  const p = new Pet(id);
  p.hueso("cuerpo", { p: [0, 4.4, 0], ch: [["ty", "sin", 1.2, 3000], ["rz", "sin", 3, 4100], ["sy", "sin", 0.03, 3000]] }, () => {
    p.box(0, 0, 0, 9, 9, 9, manchas(c, osc(c, 0.08), 0.2)); o.cara(p, 4.5);
    let i = 0; for (const x of [-2.8, 0, 2.8]) for (const z of [-2.8, 0, 2.8]) { const l = 2.4 + ((i * 7) % 5) * 0.6; p.hueso("t" + i, { p: [x, 0.2, z], ch: [["rx", "sin", 16, 2000, i * 0.13], ["rz", "sin", 8, 2600, i * 0.2]] }, () => p.box(0, -l, 0, 1.4, l + 0.2, 1.4, mat(osc(c, 0.05)))); i++; }
    p.ancla("cabeza", [0, 9, 0], 1.12).ancla("ojos", [0, 5.6, 4.7], 1.12).ancla("cuello", [0, 0.8, 0], 1.2); o.extra?.(p);
  });
  return p;
};
add(NET, "lloroncito", "Lloroncito", "Little weeper", () => gast("lloroncito", "#eeeeee", { cara: (p, z) => { ojos(p, { x: 2.4, y: 4.6, z, t: [2.4, 1], fila: ["cc"], c: "#5b5b60", parpado: "#eeeeee" }); p.both((s) => p.box(2.4 * s, 2.4, z, 0.9, 2, 0.2, fijo("#b4b4ba"))); p.hueso("boca", { p: [0, 2.2, z], ch: [["sy", "hold", 0.6, 3100]] }, () => p.box(0, -0.6, 0.05, 1.8, 1.2, 0.2, fijo("#5b5b60"))); } }));
add(NET, "gastito_feliz", "Globito feliz", "Happy floater", () => gast("gastito_feliz", "#f7f3ea", { cara: (p, z) => { ojos(p, { x: 2.5, y: 3.8, z, t: [1.8, 2.2], c: "#33353f", parpado: "#f7f3ea" }); p.box(0, 2.6, z, 2.4, 0.5, 0.2, fijo("#6a5f5c")).both((s) => p.box(1.3 * s, 2.9, z, 0.6, 0.6, 0.2, fijo("#6a5f5c")).box(3.4 * s, 2.6, z, 1.4, 0.9, 0.2, fijo("#f3b3ad"))); }, extra: (p) => p.box(0, 8.8, 0, 7, 0.8, 7, mat("#d8463f")).both((s) => p.box(4.6 * s, 4.4, 0, 0.6, 5, 5, mat("#d8463f")).box(4.9 * s, 5.4, 0, 0.5, 2.6, 2.6, mat("#8a5a34"))) }));
add(NET, "llamita", "Llamita", "Little blaze", () => {
  const p = new Pet("llamita");
  p.hueso("cuerpo", { ch: flota(0.8, 2100) }, () => {
    for (const [i, y, r, ms] of [[0, 1, 2, 1900], [1, 4.4, 4, 2500]]) p.hueso("varas" + i, { p: [0, y, 0], ch: [["ry", "spin", i ? -1 : 1, ms], ["ty", "sin", 0.6, 1300, i * 0.4]] }, () => { for (let k = 0; k < 4; k++) p.at({ r: [0, k * 90, 0] }, () => p.box(0, -0.6, r, 1.4, 4, 1.4, rayas("#f0a51f", "#ffd95a", 2, "y"), G)); });
    p.hueso("humo", { p: [0, 4, 0], ch: [["ty", "sin", 0.8, 900], ["ry", "spin", 1, 3300]] }, () => p.box(0, 0, 0, 2, 2, 2, mat("#ff8a1f"), G).box(1, 2, 0.4, 1, 1.2, 1, mat("#ffd95a"), G));
    cabeza(p, [0, 7.6, 0], () => { p.box(0, 0, 0, 7.6, 7, 7.2, dibujo(["oooooooo", "yooyooyo", "yyyyyyyy", "yyyyyyyy", "yyyyyyyy", "oyyyyyyo", "oooyyooo"], { o: "#d9801a" }, "#f2c12e"), G); ojos(p, { x: 2, y: 2.4, z: 3.6, t: [2, 1.6], c: "#4a2208", iris: "#8a3d0c", parpado: "#d9801a" }); p.ancla("cabeza", [0, 7, 0], 0.95).ancla("ojos", [0, 3.4, 3.8], 0.95); });
    p.ancla("cuello", [0, 7.2, 0], 0.6);
  });
  return p;
});
add(NET, "magmin", "Magmín", "Little magma", () => cubo("magmin", "#4a1a10", "#f07a1c", { m: manchas("#4a1a10", "#2e0f0a", 0.3, "#6b2714"), m2: manchas("#ff9a2e", "#ffd34a", 0.4), ojo: { c: "#c2350f", iris: "#ffcf3a", brillo: "#fff6b8", glow: true } }));
add(NET, "piglincito", "Piglincito", "Little piglin", () => bipedo("piglincito", {
  c: "#e7a277", ropa: "#6b4a2a", pantalon: "#4a3a30", cab: [9, 7, 6.8], hocico: { w: 4, h: 3, d: 1, y: 0.4, m: dibujo(["cccc", "ncco", "cccc"].map((r) => r.replace("o", "n")), { n: "#8a4a3a" }, "#d98a62"), n: null }, ojo: { x: 3, y: 3 }, orejas: { caida: { w: 4, l: 4.4, g: 3, a: 26, c: "#d98a62" } }, m: dibujo(["cccccc", "gccccg", "cggggc", "cccccc"], { g: "#f3c33c" }, "#6b4a2a"),
  cara: (p, k) => p.both((s) => p.box(2.4 * s, k.y0 + 0.6, k.z + 0.5, 0.8, 1.5, 0.8, fijo("#f3ead4"))), enMano: (p, s, bl) => s > 0 && p.box(0, -bl + 0.4, 1.4, 1.2, 1, 2.6, fijo("#f7c93a")),
}));
add(NET, "jabaliroso", "Jabaliroso", "Little hoglin", () => cuadrupedo("jabaliroso", {
  c: "#c56f52", cuerpo: [7.4, 6.4, 8.6], pata: "#a0513a", pie: "#5a2f26", cab: [8, 5.4, 7], cz: 2, giro: { rx: 10 }, hocico: { w: 5, h: 2.6, d: 1.2, y: 0.2, c: "#a0513a", n: "#4f261c", nw: 3, nh: 0.8 }, ojo: { x: 3, y: 2.6, t: [1.6, 1.6] }, orejas: { lado: { w: 3.8, y: 4, l: 3.4, a: -22, i: null } },
  cara: (p, k) => p.both((s) => p.box(3.4 * s, k.y0 + 0.6, k.z - 0.4, 1.1, 3.6, 1.1, fijo("#efe6cf"))), extra: (p, k) => p.box(0, k.h - 0.2, 0.4, 1.4, 1.8, 7, pelo("#e8c79a", 0.16)), cola: { r: [20, 0, 0], segs: [[1, 2, 1, "#a0513a"]] },
}));
add(NET, "lavacaminante", "Lavacaminante", "Lava strider", () => {
  const p = new Pet("lavacaminante"), c = "#a83a3f";
  p.both((s) => p.hueso("pata" + s, { p: [2 * s, 5, 0], ch: [["rx", "sin", 26, 840, s * 0.25, 2], ["rx", "on", 22 * s, 1, 0, 3]] }, () => p.box(0, -5, 0, 1.9, 5.4, 1.9, mat("#7d2a33")).box(0, -5, 0.4, 2.4, 0.8, 2.8, mat("#5c1f28"))));
  p.hueso("cuerpo", { p: [0, 4.6, 0], ch: [["ry", "hold", 18, 4100], ["rz", "sin", 3, 1900], ["ty", "sin", 0.3, 1900]] }, () => {
    p.box(0, 0, 0, 8.6, 7.6, 8, { all: manchas(c, "#8d2c34", 0.2), bottom: mat("#c9a8a0") }); ojos(p, { x: 3, y: 3.4, z: 4, t: [1.6, 1.6], c: "#e8d9c8", fila: ["ec", "cc"], pal: { e: "#ffffff" }, parpado: c }); p.box(0, 2, 4, 5, 0.6, 0.2, fijo("#4a141c"));
    for (let i = 0; i < 3; i++) p.both((s) => p.hueso(`pelo${i}${s}`, { p: [4.2 * s, 6.4 - i * 2, -1], r: [0, 0, (14 + i * 12) * s], ch: [["rz", "sin", 12 * s, 1500, i * 0.18]] }, () => p.box(1.8 * s, -0.25, 0, 3.8, 0.5, 2.6, pelo("#c9707a", 0.12))));
    p.ancla("cabeza", [0, 7.6, 0], 1.05).ancla("ojos", [0, 4.2, 4.2], 1.1).ancla("cuello", [0, 0.8, 0], 1.12);
  });
  return p;
});
add(NET, "carboncito", "Esqueletito de carbón", "Coal skeleton", () => hueso("carboncito", "#3a3a3e", { enMano: (p, s, bl) => s > 0 && p.box(0, -bl + 0.2, 2.6, 0.7, 1.1, 5.4, mat("#6a6a70")).box(0, -bl + 0.2, 0.6, 0.9, 2.4, 0.8, mat("#4a3423")) }));
add(NET, "marchitin", "Marchitín", "Little wither", () => {
  const p = new Pet("marchitin"), c = "#26262c", ojo = (n) => ({ x: 1.7, y: 2, t: [1.8, 1.4], c: "#cfe8ff", fila: ["wc"], brillo: "#ffffff", parpado: c, glow: true, n });
  p.hueso("cuerpo", { p: [0, 2, 0], ch: flota(1, 2300) }, () => {
    p.box(0, 0, 0, 1.6, 6, 1.6, mat(c)).box(0, 1, 0, 5, 1, 1.6, mat("#3a3a42")).box(0, 2.8, 0, 5, 1, 1.6, mat("#3a3a42")).box(0, 5, 0, 10, 1.8, 1.8, mat(c));
    cola(p, { p: [0, 0.6, 0], r: [-50, 0, 0], segs: [[1.4, 2.4, 1.4, c], [1.1, 1.8, 1.1, c]], eje: "rx" });
    const boca = (z) => p.box(0, 0.6, z, 3, 0.7, 0.2, fijo("#cfd3da"), G);
    cabeza(p, [0, 6.6, 0], () => { p.box(0, 0, 0, 6.4, 6, 6, mat(c)); ojos(p, { ...ojo(""), z: 3 }); boca(3); p.ancla("cabeza", [0, 6, 0], 0.8).ancla("ojos", [0, 2.8, 3.2], 0.8); });
    p.both((s) => p.hueso("cabeza" + s, { p: [5.2 * s, 5.4, 0.6], ch: [["ry", "hold", 26, 2300 + s * 300, s * 0.3], ["rx", "hold", 12, 1900, s * 0.4]] }, () => { p.box(0, -0.6, 0, 4.4, 4.2, 4.2, mat("#313139")); p.at({ s: 0.7 }, () => ojos(p, { ...ojo("L" + s), z: 3, y: 1.4, parpado: undefined })); p.box(0, 0, 2.1, 2, 0.5, 0.2, fijo("#cfd3da"), G); }));
    p.ancla("cuello", [0, 5.6, 0], 0.5);
  });
  return p;
});
add(NET, "cajita_end", "Cajita del End", "End shell", () => {
  const p = new Pet("cajita_end"), c = "#9a6a9e", d = "#7d4f83", m = manchas(c, d, 0.25);
  p.box(0, 0, 0, 9, 4, 9, m).box(0, 3.6, 0, 7.4, 0.8, 7.4, mat("#5a3560"));
  cabeza(p, [0, 3.6, 0], () => { p.box(0, 0, 0, 5, 4.4, 5, mat("#e8d98a")); ojos(p, { x: 1.4, y: 1.2, z: 2.5, t: [1.5, 1.8], parpado: "#e8d98a" }); p.ancla("ojos", [0, 2.2, 2.7], 0.62); }, { ry: 40, ms: 2600 });
  p.hueso("tapa", { p: [0, 5.4, -4.5], ch: [["rx", "hold", -9, 3300], ["rx", "on", -12, 1], ["ty", "sin", 0.7, 2600], ["ty", "on", 1.2, 1]] }, () => { p.box(0, 0, 4.5, 9.4, 4.6, 9.4, m).box(0, 4.5, 4.5, 6, 0.8, 6, mat(c)); p.ancla("cabeza", [0, 5.2, 4.5], 1.1); });
  p.ancla("cuello", [0, 1.4, 0], 1.18);
  return p;
});
export const dragon = (id, o) => {
  const p = new Pet(id), c = mat(o.c), al = mat(o.ala);
  p.both((s) => p.hueso("pata" + s, { p: [2.2 * s, 2.4, -0.6], ch: [["rx", "sin", 24, 840, s * 0.25, 2], ["rx", "on", 34, 1, 0, 3]] }, () => p.box(0, -2.4, 0, 2.2, 3, 2.6, c).box(0, -2.4, 1.2, 2.4, 0.9, 1.6, mat(o.garra))));
  p.hueso("cuerpo", { p: [0, 1.8, 0], r: [-26, 0, 0], ch: [["sy", "sin", 0.025, 2400], ["rx", "on", 14, 1, 0, 3]] }, () => {
    p.box(0, 0, 0, 5.6, 6.6, 5, c).box(0, 0.6, 2.4, 3.8, 5.4, 0.5, rayas(o.b, osc(o.b, 0.15), 2, "y")); for (let i = 0; i < 3; i++) p.box(0, 1 + i * 2, -2.8, 0.8, 1.2, 1, mat(o.pua));
    p.both((s) => { p.hueso("brazo" + s, { p: [2.7 * s, 4.6, 1.4], r: [-30, 0, 8 * s], ch: [["rx", "sin", 7, 2100, s * 0.2]] }, () => p.box(0, -2.6, 0, 1.3, 2.8, 1.3, c)); p.hueso("ala" + s, { p: [1.6 * s, 5.6, -2.2], r: [0, 26 * s, 26 * s], ch: [["rz", "sin", 8 * s, 2100], ["rz", "flick", 26 * s, 5100], ["rz", "sin", 38 * s, 300, 0, 3]] }, () => { p.box(2.4 * s, 0, 0, 5, 1, 1, c).box(2.6 * s, -3.4, 0, 4.4, 3.5, 0.4, al); p.hueso("ala2" + s, { p: [4.7 * s, 0.4, 0], r: [0, 14 * s, -14 * s], ch: [["rz", "sin", 10 * s, 2100, -0.12], ["rz", "sin", 30 * s, 300, -0.15, 3]] }, () => p.box(2 * s, -0.4, 0, 4.2, 0.8, 0.8, c).box(1.8 * s, -3.4, 0, 3.6, 3.1, 0.4, al)); }); });
    cola(p, { p: [0, 0.8, -2.2], r: [34, 0, 0], dobla: 10, segs: [[2.6, 3, 2.6, o.c], [2, 2.8, 2, o.c], [1.3, 2.4, 1.3, o.c], [2.4, 1.6, 0.8, o.pua]], amp: 13, ms: 1700 });
    cabeza(p, [0, 6.2, 0.6], () => {
      p.box(0, -0.2, 0.6, 6.6, 5.4, 5.6, c).box(0, -0.2, 4.4, 4.4, 2.8, 2.6, mat(o.hocico ?? o.c)); p.both((s) => p.box(1.2 * s, 2.3, 5, 1, 0.7, 1, mat(o.pua)).box(1.1 * s, 1.5, 5.72, 0.6, 0.6, 0.2, fijo(NEGRO)));
      ojos(p, { x: 2.2, y: 2.4, z: 3.4, t: [1.9, 2], parpado: o.c, ...o.ojo }); cuernos(p, { w: 2, y: 5, z: -0.6, pts: [[0, 0, 0], [0.5, 1.8, -1], [0.8, 3, -2.6]], t: [1.3, 0.7], c: o.cuerno ?? o.pua });
      p.ancla("cabeza", [0, 5.2, 0.8], 0.82).ancla("ojos", [0, 3.3, 3.7], 0.82); o.cara?.(p);
    }, { r: [26, 0, 0] });
    p.ancla("cuello", [0, 5.6, 0.4], 0.74);
  });
  return p;
};
add(NET, "dragoncito_end", "Dragoncito del vacío", "Void dragon", () => dragon("dragoncito_end", { c: "#1f1c26", ala: "#3a3346", b: "#4a4456", garra: "#6a6478", pua: "#8f889c", ojo: { c: "#a22be8", iris: "#f07aff", brillo: "#ffe4ff", glow: true } }));
export const MOBS = L;
