package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.BulletManager;

/**
 * Concrete {@link BossStageStrategy} for Stage 1 (Crystal Cavern burrow rush,
 * spread shots, trailing body volleys & elevation sweeps).
 */
public class Stage1BurrowStrategy implements BossStageStrategy {
    @Override
    public FakeDragon.Stage getStage() {
        return FakeDragon.Stage.STAGE_1_BURROW_RUSH;
    }

    @Override
    public void onEnter(FakeDragon boss, boolean announce) {
        if (boss != null) {
            boss.prepareStage1Entry();
        }
    }

    @Override
    public void updateCombat(FakeDragon boss, float dt, BulletManager bulletManager) {
        if (boss != null) {
            boss.stepStage1Combat(dt, bulletManager);
        }
    }

    @Override
    public void reset() {
        // Stage 1 pattern & movement reset is managed cleanly on entry
    }
}
