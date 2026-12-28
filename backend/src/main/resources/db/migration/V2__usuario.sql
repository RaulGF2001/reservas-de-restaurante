CREATE TABLE usuario (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nombre        varchar(100) NOT NULL,
  email         varchar(254) NOT NULL UNIQUE CHECK (email = lower(email)),
  password_hash varchar(255) NOT NULL,
  rol           varchar(20)  NOT NULL CHECK (rol IN ('ENCARGADO', 'CAMARERO')),
  activo        boolean      NOT NULL DEFAULT true
);
