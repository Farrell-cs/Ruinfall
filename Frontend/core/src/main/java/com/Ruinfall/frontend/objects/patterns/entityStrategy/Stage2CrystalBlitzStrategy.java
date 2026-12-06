package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.BulletManager;

/**
 * Concrete {@link BossStageStrategy} for Stage 2 (Crystal Chamber):
 * keeps Eocaecilia's base Crystal Cave appearance while unleashing lightning blitz sweeps,
 * flanking dart bursts, high-pressure acid slime trails & sparse HomingOrb pressure.
 */
public class Stage2CrystalBlitzStrategy implements BossStageStrategy {
    public static final float SLIME_DROP_INTERVAL = FakeDragon.STAGE_2_SLIME_DROP_INTERVAL;
    public static final int MAX_ACTIVE_SLIMES = FakeDragon.STAGE_2_MAX_ACTIVE_SLIMES;

    public float getSlimeDropInterval() {
        return SLIME_DROP_INTERVAL;
    }

    public int getMaxActiveSlimes() {
        return MAX_ACTIVE_SLIMES;
    }
    @Override
    public FakeDragon.Stage getStage() {
        return FakeDragon.Stage.STAGE_2_SIDE_SWEEPS;
    }

    @Override
    public void onEnter(FakeDragon boss, boolean announce) {
        if (boss != null) {
            boss.prepareStage2Entry(announce);
        }
    }

    @Override
    public void updateCombat(FakeDragon boss, float dt, BulletManager bulletManager) {
        if (boss != null) {
            boss.stepStage2Combat(dt, bulletManager);
        }
    }

    @Override
    public void reset() {
        // Stage 2 movement/pattern state reset happens on entry
    }
}
