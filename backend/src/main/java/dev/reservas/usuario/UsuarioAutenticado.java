package dev.reservas.usuario;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Lo que se guarda en la sesión. No es la entidad, para no dejar un objeto de JPA vivo entre peticiones. */
public class UsuarioAutenticado implements UserDetails, CredentialsContainer {

	private final Long id;

	private final String nombre;

	private final String email;

	private final Rol rol;

	private String passwordHash;

	public UsuarioAutenticado(Long id, String nombre, String email, Rol rol, String passwordHash) {
		this.id = id;
		this.nombre = nombre;
		this.email = email;
		this.rol = rol;
		this.passwordHash = passwordHash;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public Rol getRol() {
		return rol;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
	}

	/** Spring Security lo llama tras comprobar la contraseña: el hash no se queda en la sesión. */
	@Override
	public void eraseCredentials() {
		passwordHash = null;
	}

}
