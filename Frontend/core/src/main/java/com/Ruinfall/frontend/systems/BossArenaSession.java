package com.Ruinfall.frontend.systems;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;

/**
 * Boss-arena session state: tracks the highest FakeDragon stage reached (checkpoint), the player
 * death/retry state, and resets only when the boss level is left or the boss is defeated.
 */
public class BossArenaSession {
    public enum State {
        FIGHTING,
        PLAYER_DEAD,
        BOSS_DEFEATED
    }

    private int highestReachedBossStage = 1;
    private State state = State.FIGHTING;
    private int deathCount = 0;

    /**
     * Records the stage the boss is currently in; the checkpoint never moves backwards.
     */
    public void recordStage(FakeDragon.Stage stage) {
        if (stage != null) {
            highestReachedBossStage = Math.max(highestReachedBossStage, stage.number());
        }
    }

    public void onPlayerDeath() {
        if (state == State.FIGHTING) {
            state = State.PLAYER_DEAD;
            deathCount++;
        }
    }

    /**
     * Player retry/respawn: the fight resumes (at the checkpoint stage), the checkpoint is kept.
     */
    public void onRetry() {
        if (state == State.PLAYER_DEAD) {
            state = State.FIGHTING;
        }
    }

    /**
     * Boss defeated: checkpoint resets to Stage 1.
     */
    public void onBossDefeated() {
        state = State.BOSS_DEFEATED;
        highestReachedBossStage = 1;
    }

    /**
     * Leaving the boss level (or starting a fresh boss entry): full reset.
     */
    public void reset() {
        highestReachedBossStage = 1;
        state = State.FIGHTING;
        deathCount = 0;
    }

    public int getHighestReachedBossStage() {
        return highestReachedBossStage;
    }

    public State getState() {
        return state;
    }

    public boolean isPlayerDead() {
        return state == State.PLAYER_DEAD;
    }

    public int getDeathCount() {
        return deathCount;
    }
}
