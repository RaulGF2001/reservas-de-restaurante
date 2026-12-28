package dev.reservas.usuario;

import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarios;

	UsuarioDetailsService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	/**
	 * Un usuario desactivado se trata como inexistente. Así la respuesta, y también lo que tarda, es la misma que con
	 * un correo desconocido.
	 */
	@Override
	public UserDetails loadUserByUsername(String email) {
		return usuarios.findByEmailAndActivoTrue(email.strip().toLowerCase(Locale.ROOT))
			.map(u -> new UsuarioAutenticado(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.getPasswordHash()))
			.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
	}

}
