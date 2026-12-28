package dev.reservas.datos;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * En la demo cualquiera puede escribir, así que los datos se restauran cada noche. También al arrancar, porque muchos
 * alojamientos gratuitos apagan la aplicación cuando nadie la usa y no estaría en marcha a esa hora.
 */
@Configuration
@EnableScheduling
@Profile("demo")
class RestauracionDemo {

	private final DatosPrueba datos;

	RestauracionDemo(DatosPrueba datos) {
		this.datos = datos;
	}

	@EventListener(ApplicationReadyEvent.class)
	@Scheduled(cron = "0 0 5 * * *", zone = "Europe/Madrid")
	void restaurar() {
		datos.restaurar();
	}

}
