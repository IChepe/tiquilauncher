<script lang="ts">
  // Vista 2D barata de una skin (cara + cuerpo de frente), sin WebGL.
  let { src, size = 64 }: { src: string; size?: number } = $props();
  let canvas: HTMLCanvasElement;

  $effect(() => {
    const img = new Image();
    img.onload = () => {
      const ctx = canvas.getContext("2d");
      if (!ctx) return;
      const s = size / 32; // la figura mide 16×32 "píxeles de skin"
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      ctx.imageSmoothingEnabled = false;
      const ox = (size - 16 * s) / 2;
      const legacy = img.height === 32;
      const part = (sx: number, sy: number, w: number, h: number, dx: number, dy: number) =>
        ctx.drawImage(img, sx, sy, w, h, ox + dx * s, dy * s, w * s, h * s);
      part(8, 8, 8, 8, 4, 0); // cabeza
      part(40, 8, 8, 8, 4, 0); // sombrero
      part(20, 20, 8, 12, 4, 8); // torso
      part(44, 20, 4, 12, 0, 8); // brazo derecho
      if (legacy) part(44, 20, 4, 12, 12, 8);
      else part(36, 52, 4, 12, 12, 8); // brazo izquierdo
      part(4, 20, 4, 12, 4, 20); // pierna derecha
      if (legacy) part(4, 20, 4, 12, 8, 20);
      else part(20, 52, 4, 12, 8, 20); // pierna izquierda
    };
    img.src = src;
  });
</script>

<canvas bind:this={canvas} width={size} height={size}></canvas>
