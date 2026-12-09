package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    java.util.Optional<Usuario> findByUsername(String username);
    java.util.Optional<Usuario> findByEmailIgnoreCase(String email);
}
