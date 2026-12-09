package com.utn.chapterone.repositories;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.utn.chapterone.entities.Solicitud;

@Repository
public interface SolicitudRepository extends JpaRepository<Solicitud, Integer> {

    @Query("SELECT COUNT(s) FROM Solicitud s WHERE s.club.idClub = :idClub AND s.estado = 'Aceptado'")
    Long contarIntegrantesAceptadosPorClub(@Param("idClub") Integer idClub);

    Optional<Solicitud> findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(Integer idUsuario, Integer idClub);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Solicitud s WHERE s.idSolicitud = :id")
    Optional<Solicitud> findByIdForUpdate(@Param("id") Integer id);

    @Query("SELECT s FROM Solicitud s WHERE s.club.idClub = :idClub AND LOWER(TRIM(s.estado)) = 'pendiente' ORDER BY s.fechaSolicitud ASC, s.idSolicitud ASC")
    List<Solicitud> findPendientesPorClub(@Param("idClub") Integer idClub);

    @Query("SELECT s FROM Solicitud s WHERE s.club.idClub = :idClub AND LOWER(TRIM(s.estado)) = 'aceptado' ORDER BY s.fechaUnion ASC, s.idSolicitud ASC")
    List<Solicitud> findAceptadasPorClub(@Param("idClub") Integer idClub);
}