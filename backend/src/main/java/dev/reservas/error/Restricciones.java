package dev.reservas.error;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;

public final class Restricciones {

	private Restricciones() {
	}

	/** Se pregunta al driver de PostgreSQL porque Hibernate no da el nombre de las restricciones EXCLUDE. */
	public static boolean incumple(DataIntegrityViolationException e, String restriccion) {
		if (NestedExceptionUtils.getMostSpecificCause(e) instanceof PSQLException causa) {
			ServerErrorMessage mensaje = causa.getServerErrorMessage();
			return mensaje != null && restriccion.equals(mensaje.getConstraint());
		}
		return false;
	}

}
