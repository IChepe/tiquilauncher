<script lang="ts" module>
  import { THEMES, type ThemeId } from "$lib/themes";

  // Medidas en píxeles de las imágenes originales (2000 × 483).
  const W = 2000;
  const H = 483;
  const EYES = [
    { x: 1322, y: 148, w: 32, h: 33 },
    { x: 1435, y: 148, w: 32, h: 33 },
  ];
  const LAVA = { x: 1440, y: 112, w: 95, h: 162 };
  const CRATER = { x: 1468, y: 120 };
  // Pupila de cada ojo (barra oscura en el centro) y el rojo del ojo que la tapa al moverse.
  const PUPILS = [
    { x: 1332, y: 153, w: 11, h: 22 },
    { x: 1446, y: 153, w: 11, h: 22 },
  ];
  const EYE_RED = "#ef4839";
  const PUPIL = "#6b211f";
  // Sol de la carreta y la línea de los cerros donde se esconde.
  const SUN = { x: 1860, y: 29, w: 83, h: 71 };
  const HILL_LINE = 130;
  const FLAG = { x: 1305, y: 86, w: 329, h: 195 };
  const POLE_BOTTOM = 308;
  const STRIP = 12;

  type Effects =
    | { kind: "bosque" }
    | { kind: "arenal"; lava: string; path: string }
    | { kind: "carreta"; sun: string; patch: string }
    | { kind: "tricolor"; flag: string; patch: string };

  type Rect = { x: number; y: number; w: number; h: number };

  // Las partes animadas se recortan de tu propio banner una sola vez y se guardan.
  const cache = new Map<ThemeId, Promise<Effects>>();

  async function pixels(theme: ThemeId) {
    const img = new Image();
    img.src = `/banners/${theme}.webp`;
    await img.decode();
    const c = document.createElement("canvas");
    c.width = W;
    c.height = H;
    const ctx = c.getContext("2d", { willReadFrequently: true })!;
    ctx.drawImage(img, 0, 0);
    return ctx;
  }

  function crop(ctx: CanvasRenderingContext2D, r: Rect, map?: (d: Uint8ClampedArray, x: number, y: number, i: number) => void) {
    const data = ctx.getImageData(r.x, r.y, r.w, r.h);
    if (map) for (let y = 0; y < r.h; y++) for (let x = 0; x < r.w; x++) map(data.data, x, y, (y * r.w + x) * 4);
    const c = document.createElement("canvas");
    c.width = r.w;
    c.height = r.h;
    c.getContext("2d")!.putImageData(data, 0, 0);
    return c.toDataURL();
  }

  async function build(theme: ThemeId): Promise<Effects> {
    if (theme === "bosque") return { kind: "bosque" };
    const ctx = await pixels(theme);

    if (theme === "arenal") {
      const isLava = (d: Uint8ClampedArray, i: number) => d[i] > 200 && d[i + 1] > 80 && d[i + 1] < 215 && d[i + 2] < 110;
      // Solo los píxeles de lava, en un tono más brillante: es el "brillo" que baja.
      const lava = crop(ctx, LAVA, (d, _x, _y, i) => {
        if (isLava(d, i)) {
          d[i] = 255; d[i + 1] = 230; d[i + 2] = 150; d[i + 3] = 255;
        } else d[i + 3] = 0;
      });
      // Camino que siguen las gotas: el centro del río de lava, fila por fila.
      const src = ctx.getImageData(LAVA.x, LAVA.y, LAVA.w, LAVA.h).data;
      const pts: string[] = [];
      for (let y = 22; y < LAVA.h; y += 6) {
        let sum = 0;
        let n = 0;
        for (let x = 0; x < LAVA.w; x++) if (isLava(src, (y * LAVA.w + x) * 4)) { sum += x; n++; }
        if (n) pts.push(`${Math.round(LAVA.x + sum / n)} ${LAVA.y + y}`);
      }
      return { kind: "arenal", lava, path: pts.length > 1 ? `M ${pts.join(" L ")}` : "" };
    }

    if (theme === "carreta") {
      // El sol solo (sin el cielo alrededor) y el cielo que queda detrás cuando baja.
      const sun = crop(ctx, SUN, (d, _x, _y, i) => {
        if (!(d[i] > 180 && d[i + 1] > 120 && d[i + 2] < 120)) d[i + 3] = 0;
      });
      const sky = ctx.getImageData(SUN.x - 6, 0, 1, H).data;
      const patch = crop(ctx, SUN, (d, _x, y, i) => {
        const k = (SUN.y + y) * 4;
        d[i] = sky[k]; d[i + 1] = sky[k + 1]; d[i + 2] = sky[k + 2]; d[i + 3] = 255;
      });
      return { kind: "carreta", sun, patch };
    }

    // Tricolor: la bandera aparte, y un "parche" con el fondo para tapar la original
    // mientras se iza (cada fila toma el color del fondo a la izquierda del asta).
    const flag = crop(ctx, FLAG);
    const bg = ctx.getImageData(1272, 0, 1, H).data;
    const patch = crop(ctx, FLAG, (d, _x, y, i) => {
      const k = (FLAG.y + y) * 4;
      d[i] = bg[k]; d[i + 1] = bg[k + 1]; d[i + 2] = bg[k + 2]; d[i + 3] = 255;
    });
    return { kind: "tricolor", flag, patch };
  }

  function effects(theme: ThemeId) {
    let p = cache.get(theme);
    if (!p) {
      p = build(theme);
      cache.set(theme, p);
    }
    return p;
  }
</script>

<script lang="ts">
  // Banners pixel art del Figma, con animaciones encima (rana, lava, rueda, bandera).
  let { theme, animated = false, velo = false }: { theme: ThemeId; animated?: boolean; velo?: boolean } = $props();

  let box = $state<HTMLDivElement>();
  let fit = $state({ s: 1, x: 0, y: 0 });
  let fx = $state<Effects | null>(null);

  // Misma colocación que la imagen: cubre el espacio y se alinea a la derecha.
  $effect(() => {
    if (!box || !animated) return;
    const el = box;
    const ro = new ResizeObserver(() => {
      const bw = el.clientWidth;
      const bh = el.clientHeight;
      const s = Math.max(bw / W, bh / H);
      fit = { s, x: bw - W * s, y: (bh - H * s) / 2 };
    });
    ro.observe(el);
    return () => ro.disconnect();
  });

  $effect(() => {
    const t = theme;
    fx = null;
    if (!animated || THEMES[t].pais) return;
    effects(t).then((e) => {
      if (theme === t) fx = e;
    }).catch(() => {});
  });

  const sparks = [
    { dx: -26, delay: 0.2 },
    { dx: 18, delay: 1.1 },
    { dx: -10, delay: 1.9 },
    { dx: 30, delay: 2.7 },
  ];
  const strips = Array.from({ length: Math.ceil(FLAG.w / STRIP) }, (_, i) => i);
</script>

<div class="art" bind:this={box}>
  <img src="/banners/{theme}.webp" alt="" draggable="false" />
  {#if THEMES[theme].pais && velo}<div class="velo"></div>{/if}
  {#if fx}
    <div class="stage" style:transform="translate({fit.x}px, {fit.y}px) scale({fit.s})">
      {#if fx.kind === "bosque"}
        <!-- La rana mira a los lados y parpadea -->
        {#each PUPILS as p}
          <div class="cover" style:left="{p.x - 1}px" style:top="{p.y - 1}px" style:width="{p.w + 2}px" style:height="{p.h + 2}px" style:background={EYE_RED}></div>
          <div class="pupil" style:left="{p.x}px" style:top="{p.y}px" style:width="{p.w}px" style:height="{p.h}px" style:background={PUPIL}></div>
        {/each}
        {#each EYES as e}
          <div class="lid" style:left="{e.x}px" style:top="{e.y}px" style:width="{e.w}px" style:height="{e.h}px"></div>
        {/each}
      {:else if fx.kind === "arenal"}
        <!-- La lava brilla bajando, caen gotas y salta lava del cráter -->
        <img class="lava" src={fx.lava} alt="" style:left="{LAVA.x}px" style:top="{LAVA.y}px" style:width="{LAVA.w}px" style:height="{LAVA.h}px" />
        {#if fx.path}
          {#each [0, 1, 2] as i}
            <div class="drop" style:offset-path={`path("${fx.path}")`} style:animation-delay="{i * 0.95}s"></div>
          {/each}
        {/if}
        {#each sparks as sp}
          <div class="spark" style:left="{CRATER.x}px" style:top="{CRATER.y}px" style:--dx="{sp.dx}px" style:animation-delay="{sp.delay}s"></div>
        {/each}
        {#each [0, 1] as i}
          <div class="puff" style:left="{CRATER.x - 6 + i * 10}px" style:top="{CRATER.y - 26}px" style:animation-delay="{i * 2.4}s"></div>
        {/each}
      {:else if fx.kind === "carreta"}
        <!-- El sol baja detrás de los cerros, oscurece un poco y vuelve a salir -->
        <div class="dusk"></div>
        <img class="patch" src={fx.patch} alt="" style:left="{SUN.x}px" style:top="{SUN.y}px" style:width="{SUN.w}px" style:height="{SUN.h}px" />
        <div class="horizon" style:left="{SUN.x}px" style:width="{SUN.w}px" style:height="{HILL_LINE}px">
          <img class="sun" src={fx.sun} alt="" style:top="{SUN.y}px" style:width="{SUN.w}px" style:height="{SUN.h}px" style:--down="{HILL_LINE - SUN.y + 4}px" />
        </div>
      {:else if fx.kind === "tricolor"}
        <!-- La bandera se iza desde abajo del asta y luego ondea -->
        <img class="patch" src={fx.patch} alt="" style:left="{FLAG.x}px" style:top="{FLAG.y}px" style:width="{FLAG.w}px" style:height="{FLAG.h}px" />
        <div class="mast" style:left="{FLAG.x}px" style:width="{FLAG.w + 10}px" style:height="{POLE_BOTTOM}px">
          <div class="raise" style:top="{FLAG.y}px" style:--drop="{POLE_BOTTOM - FLAG.y}px">
            {#each strips as i}
              <div
                class="strip"
                style:left="{i * STRIP}px"
                style:width="{STRIP + 2}px"
                style:height="{FLAG.h}px"
                style:background-image="url({fx.flag})"
                style:background-size="{FLAG.w}px {FLAG.h}px"
                style:background-position="-{i * STRIP}px 0"
                style:--a="{Math.round((i / strips.length) * 6)}px"
                style:animation-delay="{(i * 0.06).toFixed(2)}s"
              ></div>
            {/each}
          </div>
        </div>
      {/if}
    </div>
  {/if}
</div>

<style>
  .art {
    position: absolute;
    inset: 0;
    overflow: hidden;
    pointer-events: none;
  }
  .art > img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    /* Llena el espacio y recorta por la izquierda (el dibujo está a la derecha). */
    object-fit: cover;
    object-position: right center;
  }
  /* Los paisajes de los países son claros: sombra a la izquierda para que se lea el saludo. */
  .velo {
    position: absolute;
    inset: 0;
    background: linear-gradient(90deg, color-mix(in srgb, var(--bg) 88%, transparent) 0%, color-mix(in srgb, var(--bg) 58%, transparent) 32%, transparent 62%);
  }
  .stage {
    position: absolute;
    left: 0;
    top: 0;
    width: 2000px;
    height: 483px;
    transform-origin: 0 0;
  }
  .stage > *,
  .stage img {
    position: absolute;
    image-rendering: pixelated;
  }

  /* ---------- Rana: parpadeo ---------- */
  .lid {
    background: #8cd642;
    transform-origin: top;
    transform: scaleY(0);
    animation: blink 5.5s steps(1, end) infinite;
  }
  .lid::after {
    content: "";
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 6px;
    background: #2e6b2b;
  }
  @keyframes blink {
    0%, 88% { transform: scaleY(0); }
    90% { transform: scaleY(0.5); }
    92%, 94% { transform: scaleY(1); }
    96% { transform: scaleY(0.5); }
    98%, 100% { transform: scaleY(0); }
  }

  /* ---------- Rana: pupilas que miran a los lados ---------- */
  .pupil {
    animation: look 7s steps(1, end) infinite;
  }
  @keyframes look {
    0%, 20% { transform: translateX(0); }
    22%, 40% { transform: translateX(-6px); }
    42%, 50% { transform: translateX(0); }
    52%, 70% { transform: translateX(6px); }
    72%, 100% { transform: translateX(0); }
  }

  /* ---------- Volcán: lava ---------- */
  .lava {
    -webkit-mask-image: linear-gradient(to bottom, transparent 0%, #000 42%, #000 58%, transparent 100%);
    mask-image: linear-gradient(to bottom, transparent 0%, #000 42%, #000 58%, transparent 100%);
    -webkit-mask-size: 100% 300%;
    mask-size: 100% 300%;
    -webkit-mask-repeat: no-repeat;
    mask-repeat: no-repeat;
    animation: flow 2.4s linear infinite;
  }
  @keyframes flow {
    from { -webkit-mask-position: 0 100%; mask-position: 0 100%; }
    to { -webkit-mask-position: 0 0%; mask-position: 0 0%; }
  }
  .drop {
    left: 0;
    top: 0;
    width: 9px;
    height: 9px;
    background: #ffb347;
    offset-rotate: 0deg;
    opacity: 0;
    animation: drip 2.85s steps(28) infinite;
  }
  @keyframes drip {
    0% { offset-distance: 0%; opacity: 1; }
    85% { opacity: 1; }
    100% { offset-distance: 100%; opacity: 0; }
  }
  .spark {
    width: 8px;
    height: 8px;
    background: #ffd36a;
    opacity: 0;
    animation: erupt 3.4s steps(12) infinite;
  }
  @keyframes erupt {
    0% { transform: translate(0, 0); opacity: 0; }
    5% { opacity: 1; }
    30% { transform: translate(calc(var(--dx) * 0.6), -46px); }
    55% { transform: translate(var(--dx), -12px); opacity: 1; }
    60%, 100% { transform: translate(var(--dx), 6px); opacity: 0; }
  }
  .puff {
    width: 16px;
    height: 16px;
    background: #8a7a8c;
    opacity: 0;
    animation: puff 4.8s steps(10) infinite;
  }
  @keyframes puff {
    0% { transform: translate(0, 0); opacity: 0; }
    15% { opacity: 0.55; }
    100% { transform: translate(12px, -70px) scale(1.6); opacity: 0; }
  }

  /* ---------- Carreta: el sol se esconde y vuelve ---------- */
  .dusk {
    left: 0;
    top: 0;
    width: 2000px;
    height: 483px;
    background: #12060a;
    opacity: 0;
    animation: dusk 18s steps(30) infinite;
  }
  @keyframes dusk {
    0%, 15% { opacity: 0; }
    35%, 55% { opacity: 0.35; }
    75%, 100% { opacity: 0; }
  }
  .horizon {
    top: 0;
    overflow: hidden;
  }
  .sun {
    left: 0;
    animation: sunset 18s steps(36) infinite;
  }
  @keyframes sunset {
    0%, 15% { transform: translateY(0); }
    35%, 55% { transform: translateY(var(--down)); }
    75%, 100% { transform: translateY(0); }
  }

  /* ---------- Tricolor: izar y ondear ---------- */
  .mast {
    top: 0;
    overflow: hidden;
  }
  .raise {
    position: absolute;
    left: 0;
    width: 100%;
    animation: raise 3.2s steps(16) both;
  }
  @keyframes raise {
    from { transform: translateY(var(--drop)); }
    to { transform: translateY(0); }
  }
  .strip {
    position: absolute;
    top: 0;
    image-rendering: pixelated;
    animation: wave 1.8s steps(6) infinite;
  }
  @keyframes wave {
    0%, 100% { transform: translateY(0); }
    25% { transform: translateY(calc(var(--a) * -1)); }
    75% { transform: translateY(var(--a)); }
  }

  @media (prefers-reduced-motion: reduce) {
    .stage { display: none; }
  }
</style>
