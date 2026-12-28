package dev.reservas.datos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import dev.reservas.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ActiveProfiles("demo")
@TestPropertySource(properties = { "DEMO_PASSWORD_ENCARGADO=clave-encargado", "DEMO_PASSWORD_CAMARERO=clave-camarero" })
class DatosPruebaTest extends ApiTest {

	@Autowired
	DatosPrueba datos;

	@Autowired
	RestauracionDemo demo;

	@Autowired
	PasswordEncoder encoder;

	@Test
	void creaUnUsuarioDeCadaRolSinGuardarLaContrasenaEnClaro() {
		datos.run(null);
		assertThat(jdbc.queryForList("SELECT rol FROM usuario", String.class))
			.containsExactlyInAnyOrder("ENCARGADO", "CAMARERO");
		String hash = jdbc.queryForObject("SELECT password_hash FROM usuario WHERE rol = 'ENCARGADO'", String.class);
		assertThat(hash).startsWith("$2").doesNotContain("clave-encargado");
		assertThat(encoder.matches("clave-encargado", hash)).isTrue();
	}

	@Test
	void arrancarOtraVezNoDuplicaNiBorraNada() {
		datos.run(null);
		jdbc.update("UPDATE mesa SET nombre = 'Cambiada' WHERE nombre = 'Sala 1'");
		datos.run(null);
		assertThat(nombresDeMesas()).hasSize(6).contains("Cambiada");
	}

	@Test
	void laDemoRecuperaLosDatosDeEjemplo() {
		datos.run(null);
		jdbc.update("DELETE FROM reserva");
		jdbc.update("UPDATE mesa SET nombre = 'Cambiada' WHERE nombre = 'Sala 1'");
		demo.restaurar();
		assertThat(nombresDeMesas()).hasSize(6).contains("Sala 1");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM reserva", Integer.class)).isEqualTo(6);
	}

	private List<String> nombresDeMesas() {
		return jdbc.queryForList("SELECT nombre FROM mesa", String.class);
	}

}
