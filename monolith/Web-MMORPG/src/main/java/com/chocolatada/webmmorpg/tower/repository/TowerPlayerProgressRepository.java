package com.chocolatada.webmmorpg.tower.repository;

import com.chocolatada.webmmorpg.tower.entity.TowerPlayerProgressEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TowerPlayerProgressRepository extends JpaRepository<TowerPlayerProgressEntity, Long> {
    Optional<TowerPlayerProgressEntity> findByPlayerId(Long playerId);

    @Query("SELECT p FROM TowerPlayerProgressEntity p JOIN FETCH p.tower WHERE p.playerId = :playerId")
    Optional<TowerPlayerProgressEntity> findProgressWithTower(@Param("playerId") Long playerId);
}
