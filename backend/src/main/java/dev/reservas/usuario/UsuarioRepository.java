package dev.reservas.usuario;

import java.util.Optional;

import org.springframework.data.repository.Repository;

interface UsuarioRepository extends Repository<Usuario, Long> {

	Optional<Usuario> findByEmailAndActivoTrue(String email);

}
