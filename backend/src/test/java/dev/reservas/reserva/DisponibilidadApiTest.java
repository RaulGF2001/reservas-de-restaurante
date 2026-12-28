package dev.reservas.reserva;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import dev.reservas.ApiTest;
import dev.reservas.usuario.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.ResultActions;

/** Hay una única reserva de 20:00 a 21:30 (UTC) y se pregunta por distintas horas. */
class DisponibilidadApiTest extends ApiTest {

	private Long mesa;

	@BeforeEach
	void crearMesaBase() {
		mesa = crearMesa("Mesa 1", 4, true);
	}

	@ParameterizedTest(name = "{0} durante {1} min: {2}")
	@CsvSource({ "20:00, 90, ocupada", // igual
			"19:00, 90, ocupada", // pisa el principio
			"21:00, 90, ocupada", // pisa el final
			"20:30, 30, ocupada", // dentro
			"19:30, 180, ocupada", // la contiene
			"18:30, 90, libre", // termina justo cuando empieza
			"21:30, 90, libre" }) // empieza justo cuando termina
	void unaMesaEstaLibreSiElHorarioNoSeSolapa(String hora, int duracion, String esperado) throws Exception {
		guardarReserva("CONFIRMADA");
		consultar("2027-01-10T" + hora + ":00Z", duracion, 2).andExpect(status().isOk())
			.andExpect(jsonPath("$[*].nombre", is(libres(esperado))));
	}

	@ParameterizedTest
	@CsvSource({ "CONFIRMADA, ocupada", "SENTADA, ocupada", "CANCELADA, libre", "FINALIZADA, libre",
			"NO_PRESENTADA, libre" })
	void soloOcupanLaMesaLasReservasActivas(String estado, String esperado) throws Exception {
		guardarReserva(estado);
		consultar("2027-01-10T20:00:00Z", 90, 2)
			.andExpect(jsonPath("$[*].nombre", is(libres(esperado))));
	}

	@Test
	void vanDeMenorAMayorCapacidadSinLasPequenasNiLasDesactivadas() throws Exception {
		crearMesa("Grande", 8, true);
		crearMesa("Pareja", 2, true);
		crearMesa("Justa", 3, true);
		crearMesa("Cerrada", 4, false);
		consultar("2027-01-10T20:00:00Z", 90, 3)
			.andExpect(jsonPath("$[*].nombre", contains("Justa", "Mesa 1", "Grande")));
	}

	@Test
	void losParametrosNoValidosDevuelven400() throws Exception {
		consultar("2027-01-10T20:00:00Z", 90, 0).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Los comensales deben ser más de cero"));
		consultar("2027-01-10T20:00:00Z", 5, 2).andExpect(status().isBadRequest());
		consultar("mañana", 90, 2).andExpect(status().isBadRequest());
	}

	private static List<String> libres(String esperado) {
		return esperado.equals("libre") ? List.of("Mesa 1") : List.of();
	}

	private ResultActions consultar(String inicio, int duracion, int comensales) throws Exception {
		return mvc.perform(get("/api/mesas/disponibles").with(como(Rol.CAMARERO))
			.param("inicio", inicio)
			.param("duracion", String.valueOf(duracion))
			.param("comensales", String.valueOf(comensales)));
	}

	private void guardarReserva(String estado) {
		Long usuario = crearUsuario("autor@example.com", Rol.CAMARERO, true);
		jdbc.update("""
				INSERT INTO reserva (mesa_id, nombre_cliente, telefono, comensales, inicio, fin, estado, creada_por)
				VALUES (?, 'Lucía', '600000000', 2, ?, ?, ?, ?)
				""", mesa, Timestamp.from(Instant.parse("2027-01-10T20:00:00Z")),
				Timestamp.from(Instant.parse("2027-01-10T21:30:00Z")), estado, usuario);
	}

}
