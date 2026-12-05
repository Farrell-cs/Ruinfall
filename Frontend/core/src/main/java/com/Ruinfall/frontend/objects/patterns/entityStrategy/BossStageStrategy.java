package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.BulletManager;

/**
 * Strategy pattern interface for per-stage {@link FakeDragon} combat phases
 * and stage initialization lifecycle.
 */
public interface BossStageStrategy {
    FakeDragon.Stage getStage();

    void onEnter(FakeDragon boss, boolean announce);

    void updateCombat(FakeDragon boss, float dt, BulletManager bulletManager);

    void reset();
}
