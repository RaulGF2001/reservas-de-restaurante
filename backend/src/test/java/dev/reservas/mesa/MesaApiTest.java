package dev.reservas.mesa;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.reservas.ApiTest;
import dev.reservas.usuario.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class MesaApiTest extends ApiTest {

	@Test
	void elEncargadoCreaUnaMesaYElCamareroLaVe() throws Exception {
		enviar(post("/api/mesas"), Rol.ENCARGADO, " Terraza 1 ", 4, true).andExpect(status().isCreated())
			.andExpect(jsonPath("$.nombre").value("Terraza 1"));

		mvc.perform(get("/api/mesas").with(como(Rol.CAMARERO)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].capacidad").value(4));
	}

	@Test
	void unCamareroNoPuedeCrearNiEditarMesas() throws Exception {
		Long id = crearMesa("Mesa 1", 4, true);
		enviar(post("/api/mesas"), Rol.CAMARERO, "Mesa 2", 4, true).andExpect(status().isForbidden())
			.andExpect(jsonPath("$.detail").value("No tienes permiso para hacer esto"));
		enviar(put("/api/mesas/" + id), Rol.CAMARERO, "Mesa 1", 4, false).andExpect(status().isForbidden());
	}

	@Test
	void elNombreNoSePuedeRepetirAlCrearNiAlEditar() throws Exception {
		crearMesa("Mesa 1", 4, true);
		Long otra = crearMesa("Mesa 2", 4, true);
		enviar(post("/api/mesas"), Rol.ENCARGADO, "Mesa 1", 2, true).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Ya existe una mesa llamada «Mesa 1»"));
		enviar(put("/api/mesas/" + otra), Rol.ENCARGADO, "Mesa 1", 4, true).andExpect(status().isConflict());
	}

	@Test
	void unaMesaSeEditaYSeDesactiva() throws Exception {
		Long id = crearMesa("Mesa 1", 4, true);
		enviar(put("/api/mesas/" + id), Rol.ENCARGADO, "Mesa grande", 8, false).andExpect(status().isOk());
		mvc.perform(get("/api/mesas").with(como(Rol.ENCARGADO)))
			.andExpect(jsonPath("$[0].nombre").value("Mesa grande"))
			.andExpect(jsonPath("$[0].capacidad").value(8))
			.andExpect(jsonPath("$[0].activa").value(false));
	}

	@Test
	void editarUnaMesaQueNoExisteDevuelve404() throws Exception {
		enviar(put("/api/mesas/999"), Rol.ENCARGADO, "Mesa 1", 4, true).andExpect(status().isNotFound());
	}

	@Test
	void losDatosNoValidosDevuelven400ConElMotivo() throws Exception {
		enviar(post("/api/mesas"), Rol.ENCARGADO, " ", 0, true).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Escribe el nombre de la mesa. La capacidad debe ser mayor que cero"));
	}

	private ResultActions enviar(MockHttpServletRequestBuilder peticion, Rol rol, String nombre, int capacidad,
			boolean activa) throws Exception {
		return mvc.perform(peticion.with(como(rol))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nombre\": \"%s\", \"capacidad\": %d, \"activa\": %b}".formatted(nombre, capacidad, activa)));
	}

}
