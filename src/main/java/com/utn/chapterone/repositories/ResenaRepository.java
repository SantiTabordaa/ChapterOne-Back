package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResenaRepository extends JpaRepository<Resena, Integer> {

    List<Resena> findByLectura_Libro_IdLibroOrderByFechaResenaDescIdResenaDesc(Integer idLibro);

    List<Resena> findByDenunciadaTrueOrderByFechaResenaDescIdResenaDesc();

    Optional<Resena> findByLectura_IdLectura(Integer idLectura);

    Optional<Resena> findByLectura_Usuario_IdUsuarioAndLectura_Libro_IdLibro(Integer idUsuario, Integer idLibro);

    @Query("""
            SELECT r FROM Resena r
            JOIN FETCH r.lectura l
            JOIN FETCH l.usuario u
            JOIN FETCH l.libro b
            WHERE b.idLibro = :idLibro
              AND (
                (:idAdmin IS NOT NULL AND u.idUsuario = :idAdmin)
                OR EXISTS (
                  SELECT 1 FROM Solicitud s
                  WHERE s.club.idClub = :idClub
                    AND s.usuario.idUsuario = u.idUsuario
                    AND LOWER(s.estado) = 'aceptado'
                )
              )
            ORDER BY r.fechaResena DESC, r.idResena DESC
            """)
    List<Resena> findResenasDeMiembrosPorClubYLibro(
            @Param("idClub") Integer idClub,
            @Param("idLibro") Integer idLibro,
            @Param("idAdmin") Integer idAdmin
    );
}
