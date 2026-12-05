package com.chocolatada.webmmorpg.world.repository;
import com.chocolatada.webmmorpg.world.entity.WorldNpcEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface WorldNpcRepository extends JpaRepository<WorldNpcEntity,Long> {}
