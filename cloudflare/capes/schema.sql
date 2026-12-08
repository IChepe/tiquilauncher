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
