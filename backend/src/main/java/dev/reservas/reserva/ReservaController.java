package dev.reservas.reserva;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import dev.reservas.mesa.MesaRespuesta;
import dev.reservas.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReservaController {

	private static final int DURACION_MINIMA = 15;

	private static final int DURACION_MAXIMA = 480;

	private static final String DURACION_NO_VALIDA = "La duración debe estar entre 15 y 480 minutos";

	private static final String COMENSALES_NO_VALIDOS = "Los comensales deben ser más de cero";

	private final ReservaService servicio;

	ReservaController(ReservaService servicio) {
		this.servicio = servicio;
	}

	@GetMapping("/api/reservas")
	List<ReservaRespuesta> delDia(@RequestParam LocalDate fecha) {
		return servicio.delDia(fecha).stream().map(ReservaRespuesta::de).toList();
	}

	@PostMapping("/api/reservas")
	@ResponseStatus(HttpStatus.CREATED)
	ReservaRespuesta crear(@Valid @RequestBody NuevaReserva datos,
			@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return ReservaRespuesta.de(servicio.crear(datos, usuario.getId()));
	}

	@PatchMapping("/api/reservas/{id}/estado")
	ReservaRespuesta cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstado cambio) {
		return ReservaRespuesta.de(servicio.cambiarEstado(id, cambio.estado()));
	}

	/** Está aquí y no en el paquete mesa porque depende de las reservas; al revés habría un ciclo. */
	@GetMapping("/api/mesas/disponibles")
	List<MesaRespuesta> mesasLibres(@RequestParam Instant inicio,
			@RequestParam(defaultValue = NuevaReserva.DURACION_POR_DEFECTO + "")
			@Min(value = DURACION_MINIMA, message = DURACION_NO_VALIDA)
			@Max(value = DURACION_MAXIMA, message = DURACION_NO_VALIDA) int duracion,
			@RequestParam @Positive(message = COMENSALES_NO_VALIDOS) int comensales) {
		return servicio.mesasLibres(inicio, duracion, comensales).stream().map(MesaRespuesta::de).toList();
	}

	record NuevaReserva(@NotNull(message = "Elige una mesa") Long mesaId,
			@NotBlank(message = "Escribe el nombre del cliente")
			@Size(max = 100, message = "El nombre no puede pasar de 100 caracteres") String nombreCliente,
			@NotNull(message = "Escribe un teléfono")
			@Pattern(regexp = "\\s*\\+?[0-9 ]{6,18}\\s*", message = "El teléfono no es válido")
			@Size(max = 20, message = "El teléfono no es válido") String telefono,
			@NotNull(message = "Indica los comensales")
			@Positive(message = COMENSALES_NO_VALIDOS) Integer comensales,
			@NotNull(message = "Indica la fecha y la hora") Instant inicio,
			@Min(value = DURACION_MINIMA, message = DURACION_NO_VALIDA)
			@Max(value = DURACION_MAXIMA, message = DURACION_NO_VALIDA) Integer duracion,
			@Size(max = 500, message = "Las notas no pueden pasar de 500 caracteres") String notas) {

		static final int DURACION_POR_DEFECTO = 90;

		NuevaReserva {
			if (duracion == null) {
				duracion = DURACION_POR_DEFECTO;
			}
		}

	}

	record CambioEstado(@NotNull(message = "Indica el nuevo estado") EstadoReserva estado) {
	}

	record ReservaRespuesta(Long id, Long mesaId, String mesa, String nombreCliente, String telefono, int comensales,
			Instant inicio, Instant fin, EstadoReserva estado, String notas) {

		static ReservaRespuesta de(Reserva r) {
			return new ReservaRespuesta(r.getId(), r.getMesa().getId(), r.getMesa().getNombre(), r.getNombreCliente(),
					r.getTelefono(), r.getComensales(), r.getInicio(), r.getFin(), r.getEstado(), r.getNotas());
		}

	}

}
