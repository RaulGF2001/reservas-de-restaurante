package dev.reservas.mesa;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MesaRepository extends JpaRepository<Mesa, Long> {

	List<Mesa> findAllByOrderByNombre();

	/** La fila queda bloqueada hasta que termina la transacción de quien llama. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT m FROM Mesa m WHERE m.id = :id")
	Optional<Mesa> buscarYBloquear(Long id);

}
