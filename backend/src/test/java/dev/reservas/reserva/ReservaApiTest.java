package dev.reservas.reserva;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;

import dev.reservas.ApiTest;
import dev.reservas.usuario.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class ReservaApiTest extends ApiTest {

	/** Las 21:00 en Madrid del mismo día en que está parado el reloj. */
	private static final Instant LAS_21 = Instant.parse("2027-01-10T20:00:00Z");

	private Long mesa;

	@BeforeEach
	void crearDatos() {
		mesa = crearMesa("Mesa 1", 4, true);
	}

	@Test
	void porDefectoDura90MinutosYGuardaQuienLaCreo() throws Exception {
		reservar(mesa, LAS_21, null, 4).andExpect(status().isCreated())
			.andExpect(jsonPath("$.estado").value("CONFIRMADA"))
			.andExpect(jsonPath("$.mesa").value("Mesa 1"))
			.andExpect(jsonPath("$.fin").value("2027-01-10T21:30:00Z"));
		String autor = jdbc.queryForObject(
				"SELECT u.email FROM reserva r JOIN usuario u ON u.id = r.creada_por", String.class);
		assertThat(autor).isEqualTo("camarero@example.com");
	}

	@Test
	void sePuedeIndicarOtraDuracion() throws Exception {
		reservar(mesa, LAS_21, 30, 2).andExpect(jsonPath("$.fin").value("2027-01-10T20:30:00Z"));
	}

	@ParameterizedTest(name = "empieza {0} min después y dura {1}")
	@CsvSource({ "0, 90", "-60, 90", "60, 90", "15, 30", "-30, 240" })
	void unaReservaQueSeSolapaSeRechaza(int desfase, int duracion) throws Exception {
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
		reservar(mesa, LAS_21.plus(Duration.ofMinutes(desfase)), duracion, 2).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("La mesa «Mesa 1» ya está reservada a esa hora. Elige otra mesa u hora"));
	}

	@Test
	void unaReservaPuedeEmpezarCuandoTerminaLaAnterior() throws Exception {
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
		reservar(mesa, LAS_21.plus(Duration.ofMinutes(90)), 90, 2).andExpect(status().isCreated());
		reservar(mesa, LAS_21.minus(Duration.ofMinutes(90)), 90, 2).andExpect(status().isCreated());
	}

	@Test
	void otraMesaSePuedeReservarALaMismaHora() throws Exception {
		Long otra = crearMesa("Mesa 2", 4, true);
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
		reservar(otra, LAS_21, 90, 2).andExpect(status().isCreated());
	}

	@Test
	void alCancelarLaMesaVuelveAEstarLibre() throws Exception {
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
		cambiarEstado(1L, "CANCELADA").andExpect(status().isOk());
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
	}

	@Test
	void losComensalesNoPuedenSuperarLaCapacidad() throws Exception {
		reservar(mesa, LAS_21, 90, 5).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La mesa «Mesa 1» admite como máximo 4 comensales"));
	}

	@Test
	void noSePuedeReservarEnElPasadoPeroSiAhoraMismo() throws Exception {
		reservar(mesa, AHORA.minus(Duration.ofMinutes(1)), 90, 2).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("No se puede reservar en el pasado"));
		reservar(mesa, AHORA, 90, 2).andExpect(status().isCreated());
	}

	@Test
	void noSePuedeReservarUnaMesaDesactivadaNiInexistente() throws Exception {
		Long cerrada = crearMesa("Cerrada", 4, false);
		reservar(cerrada, LAS_21, 90, 2).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La mesa «Cerrada» está desactivada"));
		reservar(999L, LAS_21, 90, 2).andExpect(status().isBadRequest());
	}

	@Test
	void unaPeticionVaciaExplicaLoQueFalta() throws Exception {
		mvc.perform(post("/api/reservas").with(como(Rol.CAMARERO))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Elige una mesa. Escribe el nombre del cliente. Escribe un teléfono. "
					+ "Indica la fecha y la hora. Indica los comensales"));
	}

	@Test
	void unaFechaMalEscritaDevuelve400() throws Exception {
		mvc.perform(get("/api/reservas?fecha=ayer").with(como(Rol.CAMARERO))).andExpect(status().isBadRequest());
		mvc.perform(get("/api/reservas").with(como(Rol.CAMARERO))).andExpect(status().isBadRequest());
	}

	/** A las 23:30 UTC en Madrid ya son las 00:30: la reserva es del día siguiente. */
	@Test
	void elDiaSeCalculaConLaHoraDelRestaurante() throws Exception {
		reservar(mesa, Instant.parse("2027-01-10T23:30:00Z"), 90, 2).andExpect(status().isCreated());
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());

		mvc.perform(get("/api/reservas?fecha=2027-01-10").with(como(Rol.CAMARERO)))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].inicio").value("2027-01-10T20:00:00Z"));
		mvc.perform(get("/api/reservas?fecha=2027-01-11").with(como(Rol.CAMARERO)))
			.andExpect(jsonPath("$.length()").value(1));
	}

	@ParameterizedTest(name = "{0} a {1}: {2}")
	@CsvSource({
			// Las cuatro transiciones del diagrama y las veintiuna que no están en él
			"CONFIRMADA, SENTADA, 200", "CONFIRMADA, CANCELADA, 200", "CONFIRMADA, NO_PRESENTADA, 200",
			"SENTADA, FINALIZADA, 200", //
			"CONFIRMADA, CONFIRMADA, 409", "CONFIRMADA, FINALIZADA, 409", //
			"SENTADA, CONFIRMADA, 409", "SENTADA, SENTADA, 409", "SENTADA, CANCELADA, 409",
			"SENTADA, NO_PRESENTADA, 409", //
			"FINALIZADA, CONFIRMADA, 409", "FINALIZADA, SENTADA, 409", "FINALIZADA, FINALIZADA, 409",
			"FINALIZADA, CANCELADA, 409", "FINALIZADA, NO_PRESENTADA, 409", //
			"CANCELADA, CONFIRMADA, 409", "CANCELADA, SENTADA, 409", "CANCELADA, FINALIZADA, 409",
			"CANCELADA, CANCELADA, 409", "CANCELADA, NO_PRESENTADA, 409", //
			"NO_PRESENTADA, CONFIRMADA, 409", "NO_PRESENTADA, SENTADA, 409", "NO_PRESENTADA, FINALIZADA, 409",
			"NO_PRESENTADA, CANCELADA, 409", "NO_PRESENTADA, NO_PRESENTADA, 409" })
	void soloSePermitenLosCambiosDeEstadoDelDiagrama(String desde, String hasta, int esperado) throws Exception {
		reservar(mesa, LAS_21, 90, 2).andExpect(status().isCreated());
		jdbc.update("UPDATE reserva SET estado = ?", desde);

		cambiarEstado(1L, hasta).andExpect(status().is(esperado));

		String guardado = jdbc.queryForObject("SELECT estado FROM reserva", String.class);
		assertThat(guardado).isEqualTo(esperado == 200 ? hasta : desde);
	}

	@Test
	void cambiarElEstadoDeUnaReservaInexistenteOConUnEstadoInventado() throws Exception {
		cambiarEstado(999L, "SENTADA").andExpect(status().isNotFound());
		cambiarEstado(1L, "INVENTADO").andExpect(status().isBadRequest());
	}

	private ResultActions reservar(Long mesaId, Instant inicio, Integer duracion, int comensales) throws Exception {
		return mvc.perform(post("/api/reservas").with(como(Rol.CAMARERO))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"mesaId": %d, "nombreCliente": "Lucía", "telefono": "600 000 000", "comensales": %d,
					 "inicio": "%s", "duracion": %s}
					""".formatted(mesaId, comensales, inicio, duracion)));
	}

	private ResultActions cambiarEstado(Long id, String estado) throws Exception {
		return mvc.perform(patch("/api/reservas/" + id + "/estado").with(como(Rol.CAMARERO))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"estado\": \"%s\"}".formatted(estado)));
	}

}
