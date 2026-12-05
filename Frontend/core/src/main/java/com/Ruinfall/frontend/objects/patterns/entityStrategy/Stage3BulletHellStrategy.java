package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.BulletManager;

/**
 * Concrete {@link BossStageStrategy} for Stage 3 (Bullet Hell Sanctum):
 * vertical core column, destructible shield pillar barrier, 30s survival
 * drain to 1 HP melee finisher lock, blink rifts & cycling danmaku patterns.
 */
public class Stage3BulletHellStrategy implements BossStageStrategy {
    @Override
    public FakeDragon.Stage getStage() {
        return FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE;
    }

    @Override
    public void onEnter(FakeDragon boss, boolean announce) {
        if (boss != null) {
            boss.prepareStage3Entry(announce);
        }
    }

    @Override
    public void updateCombat(FakeDragon boss, float dt, BulletManager bulletManager) {
        if (boss != null) {
            boss.stepStage3Combat(dt, bulletManager);
        }
    }

    @Override
    public void reset() {
        // Stage 3 column & timer reset happens on entry
    }
}
