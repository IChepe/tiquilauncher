// Actualiza src/mojang-keys.js con las llaves públicas actuales de Mojang.
//   node scripts/llaves-mojang.mjs
import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const res = await fetch("https://api.minecraftservices.com/publickeys");
if (!res.ok) throw new Error(`Mojang respondió ${res.status}`);
const keys = (await res.json()).playerCertificateKeys.map((k) => k.publicKey);
const file = join(dirname(fileURLToPath(import.meta.url)), "..", "src", "mojang-keys.js");
writeFileSync(
  file,
  `// Llaves públicas de Mojang para certificados de jugador (de https://api.minecraftservices.com/publickeys,\n// campo playerCertificateKeys). Si Mojang las cambia, actualízalas con: node scripts/llaves-mojang.mjs\nexport const MOJANG_KEYS = ${JSON.stringify(keys, null, 2)};\n`,
);
console.log(`✓ ${keys.length} llaves guardadas en src/mojang-keys.js`);
