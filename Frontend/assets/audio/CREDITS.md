# Audio Credits

All background music (BGM) and gameplay sound effects (SFX) in `Frontend/assets/audio/` are curated human-composed open-licensed assets from [OpenGameArt.org](https://opengameart.org) (plus one custom warm low-pitched narrator typewriter blip).

## Background Music (BGM) — Undertale-Inspired Retro & Music-Box Selection

| File | Track Title | Author / Creator | License | Source URL |
| :--- | :--- | :--- | :--- | :--- |
| `bgm_prologue.ogg` | *4 Music Box Tracks* (`musicbox3_sad_tune.ogg`) | **Aureolus_Omicron** | CC0 1.0 (Public Domain) | https://opengameart.org/content/4-music-box-tracks |
| `bgm_menu.ogg` | *Snowfall (Looped ver.)* (`Snowfall (Looped ver.)_0.ogg`) | **Kistol** | CC0 1.0 (Public Domain) | https://opengameart.org/content/snowfall |
| `bgm_lush_cave.ogg` | *Forest of Hope* (`forest_of_hope.mp3`, transcoded to OGG Vorbis) | **Tarush Singhal** | CC0 1.0 (Public Domain) | https://opengameart.org/content/forest-of-hope |
| `bgm_boss.ogg` | *Boss Battle #2 [8-bit]* (`Boss Battle #2 V1.wav`, transcoded to OGG Vorbis) | **nene** | CC0 1.0 (Public Domain) | https://opengameart.org/content/boss-battle-2-8-bit-re-upload |

### Attribution Notices (All CC0 1.0 Public Domain — credited with appreciation)
- **Aureolus_Omicron** — *4 Music Box Tracks* (`musicbox3_sad_tune.ogg`, CC0 1.0): https://opengameart.org/content/4-music-box-tracks
- **Kistol** — *Snowfall (Looped ver.)* (CC0 1.0): https://opengameart.org/content/snowfall
- **Tarush Singhal** — *Forest of Hope* ("inspired by undertale", CC0 1.0): https://opengameart.org/content/forest-of-hope
- **nene** — *Boss Battle #2 [8-bit]* (CC0 1.0): https://opengameart.org/content/boss-battle-2-8-bit-re-upload

## Sound Effects (SFX) — Pitch-Warmed & Low-Pass Filtered

All 14 gameplay and UI sound effects are curated from:

- **Pack:** *The Essential Retro Video Game Sound Effects Collection [512 sounds]* (*512 Sound Effects (8-bit style)*)
- **Author:** **Juhani Junkala (SubspaceAudio)**
- **License:** CC0 1.0 (Public Domain)
- **Source URL:** https://opengameart.org/content/512-sound-effects-8-bit-style
- **Post-Processing:** Each CC0 `.wav` has been pitched down (~0.62×–0.74×, roughly 5–8 semitones lower) and processed with a 4th-order zero-phase Butterworth low-pass filter (2.8–3.5 kHz cutoff) plus gentle analog-style soft saturation to remove harsh high-pitched retro squeaks and give a warm, grounded sound.

| Game File | Original File in Pack | Pitch Ratio / LPF |
| :--- | :--- | :--- |
| `sfx_jump.wav` | `Movement/Jumping and Landing/sfx_movement_jump10.wav` | 0.66× / 3.1 kHz |
| `sfx_land.wav` | `Movement/Jumping and Landing/sfx_movement_jump10_landing.wav` | 0.65× / 2.8 kHz |
| `sfx_dash.wav` | `Weapons/Lasers/sfx_wpn_laser2.wav` | 0.64× / 3.0 kHz |
| `sfx_swing.wav` | `Weapons/Melee/sfx_wpn_sword2.wav` | 0.62× / 2.9 kHz |
| `sfx_pogo.wav` | `General Sounds/Impacts/sfx_sounds_impact1.wav` | 0.68× / 3.1 kHz |
| `sfx_grapple.wav` | `General Sounds/Interactions/sfx_sounds_interaction1.wav` | 0.68× / 3.2 kHz |
| `sfx_crystal.wav` | `General Sounds/Coins/sfx_coin_double1.wav` | 0.72× / 3.5 kHz |
| `sfx_pickaxe_pickup.wav` | `General Sounds/Fanfares/sfx_sounds_fanfare2.wav` | 0.74× / 3.5 kHz |
| `sfx_rock_break.wav` | `Explosions/Short/sfx_exp_short_hard12.wav` | 0.65× / 2.9 kHz |
| `sfx_explosion.wav` | `Explosions/Medium Length/sfx_exp_medium2.wav` | 0.68× / 2.8 kHz |
| `sfx_hurt.wav` | `General Sounds/Simple Damage Sounds/sfx_damage_hit3.wav` | 0.64× / 2.9 kHz |
| `sfx_dead.wav` | `Death Screams/Human/sfx_deathscream_human10.wav` | 0.72× / 3.0 kHz |
| `sfx_boss_roar.wav` | `Death Screams/Alien/sfx_deathscream_alien2.wav` | 0.62× / 2.8 kHz |
| `sfx_menu_click.wav` | `General Sounds/Menu Sounds/sfx_menu_select1.wav` | 0.70× / 3.2 kHz |

### Custom Prologue Narrator Voice Blip
- `sfx_text_blip.wav` — Original project asset (CC0): 0.045s warm muffled triangle+pulse narrator typewriter blip (~210 Hz fundamental, 1.35 kHz low-pass filter).
