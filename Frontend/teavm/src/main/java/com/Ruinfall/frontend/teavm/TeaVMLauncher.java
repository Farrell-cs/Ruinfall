package com.Ruinfall.frontend.teavm;

import com.Ruinfall.frontend.Main;
import com.github.xpenatan.gdx.backends.teavm.TeaApplication;
import com.github.xpenatan.gdx.backends.teavm.TeaApplicationConfiguration;

/**
 * Browser entry point for Ruinfall compiled via TeaVM.
 */
public class TeaVMLauncher {
    public static void main(String[] args) {
        TeaApplicationConfiguration config = new TeaApplicationConfiguration("canvas");
        config.width = 0;
        config.height = 0;
        config.showDownloadLogs = false;
        new TeaApplication(new Main(), config);
    }
}
