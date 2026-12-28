package dev.reservas.error;

import java.util.stream.Collectors;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Convierte los errores en ProblemDetail. El frontend muestra {@code detail}, así que va en español. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail errorDeNegocio(ErrorNegocio e) {
		return ProblemDetail.forStatusAndDetail(e.getEstado(), e.getMessage());
	}

	@ExceptionHandler
	ProblemDetail credencialesIncorrectas(BadCredentialsException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
	}

	@ExceptionHandler
	ProblemDetail sinSesion(AuthenticationException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar");
	}

	@ExceptionHandler
	ProblemDetail sinPermiso(AccessDeniedException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "No tienes permiso para hacer esto");
	}

	@ExceptionHandler
	ProblemDetail csrfNoValido(CsrfException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "La página ha caducado. Recárgala e inténtalo otra vez");
	}

	@ExceptionHandler
	ProblemDetail cambioSimultaneo(OptimisticLockingFailureException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Otra persona acaba de modificar estos datos. Vuelve a cargarlos");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detalle = e.getAllErrors()
			.stream()
			.map(MessageSourceResolvable::getDefaultMessage)
			.sorted()
			.collect(Collectors.joining(". "));
		return datosNoValidos(e, detalle, headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detalle = e.getAllErrors()
			.stream()
			.map(MessageSourceResolvable::getDefaultMessage)
			.sorted()
			.collect(Collectors.joining(". "));
		return datosNoValidos(e, detalle, headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return datosNoValidos(e, "Los datos enviados no tienen el formato esperado", headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		return datosNoValidos(e, "Los datos enviados no tienen el formato esperado", headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return datosNoValidos(e, "Falta el dato «" + e.getParameterName() + "»", headers, request);
	}

	private ResponseEntity<Object> datosNoValidos(Exception e, String detalle, HttpHeaders headers,
			WebRequest request) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
		return handleExceptionInternal(e, problema, headers, HttpStatus.BAD_REQUEST, request);
	}

}
