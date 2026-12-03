<script lang="ts">
  import type { ThemeId } from "$lib/themes";
  let { theme }: { theme: ThemeId } = $props();

  // Carreta: patrón de rombos y la rueda pintada.
  const diamonds: [number, number][] = [];
  for (let i = 0; i < 30; i++) for (let j = 0; j < 8; j++) diamonds.push([i * 40 + (j % 2 ? 20 : 0), j * 40]);
  const cx = 900, cy = 140;
  const range = (n: number) => Array.from({ length: n }, (_, i) => i);

  // Tricolor: franjas de la bandera.
  const stripes: [string, number, number][] = [];
  {
    let x = 760;
    for (const [c, w] of [["#1f4fa3", 70], ["#ffffff", 42], ["#d5203a", 124], ["#ffffff", 42], ["#1f4fa3", 70]] as [string, number][]) {
      stripes.push([c, x, w]);
      x += w;
    }
  }
</script>

<svg class="art" viewBox="0 0 1160 280" preserveAspectRatio="xMaxYMid slice" aria-hidden="true">
  {#if theme === "bosque"}
    <defs>
      <linearGradient id="b-sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0f2a22" /><stop offset="1" stop-color="#1b4535" /></linearGradient>
      <linearGradient id="b-fade" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#0b1512" stop-opacity=".96" /><stop offset=".55" stop-color="#0b1512" stop-opacity=".25" /><stop offset="1" stop-color="#0b1512" stop-opacity="0" /></linearGradient>
    </defs>
    <rect width="1160" height="280" fill="url(#b-sky)" />
    <circle cx="930" cy="78" r="52" fill="#d9f99d" opacity=".16" />
    <circle cx="930" cy="78" r="30" fill="#ecfccb" opacity=".22" />
    <g class="drift">
      <path d="M0 190 L120 120 L230 170 L360 90 L470 160 L600 100 L720 150 L850 70 L980 140 L1080 100 L1160 130 L1160 280 L0 280Z" fill="#225a46" />
    </g>
    <rect class="mist" y="150" width="1160" height="50" fill="#d7f5e6" opacity=".07" />
    <path d="M0 220 L140 160 L260 200 L400 140 L520 195 L660 150 L790 200 L930 130 L1050 185 L1160 160 L1160 280 L0 280Z" fill="#18432f" />
    <rect class="mist slow" y="200" width="1160" height="30" fill="#d7f5e6" opacity=".06" />
    <path d="M0 250 L100 215 L220 240 L360 200 L500 238 L640 205 L780 242 L920 210 L1060 240 L1160 220 L1160 280 L0 280Z" fill="#0f2c21" />
    <path d="M700 262 L728 188 L756 262Z M760 268 L795 165 L830 268Z M840 262 L868 192 L896 262Z M900 270 L942 150 L984 270Z M990 264 L1022 178 L1054 264Z M1060 270 L1095 170 L1130 270Z" fill="#0a1f17" />
    <rect width="1160" height="280" fill="url(#b-fade)" />
  {:else if theme === "carreta"}
    <defs>
      <linearGradient id="c-fade" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#170e0b" stop-opacity=".97" /><stop offset=".5" stop-color="#170e0b" stop-opacity=".45" /><stop offset=".75" stop-color="#170e0b" stop-opacity="0" /></linearGradient>
    </defs>
    <rect width="1160" height="280" fill="#2a140d" />
    {#each diamonds as [x, y]}<path d="M{x} {y - 6} L{x + 6} {y} L{x} {y + 6} L{x - 6} {y}Z" fill="#f6c945" opacity=".08" />{/each}
    <g class="wheel">
      <circle {cx} {cy} r="252" fill="#f6c945" /><circle {cx} {cy} r="240" fill="#c1272d" />
      {#each range(32) as i}<ellipse {cx} cy={cy - 215} rx="9" ry="18" fill="#f6c945" transform="rotate({i * 11.25} {cx} {cy})" />{/each}
      <circle {cx} {cy} r="190" fill="#1d100c" /><circle {cx} {cy} r="182" fill="#1f4fa3" />
      {#each range(16) as i}<path d="M{cx} {cy - 176} L{cx + 15} {cy - 140} L{cx - 15} {cy - 140}Z" fill="#fff" transform="rotate({i * 22.5} {cx} {cy})" />{/each}
      <circle {cx} {cy} r="130" fill="#f08a24" />
      {#each range(12) as i}<ellipse {cx} cy={cy - 92} rx="15" ry="32" fill="#c1272d" transform="rotate({i * 30} {cx} {cy})" />{/each}
      <circle {cx} {cy} r="58" fill="#f6c945" />
      {#each range(8) as i}<ellipse {cx} cy={cy - 38} rx="7" ry="15" fill="#1f4fa3" transform="rotate({i * 45} {cx} {cy})" />{/each}
      <circle {cx} {cy} r="18" fill="#c1272d" /><circle {cx} {cy} r="8" fill="#fff" />
    </g>
    <rect width="1160" height="280" fill="url(#c-fade)" />
  {:else if theme === "tricolor"}
    <defs>
      <linearGradient id="t-fade" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#0b1f4b" /><stop offset=".5" stop-color="#0b1f4b" stop-opacity=".6" /><stop offset=".72" stop-color="#0b1f4b" stop-opacity="0" /></linearGradient>
      <pattern id="t-dots" width="26" height="26" patternUnits="userSpaceOnUse"><circle cx="8" cy="8" r="1.6" fill="#fff" opacity=".07" /></pattern>
    </defs>
    <rect width="1160" height="280" fill="#0b1f4b" />
    <rect width="1160" height="280" fill="url(#t-dots)" />
    <path d="M380 280 L600 110 Q640 90 680 110 L900 280Z" fill="#fff" opacity=".05" />
    <g class="flag">
      {#each stripes as [c, x, w]}<path d="M{x} 0 L{x + w} 0 L{x + w - 150} 280 L{x - 150} 280Z" fill={c} />{/each}
    </g>
    <rect width="1160" height="280" fill="url(#t-fade)" />
  {:else}
    <defs>
      <linearGradient id="a-sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2a1446" /><stop offset=".55" stop-color="#7a2e5a" /><stop offset="1" stop-color="#f0743a" /></linearGradient>
      <linearGradient id="a-lake" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3a1838" /><stop offset="1" stop-color="#140b1a" /></linearGradient>
      <linearGradient id="a-fade" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#140b1a" stop-opacity=".97" /><stop offset=".5" stop-color="#140b1a" stop-opacity=".35" /><stop offset=".75" stop-color="#140b1a" stop-opacity="0" /></linearGradient>
    </defs>
    <rect width="1160" height="280" fill="url(#a-sky)" />
    <circle cx="1010" cy="205" r="110" fill="#ffb45e" opacity=".15" />
    <circle cx="1010" cy="205" r="70" fill="#ffb45e" opacity=".85" />
    <g class="smoke">
      <circle cx="870" cy="40" r="26" fill="#fff" opacity=".10" /><circle cx="900" cy="22" r="34" fill="#fff" opacity=".08" /><circle cx="940" cy="8" r="40" fill="#fff" opacity=".06" />
    </g>
    <path d="M560 232 L820 78 Q860 62 900 78 L1160 228 L1160 232Z" fill="#1d0f24" />
    <ellipse class="glow" cx="860" cy="74" rx="36" ry="8" fill="#ff7a3d" opacity=".75" />
    <path class="glow" d="M850 78 Q840 120 815 160 L822 162 Q846 122 856 80Z M870 78 Q885 115 905 150 L898 152 Q878 118 866 80Z" fill="#ff5a1f" opacity=".8" />
    <path d="M0 232 L240 200 L420 225 L560 232Z" fill="#1d0f24" opacity=".8" />
    <rect y="232" width="1160" height="48" fill="url(#a-lake)" />
    {#each range(7) as i}<rect x={960 - i * 6} y={240 + i * 5} width={100 + i * 12} height="2" rx="1" fill="#ffb45e" opacity={0.45 - i * 0.05} />{/each}
    <rect width="1160" height="280" fill="url(#a-fade)" />
  {/if}
</svg>

<style>
  .art {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
  }
  /* Animaciones suaves y baratas (solo transform/opacity). */
  .mist {
    animation: mist 14s ease-in-out infinite alternate;
  }
  .mist.slow {
    animation-duration: 20s;
  }
  @keyframes mist {
    from { transform: translateX(-30px); }
    to { transform: translateX(30px); }
  }
  .wheel {
    transform-origin: 900px 140px;
    animation: spin 120s linear infinite;
  }
  @keyframes spin {
    to { transform: rotate(360deg); }
  }
  .smoke {
    animation: smoke 8s ease-in-out infinite alternate;
  }
  @keyframes smoke {
    from { transform: translate(0, 4px); opacity: 0.7; }
    to { transform: translate(14px, -6px); opacity: 1; }
  }
  .glow {
    animation: glow 3s ease-in-out infinite alternate;
  }
  @keyframes glow {
    from { opacity: 0.55; }
    to { opacity: 0.95; }
  }
  @media (prefers-reduced-motion: reduce) {
    .mist, .wheel, .smoke, .glow { animation: none; }
  }
</style>
