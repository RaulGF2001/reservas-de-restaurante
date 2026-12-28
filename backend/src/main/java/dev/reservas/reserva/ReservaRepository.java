package dev.reservas.reserva;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import dev.reservas.mesa.Mesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ReservaRepository extends JpaRepository<Reserva, Long> {

	// JOIN FETCH trae la mesa en la misma consulta; sin él habría una consulta más por reserva.
	@Query("""
			SELECT r FROM Reserva r JOIN FETCH r.mesa
			WHERE r.inicio >= :desde AND r.inicio < :hasta
			ORDER BY r.inicio, r.mesa.nombre
			""")
	List<Reserva> queEmpiezanEntre(Instant desde, Instant hasta);

	@Query("SELECT r FROM Reserva r JOIN FETCH r.mesa WHERE r.id = :id")
	Optional<Reserva> buscarConMesa(Long id);

	/** Mismo criterio que la restricción reserva_sin_solape: intervalo [inicio, fin) y solo estados activos. */
	@Query("""
			SELECT m FROM Mesa m
			WHERE m.activa AND m.capacidad >= :comensales
			AND NOT EXISTS (
				SELECT 1 FROM Reserva r
				WHERE r.mesa = m AND r.estado IN :activos AND r.inicio < :fin AND r.fin > :inicio
			)
			ORDER BY m.capacidad, m.nombre
			""")
	List<Mesa> mesasLibres(Instant inicio, Instant fin, int comensales, Collection<EstadoReserva> activos);

}
