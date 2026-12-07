<script lang="ts" module>
  /** Capa animada: las caras de afuera de cada fotograma (10·scale × 16·scale), de arriba a abajo. */
  export type CapeAnimation = { strip: string; scale: number; frames: number; frameMs: number };
</script>

<script lang="ts">
  import { onMount } from "svelte";
  import { SkinViewer, WalkingAnimation } from "skinview3d";
  import { t } from "$lib/i18n.svelte";

  let {
    skin,
    cape = null,
    capeAnim = null,
    model = "classic",
    width = 300,
    height = 420,
  }: {
    skin: string | null;
    cape?: string | null;
    capeAnim?: CapeAnimation | null;
    model?: "classic" | "slim";
    width?: number;
    height?: number;
  } = $props();

  let canvas: HTMLCanvasElement;
  let viewer = $state.raw<SkinViewer | null>(null);

  onMount(() => {
    viewer = new SkinViewer({ canvas, width, height, zoom: 0.85 });
    viewer.fov = 40;
    const walk = new WalkingAnimation();
    walk.speed = 0.55;
    viewer.animation = walk;
    viewer.controls.enableZoom = false;
    return () => viewer?.dispose();
  });

  $effect(() => {
    const v = viewer;
    if (!v) return;
    if (skin) v.loadSkin(skin, { model: model === "slim" ? "slim" : "default" });
    else v.loadSkin(null);
  });

  $effect(() => {
    const v = viewer;
    const anim = capeAnim;
    if (!v) return;
    if (!cape) {
      v.loadCape(null);
      return;
    }
    let stop = false;
    let timer: ReturnType<typeof setInterval> | undefined;
    Promise.resolve(v.loadCape(cape)).then(async () => {
      if (!anim || stop) return;
      const strip = new Image();
      strip.src = anim.strip;
      await strip.decode();
      if (stop) return;
      const ctx = v.capeCanvas.getContext("2d");
      if (!ctx) return;
      ctx.imageSmoothingEnabled = false;
      const s = anim.scale, fw = 10 * s, fh = 16 * s;
      let shown = 0;
      // Igual que el mod: cara de afuera (1,1) y alas de la élitra (24,2) y (36,2) espejada.
      const draw = () => {
        const frame = Math.floor(Date.now() / anim.frameMs) % anim.frames;
        if (frame === shown) return;
        shown = frame;
        const top = frame * fh;
        ctx.clearRect(s, s, fw, fh);
        ctx.drawImage(strip, 0, top, fw, fh, s, s, fw, fh);
        ctx.drawImage(strip, 0, top, fw, fh, 24 * s, 2 * s, fw, 20 * s);
        ctx.save();
        ctx.scale(-1, 1);
        ctx.drawImage(strip, 0, top, fw, fh, -46 * s, 2 * s, fw, 20 * s);
        ctx.restore();
        const tex = (v as unknown as { capeTexture: { needsUpdate: boolean } | null }).capeTexture;
        if (tex) tex.needsUpdate = true;
      };
      timer = setInterval(draw, Math.max(20, Math.floor(anim.frameMs / 2)));
    });
    return () => {
      stop = true;
      clearInterval(timer);
    };
  });
</script>

<canvas bind:this={canvas} class="viewer" title={t("Arrastra para girar")}></canvas>

<style>
  .viewer {
    cursor: grab;
  }
  .viewer:active {
    cursor: grabbing;
  }
</style>
