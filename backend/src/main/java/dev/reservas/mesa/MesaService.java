package dev.reservas.mesa;

import java.util.List;

import dev.reservas.error.ErrorNegocio;
import dev.reservas.error.Restricciones;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
class MesaService {

	private final MesaRepository mesas;

	MesaService(MesaRepository mesas) {
		this.mesas = mesas;
	}

	List<Mesa> listar() {
		return mesas.findAllByOrderByNombre();
	}

	Mesa crear(String nombre, int capacidad, boolean activa) {
		return guardar(new Mesa(nombre.strip(), capacidad, activa));
	}

	Mesa editar(Long id, String nombre, int capacidad, boolean activa) {
		Mesa mesa = mesas.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("La mesa no existe"));
		mesa.cambiar(nombre.strip(), capacidad, activa);
		return guardar(mesa);
	}

	/** El nombre repetido lo detecta la base de datos: comprobarlo antes dejaría un hueco entre dos peticiones. */
	private Mesa guardar(Mesa mesa) {
		try {
			return mesas.saveAndFlush(mesa);
		}
		catch (DataIntegrityViolationException e) {
			if (Restricciones.incumple(e, "mesa_nombre_key")) {
				throw ErrorNegocio.conflicto("Ya existe una mesa llamada «" + mesa.getNombre() + "»");
			}
			throw e;
		}
	}

}
