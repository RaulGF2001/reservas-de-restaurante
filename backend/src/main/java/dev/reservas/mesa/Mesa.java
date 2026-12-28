package dev.reservas.mesa;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Mesa {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String nombre;

	private int capacidad;

	private boolean activa;

	protected Mesa() {
	}

	Mesa(String nombre, int capacidad, boolean activa) {
		cambiar(nombre, capacidad, activa);
	}

	final void cambiar(String nombre, int capacidad, boolean activa) {
		this.nombre = nombre;
		this.capacidad = capacidad;
		this.activa = activa;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public int getCapacidad() {
		return capacidad;
	}

	public boolean isActiva() {
		return activa;
	}

}
