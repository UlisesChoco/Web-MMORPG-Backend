package com.chocolatada.webmmorpg.world.repository;
import com.chocolatada.webmmorpg.world.entity.WorldEnemyInMapEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface WorldEnemyInMapRepository extends JpaRepository<WorldEnemyInMapEntity,Long> {
 @Query("select x.enemy from WorldEnemyInMapEntity x where x.map.id=:mapId order by x.id")
 List<com.chocolatada.webmmorpg.world.entity.WorldEnemyEntity> findEnemies(@Param("mapId") long mapId);
}
