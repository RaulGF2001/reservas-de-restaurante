CREATE TABLE mesa (
  id        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nombre    varchar(50) NOT NULL UNIQUE,
  capacidad integer     NOT NULL CHECK (capacidad > 0),
  activa    boolean     NOT NULL DEFAULT true
);
