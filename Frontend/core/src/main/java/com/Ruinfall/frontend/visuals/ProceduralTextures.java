package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Texture;

/**
 * Facade delegating procedural texture allocation & disposal to the {@link AssetManager}
 * Singleton so textures are never recreated on stage swaps and dispose in one lifecycle.
 */
public class ProceduralTextures {

    public static Texture getBlockTexture() {
        return AssetManager.getInstance().getBlockTexture();
    }

    public static Texture getWhitePixel() {
        return AssetManager.getInstance().getWhitePixel();
    }

    public static void dispose() {
        PixelArtTextures.dispose();
        AssetManager.getInstance().dispose();
    }
}
