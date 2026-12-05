package com.chocolatada.webmmorpg.playerclass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassEntity;

public interface PlayerClassRepository extends JpaRepository<PlayerClassEntity, Long> {
    Optional<PlayerClassEntity> findByName(String name);
}
