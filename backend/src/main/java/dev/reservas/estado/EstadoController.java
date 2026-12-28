package dev.reservas.estado;

import java.time.Clock;
import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/estado")
class EstadoController {

	private final Clock clock;

	EstadoController(Clock clock) {
		this.clock = clock;
	}

	@GetMapping
	Estado consultar() {
		return new Estado("OK", clock.instant());
	}

	record Estado(String estado, Instant hora) {
	}

}
