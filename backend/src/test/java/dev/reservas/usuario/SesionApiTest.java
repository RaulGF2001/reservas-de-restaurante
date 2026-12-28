package dev.reservas.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.reservas.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class SesionApiTest extends ApiTest {

	@BeforeEach
	void crearUsuarios() {
		crearUsuario("ana@example.com", Rol.ENCARGADO, true);
		crearUsuario("baja@example.com", Rol.CAMARERO, false);
	}

	@Test
	void conLaContrasenaCorrectaLaSiguientePeticionLlegaAutenticada() throws Exception {
		MockHttpSession sesion = (MockHttpSession) entrar("ana@example.com", PASSWORD).andExpect(status().isOk())
			.andExpect(jsonPath("$.rol").value("ENCARGADO"))
			.andReturn()
			.getRequest()
			.getSession(false);

		mvc.perform(get("/api/sesion").session(sesion))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("ana@example.com"))
			.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void elCorreoNoDistingueMayusculas() throws Exception {
		entrar(" Ana@Example.com ", PASSWORD).andExpect(status().isOk());
	}

	@Test
	void contrasenaIncorrectaCorreoDesconocidoYUsuarioDesactivadoRespondenIgual() throws Exception {
		String incorrecta = cuerpo401(entrar("ana@example.com", "otra"));
		String desconocido = cuerpo401(entrar("nadie@example.com", PASSWORD));
		String desactivado = cuerpo401(entrar("baja@example.com", PASSWORD));

		assertThat(incorrecta).contains("Correo o contraseña incorrectos");
		assertThat(desconocido).isEqualTo(incorrecta);
		assertThat(desactivado).isEqualTo(incorrecta);
	}

	@Test
	void sinCorreoOContrasenaEsUnaPeticionNoValida() throws Exception {
		entrar("", "").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Escribe tu contraseña. Escribe tu correo"));
	}

	@Test
	void salirCierraLaSesion() throws Exception {
		MockHttpSession sesion = (MockHttpSession) entrar("ana@example.com", PASSWORD).andReturn()
			.getRequest()
			.getSession(false);
		mvc.perform(delete("/api/sesion").session(sesion).with(csrf())).andExpect(status().isNoContent());
		assertThat(sesion.isInvalid()).isTrue();
	}

	@Test
	void sinSesionResponde401ConUnMensaje() throws Exception {
		mvc.perform(get("/api/sesion"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.detail").value("Inicia sesión para continuar"));
	}

	@Test
	void sinTokenCsrfNoSePuedeEntrar() throws Exception {
		mvc.perform(peticionEntrar("ana@example.com", PASSWORD)).andExpect(status().isForbidden());
	}

	private ResultActions entrar(String email, String password) throws Exception {
		return mvc.perform(peticionEntrar(email, password).with(csrf()));
	}

	private MockHttpServletRequestBuilder peticionEntrar(String email,
			String password) {
		return post("/api/sesion").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password));
	}

	private String cuerpo401(ResultActions respuesta) throws Exception {
		return respuesta.andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
	}

}
