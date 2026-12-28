package dev.reservas.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contextos,
			CsrfTokenRepository tokens, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errores)
			throws Exception {
		return http
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/api/estado", "/actuator/health").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/sesion").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/mesas").hasRole("ENCARGADO")
				.requestMatchers(HttpMethod.PUT, "/api/mesas/*").hasRole("ENCARGADO")
				.requestMatchers("/api/**", "/actuator/**").authenticated()
				// El resto son los ficheros estáticos del frontend.
				.anyRequest().permitAll())
			.securityContext(contexto -> contexto.securityContextRepository(contextos))
			// No hay redirecciones tras el login: guardar la petición solo crearía sesiones para anónimos.
			.requestCache(cache -> cache.disable())
			// Cookie XSRF-TOKEN que el frontend devuelve en la cabecera X-XSRF-TOKEN.
			.csrf(csrf -> csrf.spa().csrfTokenRepository(tokens))
			.logout(salir -> salir
				.logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.DELETE, "/api/sesion"))
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			// Los errores de los filtros no pasan por los controladores: se envían a ManejadorErrores
			// para que 401 y 403 tengan el mismo formato que los demás.
			.exceptionHandling(e -> e
				.authenticationEntryPoint((req, res, ex) -> errores.resolveException(req, res, null, ex))
				.accessDeniedHandler((req, res, ex) -> errores.resolveException(req, res, null, ex)))
			.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
		return configuracion.getAuthenticationManager();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository() {
		return CookieCsrfTokenRepository.withHttpOnlyFalse();
	}

	/** Al entrar cambian el identificador de sesión (evita la fijación de sesión) y el token CSRF. */
	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository tokens) {
		// Sin nombre de atributo, el token se genera en el momento. Por defecto se pospone: la respuesta borraría la
		// cookie anterior sin enviar la nueva, y la siguiente petición de escritura daría 403.
		CsrfTokenRequestAttributeHandler inmediato = new CsrfTokenRequestAttributeHandler();
		inmediato.setCsrfRequestAttributeName(null);
		CsrfAuthenticationStrategy renovarCsrf = new CsrfAuthenticationStrategy(tokens);
		renovarCsrf.setRequestHandler(inmediato);
		return new CompositeSessionAuthenticationStrategy(
				List.of(new ChangeSessionIdAuthenticationStrategy(), renovarCsrf));
	}

}
