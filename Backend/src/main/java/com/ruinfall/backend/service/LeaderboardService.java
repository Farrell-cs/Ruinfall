package com.ruinfall.backend.service;

import com.ruinfall.backend.dto.LeaderboardEntryDto;
import com.ruinfall.backend.dto.LeaderboardResponse;
import com.ruinfall.backend.dto.PersonalBestDto;
import com.ruinfall.backend.dto.SubmitTimeRequest;
import com.ruinfall.backend.dto.SubmitTimeResponse;
import com.ruinfall.backend.model.LevelTime;
import com.ruinfall.backend.model.Player;
import com.ruinfall.backend.repository.LevelTimeRepository;
import com.ruinfall.backend.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeaderboardService {

    private final LevelTimeRepository levelTimeRepository;
    private final PlayerRepository playerRepository;

    @Autowired
    public LeaderboardService(LevelTimeRepository levelTimeRepository, PlayerRepository playerRepository) {
        this.levelTimeRepository = levelTimeRepository;
        this.playerRepository = playerRepository;
    }

    @Transactional
    public SubmitTimeResponse submitTime(SubmitTimeRequest request) {
        if (request == null || request.getPlayerId() == null) {
            throw new BadRequestException("playerId is required");
        }
        if (request.getLevelId() == null || request.getLevelId().isBlank()) {
            throw new BadRequestException("levelId is required");
        }
        if (request.getCompletionTimeMs() == null || request.getCompletionTimeMs() <= 0L) {
            throw new BadRequestException("completionTimeMs must be greater than 0");
        }

        UUID playerId = request.getPlayerId();
        String levelId = request.getLevelId().trim();
        long completionTimeMs = request.getCompletionTimeMs();

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found"));

        Optional<LevelTime> previousBest = levelTimeRepository
                .findFirstByPlayer_IdAndLevelIdOrderByCompletionTimeMsAscAchievedAtAsc(playerId, levelId);

        LevelTime saved = levelTimeRepository.save(new LevelTime(player, levelId, completionTimeMs));

        boolean isNewPersonalBest = previousBest.isEmpty()
                || completionTimeMs < previousBest.get().getCompletionTimeMs();
        long personalBestMs = isNewPersonalBest
                ? completionTimeMs
                : previousBest.get().getCompletionTimeMs();

        List<LevelTime> distinctBest = buildDistinctBestOrdered(levelId);
        int rank = 1;
        for (int i = 0; i < distinctBest.size(); i++) {
            if (distinctBest.get(i).getPlayerId().equals(playerId)) {
                rank = i + 1;
                break;
            }
        }

        return new SubmitTimeResponse(
                saved.getId(),
                levelId,
                completionTimeMs,
                personalBestMs,
                isNewPersonalBest,
                rank
        );
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse getLeaderboard(String levelId, int limit, UUID playerId) {
        if (levelId == null || levelId.isBlank()) {
            throw new BadRequestException("levelId is required");
        }
        String normalizedLevelId = levelId.trim();
        int effectiveLimit = Math.max(1, Math.min(100, limit));

        List<LevelTime> distinctBest = buildDistinctBestOrdered(normalizedLevelId);
        List<LeaderboardEntryDto> entries = new ArrayList<>();
        PersonalBestDto playerBest = null;

        for (int i = 0; i < distinctBest.size(); i++) {
            LevelTime lt = distinctBest.get(i);
            int rank = i + 1;
            if (i < effectiveLimit) {
                entries.add(new LeaderboardEntryDto(
                        rank,
                        lt.getPlayer().getId(),
                        lt.getPlayer().getUsername(),
                        lt.getCompletionTimeMs(),
                        lt.getAchievedAt()
                ));
            }
            if (playerId != null && lt.getPlayer().getId().equals(playerId)) {
                playerBest = new PersonalBestDto(
                        lt.getPlayer().getId(),
                        lt.getPlayer().getUsername(),
                        lt.getCompletionTimeMs(),
                        rank,
                        lt.getAchievedAt()
                );
            }
        }

        return new LeaderboardResponse(normalizedLevelId, entries, playerBest);
    }

    private List<LevelTime> buildDistinctBestOrdered(String levelId) {
        List<LevelTime> ordered = levelTimeRepository.findAllByLevelIdWithPlayerOrdered(levelId);
        Map<UUID, LevelTime> bestByPlayer = new LinkedHashMap<>();
        for (LevelTime lt : ordered) {
            bestByPlayer.putIfAbsent(lt.getPlayer().getId(), lt);
        }
        return new ArrayList<>(bestByPlayer.values());
    }
}
