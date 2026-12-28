// Partners con cosméticos exclusivos. Se reclaman gratis mientras el partner transmite
// (ver campanas.js); quien los reclamó los conserva.
//
// Los exclusivos NO van en CAPES, WINGS, HATS ni PETS: así no salen en los catálogos públicos.
//
// {
//   id: "ejemplo", name: "Ejemplo", twitch: "canal_de_twitch", color: "#ff4fc3",
//   visible: false,                      // false = no sale en el launcher ni se puede activar
//   ensayo: true,                        // se puede activar y reclamar, pero no sale en el launcher ni se anuncia
//   capes: [], wings: [], hats: [], pets: [],   // mismos campos que en los catálogos normales
// }
//
//   oculto: true,        // hasta su primera activación solo se ven siluetas (public/v1/partners/<id>/<n>.png)
//   desde: 1798869600,   // antes de esta fecha (segundos) no se ve en ningún lado ni se puede activar

import { STAFF_HATS } from "./exclusivos.js";

export const PARTNERS = [];

const TIPOS = { cape: "capes", wings: "wings", hat: "hats", pet: "pets" };

export const partner = (id) => PARTNERS.find((p) => p.id === id && (p.visible || p.ensayo)) ?? null;

/** Todos los exclusivos de un tipo ("cape", "wings", "hat" o "pet"). */
export const exclusivos = (tipo) => [...PARTNERS.flatMap((p) => p[TIPOS[tipo]] ?? []), ...(tipo === "hat" ? STAFF_HATS : [])];

/** ¿Ya llegó su fecha? Antes, el servidor hace como si no existiera. */
export const anunciado = (p, ahora) => !p.desde || ahora >= p.desde;

/** Partner al que pertenece un exclusivo (null si es del staff o no existe). */
export const duenoDe = (id) => PARTNERS.find((p) => Object.values(TIPOS).some((l) => (p[l] ?? []).some((x) => x.id === id))) ?? null;

/** Lo que se puede contar de un partner oculto: cuántos cosméticos trae y de qué tipo. */
export const siluetas = (p) => [["pet", p.pets], ["hat", p.hats], ["wings", p.wings], ["cape", p.capes]].flatMap(([kind, l]) => (l ?? []).map(() => ({ kind })));

/** Clave de un cosmético en la tabla claims: "hat:id". */
export const clave = (tipo, id) => `${tipo}:${id}`;

/** Claves de todo lo que entrega un partner. */
export const claves = (p) => Object.entries(TIPOS).flatMap(([tipo, lista]) => (p[lista] ?? []).map((x) => clave(tipo, x.id)));

/** ¿Este cosmético es de un partner? */
export const esExclusivo = (tipo, id) => exclusivos(tipo).some((x) => x.id === id);
