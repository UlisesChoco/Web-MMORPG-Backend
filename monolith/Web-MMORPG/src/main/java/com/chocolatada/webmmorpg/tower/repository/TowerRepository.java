package com.chocolatada.webmmorpg.tower.repository;

import com.chocolatada.webmmorpg.tower.entity.TowerEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TowerRepository extends JpaRepository<TowerEntity, Long> {
    Optional<TowerEntity> findByFloor(int floor);
    List<TowerEntity> findAllByOrderByFloorAsc();
}
