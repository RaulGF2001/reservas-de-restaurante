package dev.reservas.mesa;

public record MesaRespuesta(Long id, String nombre, int capacidad, boolean activa) {

	public static MesaRespuesta de(Mesa mesa) {
		return new MesaRespuesta(mesa.getId(), mesa.getNombre(), mesa.getCapacidad(), mesa.isActiva());
	}

}
