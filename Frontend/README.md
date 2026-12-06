# Ruinfall — Frontend (LibGDX)

Multi-module LibGDX client for **Ruinfall**:

- `core`: Game loop (`Main`), player physics (`KinematicMotor2D`, `PlayerController`), finite-state controller, 7 OOP design patterns, pixel-art rendering, HUD, menus, and headless verification suites.
- `lwjgl3`: Desktop LWJGL3 launcher (`Lwjgl3Launcher`) and standalone fat JAR builder.
- `teavm`: Browser/HTML build target.
- `assets`: Pixel-art sprites, tilesets, shaders/fonts, and CC0 audio tracks (credits in `assets/audio/CREDITS.md`).

For full OOP architecture, Design Pattern breakdown, Backend API reference, and repository documentation, see the root [`README.md`](../README.md).

## Commands

Run from inside `Frontend/` (use `./gradlew` on macOS/Linux):

- `.\gradlew.bat :lwjgl3:run` — Launch the desktop game.
- `.\gradlew.bat :lwjgl3:jar --no-daemon` — Build runnable desktop fat JAR at `lwjgl3/build/libs/Ruinfall-1.0.0.jar`.
- `.\gradlew.bat :core:testMovement :core:testWormBoss --no-daemon` — Run movement, Stage 1 reflection flow, boss, projectile, and OOP pattern verification suites.
- `.\gradlew.bat :core:classes :lwjgl3:classes --no-daemon` — Compile core and desktop launcher targets.
