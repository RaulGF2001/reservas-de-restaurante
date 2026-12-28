package dev.reservas.reserva;

import java.time.Instant;

import dev.reservas.error.ErrorNegocio;
import dev.reservas.mesa.Mesa;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

@Entity
class Reserva {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Mesa mesa;

	private String nombreCliente;

	private String telefono;

	private int comensales;

	private Instant inicio;

	private Instant fin;

	@Enumerated(EnumType.STRING)
	private EstadoReserva estado = EstadoReserva.CONFIRMADA;

	private String notas;

	/** Id del usuario. Basta con el número: ninguna pantalla necesita cargar el usuario. */
	private Long creadaPor;

	private Instant creadaEn;

	@Version
	private Long version;

	protected Reserva() {
	}

	Reserva(Mesa mesa, String nombreCliente, String telefono, int comensales, Instant inicio, Instant fin,
			String notas, Long creadaPor, Instant creadaEn) {
		this.mesa = mesa;
		this.nombreCliente = nombreCliente;
		this.telefono = telefono;
		this.comensales = comensales;
		this.inicio = inicio;
		this.fin = fin;
		this.notas = notas;
		this.creadaPor = creadaPor;
		this.creadaEn = creadaEn;
	}

	void cambiarEstado(EstadoReserva nuevo) {
		if (!estado.puedePasarA(nuevo)) {
			throw ErrorNegocio.conflicto("La reserva está en estado %s y no puede pasar a %s".formatted(estado, nuevo));
		}
		estado = nuevo;
	}

	Long getId() {
		return id;
	}

	Mesa getMesa() {
		return mesa;
	}

	String getNombreCliente() {
		return nombreCliente;
	}

	String getTelefono() {
		return telefono;
	}

	int getComensales() {
		return comensales;
	}

	Instant getInicio() {
		return inicio;
	}

	Instant getFin() {
		return fin;
	}

	EstadoReserva getEstado() {
		return estado;
	}

	String getNotas() {
		return notas;
	}

}
