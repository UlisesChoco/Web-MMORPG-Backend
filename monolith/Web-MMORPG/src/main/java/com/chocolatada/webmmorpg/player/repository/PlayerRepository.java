package com.chocolatada.webmmorpg.player.repository;

import com.chocolatada.webmmorpg.player.entity.PlayerEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayerRepository extends JpaRepository<PlayerEntity, Long> {
    Optional<PlayerEntity> findByIdAndUserId(Long id, Long userId);
    Optional<PlayerEntity> findByUserIdAndAliveTrue(Long userId);

    @Query(value = "SELECT user_id FROM player.player_class WHERE id = :id", nativeQuery = true)
    Optional<Long> findUserIdById(@Param("id") Long id);

    @Query("SELECT p FROM PlayerEntity p WHERE p.alive = :alive")
    Page<PlayerEntity> findRanking(@Param("alive") boolean alive, Pageable pageable);

    @Query(value = "SELECT * FROM player.player_class WHERE user_id = :userId AND alive = TRUE FOR UPDATE",
            nativeQuery = true)
    List<PlayerEntity> findAliveByUserIdForUpdate(@Param("userId") Long userId);

    @Query(value = "SELECT * FROM player.player_class WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<PlayerEntity> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "SELECT * FROM player.player_class WHERE id = :id FOR UPDATE NOWAIT", nativeQuery = true)
    Optional<PlayerEntity> findByIdForUpdateNowait(@Param("id") Long id);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM player.player_class "
            + "WHERE LOWER(name) = LOWER(:name) AND (:excludedId IS NULL OR id <> :excludedId))",
            nativeQuery = true)
    long existsByCaseInsensitiveName(@Param("name") String name, @Param("excludedId") Long excludedId);
}
