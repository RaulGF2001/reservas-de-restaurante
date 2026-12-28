package dev.reservas.reserva;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import dev.reservas.ApiTest;
import dev.reservas.usuario.Rol;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * La prueba central del proyecto: varias personas reservan la misma mesa a la vez y solo una lo consigue.
 * Se repite porque un fallo de concurrencia puede no salir a la primera.
 */
class ConcurrenciaTest extends ApiTest {

	@RepeatedTest(5)
	void dosReservasALaVezSoloGuardanUna() throws Exception {
		assertThat(reservarALaVez(2)).containsExactlyInAnyOrder(201, 409);
		assertThat(reservasGuardadas()).isEqualTo(1);
	}

	@RepeatedTest(3)
	void conMasPeticionesTampocoSeDuplica() throws Exception {
		assertThat(reservarALaVez(8)).containsOnlyOnce(201).containsOnly(201, 409);
		assertThat(reservasGuardadas()).isEqualTo(1);
	}

	private List<Integer> reservarALaVez(int personas) throws Exception {
		Long mesa = crearMesa("Mesa 1", 4, true);
		RequestPostProcessor camarero = como(Rol.CAMARERO);
		String reserva = """
				{"mesaId": %d, "nombreCliente": "Lucía", "telefono": "600000000", "comensales": 2,
				 "inicio": "2027-01-10T20:00:00Z"}
				""".formatted(mesa);

		// La barrera retiene a cada hilo hasta que han llegado todos: así las peticiones salen a la vez.
		CyclicBarrier salida = new CyclicBarrier(personas);
		try (ExecutorService hilos = Executors.newFixedThreadPool(personas)) {
			List<Future<Integer>> respuestas = new ArrayList<>();
			for (int i = 0; i < personas; i++) {
				respuestas.add(hilos.submit(() -> {
					salida.await(10, TimeUnit.SECONDS);
					return mvc
						.perform(post("/api/reservas").with(camarero)
							.with(csrf())
							.contentType(MediaType.APPLICATION_JSON)
							.content(reserva))
						.andReturn()
						.getResponse()
						.getStatus();
				}));
			}
			List<Integer> estados = new ArrayList<>();
			for (Future<Integer> respuesta : respuestas) {
				estados.add(respuesta.get(30, TimeUnit.SECONDS));
			}
			return estados;
		}
	}

	private Integer reservasGuardadas() {
		return jdbc.queryForObject("SELECT count(*) FROM reserva", Integer.class);
	}

}
