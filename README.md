# Ruinfall

A 2D pixel-art action-platformer and boss-rush game built in **Java 17** with **LibGDX** (`Frontend/`) and a **Spring Boot** account & speedrun leaderboard backend (`Backend/`).

Traverse sunlit overgrown caverns (**Stage 1: Lush Caves** against the **Wave Mantis**) and crystalline abysses (**Stage 2: Crystal Chamber & Volcanic Sanctum** against **Eocaecilia / Fake Dragon** across 3 escalating phases) using Celeste-inspired movement, pickaxe pogoing, grappling, bombs, and the Shockwave Ultimate.

---

## Repository Structure

```text
Final-Project-OOP/
├── Frontend/                  # LibGDX multi-module desktop/core client (Gradle)
│   ├── core/                  # Game loop, physics, OOP entities, patterns, tests
│   ├── lwjgl3/                # Desktop launcher & runnable fat JAR packaging
│   ├── teavm/                 # Browser (HTML/WebAssembly) build target
│   └── assets/                # Sprites, tilemaps, fonts, curated CC0 BGM & SFX
├── Backend/                   # Spring Boot 4 REST API + PostgreSQL/JPA persistence
│   └── src/main/java/com/ruinfall/backend/
│       ├── controller/        # AuthController, LeaderboardController, HealthController
│       ├── service/           # AuthService (BCrypt), LeaderboardService
│       ├── repository/        # PlayerRepository, LevelTimeRepository
│       └── model/             # Player, LevelTime JPA entities
└── README.md
```

---

## Default Controls

All keybinds can be customized and persisted in the in-game Options menu (`GameSettings.Action`):

| Action | Default Key | Notes |
| :--- | :--- | :--- |
| Move Left / Right | `A` / `D` | Supports 8-way aim via `W`/`S`/`A`/`D` |
| Jump / Double Jump / Wall Jump | `Space` | Variable jump height & coyote time |
| Directional Dash | `X` | Refills on ground, pogo, or Dash Crystal |
| Swing Pickaxe / Pogo / Parry | `F` | Directional slash (front, up, down, diagonals) |
| Grapple Hook | `E` | Auto-targets nearest eligible `GrapplePoint` |
| Drop Bomb | `Q` | Unlocks / consumes bomb ammo |
| Shockwave Ultimate | `R` | Converts nearby enemy bullets into player bolts |
| Pause / Back | `Esc` | Opens Pause Menu or exits overlays |

---

## Object-Oriented Design

### Four Pillars of OOP

| Pillar | Implementation in `Ruinfall` |
| :--- | :--- |
| **Encapsulation** | Gameplay state (`PlayerController`, `GameObject`, `GameSettings`, `Bullet`), backend credentials/timing (`Player`, `LevelTime`), and DTO payloads keep fields `private`/`protected` with validated getters/setters and zero-allocation defensive snapshots (`GameHUD.PlayerHudState`, `GameHUD.BossHudState`). |
| **Inheritance** | Hierarchies share common kinematics, bounds, and lifecycle contracts: `GameObject -> EntityShooter -> Enemy -> Boss -> {FakeDragon, WaveMantis, WormBoss}`, `GameObject -> Rock -> Barrels`, `GameObject -> Stalactite -> {CrystalStalactite, RockStalactite, RegeneratingStalactite}`, `SolidBlock -> OneWayPlatform`, and `PlayerState -> {NormalState, ClimbState, DashState, SwingState, GrappleState}`. |
| **Polymorphism** | Subclasses override `update(float)`, `onCollision(Collidable)`, and `takeDamage(...)` for specialized behavior; `PlayerStateMachine` updates the current `PlayerState` polymorphically; `FakeDragon` and `Bullet` delegate combat and trajectory updates to swappable `BossStageStrategy`, `EntityMovementPattern`, `BulletMovementPattern`, and `ShootingPattern` implementations. |
| **Abstraction** | Core contracts are defined via interfaces ([`Collidable`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/Collidable.java), [`Player`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/Player.java), [`ISolid`](Frontend/core/src/main/java/com/Ruinfall/frontend/core/ISolid.java), [`Command`](Frontend/core/src/main/java/com/Ruinfall/frontend/commands/Command.java), [`BossStageStrategy`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/patterns/entityStrategy/BossStageStrategy.java), [`EntityMovementPattern`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/patterns/entityStrategy/EntityMovementPattern.java), [`BulletMovementPattern`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/patterns/bulletStrategy/BulletMovementPattern.java), [`ShootingPattern`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/patterns/ShootingPattern.java)) and abstract base classes ([`GameObject`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/GameObject.java), [`EntityShooter`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/EntityShooter.java), [`Stalactite`](Frontend/core/src/main/java/com/Ruinfall/frontend/objects/Interactables/Stalactite.java), [`PlayerState`](Frontend/core/src/main/java/com/Ruinfall/frontend/states/PlayerState.java)). |

### Implemented Design Patterns (7 Patterns)

| Pattern | Core Classes | Role |
| :--- | :--- | :--- |
| **Command** | `Command`, `MoveCommand`, `JumpCommand`, `DashCommand`, `SwingCommand`, `GrappleCommand`, `BombCommand`, `UltimateCommand`, `PlayerInputHandler` | Encapsulates player actions as executable & undoable command objects dispatched cleanly at runtime. |
| **Observer** | `GameEventBus`, `GameEventBus.GameEventListener`, `GameHUD`, `EffectManager` | Decouples gameplay events (`BOSS_HIT`, `HUD_PLAYER_UPDATED`, `HUD_BOSS_UPDATED`, `HUD_TIMER_UPDATED`, hazards, pickups) from HUD rendering, audio, screen shake, and particle effects. |
| **Singleton** | `AssetManager`, `GameEventBus`, `EffectManager`, `GameSettings`, `StalactitePool` | Thread-safe (`volatile` + double-checked locking) single shared instances managing textures, audio, event dispatch, persistent user preferences, VFX, and pools. |
| **Factory** | `EntityFactory`, `ItemFactory`, `StalactiteFactory` | Centralizes creation of the player (`createPlayer()`), bosses, enemies, arena hazards, interactables, and spike-safe item drops. |
| **Object Pool** | `BulletManager`, `StalactitePool`, `ParticleSystem` | Pre-warms and recycles `Bullet`, `Stalactite`, and particle instances to eliminate GC spikes during bullet-hell waves. |
| **Strategy** | `BossStageStrategy` (`Stage1BurrowStrategy`, `Stage2CrystalBlitzStrategy`, `Stage3BulletHellStrategy`), `EntityMovementPattern`, `BulletMovementPattern`, `ShootingPattern`, `FallBehavior`, `BreakBehavior` | Swaps boss stage combat AI, movement trajectories, projectile patterns, falling curves, and break responses dynamically at runtime. |
| **State** | `PlayerStateMachine`, `PlayerState`, `NormalState`, `ClimbState`, `DashState`, `SwingState`, `GrappleState` | Manages clean transitions between player locomotion and combat states at a fixed 60 Hz simulation step. |

---

## Backend Architecture & API (`Backend/`)

Built with **Spring Boot**, **Spring Data JPA**, **BCrypt (`spring-security-crypto`)**, and **PostgreSQL** (with an isolated in-memory **H2** profile for tests).

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Returns server health (`{ "status": "UP", ... }`). |
| `GET` | `/api/info` | Returns service metadata and endpoint index. |
| `POST` | `/api/auth/register` | Registers a new account (`username`, `password`) with BCrypt password hashing. |
| `POST` | `/api/auth/login` | Authenticates existing credentials and returns `{ playerId, username }`. |
| `POST` | `/api/leaderboard/submit` | Records completion time (`playerId`, `levelId`, `completionTimeMs`), computes personal best & rank. |
| `GET` | `/api/leaderboard/{levelId}` | Fetches ranked best times per player (`?limit=10&playerId=<uuid>`) for `STAGE_1_TUTORIAL` / `STAGE_2_FAKE_DRAGON`. |

The desktop client ([`BackendApiClient`](Frontend/core/src/main/java/com/Ruinfall/frontend/network/BackendApiClient.java)) defaults to `https://ruinfall-production.up.railway.app` (configurable via `GameSettings` / `MenuOverlayRenderer`) and gracefully falls back to offline mode if unreachable.

---

## How to Build, Run, and Test

### 1. Run Frontend (Desktop LWJGL3)
```bash
cd Frontend
.\gradlew.bat :lwjgl3:run
```

### 2. Build Standalone Runnable JAR
```bash
cd Frontend
.\gradlew.bat :lwjgl3:jar --no-daemon
```
Output executable fat JAR: `Frontend/lwjgl3/build/libs/Ruinfall-1.0.0.jar` (`java -jar Frontend/lwjgl3/build/libs/Ruinfall-1.0.0.jar`).

### 3. Run Frontend Test Suites (Headless LibGDX)
```bash
cd Frontend
.\gradlew.bat :core:testMovement :core:testWormBoss --no-daemon
```

### 4. Run Backend Locally & Execute Tests
Configure `Backend/.env` or `application-local.properties` (see [`Backend/src/main/resources/application.properties.example`](Backend/src/main/resources/application.properties.example)) with your PostgreSQL URL/credentials (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), then run:
```bash
cd Backend
.\gradlew.bat test --no-daemon
.\gradlew.bat bootRun
```

---

## Assets & Audio Credits

All BGM tracks and SFX in `Frontend/assets/audio/` use open-licensed CC0 assets; full track attributions and post-processing details are documented in [`Frontend/assets/audio/CREDITS.md`](Frontend/assets/audio/CREDITS.md).

---

## Team & Presentation

- **Team Members & Roles:**
  - <!-- TODO: Add team member names, NPM/student IDs, and roles -->
- **Video Presentation (YouTube):**
  - <!-- TODO: Add YouTube presentation link -->
- **Game Jam Submission (`itch.io`):**
  - <!-- TODO: Add itch.io page link -->
