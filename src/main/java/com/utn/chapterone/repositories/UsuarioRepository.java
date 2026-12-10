package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameIgnoreCaseAndIdUsuarioNot(String username, Integer idUsuario);
    boolean existsByEmailIgnoreCaseAndIdUsuarioNot(String email, Integer idUsuario);
    long countByRolIgnoreCase(String rol);
    java.util.Optional<Usuario> findByUsername(String username);
    java.util.Optional<Usuario> findByEmailIgnoreCase(String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM PosteoClub p WHERE p.usuario.idUsuario = :idUsuario")
    void deletePosteosByUsuarioId(@Param("idUsuario") Integer idUsuario);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM Solicitud s WHERE s.usuario.idUsuario = :idUsuario")
    void deleteSolicitudesByUsuarioId(@Param("idUsuario") Integer idUsuario);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM PasswordResetToken t WHERE t.usuario.idUsuario = :idUsuario")
    void deletePasswordResetTokensByUsuarioId(@Param("idUsuario") Integer idUsuario);
}
