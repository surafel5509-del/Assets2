# SHADOW QUEST: THE LOST KINGDOM — Technical Guide

The game ships as the **Shadow Quest** project template (`Templates.all.last()`),
so it is created and opened with the same editor, runtime and export path as any
other S Engine project.

```
New Project → Shadow Quest
  assets:  157 (art, audio, scripts, README.txt)
  scenes:  Menu, World1 … World5
  start:   Menu
```

## 1. Assets — `ShadowQuestAssets.kt`

Everything is generated procedurally at project creation (`installAll(project)`),
so the template needs no binary blobs in git:

| Group | Contents |
|---|---|
| Hero | `hero_idle/run/jump/fall/slash/hurt` strips + matching `.anim` clips |
| Enemies | slime, bat, skeleton, scorpion, mummy, yeti, wraith (strip + clip) |
| Bosses | treant, golem, wyrm, sentinel, king (2-frame strips + clips) |
| World art | `tiles_<world>.png` (4×4 tile atlas), `bg_<world>_sky.png`, three parallax layers, `fog_<world>.png` |
| UI | `ui_panel`, `ui_panel_wide`, `ui_slot`, `logo`, vignette |
| FX / props | sparks, embers, dust, snow, rain, halos, torch, crystal, chest, pillar, flag, portal |
| Audio | 19 SFX + `music_menu` and per-world exploration/boss tracks (RIFF synth) |
| Shaders | hit-flash shader used by every damageable sprite |

`installAll` returns the manifest, which the template writes into
`README.txt` so a new project documents itself.

## 2. Scenes — `ShadowQuestScenes.kt`

* **Menu** — parallax castle backdrop, drifting wisps, idle hero that idly swings,
  pulsing logo glow, and the `MenuCanvas` UI (`MainMenuRoot`, `SettingsRoot`,
  `LevelsRoot`, `CreditsRoot`, fade overlay).
* **World1 … World5** — camera, sky/parallax/fog/vignette, decorative `Ground`
  tilemap, `Player`, template objects for every entity (`EnemySlime`,
  `BossTreant`, `CoinPickup`, `Chest`, `AbilityShrine`, …), FX templates, weather
  mote templates, the HUD canvas, pause/game-over/clear overlays and the director
  proxies (`BossBar`, `BossPhase`, `IntroCard`, `CheckpointBanner`,
  `AbilityBanner`, `GameOverScreen`, `LevelClearScreen`).

`scene.spawn(name, x, y)` duplicates any scene object at runtime; templates stay
inactive until the level builder or a boss spawns them. UI is authored with
`UICanvas` + `UIRect` + `UIImage` / `UIText` / `UIButton` / `UIProgressBar`
anchored in canvas fractions, so the HUD is resolution independent.

## 3. Runtime — `quest/*.js`

| File | Responsibility |
|---|---|
| `Quest.js` | kingdom data, `save.txt` persistence, audio settings, FX helpers |
| `Player.js` | movement, coyote time, jump + double jump, dash, soul burst, sword combos, damage, death/respawn, HUD push |
| `Enemy.js` | one data-driven script, five behaviours (slime, bat, walker, charger, wraith) with off-screen culling |
| `Boss.js` | arena wake-up on hero approach, three health phases, per-boss attack tables, telegraphs, summons, death sequence |
| `LevelBuilder.js` | five hand-authored ASCII maps → merged colliders, tilemap, pickups, props, enemies, boss |
| `Camera.js` | smooth follow, look-ahead, boss zoom, parallax/fog/vignette, ambient motes |
| `Weather.js` | camera-space rain / snow / sand / drips / ash |
| `HUD.js` | bars, pips, currency, ability icons, boss bar, telegraphs, banners, pause toggle |
| `UIController.js` | main menu, settings, level select, credits, scene transitions |
| `PauseController.js` | pause, restart, sound toggle, main menu, next world |
| `MenuButton.js`, `PauseButton.js`, `MenuHero.js` | small behaviours for menu and touch pause |
| `FX.js`, `Pickup.js`, `Props.js`, `Mote.js`, `Screen.js`, `GameManager.js` | effects, pickups, interactive props, particles, fades, director proxies |

Scripts are authored as `.js` files and embedded into
`ShadowQuestScriptData.kt` by `tools/gen_quest_scripts.py` so the same source
works in the APK and in headless tests. **Run that generator after editing any
`quest/*.js`.**

## 4. Engine additions made for the game

* `SObject` exposes script inspector params on `self` (`self.kind`, `self.hp`,
  `self.world`, `self.value`, `self.index`, `self.screen`, `self.ability`) and
  `setLabel()` for `UIButton` text.
* The script safety budget is applied per *section* (script attach, compile,
  `start()`), so building a level or compiling modules cannot starve gameplay
  scripts in the same frame. Runaway scripts are still aborted.
* `Input` exposes `c/d/cDown/dDown/pauseDown`; `GameControlsView` is a full
  multi-touch HUD (stick + JUMP / ATTACK / DASH / POWER).

## 5. Verification

`app/src/test/java/com/sengine/ShadowQuestTest.kt` drives the real engine
headlessly (no Android classes): assets, menus, level select, settings, all five
worlds, jumping, combat, arena wake-up and boss phases, death/respawn, save persistence, 15-second
soaks of every world with a live boss, a full menu→world→next-world session, and
a frame-budget check. Run it with:

```bash
bash /home/user/toolchain/build.sh all      # stubs → main → tests → run
```

The suite prints `SQ world …`, `SQ soak …` and `SQ perf …` lines with spawn
counts, live object counts and headless milliseconds per frame for tuning.

For art review, `ShadowQuestTest.previewDump()` writes the generated PNGs to
`.preview/`, and `python3 tools/preview_quest.py` composites a true-scale
gameplay frame and title mock-up from them.
