package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Renders the boss HP bar (including 1 HP finisher lock highlight) and player
 * ability HUD: finite bomb ammo pips + cooldown bar, dash charge bar, and double-jump pip.
 */
public class GameHUD {
    public void render(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        Viewport viewport,
        PlayerController player,
        FakeDragon boss
    ) {
        if (batch == null || blockTexture == null || camera == null || viewport == null) {
            return;
        }
        renderBossHpBar(batch, blockTexture, camera, viewport, boss);
        renderPlayerAbilityHud(batch, blockTexture, camera, viewport, player);
    }

    private void renderBossHpBar(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        Viewport viewport,
        FakeDragon boss
    ) {
        if (boss == null || !boss.isActive() || !boss.isAlive()) {
            return;
        }
        float viewH = viewport.getWorldHeight() * camera.zoom;
        float ratio = Math.max(0f, Math.min(1f, boss.getHp() / (float) boss.getMaxHP()));
        float barWidth = 14.0f * camera.zoom;
        float barHeight = 0.45f * camera.zoom;
        float barX = camera.position.x - barWidth * 0.5f;
        float barY = camera.position.y + viewH * 0.5f - 1.0f * camera.zoom;

        Color stageColor;
        if (boss.isWaitingForFinisher()) {
            float pulse = 0.5f + 0.5f * MathUtils.sin(boss.getStateTime() * 14f);
            stageColor = new Color(1.0f, 0.85f + 0.15f * pulse, 0.55f + 0.45f * pulse, 1.0f);
        } else {
            switch (boss.getCurrentStage()) {
                case STAGE_2_SIDE_SWEEPS:
                    stageColor = Color.GOLD;
                    break;
                case STAGE_3_BULLET_HELL_CORE:
                    stageColor = Color.MAGENTA;
                    break;
                default:
                    stageColor = Color.SCARLET;
                    break;
            }
        }

        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, barX - 0.1f, barY - 0.1f, barWidth + 0.2f, barHeight + 0.2f);
        batch.setColor(stageColor);
        batch.draw(blockTexture, barX, barY, Math.max(boss.isWaitingForFinisher() ? 0.35f : 0f, barWidth * ratio), barHeight);
        batch.setColor(Color.WHITE);
    }

    private void renderPlayerAbilityHud(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        Viewport viewport,
        PlayerController player
    ) {
        if (player == null) return;

        float zoom = camera.zoom;
        float viewW = viewport.getWorldWidth() * zoom;
        float viewH = viewport.getWorldHeight() * zoom;
        float hudW = 2.8f * zoom;
        float hudH = 0.26f * zoom;
        float hudX = camera.position.x - viewW * 0.5f + 0.6f * zoom;
        float topY = camera.position.y + viewH * 0.5f - 0.95f * zoom;

        // 1. Finite Bomb Ammo Pips (shows current bomb count out of maxBombs)
        int maxBombs = player.getMaxBombs();
        int ammo = player.getBombAmmo();
        float pipSize = 0.30f * zoom;
        float pipGap = 0.12f * zoom;
        for (int i = 0; i < maxBombs; i++) {
            float px = hudX + i * (pipSize + pipGap);
            batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
            batch.draw(blockTexture, px - 0.04f, topY - 0.04f, pipSize + 0.08f, pipSize + 0.08f);
            if (i < ammo) {
                batch.setColor(1.0f, 0.78f, 0.18f, 1.0f);
            } else {
                batch.setColor(0.26f, 0.26f, 0.32f, 0.65f);
            }
            batch.draw(blockTexture, px, topY, pipSize, pipSize);
        }

        // 2. Bomb cooldown bar beneath ammo pips
        float bombBarY = topY - 0.36f * zoom;
        float bombProgress = ammo > 0 ? player.getBombCooldownProgress() : 0f;
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.06f, bombBarY - 0.06f, hudW + 0.12f, hudH * 0.75f + 0.12f);
        batch.setColor(player.canDropBomb() ? new Color(1.0f, 0.78f, 0.18f, 1.0f) : new Color(0.75f, 0.36f, 0.12f, 0.9f));
        batch.draw(blockTexture, hudX, bombBarY, hudW * bombProgress, hudH * 0.75f);

        // 3. Dash cooldown / charge bar (cyan)
        float dashY = bombBarY - 0.40f * zoom;
        float dashProgress = player.getDashes().getCooldownProgress();
        boolean dashReady = player.getDashes().canDash();
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.06f, dashY - 0.06f, hudW + 0.12f, hudH + 0.12f);
        batch.setColor(dashReady ? new Color(0.25f, 0.88f, 1.0f, 1.0f) : new Color(0.15f, 0.45f, 0.65f, 0.9f));
        batch.draw(blockTexture, hudX, dashY, hudW * dashProgress, hudH);

        // 4. Double-jump charge pip (bright white-blue)
        float airJumpY = dashY - 0.42f * zoom;
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.05f, airJumpY - 0.05f, pipSize + 0.10f, pipSize + 0.10f);
        batch.setColor(player.canAirJump() ? new Color(0.88f, 0.98f, 1.0f, 1.0f) : new Color(0.28f, 0.32f, 0.38f, 0.7f));
        batch.draw(blockTexture, hudX, airJumpY, pipSize, pipSize);

        batch.setColor(Color.WHITE);
    }
}
