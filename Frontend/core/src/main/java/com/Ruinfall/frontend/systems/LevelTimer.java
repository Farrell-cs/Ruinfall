package com.Ruinfall.frontend.systems;

/**
 * Precision per-level speedrun stopwatch (headless-safe).
 * Ticks during active gameplay (and across checkpoint retries), freezes while paused,
 * and stops immediately when the level objective is completed.
 */
public class LevelTimer {
    private double elapsedSeconds = 0.0;
    private boolean running = false;
    private boolean completed = false;

    public void resetAndStart() {
        elapsedSeconds = 0.0;
        running = true;
        completed = false;
    }

    public void resetStopped() {
        elapsedSeconds = 0.0;
        running = false;
        completed = false;
    }

    public void pause() {
        running = false;
    }

    public void resume() {
        if (!completed) {
            running = true;
        }
    }

    public void tick(float dt) {
        if (running && dt > 0f) {
            elapsedSeconds += Math.min(dt, 0.25f);
        }
    }

    public void stopOnComplete() {
        running = false;
        completed = true;
    }

    public double getElapsedSeconds() {
        return elapsedSeconds;
    }

    public long getElapsedMs() {
        return Math.max(0L, Math.round(elapsedSeconds * 1000.0));
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isCompleted() {
        return completed;
    }

    public static String formatTimeMs(long ms) {
        StringBuilder sb = new StringBuilder(12);
        formatTimeMs(ms, sb);
        return sb.toString();
    }

    /**
     * Zero-allocation formatting helper producing {@code MM:SS.mmm} into {@code out}.
     */
    public static void formatTimeMs(long ms, StringBuilder out) {
        if (out == null) return;
        out.setLength(0);
        long clamped = Math.max(0L, ms);
        long totalSeconds = clamped / 1000L;
        long millis = clamped % 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;

        if (minutes < 10L) {
            out.append('0');
        }
        out.append(minutes);
        out.append(':');
        if (seconds < 10L) {
            out.append('0');
        }
        out.append(seconds);
        out.append('.');
        if (millis < 100L) {
            out.append('0');
        }
        if (millis < 10L) {
            out.append('0');
        }
        out.append(millis);
    }
}
