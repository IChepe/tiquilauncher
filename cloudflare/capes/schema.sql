-- Capa de TiquiLauncher elegida por cada jugador (uuid sin guiones).
CREATE TABLE IF NOT EXISTS capes (
  uuid TEXT PRIMARY KEY,
  cape TEXT NOT NULL,
  updated INTEGER NOT NULL
);

-- Alas de TiquiLauncher elegidas por cada jugador (independientes de la capa).
CREATE TABLE IF NOT EXISTS wings (
  uuid TEXT PRIMARY KEY,
  wings TEXT NOT NULL,
  updated INTEGER NOT NULL
);

-- Sombrero de TiquiLauncher elegido por cada jugador (independiente de la capa y las alas).
CREATE TABLE IF NOT EXISTS hats (
  uuid TEXT PRIMARY KEY,
  hat TEXT NOT NULL,
  updated INTEGER NOT NULL
);

-- Mascota de cada jugador, con su personalización: "id:color:accesorio:lado:tamaño".
CREATE TABLE IF NOT EXISTS pets (
  uuid TEXT PRIMARY KEY,
  pet TEXT NOT NULL,
  updated INTEGER NOT NULL
);

-- Qué cuenta de Discord maneja a cada partner (ver src/partners.js).
CREATE TABLE IF NOT EXISTS partner_owners (
  discord TEXT PRIMARY KEY,
  partner TEXT NOT NULL
);

-- Activaciones de los partners: una por directo. ended = NULL mientras se puede reclamar.
CREATE TABLE IF NOT EXISTS activations (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  partner TEXT NOT NULL,
  month TEXT NOT NULL,        -- "2026-12", hora de Costa Rica
  stream TEXT NOT NULL,       -- id del directo en Twitch
  started INTEGER NOT NULL,
  last_live INTEGER NOT NULL,
  ended INTEGER
);
CREATE UNIQUE INDEX IF NOT EXISTS activations_open ON activations (partner) WHERE ended IS NULL;
CREATE INDEX IF NOT EXISTS activations_month ON activations (partner, month);

-- Cosméticos exclusivos que reclamó cada jugador. item = "hat:id", "pet:id", "wings:id" o "cape:id".
CREATE TABLE IF NOT EXISTS claims (
  uuid TEXT NOT NULL,
  item TEXT NOT NULL,
  partner TEXT NOT NULL,
  at INTEGER NOT NULL,
  PRIMARY KEY (uuid, item)
);
CREATE INDEX IF NOT EXISTS claims_partner ON claims (partner);

-- Nick de Minecraft de cada persona del staff (ver src/staff.js).
CREATE TABLE IF NOT EXISTS staff (
  discord TEXT PRIMARY KEY,
  uuid TEXT NOT NULL UNIQUE,
  nick TEXT NOT NULL,
  at INTEGER NOT NULL
);
