package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.PasswordResetToken;
import com.utn.chapterone.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    List<PasswordResetToken> findByUsuarioAndUsedAtIsNull(Usuario usuario);
}
