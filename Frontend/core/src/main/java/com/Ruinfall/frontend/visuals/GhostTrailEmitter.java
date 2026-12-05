package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class GhostTrailEmitter {
    private static class Ghost {
        final Rectangle bounds = new Rectangle();
        final Color color = new Color();
        TextureRegion spriteFrame;
        boolean flipX;
        float remainingLife;
        float totalLife;
        boolean outlined;

        void init(
            Rectangle bounds,
            TextureRegion spriteFrame,
            boolean flipX,
            Color color,
            float life,
            boolean outlined
        ) {
            this.bounds.set(bounds);
            this.spriteFrame = spriteFrame;
            this.flipX = flipX;
            this.color.set(color);
            this.remainingLife = life;
            this.totalLife = life;
            this.outlined = outlined;
        }
    }

    private final List<Ghost> ghosts = new ArrayList<>();
    private final Queue<Ghost> ghostPool = new ArrayDeque<>();
    private final Color prevBatchColor = new Color();
    private float spawnTimer;
    private final float spawnInterval = 0.025f;
    private final float ghostLifetime = 0.22f;

    public void update(boolean shouldEmit, Rectangle playerBounds, Color color, float dt) {
        update(shouldEmit, playerBounds, null, false, color, false, dt);
    }

    public void update(boolean shouldEmit, Rectangle playerBounds, Color color, boolean outlined, float dt) {
        update(shouldEmit, playerBounds, null, false, color, outlined, dt);
    }

    public void update(
        boolean shouldEmit,
        Rectangle playerBounds,
        TextureRegion spriteFrame,
        boolean flipX,
        Color color,
        boolean outlined,
        float dt
    ) {
        for (int i = ghosts.size() - 1; i >= 0; i--) {
            Ghost g = ghosts.get(i);
            g.remainingLife -= dt;
            if (g.remainingLife <= 0.0f) {
                ghosts.remove(i);
                ghostPool.offer(g);
            }
        }

        if (!shouldEmit) {
            spawnTimer = 0.0f;
            return;
        }

        spawnTimer -= dt;
        if (spawnTimer <= 0.0f) {
            spawnTimer = spawnInterval;
            Ghost g = ghostPool.isEmpty() ? new Ghost() : ghostPool.poll();
            g.init(playerBounds, spriteFrame, flipX, color, ghostLifetime, outlined);
            ghosts.add(g);
        }
    }

    public void render(SpriteBatch batch, Texture texture) {
        prevBatchColor.set(batch.getColor());
        for (int i = 0; i < ghosts.size(); i++) {
            Ghost g = ghosts.get(i);
            float lifeRatio = g.remainingLife / g.totalLife;
            float alpha = lifeRatio * g.color.a;
            if (g.spriteFrame != null) {
                if (g.outlined) {
                    float pad = 0.06f;
                    batch.setColor(0.85f, 0.98f, 1.0f, Math.min(0.90f, lifeRatio * 0.80f));
                    drawFlipped(
                        batch,
                        g.spriteFrame,
                        g.bounds.x - pad,
                        g.bounds.y - pad,
                        g.bounds.width + pad * 2f,
                        g.bounds.height + pad * 2f,
                        g.flipX
                    );
                }
                batch.setColor(g.color.r, g.color.g, g.color.b, alpha);
                drawFlipped(batch, g.spriteFrame, g.bounds.x, g.bounds.y, g.bounds.width, g.bounds.height, g.flipX);
            } else if (texture != null) {
                if (g.outlined) {
                    // Bright outer outline rim to communicate dash invulnerability
                    float pad = 0.06f;
                    batch.setColor(0.88f, 0.98f, 1.0f, Math.min(0.95f, lifeRatio * 0.85f));
                    batch.draw(
                        texture,
                        g.bounds.x - pad,
                        g.bounds.y - pad,
                        g.bounds.width + pad * 2f,
                        g.bounds.height + pad * 2f
                    );
                }
                batch.setColor(g.color.r, g.color.g, g.color.b, alpha);
                batch.draw(texture, g.bounds.x, g.bounds.y, g.bounds.width, g.bounds.height);
            }
        }
        batch.setColor(prevBatchColor);
    }

    private static void drawFlipped(
        SpriteBatch batch,
        TextureRegion frame,
        float x,
        float y,
        float width,
        float height,
        boolean flipX
    ) {
        if (flipX) {
            batch.draw(frame, x + width, y, -width, height);
        } else {
            batch.draw(frame, x, y, width, height);
        }
    }

    public void clear() {
        ghosts.clear();
    }
}
