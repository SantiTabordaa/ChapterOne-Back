package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.HistorialClub;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HistorialClubRepository extends JpaRepository<HistorialClub, Integer> {
    List<HistorialClub> findByClubIdClub(Integer idClub);
    List<HistorialClub> findByLibroIdLibro(Integer idLibro);
    Optional<HistorialClub> findFirstByClubIdClubOrderByIdHistorialDesc(Integer idClub);
    Optional<HistorialClub> findFirstByClubIdClubAndMesAnioOrderByIdHistorialDesc(Integer idClub, String mesAnio);
    boolean existsByLibro_IdLibro(Integer idLibro);
}
