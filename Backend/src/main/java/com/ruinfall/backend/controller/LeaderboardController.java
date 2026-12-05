package com.ruinfall.backend.controller;

import com.ruinfall.backend.dto.ErrorResponse;
import com.ruinfall.backend.dto.LeaderboardResponse;
import com.ruinfall.backend.dto.SubmitTimeRequest;
import com.ruinfall.backend.dto.SubmitTimeResponse;
import com.ruinfall.backend.service.BadRequestException;
import com.ruinfall.backend.service.LeaderboardService;
import com.ruinfall.backend.service.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/leaderboard")
@CrossOrigin(origins = "*")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @Autowired
    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submitTime(@RequestBody SubmitTimeRequest request) {
        try {
            SubmitTimeResponse response = leaderboardService.submitTime(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (BadRequestException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping("/{levelId}")
    public ResponseEntity<?> getLeaderboard(
            @PathVariable String levelId,
            @RequestParam(defaultValue = "10") Integer limit,
            @RequestParam(required = false) UUID playerId
    ) {
        try {
            int resolvedLimit = limit != null ? limit : 10;
            LeaderboardResponse response = leaderboardService.getLeaderboard(levelId, resolvedLimit, playerId);
            return ResponseEntity.ok(response);
        } catch (BadRequestException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        }
    }
}
