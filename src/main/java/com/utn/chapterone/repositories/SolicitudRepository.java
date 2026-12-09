package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Solicitud;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SolicitudRepository extends JpaRepository<Solicitud, Integer> {

    @Query("SELECT COUNT(s) FROM Solicitud s WHERE s.club.idClub = :idClub AND LOWER(s.estado) = 'aceptado'")
    Long contarIntegrantesAceptadosPorClub(@Param("idClub") Integer idClub);

    @Query("""
            SELECT COUNT(DISTINCT s.usuario.idUsuario)
            FROM Solicitud s
            WHERE s.club.idClub = :idClub
              AND LOWER(s.estado) = 'aceptado'
              AND (:idAdmin IS NULL OR s.usuario.idUsuario <> :idAdmin)
            """)
    Long contarMiembrosAceptadosExcluyendoAdmin(@Param("idClub") Integer idClub, @Param("idAdmin") Integer idAdmin);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Solicitud s
            WHERE s.club.idClub = :idClub
              AND s.usuario.idUsuario = :idUsuario
              AND LOWER(s.estado) = 'aceptado'
            """)
    boolean esUsuarioMiembroAceptado(@Param("idClub") Integer idClub, @Param("idUsuario") Integer idUsuario);

    @Query("""
            SELECT s FROM Solicitud s
            JOIN FETCH s.usuario u
            WHERE s.club.idClub = :idClub
              AND LOWER(s.estado) = 'aceptado'
              AND (:idAdmin IS NULL OR u.idUsuario <> :idAdmin)
            ORDER BY s.fechaUnion ASC, s.idSolicitud ASC
            """)
    List<Solicitud> findMiembrosAceptadosPorClubExcluyendoAdmin(
            @Param("idClub") Integer idClub,
            @Param("idAdmin") Integer idAdmin
    );

    @Query("""
            SELECT s FROM Solicitud s
            WHERE s.club.idClub = :idClub
              AND s.usuario.idUsuario = :idUsuario
              AND LOWER(s.estado) = 'aceptado'
            """)
    List<Solicitud> findSolicitudesAceptadasPorClubYUsuario(
            @Param("idClub") Integer idClub,
            @Param("idUsuario") Integer idUsuario
    );

    Optional<Solicitud> findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(Integer idUsuario, Integer idClub);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Solicitud s WHERE s.idSolicitud = :id")
    Optional<Solicitud> findByIdForUpdate(@Param("id") Integer id);

    @Query("SELECT s FROM Solicitud s WHERE s.club.idClub = :idClub AND LOWER(TRIM(s.estado)) = 'pendiente' ORDER BY s.fechaSolicitud ASC, s.idSolicitud ASC")
    List<Solicitud> findPendientesPorClub(@Param("idClub") Integer idClub);

    @Query("SELECT s FROM Solicitud s WHERE s.club.idClub = :idClub AND LOWER(TRIM(s.estado)) = 'aceptado' ORDER BY s.fechaUnion ASC, s.idSolicitud ASC")
    List<Solicitud> findAceptadasPorClub(@Param("idClub") Integer idClub);
}
