package com.chocolatada.webmmorpg.world.repository;
import com.chocolatada.webmmorpg.world.entity.WorldMapEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface WorldMapRepository extends JpaRepository<WorldMapEntity,Long> {}
