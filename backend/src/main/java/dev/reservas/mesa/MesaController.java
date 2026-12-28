package dev.reservas.mesa;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo el encargado puede crear y editar: la regla está en SecurityConfig. */
@RestController
@RequestMapping("/api/mesas")
class MesaController {

	private final MesaService servicio;

	MesaController(MesaService servicio) {
		this.servicio = servicio;
	}

	@GetMapping
	List<MesaRespuesta> listar() {
		return servicio.listar().stream().map(MesaRespuesta::de).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	MesaRespuesta crear(@Valid @RequestBody DatosMesa datos) {
		return MesaRespuesta.de(servicio.crear(datos.nombre(), datos.capacidad(), datos.activa()));
	}

	@PutMapping("/{id}")
	MesaRespuesta editar(@PathVariable Long id, @Valid @RequestBody DatosMesa datos) {
		return MesaRespuesta.de(servicio.editar(id, datos.nombre(), datos.capacidad(), datos.activa()));
	}

	record DatosMesa(
			@NotBlank(message = "Escribe el nombre de la mesa")
			@Size(max = 50, message = "El nombre no puede pasar de 50 caracteres") String nombre,
			@NotNull(message = "Indica la capacidad")
			@Positive(message = "La capacidad debe ser mayor que cero")
			@Max(value = 100, message = "La capacidad no puede pasar de 100") Integer capacidad,
			@NotNull(message = "Indica si la mesa está activa") Boolean activa) {
	}

}
