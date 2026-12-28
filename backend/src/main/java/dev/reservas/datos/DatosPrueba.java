package dev.reservas.datos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({ "dev", "demo" })
class DatosPrueba implements ApplicationRunner {

	private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

	private final JdbcTemplate jdbc;

	private final PasswordEncoder encoder;

	private final Clock clock;

	private final String passwordEncargado;

	private final String passwordCamarero;

	DatosPrueba(JdbcTemplate jdbc, PasswordEncoder encoder, Clock clock,
			@Value("${reservas.datos.password-encargado}") String passwordEncargado,
			@Value("${reservas.datos.password-camarero}") String passwordCamarero) {
		this.jdbc = jdbc;
		this.encoder = encoder;
		this.clock = clock;
		this.passwordEncargado = passwordEncargado;
		this.passwordCamarero = passwordCamarero;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		guardarUsuario("Elena Encargada", "encargado@example.com", passwordEncargado, "ENCARGADO");
		guardarUsuario("Carlos Camarero", "camarero@example.com", passwordCamarero, "CAMARERO");
		if (jdbc.queryForObject("SELECT count(*) FROM mesa", Integer.class) == 0) {
			restaurar();
		}
	}

	/** Borra todas las mesas y reservas y carga las de ejemplo, con las reservas en el día de hoy. */
	@Transactional
	public void restaurar() {
		jdbc.execute("TRUNCATE reserva, mesa RESTART IDENTITY");
		guardarMesa("Barra 1", 2, true);
		guardarMesa("Sala 1", 2, true);
		guardarMesa("Sala 2", 4, true);
		guardarMesa("Sala 3", 6, true);
		guardarMesa("Terraza 1", 4, true);
		guardarMesa("Terraza 2", 8, false);

		guardarReserva("Sala 1", "Marta Ejemplo", 2, "14:00", "FINALIZADA", null);
		guardarReserva("Sala 2", "Pablo Ejemplo", 4, "14:30", "NO_PRESENTADA", null);
		guardarReserva("Sala 2", "Lucía Ejemplo", 3, "21:00", "CONFIRMADA", "Necesitan una trona");
		guardarReserva("Sala 3", "Grupo Ejemplo", 6, "21:30", "CONFIRMADA", "Cumpleaños");
		guardarReserva("Terraza 1", "Jorge Ejemplo", 4, "21:00", "CANCELADA", null);
		guardarReserva("Sala 2", "Nuria Ejemplo", 2, "22:30", "CONFIRMADA", null);
	}

	private void guardarMesa(String nombre, int capacidad, boolean activa) {
		jdbc.update("INSERT INTO mesa (nombre, capacidad, activa) VALUES (?, ?, ?)", nombre, capacidad, activa);
	}

	private void guardarReserva(String mesa, String cliente, int comensales, String hora, String estado,
			String notas) {
		ZonedDateTime inicio = LocalDate.now(clock.withZone(MADRID)).atTime(LocalTime.parse(hora)).atZone(MADRID);
		jdbc.update("""
				INSERT INTO reserva (mesa_id, nombre_cliente, telefono, comensales, inicio, fin, estado, notas, creada_por)
				SELECT m.id, ?, '600 000 000', ?, ?, ?, ?, ?, u.id
				FROM mesa m, usuario u WHERE m.nombre = ? AND u.email = 'camarero@example.com'
				""", cliente, comensales, inicio.toOffsetDateTime(), inicio.plusMinutes(90).toOffsetDateTime(), estado,
				notas, mesa);
	}

	private void guardarUsuario(String nombre, String email, String password, String rol) {
		jdbc.update("""
				INSERT INTO usuario (nombre, email, password_hash, rol) VALUES (?, ?, ?, ?)
				ON CONFLICT (email) DO UPDATE SET password_hash = excluded.password_hash
				""", nombre, email, encoder.encode(password), rol);
	}

}
