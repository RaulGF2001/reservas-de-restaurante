package dev.reservas.error;

import org.springframework.http.HttpStatus;

/** Una regla de negocio no se cumple. El mensaje se muestra tal cual al usuario. */
public class ErrorNegocio extends RuntimeException {

	private final HttpStatus estado;

	private ErrorNegocio(HttpStatus estado, String mensaje) {
		super(mensaje);
		this.estado = estado;
	}

	public static ErrorNegocio noValido(String mensaje) {
		return new ErrorNegocio(HttpStatus.BAD_REQUEST, mensaje);
	}

	public static ErrorNegocio noEncontrado(String mensaje) {
		return new ErrorNegocio(HttpStatus.NOT_FOUND, mensaje);
	}

	public static ErrorNegocio conflicto(String mensaje) {
		return new ErrorNegocio(HttpStatus.CONFLICT, mensaje);
	}

	HttpStatus getEstado() {
		return estado;
	}

}
