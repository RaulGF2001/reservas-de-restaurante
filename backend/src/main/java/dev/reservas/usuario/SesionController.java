package dev.reservas.usuario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Entrar y consultar el usuario actual. {@code DELETE /api/sesion} lo atiende Spring Security (SecurityConfig). */
@RestController
@RequestMapping("/api/sesion")
class SesionController {

	private final AuthenticationManager authenticationManager;

	private final SessionAuthenticationStrategy sesionNueva;

	private final SecurityContextRepository contextos;

	SesionController(AuthenticationManager authenticationManager, SessionAuthenticationStrategy sesionNueva,
			SecurityContextRepository contextos) {
		this.authenticationManager = authenticationManager;
		this.sesionNueva = sesionNueva;
		this.contextos = contextos;
	}

	@PostMapping
	UsuarioActual entrar(@Valid @RequestBody Credenciales credenciales, HttpServletRequest request,
			HttpServletResponse response) {
		Authentication autenticacion = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(credenciales.email(), credenciales.password()));

		// Con el formulario de Spring Security estos dos pasos son automáticos; con un controlador propio, no.
		sesionNueva.onAuthentication(autenticacion, request, response);
		SecurityContext contexto = SecurityContextHolder.createEmptyContext();
		contexto.setAuthentication(autenticacion);
		SecurityContextHolder.setContext(contexto);
		contextos.saveContext(contexto, request, response);

		return UsuarioActual.de((UsuarioAutenticado) autenticacion.getPrincipal());
	}

	@GetMapping
	UsuarioActual consultar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return UsuarioActual.de(usuario);
	}

	record Credenciales(@NotBlank(message = "Escribe tu correo") String email,
			@NotBlank(message = "Escribe tu contraseña") String password) {
	}

	record UsuarioActual(String nombre, String email, Rol rol) {

		static UsuarioActual de(UsuarioAutenticado usuario) {
			return new UsuarioActual(usuario.getNombre(), usuario.getUsername(), usuario.getRol());
		}

	}

}
