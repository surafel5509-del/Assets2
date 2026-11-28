# S Engine — Big Edition / Phase 3 / v3.3.0

**S Engine** is a 2D **and 3D** game engine **and** full visual editor that runs entirely on an Android phone or tablet – think "a small Unity in your pocket". Create a project, build scenes with a hierarchy / inspector / gizmos, write JavaScript behaviours in the built-in code editor, press **Play** to test immediately, then run your game full-screen.

**v2.1.0** added the professional upgrade: heightmap terrain with collision, AI steering (seek / flee / pursue / wander / patrol), object pooling, 2D + 3D raycasts, terrain height queries, distance fog controls, frustum culling, state-batched opaque rendering, a sun-lit sky, and three full game templates — **Flappy Bird**, **Chase** and **3D Open World**.

**v2.2.0** upgrades the runtime itself:

* **Professional script system** — full lifecycle (`start`, `update`, `onFixedUpdate`, `onLateUpdate`, `onEnable` / `onDisable`, `onCollision`, `onTrigger`, `onTap`, `onDestroy`, `onStop`), a **tween engine** (`tween(obj, "x", 10, 0.5, "backOut")` with 7 easing curves), **CommonJS modules** (`require("Utils.js")`), a math toolkit (`damp`, `smoothstep`, `mapRange`, `wrap`, `lerpAngle`, `rotateToward`, `dist`, `randomPick`, …), timers (`after` / `every` / `wait` / `cancelTimers`), `time.scale` (pause / slow-motion), `time.delta`, `scene.broadcast`, `input.up/down/left/right` + `input.key(code)`, and `assert()`.
* **Most powerful physics engine yet** — **collision layers & masks** (16 layers per collider), **continuous collision detection** (fast bullets never tunnel), **max speed clamps**, **kinematic platform carrying** (riders move with moving platforms), **ground normals** for slope-aware gameplay, **overlap queries** (`overlapCircle` / `overlapSphere`), **sorted multi-hit raycasts** (`raycastAll` in 2D & 3D), plus instant `addImpulse` from scripts.
* **3D audio engine** — positional `audio.play3d(name, x, y, z)` / `play3dLoop` with **distance attenuation + live stereo panning** against the camera listener, `move3d` / `stop3d` handles, falloff profiles (`setFalloff`), SFX/music **bus volumes**, and a **music channel** (`playMusic` / `pauseMusic` / `resumeMusic` / `setMusicVolume`) — all backed by a pure, unit-tested `Audio3DMath` core.

**v3.0.0 — Big Edition** is a real feature expansion while keeping every Phase 1 system working:

* **New validated data assets** — `.prefab` hierarchy capture/instantiation, `.mat` material definitions, `.atlas` named UV frames, `.tilemap` grids, `.scene` snapshots, `.txt` project-local data and `.ttf`/`.otf` fonts. The asset browser, data editor, import menu and `assets` scripting bridge all validate them before use.
* **Canvas UI** — `UICanvas`, `UIRect`, `UIImage`, `UIText`, `UIButton` and `UIProgressBar`, with reference-resolution scaling, canvas opacity/sorting, screen-space hit testing, `onClick(label)` / `onUIButtonClick(label)` callbacks and scriptable progress/text/image properties.
* **Advanced 2D physics** — convex polygon colliders with SAT, tilemap solid cells, `PhysicsMaterial2D` surface overrides, distance/spring `Joint2D` constraints, CCD, impulses, friction/restitution, sorted raycasts and overlap queries. Existing box/circle/kinematic-carry behaviour is preserved.
* **Richer rendering** — asset-backed materials for 2D/3D renderers, atlas frames for sprites/UI images, custom fonts for text, two spot lights in the mesh shader with cone/penumbra falloff, orthographic 3D cameras and editor gizmos for polygon/spot shapes.
* **Editor + project integration** — new object presets, `+ Data` creation menu, prefab capture/instantiate/apply/load actions, font import, scene snapshot loading, a validated **Big Edition Showcase** template and a Data Assets category in the built-in store.
* **Versioned, audited API** — `scene.spawnPrefab`, `scene.saveSnapshot`, `assets.readText/writeText/exists/validate/list`, tilemap/joint/material/font/UI/orthographic helpers, plus an expanded canonical reference at [`docs/SCRIPTING_API.md`](docs/SCRIPTING_API.md). The headless API audit now covers `SAssets` and the new runtime bridges.

**v3.1.0 — Phase 3** extends the same runtime with complete model and sprite workflows:

* **Complete model bundles** — one-click ZIP, ESR JSON / ESR1+ZIP and store-mode RAR installers retain proprietary DCC sources, link an open runtime `renderModel`, generate `.modelpack` metadata, material, 2D / 3D clips, texture profiles and a fully wired scene object. The built-in store includes a complete Fruit Shop bundle in all three archive formats.
* **Screenshot-format catalogue** — Blender, FBX, Cinema 4D, 3ds Max, Maya, OBJ, Rigged, Animated and Lowpoly categories, with runtime decoding for OBJ/MTL, STL, PLY, OFF, glTF/GLB, DAE, ASCII FBX and 3DS. Closed binary DCC files are preserved as authoring sources, not falsely claimed as native decoders.
* **Professional sprite editor** — layered frames, pencil / eraser / line / rectangle / ellipse / fill / eyedropper, palette, adjustable brush, onion skin, grid, zoom, playback, undo / redo, transforms, and one-command export to PNG sheet + `.atlas` + `.anim` + `.texture`.
* **Texture pipeline** — pure-JVM PNG/TGA/PNM/DDS/KTX/HDR decoding where practical, per-image wrap / filter / mipmap / max-size profiles, atlas-aware sprite sheets and `.mtl` `map_Kd` fallback in the 3D renderer.
* **Track-based 3D animation** — `.anim3d`, glTF-style clips and BVH imports normalize to named tracks; `ModelAnimator` drives transforms in EDIT and PLAY, with `playModelAnimation`, `stopModelAnimation`, `setModelAnimationSpeed` and `setModelAnimationTime` scripting helpers.
* **Audited consistency** — `versionCode 5` / `versionName 3.1.0`, `Project.ENGINE_VERSION`, editor strings, the canonical API reference and Markdown docs are aligned; the offline suite adds nine Phase 3 acceptance tests.

**v3.2.0 — Sprite Sheet Studio** is a professional sprite-sheet pipeline layered on the same runtime:

* **Sprite sheet editor** — slice any texture by **uniform grid**, **fixed cell size** or **automatic alpha detection** (4-connected opaque regions with alpha-threshold and minimum-size controls), then arrange frames by hand: add, drag, resize and rename rectangles directly on a zoomable / pannable sheet canvas with pinch zoom, double-tap fit and per-frame reordering.
* **Professional packing** — a shelf packer with padding and power-of-two sizing compiles the frames into a fresh PNG; one export writes the `.sheet` document, a named `.atlas` carrying **both UVs and pixel rectangles**, a nearest-filtered `.texture` profile and an `.anim` clip — re-exporting keeps the same asset names so scene references never break.
* **Named-frame animation** — `.anim` clips can reference an atlas by frame name (`atlas` + `frameNames`), so irregularly packed sprites animate without a uniform grid; `AnimationSystem` resolves frames through the atlas cache each frame, and the Animation Editor previews atlas clips read-only (fps / loop stay editable) while grid clips work exactly as before.
* **Audited consistency** — `versionCode 6` / `versionName 3.2.0`, `Project.ENGINE_VERSION`, editor strings, the canonical API reference (including a new sprite-sheet runtime section), Markdown docs and a new 15-test sprite-sheet acceptance suite are aligned. See [`docs/SPRITE_SHEET_GUIDE.md`](docs/SPRITE_SHEET_GUIDE.md).

**v3.3.0 — Professional Games & Runtime** is a mega-upgrade of the engine plus three full professional games:

* **2D light system** — new `Light2D` component (point lights with radius + flicker, ambient lights) illuminates world sprites and tilemaps through the sprite shader; scenes without lights keep the legacy full-bright look. Editor radius gizmos included.
* **Full camera rig** — `Camera2D` gains world **bounds** clamping, a follow **deadzone** and smooth `zoomTo`; scripts drive it with `scene.cameraFollow / cameraZoomTo / cameraBounds / cameraDeadzone / cameraPanTo` plus `scene.cameraX/Y/Size`.
* **Better particles** — cone / explode / box emission shapes, velocity **drag**, **turbulence** and per-particle **spin** rendered as rotated quads.
* **Better tile system** — `solidIds` collision subsets (paint only some tiles solid), viewport **tile painting** with a palette strip (🖌 toolbar button), and script queries `scene.getTile / setTile / tileAt / solidAt`.
* **Better assets system** — **Import ZIP** installs a source archive of loose assets (images, sounds, scripts, fonts, data…) with zip-slip protection and unique naming, plus a **search field** over the asset panel.
* **Professional script system** — persistent `storage.set/get/getNumber/getString/getBool/has/remove/clear/keys/count` save games, the camera/tilemap/screen APIs above, all in the audited canonical reference.
* **Three professional 2D games** — **Zombie Survival** (top-down waves, auto-fire, torch-lit arena, saved high score), **RPG Quest** (tilemap overworld, NPC dialogue, quest chain, combat, XP levelling, persistent saves) and the flagship **Shadow Fortress** (three levels of action-platforming with patrolling/chasing/flying enemy AI, an AI companion, parallax skies, torchlight, particles, HUD and menus). See [`docs/PRO_GAMES_GUIDE.md`](docs/PRO_GAMES_GUIDE.md).
* **Audited consistency** — `versionCode 7` / `versionName 3.3.0`, `Project.ENGINE_VERSION`, editor strings, the canonical API reference (camera, tilemap, storage and professional-runtime sections), Markdown docs and a new professional-games acceptance suite are aligned.

**Phase 1 reliability pass** (architecture inspection first, then targeted fixes — no engine rewrite):

* Rhino scripts now run in a real sandbox: safe standard objects, an allow-list `ClassShutter` and a per-frame instruction/time budget. Host Java/file/network access is denied and infinite loops are aborted with a visible console error.
* Play / Stop resets time scale, profilers, physics accumulators, pending scene loads, input and object pools; `onStop()` is delivered on the owning GL thread before teardown.
* Physics correctness: 3D gravity now applies all three axes, `overlaps()` uses the real box/circle collider manifolds, and kinematic platform carrying works in either broadphase pair order.
* Persistence safety: atomic scene writes with `.bak` recovery, extensionless-safe asset naming, strict zip-slip validation, and exclusion of hidden temp/backup files from exports and standalone APKs.
* One audited scripting API reference shared by the editor, Markdown docs and an automated test; JS/GLSL/Blueprint editor status, Rhino syntax validation, and real Ctrl+S / Ctrl+Z / Ctrl+Y / Ctrl+P shortcuts.
* GL programs, textures and FBOs are explicitly released on the GL thread when the editor or player is destroyed.

See `docs/PHASE1_REPORT.md` for the full Phase 1 file list, test results and remaining work. For the v3.0.0 workflows, see `docs/BIG_EDITION_GUIDE.md`; for Phase 3 workflows, see `docs/PHASE3_GUIDE.md`; for the v3.2.0 sprite-sheet pipeline, see `docs/SPRITE_SHEET_GUIDE.md`; for the v3.3.0 professional games and runtime, see `docs/PRO_GAMES_GUIDE.md`. Verification is recorded in `docs/PHASE2_REPORT.md`, `docs/PHASE2_TEST_LOG.txt`, `docs/PHASE3_REPORT.md` and `docs/PHASE3_TEST_LOG.txt`.

> Written from scratch in Kotlin. OpenGL ES 2.0 renderer, custom physics, Mozilla Rhino JavaScript runtime. No NDK, no external game frameworks.

---

## Features

| Area | What you get |
|---|---|
| **Project manager** | Create from templates, open, play, rename, duplicate, delete, export / import projects as `.zip` |
| **Scene editor** | Viewport with grid, pan (drag) & pinch-zoom, tap-to-select, **Move / Rotate / Scale gizmos** with axis handles, snapping, frame selected |
| **Hierarchy** | Parent/child tree, collapse, visibility toggle, rename / duplicate / delete / reorder / create child / unparent |
| **Inspector** | Edit name, tag, sorting order, parent, transform (drag labels to scrub values), every component property, color picker, asset pickers, add / remove / reorder / reset components |
| **Undo / Redo** | Snapshot-based history for every edit; Ctrl+Z / Ctrl+Y / Ctrl+Shift+Z shortcuts |
| **Play mode** | Play / Pause / Step frame inside the editor; scene is restored when you stop (like Unity); Ctrl+P toggles Play/Stop |
| **Rendering** | Squares, circles, triangles, textured sprites (PNG/JPG/WebP) with flip, material/atlas/frame overrides, custom fonts, text, particles, sorting order, camera background |
| **3D rendering** | Perspective **and orthographic** cameras (follow / look-at / shake / post-FX), primitive + OBJ meshes, open interchange model importers, `.mtl` texture fallback, per-vertex lighting (sun + 4 point lights + 2 spot lights), sky with sun disc, distance fog, Toon / Pulse / custom shaders |
| **Complete model bundles** | Import a single ZIP / ESR / RAR store archive; DCC sources, runtime mesh, texture, material, 2D clip, 3D clip, texture profile, `.modelpack` metadata and a wired scene object are installed together |
| **Sprite editor** | Layered frames, drawing tools, palette, onion skin, grid, zoom, playback, undo / redo and export to PNG sheet + atlas + clip + texture profile |
| **Sprite sheet editor** | Grid / cell / automatic alpha slicing, manual rect editing with zoom & pan, named frame list with reorder, playback preview, packed PNG + atlas (UV + pixel rects) + named-frame clip + texture profile export |
| **3D animation** | Track-based clips from `.anim3d` / glTF-style JSON / BVH, `ModelAnimator`, named joint transforms and scriptable play / stop / speed / time controls |
| **Terrain** | Procedural heightmap (FBM value noise), texture tiling, baked mesh cache, **collides with rigidbodies**, `scene.terrainHeight(x, z)` queries |
| **AI steering** | `Steering` component: Seek, Flee, Pursue (lead prediction), Wander, Patrol — acceleration-limited movement with optional face-the-movement |
| **Object pooling** | `scene.pool("Enemy", 16)` → `scene.obtain(...)` / `scene.release(obj)` — pre-warmed, reused instances, runtime state reset |
| **Raycasts** | `scene.raycast2D(...)` and `scene.raycast(...)` (3D, incl. terrain) against all colliders |
| **Culling & batching** | Per-frame frustum culling (Gribb–Hartmann planes) + opaque draws grouped by shader/texture to cut GL state changes |
| **Script system** | Full lifecycle incl. fixed/late/update-enable hooks, tween engine, `require()` modules, math/timer toolkit, time scale, broadcast messaging |
| **Physics 2D/3D** | Layers & masks, CCD, max-speed clamps, platform carrying, ground normals, overlap queries, sorted `raycastAll`, impulses |
| **3D audio** | Positional play/loop with live pan + attenuation, listener follows the camera, falloff ranges, SFX/music buses, MediaPlayer music channel |
| **Physics 2D** | Dynamic / Kinematic / Static rigidbodies, box, circle **and convex polygon** colliders, **solid tilemaps**, material overrides, distance/spring joints, gravity, bounciness, friction, drag, triggers, collision & trigger callbacks, `grounded` detection |
| **Scripting** | JavaScript (ES6 subset via Rhino) with `start`, `update(dt)`, `onCollision`, `onTrigger`, `onTap`… plus timers, spawning, messaging |
| **Code editor** | Syntax highlighting, auto-indent, undo/redo, quick-symbol keyboard row, built-in API reference, Rhino syntax validation, Ctrl+S / Ctrl+Z / Ctrl+Y |
| **Assets** | Import images, sounds, models, fonts and complete archives; create scripts, blueprints, shaders, animations, sprites, texture profiles and validated Big Edition / Phase 3 data assets; preview / assign / instantiate / attach from the Assets panel |
| **Canvas UI** | Normalised rectangles, images, text, buttons, progress bars, reference-resolution scaling, tap dispatch and script callbacks |
| **Audio** | `AudioSource` component + `audio.play()` / `audio.beep()` |
| **Input** | On-screen joystick + A/B buttons, touch position / taps in world space, hardware keyboard & gamepad (WASD / arrows / Space / Enter) |
| **Scenes** | Multiple scenes per project, start scene, `scene.load("Level2")` |
| **Player** | Full-screen runtime ("Build & Run") with landscape / portrait setting |

### Built-in components
**2D:** `SpriteRenderer`, `TextRenderer`, `Camera` (size, background, follow target with smoothing), `Rigidbody2D`, `Collider2D` (box / circle / convex polygon), `PhysicsMaterial2D`, `Joint2D`, `Tilemap`, `Script`, `ParticleEmitter`, `AudioSource`.
**Canvas:** `UICanvas`, `UIRect`, `UIImage`, `UIText`, `UIButton`, `UIProgressBar`.
**3D:** `MeshRenderer` (primitives / OBJ / open formats, materials, shaders, emission), `Camera3D` (perspective / orthographic, follow / look-at / FOV / post-FX), `Light` (directional sun + point + spot lights), `Rigidbody3D`, `Collider3D` (box / sphere), `Terrain`, `Steering`, `Animator`, `ModelAnimator`.

### Templates
* **Empty 2D** – camera + square
* **Platformer Demo** – run, jump, moving platform, coins with particle bursts, score UI
* **Space Shooter** – spawning enemies, bullets, explosions, score, game over
* **Physics Sandbox** – tap to drop bouncy balls and crates onto a pyramid
* **3D Demo** – lights, physics, OBJ models, shaders, character controller
* **Animated Platformer** – skeletal-style clip animations, parallax, moving hazards
* **Blueprint Demo** – visual node graphs compiled to JavaScript
* **Flappy Bird** – one-button classic: scrolling pipe gaps, scoring, game over / retry
* **Chase** – top-down survival: steering hunters, arena obstacles, respawning pickups
* **3D Open World** – heightmap hills with collision, forests, roaming hero, collectible crystals
* **Big Edition Showcase** – prefab, material, atlas, solid tilemap, polygon physics, Canvas UI, spot light and orthographic camera in one playable scene

---

## Scripting example

```js
// Player.js  – params on the Script component: "speed=6, jump=11"
var coins = 0;

function update(dt) {
    self.vx = input.axisX * speed;              // joystick / A-D keys
    if (input.aDown && self.grounded) {         // A button / Space
        self.vy = jump;
        audio.beep();
    }
    if (self.y < -12) scene.reload();
}

function onTrigger(other) {
    if (other.tag == "Coin") {
        coins++;
        var fx = scene.spawn("CoinFX", other.worldX, other.worldY);
        fx.burst(24);
        after(1.5, function () { fx.destroy(); });
        other.destroy();
        scene.find("ScoreText").text = "Coins: " + coins;
    }
}
```

### API reference

The complete, runtime-audited JavaScript API is in [`docs/SCRIPTING_API.md`](docs/SCRIPTING_API.md). That file, the in-editor **API** button and `ApiAuditTest` all consume the same `ApiReference.kt` constant, so the documentation cannot drift away from the runtime without a test failure. It covers lifecycle hooks, `self`/`transform`/`gameObject`, physics and 3D properties, scene queries, prefabs, asset data, Canvas UI, object pools, audio, timers, tweens, modules, parameters, Phase 3 model-animation helpers and the safety model.

Inactive objects make great **prefab templates** – `scene.spawn("Enemy", x, y)` clones them and activates the copy.

---

## Download

Every push is built by GitHub Actions. Grab the APK from:

* **Releases → "S Engine – latest build"** → `SEngine.apk`, or
* **Actions → latest "Build S Engine APK" run → Artifacts → `SEngine-debug-apk`**

Enable "Install unknown apps" for your browser / file manager, then open the APK.

## Building

Requirements: JDK 17 and the Android SDK (API 34). Android Studio Hedgehog or newer works out of the box.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Every push is also built by GitHub Actions (`.github/workflows/build-apk.yml`); download the APK from the run's **Artifacts** section.

### Headless regression tests

The JVM-only toolchain compiles the real Kotlin engine against Android/Rhino/JSON stubs and runs every `*Test.kt` with the headless `LocalRunner`. It exercises the actual engine loop, physics, script runtime, serialization and asset/project code — no Android emulator required:

```bash
bash tools/offline-build/bootstrap-toolchain.sh
cp tools/offline-build/build.sh /home/user/toolchain/build.sh
bash /home/user/toolchain/build.sh all
```

`build.sh` auto-discovers test classes, so adding a regression suite is enough to include it in CI locally. The standalone APK export test remains skipped unless the export environment (Gradle/Android SDK/configuration) is provided.

Minimum Android version: 8.0 (API 26). Requires OpenGL ES 2.0.

## Project layout

```
app/src/main/java/com/sengine/
├── engine/
│   ├── Engine.kt            main loop, play/pause/stop, camera follow, particles
│   ├── Input.kt, AudioSystem.kt
│   ├── core/                GameObject, Component, Prop system, components, Scene + JSON serializer
│   ├── math/Affine.kt       2D transforms
│   ├── physics/             impulse-based 2D/3D physics (polygons, tilemaps, joints)
│   ├── render/              GLES2 renderer, materials/atlas/fonts, canvas UI, spot lights, gizmos
│   └── script/              Rhino JavaScript runtime + audited API bridges
├── project/                 project storage, zip import/export, templates
└── ui/                      Projects screen, Editor (hierarchy, inspector, viewport, assets, console),
                             Script editor, full-screen Player, joystick, color picker
```

Projects are stored in app-private storage as plain JSON scenes plus an `assets/` folder:

```
<project>/project.json
<project>/scenes/Main.scene.json
<project>/assets/Player.js, hero.png, jump.wav …
```

## License

MIT
