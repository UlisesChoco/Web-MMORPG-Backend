package com.chocolatada.webmmorpg.loot.repository;

import com.chocolatada.webmmorpg.loot.entity.EnemyItemDropEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnemyItemDropRepository extends JpaRepository<EnemyItemDropEntity, Long> {
    List<EnemyItemDropEntity> findByEnemyIdOrderByIdAsc(Long enemyId);
}
