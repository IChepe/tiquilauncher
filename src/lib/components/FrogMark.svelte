<script lang="ts" module>
  // Isotipo "Rana tica" del Figma: cuadrícula de 16×16 (sacada píxel a píxel del ícono).
  const GRID = [
    "................",
    "..aaaaa..aaaaa..",
    ".abbbba..abbbba.",
    ".abaaba..abaaba.",
    ".abaabaaaabaaba.",
    ".abaabaggabaaba.",
    ".abbbbaggabbbba.",
    ".aaaaaaggaaaaaa.",
    ".agggggggggggga.",
    ".agggcggggcggga.",
    "..aggccccccgga..",
    "..aaagccccgaaa..",
    "....aaggggaa....",
    ".....aaaaaa.....",
    "................",
    "................",
  ];
  const COLORS: Record<string, string> = { a: "#102c23", b: "#ff542f", g: "#69de89", c: "#fff3d9" };

  // Agrupa píxeles seguidos del mismo color en una fila para usar menos rectángulos.
  const RECTS: { x: number; y: number; w: number; fill: string }[] = [];
  GRID.forEach((row, y) => {
    let x = 0;
    while (x < 16) {
      const ch = row[x];
      let w = 1;
      while (x + w < 16 && row[x + w] === ch) w++;
      if (ch !== ".") RECTS.push({ x, y, w, fill: COLORS[ch] });
      x += w;
    }
  });
</script>

<script lang="ts">
  let { size = 28 }: { size?: number } = $props();
</script>

<svg width={size} height={size} viewBox="0 0 16 16" shape-rendering="crispEdges" aria-hidden="true">
  {#each RECTS as r}<rect x={r.x} y={r.y} width={r.w} height="1" fill={r.fill} />{/each}
</svg>
