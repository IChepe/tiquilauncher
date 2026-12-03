<script lang="ts">
  import { onMount } from "svelte";
  import { SkinViewer, WalkingAnimation } from "skinview3d";

  let {
    skin,
    cape = null,
    model = "classic",
    width = 300,
    height = 420,
  }: { skin: string | null; cape?: string | null; model?: "classic" | "slim"; width?: number; height?: number } = $props();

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
    if (!v) return;
    if (cape) v.loadCape(cape);
    else v.loadCape(null);
  });
</script>

<canvas bind:this={canvas} class="viewer" title="Arrastra para girar"></canvas>

<style>
  .viewer {
    cursor: grab;
  }
  .viewer:active {
    cursor: grabbing;
  }
</style>
