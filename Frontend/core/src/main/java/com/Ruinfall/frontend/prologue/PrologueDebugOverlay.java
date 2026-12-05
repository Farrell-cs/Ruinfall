package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.PlayerController;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/**
 * Toggleable (F3 / Gamepad Back) pixel-art hitbox and physics-state debug overlay
 * for verifying Celeste-feel timing (coyote frames, jump buffer, stamina, velocity).
 */
public class PrologueDebugOverlay {

    public void renderWorldOutlines(SpriteBatch batch, Texture whitePixel, PrologueLevel level,
                                    PrologueRoom currentRoom, PlayerController player) {
        if (whitePixel == null) return;
        final float px = 1.0f / 8.0f;

        // Room bounds
        if (currentRoom != null) {
            drawOutline(batch, whitePixel, currentRoom.bounds, px, new Color(0.30f, 0.70f, 1.0f, 0.75f));
        }

        // Static solids
        Color solidCol = new Color(0.25f, 0.90f, 0.45f, 0.55f);
        for (PrologueLevel.StaticSolid s : level.getStaticSolids()) {
            if (currentRoom != null && !s.bounds.overlaps(currentRoom.bounds)) continue;
            drawOutline(batch, whitePixel, s.bounds, px, solidCol);
        }

        // Collapsing tiles colored by state
        for (CollapsingTile ct : level.getCollapsingTiles()) {
            if (currentRoom != null && ct.getRoomIndex() != currentRoom.index) continue;
            Color c = switch (ct.getState()) {
                case IDLE -> new Color(1.0f, 0.72f, 0.25f, 0.85f);
                case SHAKING -> Color.YELLOW;
                case FALLING -> new Color(1.0f, 0.35f, 0.15f, 0.85f);
                case GONE -> new Color(0.4f, 0.4f, 0.4f, 0.35f);
            };
            drawOutline(batch, whitePixel, ct.getBounds(), px, c);
        }

        // Thorns
        for (Rectangle thorn : level.getThornHazards()) {
            drawOutline(batch, whitePixel, thorn, px, new Color(1.0f, 0.20f, 0.35f, 0.95f));
        }

        // Room 4 triggers
        if (currentRoom != null && currentRoom.index == 3) {
            batch.setColor(ProloguePalette.HAIR_CYAN.r, ProloguePalette.HAIR_CYAN.g, ProloguePalette.HAIR_CYAN.b, 0.7f);
            batch.draw(whitePixel, PrologueLevel.CHASM_AWAKENING_X, currentRoom.minY(), px, currentRoom.bounds.height);
            batch.setColor(ProloguePalette.GLOW_PINK.r, ProloguePalette.GLOW_PINK.g, ProloguePalette.GLOW_PINK.b, 0.7f);
            batch.draw(whitePixel, PrologueLevel.EXIT_TRIGGER_X, currentRoom.minY(), px, currentRoom.bounds.height);
        }

        // Player collider
        drawOutline(batch, whitePixel, player.getCoreHitbox(), px, Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    public void renderPixelHud(SpriteBatch batch, Texture whitePixel, PrologueRoom currentRoom,
                               PlayerController player, float timeScale) {
        if (whitePixel == null) return;

        // Compact dark panel at top-left of 320x180 canvas
        batch.setColor(0.04f, 0.05f, 0.10f, 0.80f);
        batch.draw(whitePixel, 2, PrologueScene.NATIVE_H - 50, 146, 48);

        int fps = Gdx.graphics != null ? Gdx.graphics.getFramesPerSecond() : 60;
        String stateName = player.getStateMachine().getCurrentState() != null
            ? player.getStateMachine().getCurrentState().getStateName() : "?";
        int coyoteFrames = Math.max(0, Math.round(player.getCoyoteTimer() * 60.0f));
        int jbufFrames = Math.max(0, Math.round(player.getInput().getJumpBufferTimer() * 60.0f));
        float stamina = player.getStamina().getCurrentStamina();
        float maxStamina = player.getStamina().getMaxStamina();
        Vector2 vel = player.getVelocity();
        int vxPx = Math.round(vel.x * 8.0f);
        int vyPx = Math.round(vel.y * 8.0f);

        int topY = PrologueScene.NATIVE_H - 9;
        String roomLabel = "R" + (currentRoom.index + 1) + " " + currentRoom.name + " FPS:" + fps;
        PixelFont.drawShadowed(batch, whitePixel, roomLabel, 4, topY, 1, Color.YELLOW);

        String stateLine = "ST:" + stateName + " GND:" + (player.getMotor().isGrounded() ? "Y" : "N")
            + " TS:" + String.format("%.2f", timeScale);
        PixelFont.drawShadowed(batch, whitePixel, stateLine, 4, topY - 8, 1, Color.WHITE);

        String timerLine = "COY:" + coyoteFrames + "F JBUF:" + jbufFrames + "F";
        PixelFont.drawShadowed(batch, whitePixel, timerLine, 4, topY - 16, 1, ProloguePalette.BIO_TEAL);

        String velLine = "VEL:" + vxPx + "," + vyPx + " PX/S";
        PixelFont.drawShadowed(batch, whitePixel, velLine, 4, topY - 24, 1, Color.LIGHT_GRAY);

        String dashLine = "DASH:" + player.getDashes().getCurrentDashes() + "/" + player.getDashes().getMaxDashes()
            + " UNL:" + (player.isCanDash() ? "Y" : "N");
        PixelFont.drawShadowed(batch, whitePixel, dashLine, 4, topY - 32, 1, ProloguePalette.HAIR_CYAN);

        // Stamina numeric + bar (red below 20)
        boolean low = stamina < 20.0f;
        Color stamCol = low ? ProloguePalette.LOW_STAMINA_RED : ProloguePalette.MOSS_LIGHT;
        String stamText = "STM:" + Math.round(stamina);
        PixelFont.drawShadowed(batch, whitePixel, stamText, 4, topY - 40, 1, stamCol);

        int barX = 42;
        int barY = topY - 40;
        int barW = 60;
        int barH = 5;
        batch.setColor(0.12f, 0.12f, 0.18f, 1.0f);
        batch.draw(whitePixel, barX, barY, barW, barH);
        float frac = maxStamina > 0f ? Math.max(0f, Math.min(1f, stamina / maxStamina)) : 0f;
        batch.setColor(stamCol);
        batch.draw(whitePixel, barX + 1, barY + 1, Math.round((barW - 2) * frac), barH - 2);
        batch.setColor(Color.WHITE);
    }

    private void drawOutline(SpriteBatch batch, Texture whitePixel, Rectangle r, float px, Color col) {
        batch.setColor(col);
        batch.draw(whitePixel, r.x, r.y, r.width, px);
        batch.draw(whitePixel, r.x, r.y + r.height - px, r.width, px);
        batch.draw(whitePixel, r.x, r.y, px, r.height);
        batch.draw(whitePixel, r.x + r.width - px, r.y, px, r.height);
    }
}
