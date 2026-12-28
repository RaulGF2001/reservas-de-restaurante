package dev.reservas.reserva;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import dev.reservas.error.ErrorNegocio;
import dev.reservas.error.Restricciones;
import dev.reservas.mesa.Mesa;
import dev.reservas.mesa.MesaRepository;
import dev.reservas.reserva.ReservaController.NuevaReserva;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReservaService {

	static final ZoneId ZONA_RESTAURANTE = ZoneId.of("Europe/Madrid");

	private final ReservaRepository reservas;

	private final MesaRepository mesas;

	private final Clock clock;

	ReservaService(ReservaRepository reservas, MesaRepository mesas, Clock clock) {
		this.reservas = reservas;
		this.mesas = mesas;
		this.clock = clock;
	}

	List<Reserva> delDia(LocalDate fecha) {
		Instant desde = fecha.atStartOfDay(ZONA_RESTAURANTE).toInstant();
		Instant hasta = fecha.plusDays(1).atStartOfDay(ZONA_RESTAURANTE).toInstant();
		return reservas.queEmpiezanEntre(desde, hasta);
	}

	List<Mesa> mesasLibres(Instant inicio, int duracion, int comensales) {
		return reservas.mesasLibres(inicio, sumarMinutos(inicio, duracion), comensales, EstadoReserva.ACTIVOS);
	}

	/**
	 * Quien impide las reservas duplicadas es la restricción reserva_sin_solape, no este código.
	 * <p>
	 * Bloquear la fila de la mesa solo pone en fila a quienes la reservan a la vez. Sin ese turno, dos INSERT
	 * simultáneos pueden esperarse el uno al otro, y PostgreSQL cancela uno por interbloqueo tras un segundo, con un
	 * error que no dice si la mesa está ocupada.
	 */
	@Transactional
	Reserva crear(NuevaReserva datos, Long usuarioId) {
		Mesa mesa = mesas.buscarYBloquear(datos.mesaId())
			.orElseThrow(() -> ErrorNegocio.noValido("La mesa no existe"));
		if (!mesa.isActiva()) {
			throw ErrorNegocio.noValido("La mesa «" + mesa.getNombre() + "» está desactivada");
		}
		if (datos.comensales() > mesa.getCapacidad()) {
			throw ErrorNegocio.noValido(
					"La mesa «%s» admite como máximo %d comensales".formatted(mesa.getNombre(), mesa.getCapacidad()));
		}
		// Se compara por minutos, que es lo que se elige en pantalla: así se puede reservar para "ahora mismo".
		if (datos.inicio().isBefore(clock.instant().truncatedTo(ChronoUnit.MINUTES))) {
			throw ErrorNegocio.noValido("No se puede reservar en el pasado");
		}
		return guardar(datos, mesa, usuarioId);
	}

	private Reserva guardar(NuevaReserva datos, Mesa mesa, Long usuarioId) {
		Reserva reserva = new Reserva(mesa, datos.nombreCliente().strip(), datos.telefono().strip(),
				datos.comensales(), datos.inicio(), sumarMinutos(datos.inicio(), datos.duracion()), datos.notas(),
				usuarioId, clock.instant());
		try {
			// Con save() a secas el INSERT podría retrasarse hasta el final de la transacción, fuera de este try.
			return reservas.saveAndFlush(reserva);
		}
		catch (DataIntegrityViolationException e) {
			if (Restricciones.incumple(e, "reserva_sin_solape")) {
				throw ErrorNegocio
					.conflicto("La mesa «" + mesa.getNombre() + "» ya está reservada a esa hora. Elige otra mesa u hora");
			}
			throw e;
		}
	}

	/** Si otra persona cambia la reserva a la vez, {@code @Version} hace fallar el segundo cambio (409). */
	@Transactional
	Reserva cambiarEstado(Long id, EstadoReserva nuevo) {
		Reserva reserva = reservas.buscarConMesa(id)
			.orElseThrow(() -> ErrorNegocio.noEncontrado("La reserva no existe"));
		reserva.cambiarEstado(nuevo);
		return reserva;
	}

	private static Instant sumarMinutos(Instant inicio, int minutos) {
		return inicio.plus(Duration.ofMinutes(minutos));
	}

}
