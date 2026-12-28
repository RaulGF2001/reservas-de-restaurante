package dev.reservas.estado;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.reservas.ApiTest;
import org.junit.jupiter.api.Test;

class EstadoApiTest extends ApiTest {

	@Test
	void elEstadoEsPublico() throws Exception {
		mvc.perform(get("/api/estado")).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("OK"));
	}

	@Test
	void elRestoDeLaApiExigeIniciarSesion() throws Exception {
		mvc.perform(get("/api/reservas")).andExpect(status().isUnauthorized());
	}

	@Test
	void flywayHaPreparadoLaBaseDeDatos() {
		Integer extensiones = jdbc.queryForObject("select count(*) from pg_extension where extname = 'btree_gist'",
				Integer.class);
		assertThat(extensiones).isEqualTo(1);
	}

}
