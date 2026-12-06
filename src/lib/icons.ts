// Íconos de instancia estilo Minecraft: bloques, objetos y cabezas de mobs.
//
// Las texturas NO vienen con el launcher (son de Mojang): se leen del juego que el
// jugador ya descargó. Cada textura trae nombres alternativos porque cambian entre
// versiones (por ejemplo "entity/pig/pig_temperate" en 26.x y "entity/pig/pig" en 1.21).

import { api } from "./api";

export type IconGroup = "block" | "item" | "mob";

type Layer = {
  /** Nombres posibles de la textura, en orden de preferencia. */
  tex: string[];
  /** Recorte en la textura. */
  sx: number;
  sy: number;
  w: number;
  h: number;
  /** Posición dentro del ícono. */
  dx?: number;
  dy?: number;
  /** Ancho de textura para el que están pensadas las coordenadas (si cambia, se escalan). */
  base?: number;
};

export type IconDef = { id: string; name: string; group: IconGroup; size: [number, number]; layers: Layer[] };

const flat = (group: IconGroup, key: string, name: string, tex: string): IconDef => ({
  id: `${group}:${key}`,
  name,
  group,
  size: [16, 16],
  // Solo el primer cuadro de 16×16 (algunas texturas son animadas).
  layers: [{ tex: [`${group}/${tex}`], sx: 0, sy: 0, w: 16, h: 16 }],
});

const BLOCKS: [string, string, string][] = [
  ["grass", "Bloque de pasto", "grass_block_side"],
  ["dirt", "Tierra", "dirt"],
  ["stone", "Piedra", "stone"],
  ["cobblestone", "Roca", "cobblestone"],
  ["oak_planks", "Tablones de roble", "oak_planks"],
  ["oak_log", "Tronco de roble", "oak_log"],
  ["cherry_planks", "Tablones de cerezo", "cherry_planks"],
  ["crafting_table", "Mesa de crafteo", "crafting_table_front"],
  ["furnace", "Horno", "furnace_front"],
  ["bookshelf", "Librero", "bookshelf"],
  ["tnt", "TNT", "tnt_side"],
  ["diamond_ore", "Mena de diamante", "diamond_ore"],
  ["diamond_block", "Bloque de diamante", "diamond_block"],
  ["emerald_block", "Bloque de esmeralda", "emerald_block"],
  ["gold_block", "Bloque de oro", "gold_block"],
  ["iron_block", "Bloque de hierro", "iron_block"],
  ["redstone_block", "Bloque de redstone", "redstone_block"],
  ["lapis_block", "Bloque de lapislázuli", "lapis_block"],
  ["netherite_block", "Bloque de netherita", "netherite_block"],
  ["copper_block", "Bloque de cobre", "copper_block"],
  ["amethyst", "Amatista", "amethyst_block"],
  ["obsidian", "Obsidiana", "obsidian"],
  ["netherrack", "Netherrack", "netherrack"],
  ["glowstone", "Piedra luminosa", "glowstone"],
  ["end_stone", "Piedra del End", "end_stone"],
  ["purpur", "Bloque de púrpur", "purpur_block"],
  ["sand", "Arena", "sand"],
  ["bricks", "Ladrillos", "bricks"],
  ["ice", "Hielo", "ice"],
  ["blue_ice", "Hielo azul", "blue_ice"],
  ["pumpkin", "Calabaza", "carved_pumpkin"],
  ["jack_o_lantern", "Calabaza iluminada", "jack_o_lantern"],
  ["melon", "Sandía", "melon_side"],
  ["hay", "Fardo de heno", "hay_block_side"],
  ["sponge", "Esponja", "sponge"],
  ["slime_block", "Bloque de slime", "slime_block"],
  ["moss", "Bloque de musgo", "moss_block"],
  ["mycelium", "Micelio", "mycelium_side"],
  ["note_block", "Bloque musical", "note_block"],
  ["sculk", "Sculk", "sculk"],
];

const ITEMS: [string, string, string][] = [
  ["diamond", "Diamante", "diamond"],
  ["emerald", "Esmeralda", "emerald"],
  ["gold_ingot", "Lingote de oro", "gold_ingot"],
  ["netherite_ingot", "Lingote de netherita", "netherite_ingot"],
  ["diamond_sword", "Espada de diamante", "diamond_sword"],
  ["netherite_sword", "Espada de netherita", "netherite_sword"],
  ["diamond_pickaxe", "Pico de diamante", "diamond_pickaxe"],
  ["bow", "Arco", "bow"],
  ["apple", "Manzana", "apple"],
  ["golden_apple", "Manzana dorada", "golden_apple"],
  ["cookie", "Galleta", "cookie"],
  ["cake", "Pastel", "cake"],
  ["carrot", "Zanahoria", "carrot"],
  ["ender_pearl", "Perla de ender", "ender_pearl"],
  ["ender_eye", "Ojo de ender", "ender_eye"],
  ["nether_star", "Estrella del Nether", "nether_star"],
  ["totem", "Tótem de la inmortalidad", "totem_of_undying"],
  ["blaze_rod", "Vara de blaze", "blaze_rod"],
  ["slime_ball", "Bola de slime", "slime_ball"],
  ["heart_of_the_sea", "Corazón del mar", "heart_of_the_sea"],
  ["elytra", "Élitros", "elytra"],
  ["xp_bottle", "Frasco de experiencia", "experience_bottle"],
  ["book", "Libro", "book"],
  ["name_tag", "Etiqueta", "name_tag"],
];

// Cabezas: se recorta la cara de la textura de cada mob (más sus detalles).
const face = (tex: string[], sx = 8, sy = 8, w = 8, h = 8, dx = 0, dy = 0): Layer => ({ tex, sx, sy, w, h, dx, dy });
const MOBS: IconDef[] = [
  { id: "mob:steve", name: "Steve", group: "mob", size: [8, 8], layers: [face(["entity/player/wide/steve", "entity/steve"]), face(["entity/player/wide/steve", "entity/steve"], 40, 8)] },
  { id: "mob:alex", name: "Alex", group: "mob", size: [8, 8], layers: [face(["entity/player/slim/alex", "entity/alex"]), face(["entity/player/slim/alex", "entity/alex"], 40, 8)] },
  { id: "mob:creeper", name: "Creeper", group: "mob", size: [8, 8], layers: [face(["entity/creeper/creeper"])] },
  { id: "mob:zombie", name: "Zombie", group: "mob", size: [8, 8], layers: [face(["entity/zombie/zombie"]), face(["entity/zombie/zombie"], 40, 8)] },
  { id: "mob:skeleton", name: "Esqueleto", group: "mob", size: [8, 8], layers: [face(["entity/skeleton/skeleton"])] },
  { id: "mob:wither_skeleton", name: "Esqueleto wither", group: "mob", size: [8, 8], layers: [face(["entity/skeleton/wither_skeleton"])] },
  { id: "mob:enderman", name: "Enderman", group: "mob", size: [8, 8], layers: [face(["entity/enderman/enderman"]), face(["entity/enderman/enderman_eyes"])] },
  { id: "mob:spider", name: "Araña", group: "mob", size: [8, 8], layers: [face(["entity/spider/spider"], 40, 12), face(["entity/spider/spider_eyes", "entity/spider_eyes"], 40, 12)] },
  { id: "mob:slime", name: "Slime", group: "mob", size: [8, 8], layers: [face(["entity/slime/slime"], 6, 22, 6, 6, 1, 1), face(["entity/slime/slime"])] },
  { id: "mob:blaze", name: "Blaze", group: "mob", size: [8, 8], layers: [face(["entity/blaze/blaze", "entity/blaze"])] },
  // El ghast cambió a 128×64 en versiones nuevas: las coordenadas se escalan solas.
  { id: "mob:ghast", name: "Ghast", group: "mob", size: [16, 16], layers: [{ ...face(["entity/ghast/ghast"], 16, 16, 16, 16), base: 64 }] },
  { id: "mob:piglin", name: "Piglin", group: "mob", size: [10, 8], layers: [face(["entity/piglin/piglin"], 8, 8, 10, 8), face(["entity/piglin/piglin"], 32, 2, 4, 4, 3, 4)] },
  { id: "mob:villager", name: "Aldeano", group: "mob", size: [8, 10], layers: [face(["entity/villager/villager"], 8, 8, 8, 10), face(["entity/villager/villager"], 26, 2, 2, 4, 3, 7)] },
  { id: "mob:iron_golem", name: "Gólem de hierro", group: "mob", size: [8, 10], layers: [face(["entity/iron_golem/iron_golem"], 8, 8, 8, 10), face(["entity/iron_golem/iron_golem"], 26, 2, 2, 4, 3, 7)] },
  { id: "mob:pig", name: "Cerdo", group: "mob", size: [8, 8], layers: [face(["entity/pig/pig_temperate", "entity/pig/pig"]), face(["entity/pig/pig_temperate", "entity/pig/pig"], 17, 17, 4, 3, 2, 4)] },
  { id: "mob:cow", name: "Vaca", group: "mob", size: [8, 8], layers: [face(["entity/cow/cow_temperate", "entity/cow/cow"], 6, 6)] },
  {
    id: "mob:chicken", name: "Gallina", group: "mob", size: [4, 6],
    layers: [
      face(["entity/chicken/chicken_temperate", "entity/chicken"], 3, 3, 4, 6),
      face(["entity/chicken/chicken_temperate", "entity/chicken"], 16, 2, 4, 2, 0, 2),
      face(["entity/chicken/chicken_temperate", "entity/chicken"], 16, 6, 2, 2, 1, 4),
    ],
  },
];

export const ICONS: IconDef[] = [
  ...BLOCKS.map(([k, n, t]) => flat("block", k, n, t)),
  ...ITEMS.map(([k, n, t]) => flat("item", k, n, t)),
  ...MOBS,
];

const loadImg = (src: string) =>
  new Promise<HTMLImageElement>((ok, fail) => {
    const img = new Image();
    img.onload = () => ok(img);
    img.onerror = fail;
    img.src = src;
  });

/** Dibuja un ícono en su tamaño original (8×8, 16×16…) como PNG. Devuelve null si falta la textura. */
async function render(def: IconDef, tex: Record<string, string>): Promise<string | null> {
  const [w, h] = def.size;
  const S = Math.max(w, h);
  const c = document.createElement("canvas");
  c.width = S;
  c.height = S;
  const ctx = c.getContext("2d")!;
  ctx.imageSmoothingEnabled = false;
  const ox = Math.floor((S - w) / 2);
  const oy = Math.floor((S - h) / 2);
  for (const [i, l] of def.layers.entries()) {
    const src = l.tex.map((t) => tex[t]).find(Boolean);
    if (!src) {
      if (i === 0) return null;
      continue;
    }
    const img = await loadImg(src);
    ctx.save();
    ctx.beginPath();
    ctx.rect(ox, oy, w, h);
    ctx.clip();
    const k = l.base ? img.width / l.base : 1;
    ctx.drawImage(img, l.sx * k, l.sy * k, l.w * k, l.h * k, ox + (l.dx ?? 0), oy + (l.dy ?? 0), l.w, l.h);
    ctx.restore();
  }
  return c.toDataURL("image/png");
}

export type RenderedIcon = { def: IconDef; data: string };
let cache: Promise<RenderedIcon[]> | null = null;

/** Lee las texturas del juego una sola vez y dibuja todos los íconos disponibles. */
export function loadIcons(): Promise<RenderedIcon[]> {
  if (!cache) {
    cache = (async () => {
      const paths = [...new Set(ICONS.flatMap((d) => d.layers.flatMap((l) => l.tex)))];
      const tex = await api.gameTextures(paths);
      const out: RenderedIcon[] = [];
      for (const def of ICONS) {
        const data = await render(def, tex).catch(() => null);
        if (data) out.push({ def, data });
      }
      return out;
    })();
    cache.catch(() => (cache = null));
  }
  return cache;
}

/** Imagen propia → PNG cuadrado de 96×96 (recortado al centro). */
export async function imageToIcon(src: string): Promise<string> {
  const img = await loadImg(src);
  const S = 96;
  const c = document.createElement("canvas");
  c.width = S;
  c.height = S;
  const ctx = c.getContext("2d")!;
  const side = Math.min(img.width, img.height);
  ctx.drawImage(img, (img.width - side) / 2, (img.height - side) / 2, side, side, 0, 0, S, S);
  return c.toDataURL("image/png");
}
