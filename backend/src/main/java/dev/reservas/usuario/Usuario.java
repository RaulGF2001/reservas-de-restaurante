package dev.reservas.usuario;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String nombre;

	private String email;

	private String passwordHash;

	@Enumerated(EnumType.STRING)
	private Rol rol;

	private boolean activo;

	protected Usuario() {
	}

	Long getId() {
		return id;
	}

	String getNombre() {
		return nombre;
	}

	String getEmail() {
		return email;
	}

	String getPasswordHash() {
		return passwordHash;
	}

	Rol getRol() {
		return rol;
	}

}
