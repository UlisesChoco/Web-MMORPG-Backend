package com.chocolatada.webmmorpg.combat.repository;

import com.chocolatada.webmmorpg.combat.entity.FatalCombatReplayEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FatalCombatReplayRepository extends JpaRepository<FatalCombatReplayEntity, Long> {
    Optional<FatalCombatReplayEntity> findByCombatHistory_Id(Long combatHistoryId);
    @Query(value = "SELECT r FROM FatalCombatReplayEntity r JOIN r.combatHistory h ORDER BY h.date DESC, h.id DESC",
            countQuery = "SELECT count(r) FROM FatalCombatReplayEntity r JOIN r.combatHistory h")
    Page<FatalCombatReplayEntity> findRecentFatalities(Pageable pageable);
}
