-- Permite combinar "misma mesa" (=) y "horarios que se solapan" (&&)
-- en una sola restricción EXCLUDE sobre la tabla de reservas.
CREATE EXTENSION IF NOT EXISTS btree_gist;
