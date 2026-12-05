package com.chocolatada.webmmorpg.tower.repository;

import com.chocolatada.webmmorpg.tower.entity.TowerEnemyEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TowerEnemyRepository extends JpaRepository<TowerEnemyEntity, Long> {
    @Query("SELECT e FROM TowerEnemyEntity e JOIN FETCH e.tower t WHERE t.floor = :floor ORDER BY e.id")
    List<TowerEnemyEntity> findByFloor(@Param("floor") int floor);
}
