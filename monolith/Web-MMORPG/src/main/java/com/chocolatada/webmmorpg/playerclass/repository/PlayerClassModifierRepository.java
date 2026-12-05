package com.chocolatada.webmmorpg.playerclass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassModifierEntity;

public interface PlayerClassModifierRepository extends JpaRepository<PlayerClassModifierEntity, Long> {
    Optional<PlayerClassModifierEntity> findByPlayerClass_Id(Long classId);
    boolean existsByPlayerClass_Id(Long classId);
}
