CREATE TABLE reserva (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  mesa_id        bigint       NOT NULL REFERENCES mesa (id),
  nombre_cliente varchar(100) NOT NULL,
  telefono       varchar(20)  NOT NULL,
  comensales     integer      NOT NULL CHECK (comensales > 0),
  inicio         timestamptz  NOT NULL,
  fin            timestamptz  NOT NULL,
  estado         varchar(20)  NOT NULL DEFAULT 'CONFIRMADA'
    CHECK (estado IN ('CONFIRMADA', 'SENTADA', 'FINALIZADA', 'CANCELADA', 'NO_PRESENTADA')),
  notas          varchar(500),
  creada_por     bigint       NOT NULL REFERENCES usuario (id),
  creada_en      timestamptz  NOT NULL DEFAULT now(),
  version        bigint       NOT NULL DEFAULT 0, -- evita que dos cambios simultáneos se pisen (@Version)
  CHECK (fin > inicio),
  -- Dos reservas activas de la misma mesa no pueden solaparse. '[)' deja que una empiece cuando acaba la anterior.
  CONSTRAINT reserva_sin_solape EXCLUDE USING gist (
    mesa_id WITH =,
    tstzrange(inicio, fin, '[)') WITH &&
  ) WHERE (estado IN ('CONFIRMADA', 'SENTADA'))
);

-- Para la vista del día
CREATE INDEX reserva_inicio_idx ON reserva (inicio);
