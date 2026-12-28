package dev.reservas.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import dev.reservas.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

/** Cookies con un servidor de verdad: MockMvc simula la sesión y el token CSRF, y no detecta estos fallos. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class SesionHttpTest extends ApiTest {

	private final CookieManager cookies = new CookieManager();

	private final HttpClient navegador = HttpClient.newBuilder().cookieHandler(cookies).build();

	@Value("${local.server.port}")
	private int puerto;

	@Test
	void alEntrarSeRenuevanLaSesionYElTokenCsrf() throws Exception {
		crearUsuario("ana@example.com", Rol.ENCARGADO, true);

		enviar("GET", "/api/estado", null);
		String primerToken = cookie("XSRF-TOKEN");
		assertThat(entrar().statusCode()).isEqualTo(200);
		String primeraSesion = cookie("JSESSIONID");
		assertThat(cookie("XSRF-TOKEN")).isNotNull().isNotEqualTo(primerToken);

		// La segunda entrada usa el token recién recibido, así que también comprueba que sirve.
		assertThat(entrar().statusCode()).isEqualTo(200);
		assertThat(cookie("JSESSIONID")).isNotEqualTo(primeraSesion);

		assertThat(enviar("DELETE", "/api/sesion", null).statusCode()).isEqualTo(204);
		assertThat(enviar("GET", "/api/sesion", null).statusCode()).isEqualTo(401);
	}

	@Test
	void unaPeticionAnonimaNoCreaSesion() throws Exception {
		assertThat(enviar("GET", "/api/sesion", null).statusCode()).isEqualTo(401);
		assertThat(cookie("JSESSIONID")).isNull();
		assertThat(cookie("XSRF-TOKEN")).isNotNull();
	}

	private HttpResponse<String> entrar() throws Exception {
		return enviar("POST", "/api/sesion",
				"{\"email\": \"ana@example.com\", \"password\": \"%s\"}".formatted(PASSWORD));
	}

	private HttpResponse<String> enviar(String metodo, String ruta, String json) throws Exception {
		HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
			.method(metodo, json == null ? BodyPublishers.noBody() : BodyPublishers.ofString(json))
			.header("Content-Type", "application/json");
		String token = cookie("XSRF-TOKEN");
		if (token != null) {
			peticion.header("X-XSRF-TOKEN", token);
		}
		return navegador.send(peticion.build(), BodyHandlers.ofString());
	}

	private String cookie(String nombre) {
		return cookies.getCookieStore()
			.getCookies()
			.stream()
			.filter(c -> c.getName().equals(nombre))
			.map(HttpCookie::getValue)
			.findFirst()
			.orElse(null);
	}

}
