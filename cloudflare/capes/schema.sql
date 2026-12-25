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
