package com.ruinfall.backend.repository;

import com.ruinfall.backend.model.LevelTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LevelTimeRepository extends JpaRepository<LevelTime, UUID> {
    Optional<LevelTime> findFirstByPlayer_IdAndLevelIdOrderByCompletionTimeMsAscAchievedAtAsc(UUID playerId, String levelId);

    @Query("SELECT lt FROM LevelTime lt JOIN FETCH lt.player WHERE lt.levelId = :levelId ORDER BY lt.completionTimeMs ASC, lt.achievedAt ASC")
    List<LevelTime> findAllByLevelIdWithPlayerOrdered(@Param("levelId") String levelId);
}
