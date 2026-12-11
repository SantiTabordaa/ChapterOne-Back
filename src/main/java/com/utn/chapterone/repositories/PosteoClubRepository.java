package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.PosteoClub;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PosteoClubRepository extends JpaRepository<PosteoClub, Integer> {
    List<PosteoClub> findByClubIdClub(Integer idClub);
    List<PosteoClub> findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(Integer idClub);
    List<PosteoClub> findByDenunciadoTrueOrderByFechaHoraCreacionDescIdPosteoDesc();
    List<PosteoClub> findByClubIdClubAndDenunciadoTrueOrderByFechaHoraCreacionDescIdPosteoDesc(Integer idClub);
}
