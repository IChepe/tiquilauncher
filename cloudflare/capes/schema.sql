-- Capa de TiquiLauncher elegida por cada jugador (uuid sin guiones).
CREATE TABLE IF NOT EXISTS capes (
  uuid TEXT PRIMARY KEY,
  cape TEXT NOT NULL,
  updated INTEGER NOT NULL
);
