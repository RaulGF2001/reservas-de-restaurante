package dev.reservas;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import dev.reservas.usuario.Rol;
import dev.reservas.usuario.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Base de los tests de la API: aplicación completa, PostgreSQL real y reloj parado en {@link #AHORA}.
 * No usa {@code @Transactional}: vacía las tablas antes de cada test, y así las transacciones son las de verdad.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, ApiTest.RelojParado.class })
public abstract class ApiTest {

	/** Domingo 10 de enero de 2027, 13:00 en Madrid. */
	protected static final Instant AHORA = Instant.parse("2027-01-10T12:00:00Z");

	protected static final String PASSWORD = "secreta-123";

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encoder;

	@BeforeEach
	void vaciarTablas() {
		jdbc.execute("TRUNCATE usuario, mesa, reserva RESTART IDENTITY CASCADE");
	}

	protected Long crearUsuario(String email, Rol rol, boolean activo) {
		return jdbc.queryForObject("""
				INSERT INTO usuario (nombre, email, password_hash, rol, activo) VALUES (?, ?, ?, ?, ?) RETURNING id
				""", Long.class, "Usuario de prueba", email, encoder.encode(PASSWORD), rol.name(), activo);
	}

	protected Long crearMesa(String nombre, int capacidad, boolean activa) {
		return jdbc.queryForObject("INSERT INTO mesa (nombre, capacidad, activa) VALUES (?, ?, ?) RETURNING id",
				Long.class, nombre, capacidad, activa);
	}

	/** Petición con la sesión ya iniciada por un usuario nuevo de ese rol. */
	protected RequestPostProcessor como(Rol rol) {
		String email = rol.name().toLowerCase() + "@example.com";
		Long id = jdbc.query("SELECT id FROM usuario WHERE email = ?", (rs, i) -> rs.getLong(1), email)
			.stream()
			.findFirst()
			.orElseGet(() -> crearUsuario(email, rol, true));
		return user(new UsuarioAutenticado(id, "Usuario de prueba", email, rol, null));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class RelojParado {

		@Bean
		@Primary
		Clock relojParado() {
			return Clock.fixed(AHORA, ZoneOffset.UTC);
		}

	}

}
