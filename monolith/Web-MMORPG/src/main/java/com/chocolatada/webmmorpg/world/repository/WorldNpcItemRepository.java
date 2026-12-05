package com.chocolatada.webmmorpg.world.repository;
import com.chocolatada.webmmorpg.world.entity.WorldNpcItemEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface WorldNpcItemRepository extends JpaRepository<WorldNpcItemEntity,Long> {
 @Query("select x from WorldNpcItemEntity x join fetch x.npc where x.npc.id=:npcId order by x.id")
 List<WorldNpcItemEntity> findByNpcId(@Param("npcId") long npcId);
}
