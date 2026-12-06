package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

/**
 * Facade delegating base procedural texture allocation & disposal to {@link AssetManager},
 * and managing reusable lighting/seam-blending Pixmap textures (radial glow, light ray, edge fade).
 */
public class ProceduralTextures {

    private static Texture radialGlowTexture;
    private static Texture lightRayTexture;
    private static Texture edgeFadeTexture;

    public static Texture getBlockTexture() {
        return AssetManager.getInstance().getBlockTexture();
    }

    public static Texture getWhitePixel() {
        return AssetManager.getInstance().getWhitePixel();
    }

    /**
     * 64x64 white texture with smooth quadratic alpha falloff (1.0 center -> 0.0 edge).
     * Headless-safe (returns null when GL context is unavailable).
     */
    public static Texture getRadialGlowTexture() {
        if (radialGlowTexture != null) return radialGlowTexture;
        if (Gdx.graphics == null || Gdx.gl == null) return null;

        final int size = 64;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float half = (size - 1) * 0.5f;
        for (int y = 0; y < size; y++) {
            float dy = (y - half) / half;
            for (int x = 0; x < size; x++) {
                float dx = (x - half) / half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = MathUtils.clamp(1f - dist, 0f, 1f);
                float alpha = t * t;
                pm.setColor(1f, 1f, 1f, alpha);
                pm.drawPixel(x, y);
            }
        }
        radialGlowTexture = new Texture(pm);
        radialGlowTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return radialGlowTexture;
    }

    /**
     * 64x128 white trapezoid/beam gradient fading smoothly along length (bright at bottom source -> 0.0 top)
     * and along left/right edges for additive torch & ceiling light rays.
     */
    public static Texture getLightRayTexture() {
        if (lightRayTexture != null) return lightRayTexture;
        if (Gdx.graphics == null || Gdx.gl == null) return null;

        final int w = 64;
        final int h = 128;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        for (int y = 0; y < h; y++) {
            // In Pixmap y=0 is top (far end), y=h-1 is bottom (torch flame source in LibGDX Y-up)
            float along = (h - 1 - y) / (float) (h - 1); // 0 at source, 1 at far end
            float lengthFade = (1f - along);
            lengthFade *= lengthFade;
            // Subtle smooth ramp-in right at the source (0..0.06) so there is no hard bottom edge
            float sourceSoft = MathUtils.clamp(along / 0.06f, 0f, 1f);
            // Trapezoid half-width expands from 0.22 at source to 1.0 at far end
            float halfWidth = MathUtils.lerp(0.22f, 1.0f, along);

            for (int x = 0; x < w; x++) {
                float nx = Math.abs((x / (float) (w - 1)) * 2f - 1f); // 0 at center, 1 at edge
                float sideT = MathUtils.clamp(1f - (nx / halfWidth), 0f, 1f);
                float sideFade = sideT * sideT;
                float alpha = lengthFade * sourceSoft * sideFade;
                pm.setColor(1f, 1f, 1f, alpha);
                pm.drawPixel(x, y);
            }
        }
        lightRayTexture = new Texture(pm);
        lightRayTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return lightRayTexture;
    }

    /**
     * 32x32 white linear alpha ramp (1.0 at left edge x=0 -> 0.0 at right edge x=31)
     * for softening tileset, parallax, and fog seams.
     */
    public static Texture getEdgeFadeTexture() {
        if (edgeFadeTexture != null) return edgeFadeTexture;
        if (Gdx.graphics == null || Gdx.gl == null) return null;

        final int size = 32;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        for (int x = 0; x < size; x++) {
            float t = 1f - (x / (float) (size - 1));
            float alpha = t * t;
            pm.setColor(1f, 1f, 1f, alpha);
            for (int y = 0; y < size; y++) {
                pm.drawPixel(x, y);
            }
        }
        edgeFadeTexture = new Texture(pm);
        edgeFadeTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return edgeFadeTexture;
    }

    public static void dispose() {
        if (radialGlowTexture != null) {
            radialGlowTexture.dispose();
            radialGlowTexture = null;
        }
        if (lightRayTexture != null) {
            lightRayTexture.dispose();
            lightRayTexture = null;
        }
        if (edgeFadeTexture != null) {
            edgeFadeTexture.dispose();
            edgeFadeTexture = null;
        }
        AssetManager.getInstance().dispose();
    }
}
