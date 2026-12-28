package dev.reservas.reserva;

import java.util.Set;

enum EstadoReserva {

	CONFIRMADA, SENTADA, FINALIZADA, CANCELADA, NO_PRESENTADA;

	/** Estados que ocupan la mesa. Deben coincidir con el WHERE de la restricción reserva_sin_solape. */
	static final Set<EstadoReserva> ACTIVOS = Set.of(CONFIRMADA, SENTADA);

	boolean puedePasarA(EstadoReserva nuevo) {
		return switch (this) {
			case CONFIRMADA -> nuevo == SENTADA || nuevo == CANCELADA || nuevo == NO_PRESENTADA;
			case SENTADA -> nuevo == FINALIZADA;
			case FINALIZADA, CANCELADA, NO_PRESENTADA -> false;
		};
	}

}
