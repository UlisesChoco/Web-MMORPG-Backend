package com.chocolatada.webmmorpg.combat.repository;

import com.chocolatada.webmmorpg.combat.entity.CombatHistoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CombatHistoryRepository extends JpaRepository<CombatHistoryEntity, Long> {
    Page<CombatHistoryEntity> findByPlayerId(Long playerId, Pageable pageable);
    long countByPlayerIdAndWasFatalFalse(Long playerId);
}
