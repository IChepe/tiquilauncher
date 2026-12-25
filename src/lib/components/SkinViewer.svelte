<script lang="ts" module>
  /** Capa animada: las caras de afuera de cada fotograma (10·scale × 16·scale), de arriba a abajo. */
  export type CapeAnimation = { strip: string; scale: number; frames: number; frameMs: number };
</script>

<script lang="ts">
  import { onMount } from "svelte";
  import { SkinViewer, WalkingAnimation } from "skinview3d";
  import { t } from "$lib/i18n.svelte";
  import { api, type TiquiWing } from "$lib/api";
  import { HatModel } from "$lib/hats3d";
  import { PetModel, type PetStyle } from "$lib/pets3d";
  import { WingsModel } from "$lib/wings3d";

  let {
    skin,
    cape = null,
    capeAnim = null,
    wings = null,
    hat = null,
    pet = null,
    model = "classic",
    width = 300,
    height = 420,
  }: {
    skin: string | null;
    cape?: string | null;
    capeAnim?: CapeAnimation | null;
    /** Alas de TiquiLauncher (se ven junto con la capa). */
    wings?: TiquiWing | null;
    /** Id del sombrero de TiquiLauncher. */
    hat?: string | null;
    /** Mascota en el hombro, con su personalización. */
    pet?: PetStyle | null;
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

  $effect(() => {
    const v = viewer;
    const w = wings;
    if (!v || !w) return;
    let model: WingsModel | null = null;
    let raf = 0;
    let stop = false;
    WingsModel.load(w).then((m) => {
      if (stop) return m.dispose();
      model = m;
      v.playerObject.skin.body.add(m);
      let last = performance.now();
      const tick = (now: number) => {
        m.update(Math.min(0.1, (now - last) / 1000));
        last = now;
        raf = requestAnimationFrame(tick);
      };
      raf = requestAnimationFrame(tick);
    }, () => {});
    return () => {
      stop = true;
      cancelAnimationFrame(raf);
      if (model) {
        model.removeFromParent();
        model.dispose();
      }
    };
  });

  // Mascota: al cambiar el color, el hombro o el tamaño no se vuelve a cargar el modelo.
  const petId = $derived(pet?.id ?? null);
  const petAcc = $derived(pet?.acc ?? null);
  let petModel = $state.raw<PetModel | null>(null);
  $effect(() => {
    const v = viewer;
    const id = petId;
    if (!v || !id) return;
    let model: PetModel | null = null;
    let raf = 0;
    let stop = false;
    api.petsModel(id).then(PetModel.load).then((m) => {
      if (stop) return m.dispose();
      model = m;
      if (pet) m.style(pet);
      v.playerObject.skin.body.add(m);
      petModel = m;
      const tick = () => {
        m.update();
        raf = requestAnimationFrame(tick);
      };
      tick();
    }, () => {});
    return () => {
      stop = true;
      cancelAnimationFrame(raf);
      petModel = null;
      model?.removeFromParent();
      model?.dispose();
    };
  });
  $effect(() => {
    if (pet && petModel) petModel.style(pet);
  });
  $effect(() => {
    const m = petModel;
    const acc = petAcc;
    if (!m) return;
    let stop = false;
    (acc ? api.petsModel(acc, true) : Promise.resolve(null)).then((d) => {
      if (!stop) m.accessory(d);
    }, () => {});
    return () => {
      stop = true;
    };
  });

  $effect(() => {
    const v = viewer;
    const id = hat;
    if (!v || !id) return;
    // Más lejos y más abajo: que quepa el sombrero más alto.
    v.zoom = 0.64;
    v.playerObject.position.y = -5;
    let model: HatModel | null = null;
    let raf = 0;
    let stop = false;
    api.hatsModel(id).then(HatModel.load).then((m) => {
      if (stop) return m.dispose();
      model = m;
      v.playerObject.skin.head.add(m);
      const tick = () => {
        m.update();
        raf = requestAnimationFrame(tick);
      };
      tick();
    }, () => {});
    return () => {
      stop = true;
      cancelAnimationFrame(raf);
      v.zoom = 0.85;
      v.playerObject.position.y = 0;
      if (model) {
        model.removeFromParent();
        model.dispose();
      }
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
