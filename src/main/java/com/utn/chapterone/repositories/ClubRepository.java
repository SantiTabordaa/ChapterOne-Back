package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Club;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClubRepository extends JpaRepository<Club, Integer> {
    boolean existsByAdmin_IdUsuario(Integer idUsuario);
    boolean existsByNombreClubIgnoreCase(String nombreClub);
    boolean existsByNombreClubIgnoreCaseAndIdClubNot(String nombreClub, Integer idClub);

    @Query("""
            SELECT DISTINCT c
            FROM Club c
            LEFT JOIN c.solicitudes s
            WHERE c.admin.idUsuario = :idUsuario
               OR (s.usuario.idUsuario = :idUsuario AND LOWER(s.estado) = 'aceptado')
            ORDER BY c.nombreClub ASC
            """)
    List<Club> findClubesDeUsuario(@Param("idUsuario") Integer idUsuario);
}