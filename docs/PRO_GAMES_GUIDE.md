# Professional Games & Runtime Guide — v3.3.0

S Engine 3.3.0 is a mega-upgrade: a **2D light system**, a **full camera rig**,
**better particles**, a **better tile system**, a **better assets system with
ZIP source import**, a **professional script surface** (`storage`, camera and
tile APIs), and **three full professional 2D games** shipped as templates.

---

## 1. 2D Light system (`Light2D`)

Add a **Light2D** component (*Rendering 2D* category):

| Prop       | Meaning                                                        |
|------------|----------------------------------------------------------------|
| Kind       | **Point** (position + radius) or **Ambient** (whole scene)     |
| Color      | Light color                                                    |
| Intensity  | Brightness multiplier (0..8)                                   |
| Radius     | Point falloff radius (world units)                             |
| Flicker    | 0..1 atmospheric flicker — torches, candles, lamps              |

* World sprites **and tilemaps** are lit; UI, text and particles stay emissive.
* Scenes **without any Light2D** render full-bright (legacy look preserved).
* Default ambient when only point lights exist: soft blue-grey, so unlit areas
  are not pure black.
* The editor draws a radius circle gizmo for selected point lights.

## 2. Camera rig

`Camera2D` gains **Bounds** (world rectangle the camera centre is clamped to),
a **Deadzone** (world units — the camera only travels when the target leaves
the box) and a smooth runtime zoom.

Script API (see `docs/SCRIPTING_API.md`):

```js
scene.cameraFollow("Hero", 8);          // target + smoothing
scene.cameraZoomTo(4, 3);               // cinematic pull-in
scene.cameraBounds(-22, -12, 22, 12);   // level edges
scene.cameraDeadzone(1.5);
scene.cameraPanTo(x, y);
log(scene.cameraX, scene.cameraY, scene.cameraSize);
log(scene.screenWidth, scene.screenHeight);
```

## 3. Particles

`ParticleEmitter` gains **Shape** (Cone / Explode / Box), **Box Width/Height**,
**Drag**, **Turbulence** and **Spin** — particles now render as rotated quads.

## 4. Tile system

* **Solid Ids** — comma-separated tile ids that collide (blank = every placed
  tile, the old behaviour). Painting decorative tiles solid-free is now one field.
* **Tile painting in the viewport** — select an object with a Tilemap, press
  **🖌** in the toolbar, pick a colour from the palette strip (or 🗑 Erase) and
  drag on the map. **Done** exits.
* Script queries:

```js
scene.getTile("World", col, row);       // -1 empty / outside
scene.setTile("World", col, row, id);   // live edit, -1 erases
scene.tileAt(x, y);                     // id at a world point
scene.solidAt(x, y);                    // blocked by a colliding tile?
```

## 5. Assets: ZIP source import + search

* **Import ZIP** (asset panel) installs a source archive of loose assets —
  images, sounds, scripts, fonts, data, prefabs, tilemaps, sheets — into the
  project library. Folder structure is flattened (`sprites/hero.png` →
  `sprites_hero.png`), existing names are never overwritten (unique suffixes),
  junk (`__MACOSX`, dotfiles) and unknown extensions are skipped, and zip-slip
  paths are rejected by the shared archive extractor.
* The asset panel has a **search field** that filters assets live.

## 6. Script system: `storage`

Persistent project saves live in `storage.json` (travels with project exports):

```js
storage.set("score", 120);
var score = storage.getNumber("score", 0);
var name  = storage.getString("player", "hero");
var seen  = storage.has("intro_done");
storage.remove("temp");
log(storage.count(), storage.keys());
```

Values may be strings, numbers, booleans or null. Every write is flushed
atomically (temp file + rename).

---

## 7. The three professional games

All three are in **New Project → templates** and are fully headless-simulated
by `ProfessionalGamesTest`.

### Zombie Survival (top-down wave survival)
* Joystick movement, **auto-fire** at the nearest zombie, i-frames, knockback-free
  hit feedback (shake + flash + blood bursts).
* **Wave director**: countdown banner, escalating spawn counts/speed/HP,
  between-wave bonuses, drop table (souls for score, hearts to heal).
* **Night mood**: dim ambient + flickering campfires + a player torch that
  follows the hero (Light2D), embers from the campfire emitters.
* Camera: follow + deadzone + arena bounds; **high score saved** with `storage`.

### RPG Quest (tilemap world)
* Procedurally built 44×26 overworld (grass, paths, pond, stone ruins, trees)
  with `solidIds` collision and a full-map camera bound.
* **NPC dialogue** with pages (A to talk/advance), a **quest chain**
  (speak → collect 3 crystals → return) tracked in `storage`.
* **Combat**: B-button melee arc via `overlapCircle`, slime AI
  (wander + aggro), XP/levelling with level-up toasts, herb drops.
* **Persistent save**: position, HP, XP, level, crystals and quest stage are
  autosaved every 5 seconds and restored on (re)load; death returns you to the
  shrine with full HP.

### Shadow Fortress (flagship action platformer)
* **Three scenes/levels** (`Main`, `Level2`, `Level3`) with a level flow:
  intro menu → play → level-complete bonus → next level → victory screen.
* **Enemy AI**: patrollers (range-bound), chasers (aggro + hop), flyers
  (sine hover + dive) — all with HP, hit flashes, death bursts and drops.
* **AI companion** ("Wisp"): follows behind the hero, bobbing with turbulence
  particles, auto-fires bolts at the nearest enemy.
* **Movement**: variable-height jump (A), slash attack with hit-arc + slash FX
  (B), damage with i-frames, knockback, spikes, coins with spin/bob.
* **Presentation**: parallax sky/hill layers driven by `scene.cameraX`,
  torchlight with flicker + embers, hero lantern, dim night ambient,
  HUD (hearts/coins/score/level), intro and overlay menus, camera
  follow + deadzone + per-level bounds.

---

## 8. Verification

```bash
bash /home/user/toolchain/build.sh all
```

The suite includes `ProfessionalGamesTest` (registry, tile queries, ZIP import
with zip-slip attempt, headless simulations of all three games, doc/version
consistency) on top of the existing Phase 1/3, API-audit, sprite-sheet and
engine suites.
