package com.sengine.project

import com.sengine.engine.core.Animator
import com.sengine.engine.core.Camera2D
import com.sengine.engine.core.Camera3D
import com.sengine.engine.core.Collider3D
import com.sengine.engine.core.Light
import com.sengine.engine.core.MeshRenderer
import com.sengine.engine.core.Rigidbody3D
import com.sengine.engine.core.Collider2D
import com.sengine.engine.core.GameObject
import com.sengine.engine.core.Joint2D
import com.sengine.engine.core.Light2D
import com.sengine.engine.core.ParticleEmitter
import com.sengine.engine.core.PhysicsMaterial2D
import com.sengine.engine.core.PrefabAsset
import com.sengine.engine.core.Rigidbody2D
import com.sengine.engine.core.Scene
import com.sengine.engine.core.SceneSerializer
import com.sengine.engine.core.ScriptComponent
import com.sengine.engine.core.SpriteRenderer
import com.sengine.engine.core.Steering
import com.sengine.engine.core.Terrain
import com.sengine.engine.core.TextRenderer
import com.sengine.engine.core.Tilemap
import com.sengine.engine.core.UIButton
import com.sengine.engine.core.UICanvas
import com.sengine.engine.core.UIImage
import com.sengine.engine.core.UIProgressBar
import com.sengine.engine.core.UIRect
import com.sengine.engine.core.UIText

object Templates {
    class Template(val name: String, val description: String, val build: (Project) -> Unit)

    // Existing template positions are stable: ProjectsActivity uses indices 1 and 2.
    val all: List<Template> by lazy {
        listOf(
            empty, platformer, shooter, physics, demo3d, animated, blueprintDemo,
            flappyBird, chase, openWorld, bigEdition,
            // v3.3.0 professional games (appended — indices above stay stable)
            survival, rpg, fortress,
        )
    }

    const val NEW_SHADER = """// S Engine effect shader (GLSL ES)
// Available: uTime, uParam, uTex, uUseTex, uColor, uResolution
// Assign to a SpriteRenderer / MeshRenderer "Shader", or a camera Post FX.

vec4 effect(vec4 color, vec2 uv) {
    float pulse = 0.75 + 0.25 * sin(uTime * 3.0);
    return vec4(color.rgb * pulse, color.a);
}
"""

    /** Shared, syntax-checked callback for generated Canvas UI buttons. */
    const val BIG_EDITION_UI_SCRIPT = """// Big Edition Canvas UI callback (JavaScript)
// ScriptSystem calls onClick(label) on the UIButton object.

function onClick(label) {
    log("UI: " + label);
    self.uiProgress = Math.min(1, self.uiProgress + 0.25);
    self.text = "Pressed " + label;
}
"""

    const val BIG_EDITION_DEMO_SCRIPT = """// Big Edition showcase (JavaScript)
// Prefabs, assets, UI progress and tilemap queries share the audited API.

function start() {
    log("Big Edition: " + assets.readText("Notes.txt").split("\n")[0]);
}

function update(dt) {
    self.rotation += 24 * dt;
    var tile = scene.find("Ground");
    if (tile) self.uiProgress = Math.min(1, self.uiProgress + dt * 0.12);
}

function onClick(label) {
    log("UI: " + label);
    var bar = scene.find("Progress");
    if (bar) bar.uiProgress = Math.min(1, bar.uiProgress + 0.25);
    var copy = scene.spawnPrefab("BigEdition.prefab", 3, 3);
    if (copy) log("spawned " + copy.name);
}
"""

    const val NEW_SCRIPT = """// S Engine behaviour script (JavaScript)
// Globals: self/transform, input, time, scene, audio, log(), after(), every()

function start() {
    log("Hello from " + self.name);
}

function update(dt) {
    // transform.rotation += 90 * dt;
}

// function onCollision(other) {}
// function onTrigger(other) {}
// function onTap() {}
"""

    // ---------------------------------------------------------------- helpers
    private fun obj(s: Scene, name: String, x: Float, y: Float, sx: Float = 1f, sy: Float = 1f, parent: GameObject? = null): GameObject {
        val go = s.create(name, parent)
        go.x = x; go.y = y; go.scaleX = sx; go.scaleY = sy
        return go
    }

    private fun GameObject.sprite(color: Long, shape: Int = 0): GameObject {
        add(SpriteRenderer().also { it.color = color.toInt(); it.shape = shape }); return this
    }

    private fun GameObject.box(trigger: Boolean = false): GameObject {
        add(Collider2D().also { it.isTrigger = trigger }); return this
    }

    private fun GameObject.circleCol(trigger: Boolean = false): GameObject {
        add(Collider2D().also { it.shape = 1; it.isTrigger = trigger }); return this
    }

    private fun GameObject.body(type: Int = 0, friction: Float = 0.4f, bounce: Float = 0f, gravity: Float = 1f): GameObject {
        add(Rigidbody2D().also { it.bodyType = type; it.friction = friction; it.bounciness = bounce; it.gravityScale = gravity }); return this
    }

    private fun GameObject.script(name: String, params: String = ""): GameObject {
        add(ScriptComponent().also { it.script = name; it.params = params }); return this
    }

    private fun GameObject.text(t: String, size: Float, color: Long = 0xFFFFFFFF): GameObject {
        add(TextRenderer().also { it.text = t; it.size = size; it.color = color.toInt(); it.bold = true }); return this
    }

    private fun camera(s: Scene, size: Float, bg: Long, follow: String = ""): GameObject {
        val c = obj(s, "Main Camera", 0f, 0f)
        c.add(Camera2D().also { it.size = size; it.background = bg.toInt(); it.follow = follow })
        return c
    }

    // ---------------------------------------------------------------- empty
    private val empty = Template("Empty 2D", "A camera and a square. Start from scratch.") { p ->
        val s = Scene("Main")
        camera(s, 5f, 0xFF1B2533)
        obj(s, "Square", 0f, 0f).sprite(0xFF4FC3F7)
        p.writeAsset("NewBehaviour.js", NEW_SCRIPT)
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- platformer
    private val platformer = Template("Platformer Demo", "Run, jump and collect coins. Joystick + A button.") { p ->
        p.writeAsset("Player.js", """// Player controller
// Move: joystick / A-D keys.  Jump: button A / Space.
// Params (set in inspector): speed, jump
var coins = 0;

function start() {
    log("Collect all the coins!");
}

function update(dt) {
    self.vx = input.axisX * speed;
    if (input.aDown && self.grounded) {
        self.vy = jump;
        audio.beep();
    }
    if (input.axisX < -0.1) self.flipX = true;
    else if (input.axisX > 0.1) self.flipX = false;

    // fell off the world
    if (self.y < -12) scene.reload();
}

function onTrigger(other) {
    if (other.tag == "Coin") {
        coins++;
        var fx = scene.spawn("CoinFX", other.worldX, other.worldY);
        if (fx) {
            fx.burst(24);
            after(1.5, function () { fx.destroy(); });
        }
        other.destroy();
        var label = scene.find("ScoreText");
        if (scene.count("Coin") == 0) label.text = "You win!";
        else label.text = "Coins: " + coins;
    }
}
""")
        p.writeAsset("Coin.js", """// Makes a coin bob and spin
var baseY;
function start() { baseY = transform.y; }
function update(dt) {
    transform.y = baseY + Math.sin(time.time * 3 + transform.x) * 0.15;
    transform.scaleX = 0.1 + 0.4 * Math.abs(Math.cos(time.time * 2.5 + transform.x));
}
""")
        p.writeAsset("MovingPlatform.js", """// Moves back and forth. Params: range, speed
var startX;
function start() { startX = transform.x; }
function update(dt) {
    self.vx = Math.cos(time.time * speed) * range * speed;
}
""")
        val s = Scene("Main")
        val cam = camera(s, 6f, 0xFF6EC6FF, follow = "Player")
        obj(s, "ScoreText", 0f, 5f, parent = cam).text("Coins: 0", 0.7f).also { it.order = 100 }
        obj(s, "Ground", 0f, -3f, 30f, 1f).sprite(0xFF4E7D3A).box()
        obj(s, "Platform A", 4f, 0f, 4f, 0.5f).sprite(0xFF8D6E63).box()
        obj(s, "Platform B", -5f, 1.2f, 3f, 0.5f).sprite(0xFF8D6E63).box()
        obj(s, "Platform C", 10f, 2.5f, 3f, 0.5f).sprite(0xFF8D6E63).box()
        obj(s, "Moving Platform", 16f, 1f, 3f, 0.5f).sprite(0xFFB0BEC5).box().body(type = 1)
            .script("MovingPlatform.js", "range=2, speed=1")
        obj(s, "Wall L", -15.5f, 0f, 1f, 8f).sprite(0xFF4E7D3A).box()
        val player = obj(s, "Player", 0f, -1.5f, 0.8f, 0.8f).sprite(0xFFFF7043).box()
            .body(friction = 0f).script("Player.js", "speed=6, jump=11")
        player.tag = "Player"; player.order = 10
        val coinPos = listOf(4f to 1.2f, -5f to 2.4f, 10f to 3.7f, 7f to -1.8f, -9f to -1.8f, 16f to 2.3f, 20f to -1.8f)
        for ((x, y) in coinPos) {
            val c = obj(s, "Coin", x, y, 0.5f, 0.5f).sprite(0xFFFFD54F, 1).circleCol(true).script("Coin.js")
            c.tag = "Coin"; c.order = 5
        }
        val fx = obj(s, "CoinFX", 0f, 0f)
        fx.active = false
        fx.add(ParticleEmitter().also {
            it.emitting = false; it.rate = 0f; it.spread = 360f; it.speed = 4f; it.gravity = -6f
            it.lifetime = 0.7f; it.startColor = 0xFFFFF176.toInt(); it.endColor = 0x00FFA000
        })
        fx.order = 20
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- shooter
    private val shooter = Template("Space Shooter", "Top-down shooter with spawning, triggers and score.") { p ->
        p.writeAsset("Ship.js", """// Player ship. Params: speed
var cooldown = 0;
function update(dt) {
    self.vx = input.axisX * speed;
    self.vy = input.axisY * speed;
    transform.x = clamp(transform.x, -12, 12);
    transform.y = clamp(transform.y, -7, 7);
    cooldown -= dt;
    if ((input.a || input.touching) && cooldown <= 0) {
        cooldown = 0.18;
        scene.spawn("Bullet", self.worldX, self.worldY + 0.6);
    }
}
function onTrigger(other) {
    if (other.tag == "Enemy") {
        var fx = scene.spawn("Explosion", self.worldX, self.worldY);
        if (fx) fx.burst(60);
        self.active = false;
        scene.find("Game").send("gameOver");
    }
}
""")
        p.writeAsset("Bullet.js", """function update(dt) {
    if (transform.y > 10) self.destroy();
}
""")
        p.writeAsset("Enemy.js", """function start() {
    self.vy = -random(2, 4.5);
}
function update(dt) {
    transform.rotation += 90 * dt;
    if (transform.y < -10) self.destroy();
}
function onTrigger(other) {
    if (other.tag == "Bullet") {
        var fx = scene.spawn("Explosion", self.worldX, self.worldY);
        if (fx) { fx.burst(30); after(1, function () { fx.destroy(); }); }
        other.destroy();
        self.destroy();
        audio.beep();
        scene.find("Game").send("addScore", 10);
    }
}
""")
        p.writeAsset("Star.js", """function start() { self.vy = 0; speedY = random(0.5, 3); }
var speedY = 1;
function update(dt) {
    transform.y -= speedY * dt;
    if (transform.y < -9) { transform.y = 9; transform.x = random(-15, 15); }
}
""")
        p.writeAsset("Game.js", """// Game manager: spawns enemies and tracks the score
var score = 0;
var over = false;
function start() {
    for (var i = 0; i < 40; i++) scene.spawn("Star", random(-15, 15), random(-9, 9));
    every(0.8, function () {
        if (!over) scene.spawn("Enemy", random(-11, 11), 10);
    });
}
function addScore(n) {
    score += n;
    scene.find("ScoreText").text = "Score: " + score;
}
function gameOver() {
    over = true;
    scene.find("ScoreText").text = "Game Over  -  Score: " + score;
    after(2.5, function () { scene.reload(); });
}
""")
        val s = Scene("Main")
        s.gravityY = 0f
        val cam = camera(s, 8f, 0xFF0B1026)
        obj(s, "ScoreText", 0f, 7f, parent = cam).text("Score: 0", 0.8f).also { it.order = 100 }
        obj(s, "Game", 0f, 0f).script("Game.js")
        val ship = obj(s, "Ship", 0f, -5f, 1f, 1.2f).sprite(0xFF4FC3F7, 2).box(true).body(type = 1)
            .script("Ship.js", "speed=9")
        ship.tag = "Player"; ship.order = 10
        val flame = obj(s, "Engine Flame", 0f, -0.5f, 1f, 1f, parent = ship)
        flame.add(ParticleEmitter().also {
            it.direction = -90f; it.spread = 20f; it.speed = 4f; it.rate = 60f; it.lifetime = 0.35f
            it.startSize = 0.3f; it.startColor = 0xFF80DEEA.toInt(); it.endColor = 0x000277BD
        })
        val bullet = obj(s, "Bullet", 0f, 0f, 0.15f, 0.5f).sprite(0xFFFFF176).box(true).body(type = 1)
            .script("Bullet.js")
        bullet.tag = "Bullet"; bullet.active = false
        bullet.getAny<Rigidbody2D>()!!.startVy = 16f
        val enemy = obj(s, "Enemy", 0f, 12f, 1f, 1f).sprite(0xFFEF5350, 0).box(true).body(type = 1)
            .script("Enemy.js")
        enemy.tag = "Enemy"; enemy.active = false; enemy.order = 5
        val star = obj(s, "Star", 0f, 0f, 0.08f, 0.08f).sprite(0xAAFFFFFF, 1).script("Star.js")
        star.active = false; star.order = -10
        val ex = obj(s, "Explosion", 0f, 0f)
        ex.active = false; ex.order = 20
        ex.add(ParticleEmitter().also {
            it.emitting = false; it.rate = 0f; it.spread = 360f; it.speed = 5f; it.lifetime = 0.6f
            it.startSize = 0.35f; it.startColor = 0xFFFFAB40.toInt(); it.endColor = 0x00D50000
        })
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- physics
    private val physics = Template("Physics Sandbox", "Tap anywhere to drop bouncy balls and boxes.") { p ->
        p.writeAsset("Spawner.js", """// Tap the screen to spawn objects
var n = 0;
function update(dt) {
    if (input.tapped) {
        var name = (n++ % 2 == 0) ? "Ball" : "Crate";
        var o = scene.spawn(name, input.touchX, input.touchY);
        if (o) {
            var colors = ["#FFEF5350", "#FF42A5F5", "#FF66BB6A", "#FFFFCA28", "#FFAB47BC"];
            o.color = colors[randomInt(0, colors.length - 1)];
        }
        scene.find("Counter").text = "Objects: " + n;
    }
}
""")
        val s = Scene("Main")
        camera(s, 7f, 0xFF263238)
        obj(s, "Counter", 0f, 6f).text("Tap to spawn!", 0.6f).also { it.order = 100 }
        obj(s, "Spawner", 0f, 0f).script("Spawner.js")
        obj(s, "Floor", 0f, -6.5f, 24f, 1f).sprite(0xFF546E7A).box()
        obj(s, "Wall Left", -12f, 0f, 1f, 14f).sprite(0xFF546E7A).box()
        obj(s, "Wall Right", 12f, 0f, 1f, 14f).sprite(0xFF546E7A).box()
        obj(s, "Ramp", -5f, -2f, 5f, 0.4f).sprite(0xFF78909C).box()
        for (row in 0 until 4) for (i in 0 until 4 - row) {
            obj(s, "Crate", 3f + i * 1.05f + row * 0.52f, -5.5f + row * 1.02f).sprite(0xFFA1887F).box().body()
        }
        val ball = obj(s, "Ball", 0f, 20f, 0.8f, 0.8f).sprite(0xFFFFFFFF, 1).circleCol().body(bounce = 0.7f)
        ball.active = false
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ================================================================ v2 templates

    private fun installAssets(p: Project, vararg titles: String) {
        for (t in titles) {
            val item = AssetLibrary.items.firstOrNull { it.title == t } ?: continue
            // Texture generation needs android.graphics; ignore failures (e.g. JVM unit tests).
            try { item.install(p) } catch (_: Throwable) {}
        }
    }

    private fun obj3(s: Scene, name: String, x: Float, y: Float, z: Float, sx: Float = 1f, sy: Float = 1f, sz: Float = 1f, parent: GameObject? = null): GameObject {
        val go = s.create(name, parent)
        go.x = x; go.y = y; go.z = z; go.scaleX = sx; go.scaleY = sy; go.scaleZ = sz
        return go
    }

    private fun GameObject.mesh(kind: Int, color: Long, texture: String = "", tiling: Float = 1f, model: String = ""): GameObject {
        add(MeshRenderer().also { it.mesh = kind; it.color = color.toInt(); it.texture = texture; it.tiling = tiling; it.model = model }); return this
    }

    private fun GameObject.col3(sphere: Boolean = false, trigger: Boolean = false): GameObject {
        add(Collider3D().also { it.shape = if (sphere) 1 else 0; it.isTrigger = trigger }); return this
    }

    private fun GameObject.body3(type: Int = 0, bounce: Float = 0f, friction: Float = 0.5f): GameObject {
        add(Rigidbody3D().also { it.bodyType = type; it.bounciness = bounce; it.friction = friction }); return this
    }

    // ---------------------------------------------------------------- 3D demo
    private val demo3d = Template("3D Demo", "3D world with lights, physics, models, shaders and a character.") { p ->
        installAssets(p, "Checker", "Wooden Crate", "Low-Poly Tree", "Rock", "Crystal", "Toon", "Pulse", "Player3D", "Coin Pickup", "Jump")
        p.writeAsset("Coin3D.js", """// Spinning pickup
var baseY;
function start() { baseY = self.y; }
function update(dt) {
    self.rotY += 120 * dt;
    self.y = baseY + Math.sin(time.time * 3 + self.x) * 0.2;
}
function onTrigger(other) {
    if (other.tag != "Player") return;
    audio.play("coin.wav");
    var label = scene.find("ScoreText");
    var left = scene.count("Coin") - 1;
    label.text = left > 0 ? "Coins left: " + left : "You collected everything!";
    self.destroy();
}
""")
        p.writeAsset("Player3D.js", AssetLibrary.Scripts.all.first { it.first == "Player3D.js" }.third.replace("self.vy = jump;", "{ self.vy = jump; audio.play(\"jump.wav\"); }"))
        val s = Scene("Main")
        s.fog = true; s.fogStart = 25f; s.fogEnd = 70f
        val cam = obj3(s, "Main Camera", 0f, 5f, 10f)
        cam.rotX = -20f
        cam.add(Camera3D().also { it.follow = "Player"; it.offsetY = 5f; it.offsetZ = 9f; it.postFx = 3; it.postIntensity = 0.6f })
        obj3(s, "Sun", 0f, 10f, 0f).also { it.rotX = -50f; it.rotY = 30f }.add(Light().also { it.kind = 0; it.intensity = 1f })
        obj3(s, "Lamp", -4f, 2.5f, -3f).add(Light().also { it.kind = 1; it.color = 0xFFFF9F40.toInt(); it.intensity = 1.6f; it.range = 9f })
        obj3(s, "Ground", 0f, -0.5f, 0f, 40f, 1f, 40f).mesh(0, 0xFFB8C4B0, "Checker.png", 10f).col3().body3(type = 2)
        val player = obj3(s, "Player", 0f, 1f, 0f, 0.8f, 1.6f, 0.8f).mesh(6, 0xFFFF7043).col3().body3(friction = 0.2f)
            .script("Player3D.js", "speed=6, jump=7")
        player.tag = "Player"
        for (i in 0 until 6) obj3(s, "Crate", -3f + (i % 3) * 1.05f, 0.5f + (i / 3) * 1.05f, -6f).mesh(0, 0xFFFFFFFF, "Crate.png").col3().body3(bounce = 0.1f)
        for (i in 0 until 4) obj3(s, "Ball", 4f + i * 0.5f, 3f + i * 1.5f, -4f, 0.8f, 0.8f, 0.8f).mesh(1, listOf(0xFF42A5F5, 0xFFAB47BC, 0xFFFFCA28, 0xFF66BB6A)[i]).col3(sphere = true).body3(bounce = 0.7f)
        val treePos = listOf(-10f to -10f, 8f to -12f, -14f to 4f, 12f to 6f, 0f to -16f, -6f to 12f)
        for ((x, z) in treePos) obj3(s, "Tree", x, 0f, z, 2f, 2f, 2f).mesh(8, 0xFF5FA85B, model = "Tree.obj").col3()
        for ((x, z) in listOf(6f to 2f, -8f to -3f)) obj3(s, "Rock", x, 0.3f, z, 1.2f, 1.2f, 1.2f).mesh(8, 0xFF8D8D8D, model = "Rock.obj").col3().body3(type = 2)
        val crystal = obj3(s, "Crystal", 0f, 1f, -10f, 1.2f, 1.2f, 1.2f).mesh(8, 0xFF7C4DFF, model = "Crystal.obj").script("Rotator.js", "x=0, y=45, z=0")
        crystal.get<MeshRenderer>()!!.also { it.shader = "Pulse.glsl"; it.emission = 0.3f }
        p.writeAsset("Rotator.js", AssetLibrary.Scripts.all.first { it.first == "Rotator.js" }.third)
        val coins = listOf(3f to 3f, -5f to 5f, 7f to -7f, -9f to -8f, 10f to 0f)
        for ((x, z) in coins) {
            val c = obj3(s, "Coin", x, 1f, z, 0.7f, 0.7f, 0.7f).mesh(5, 0xFFFFC107).col3(sphere = true, trigger = true).script("Coin3D.js")
            c.tag = "Coin"; c.get<MeshRenderer>()!!.emission = 0.25f
        }
        val torusShader = obj3(s, "Toon Torus", -4f, 1.5f, 4f).mesh(5, 0xFF26C6DA).script("Rotator.js", "x=40, y=60, z=0")
        torusShader.get<MeshRenderer>()!!.shader = "Toon.glsl"
        obj(s, "ScoreText", 0f, 4.2f).text("Coins left: ${coins.size}", 0.45f).also { it.get<TextRenderer>()!!.screenSpace = true; it.order = 100 }
        p.saveScene(s)
        p.startScene = "Main"
        p.orientation = 0
    }

    // ---------------------------------------------------------------- animated platformer
    private val animated = Template("Animated Platformer", "Sprite-sheet animation, textures, sounds and a camera shake.") { p ->
        installAssets(p, "Hero Run (4 frames)", "Hero", "Coin Spin (6 frames)", "Slime Bounce (4 frames)", "Grass Tile", "Brick Wall",
            "Sky Gradient", "Mountains", "Coin Pickup", "Jump", "Hit", "EnemyPatrol", "Health", "Hit Flash")
        p.writeAsset("Hero.js", """// Animated hero. Params: speed, jump
var coins = 0;
function update(dt) {
    self.vx = input.axisX * speed;
    if (input.axisX != 0) self.flipX = input.axisX < 0;
    if (input.aDown && self.grounded) { self.vy = jump; audio.play("jump.wav"); }
    if (Math.abs(self.vx) > 0.1 && self.grounded) self.play("HeroRun.anim");
    else self.stopAnimation();
    if (self.y < -12) scene.reload();
}
function onTrigger(other) {
    if (other.tag != "Coin") return;
    coins++; other.destroy(); audio.play("coin.wav");
    scene.find("ScoreText").text = scene.count("Coin") <= 1 ? "You win!" : "Coins: " + coins;
}
""")
        val s = Scene("Main")
        val cam = camera(s, 5f, 0xFF6EC6FF, follow = "Player")
        obj(s, "Sky", 0f, 0f, 20f, 12f, parent = cam).also { it.order = -100 }.add(SpriteRenderer().also { it.texture = "Sky.png" })
        obj(s, "Mountains", 0f, -2f, 24f, 8f).also { it.order = -90 }.add(SpriteRenderer().also { it.texture = "Mountains.png" })
        obj(s, "ScoreText", 0f, 4.2f).text("Coins: 0", 0.5f).also { it.get<TextRenderer>()!!.screenSpace = true; it.order = 100 }
        for (i in -8..12) obj(s, "Ground", i * 1f, -3f, 1f, 1f).also { it.order = -1 }.add(SpriteRenderer().also { it.texture = "Grass.png" })
        obj(s, "Ground Collider", 2f, -3f, 21f, 1f).box()
        for ((x, y, w) in listOf(Triple(4f, 0f, 3), Triple(-4f, 1f, 2), Triple(9f, 2f, 3))) {
            for (k in 0 until w) obj(s, "Brick", x + k - (w - 1) / 2f, y, 1f, 1f).add(SpriteRenderer().also { it.texture = "Brick.png" })
            obj(s, "Platform Collider", x, y, w.toFloat(), 1f).box()
        }
        val hero = obj(s, "Player", 0f, -1.5f, 1f, 1f).also { it.order = 10; it.tag = "Player" }
        hero.add(SpriteRenderer().also { it.texture = "Hero.png"; it.shader = "HitFlash.glsl"; it.shaderParam = 0f })
        hero.add(Animator().also { it.clip = "HeroRun.anim"; it.playOnStart = false })
        hero.add(com.sengine.engine.core.Collider2D().also { it.width = 0.6f; it.height = 0.9f })
        hero.body(friction = 0f).script("Hero.js", "speed=6, jump=11")
        hero.add(ScriptComponent().also { it.script = "Health.js"; it.params = "hp=3" })
        for ((x, y) in listOf(4f to 1.2f, -4f to 2.2f, 9f to 3.2f, 7f to -2f, -6f to -2f)) {
            val c = obj(s, "Coin", x, y, 0.6f, 0.6f).also { it.tag = "Coin"; it.order = 5 }
            c.add(SpriteRenderer().also { it.texture = "CoinSpin.png" })
            c.add(Animator().also { it.clip = "CoinSpin.anim" })
            c.circleCol(true)
        }
        val slime = obj(s, "Slime", 8f, -2.1f, 0.9f, 0.9f).also { it.order = 8; it.tag = "Enemy" }
        slime.add(SpriteRenderer().also { it.texture = "Slime.png" })
        slime.add(Animator().also { it.clip = "SlimeBounce.anim" })
        slime.box().body(type = 1).script("EnemyPatrol.js", "distance=2.5, speed=1.5")
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- blueprint demo
    private val blueprintDemo = Template("Blueprint Demo", "Gameplay built with visual scripting nodes — no code.") { p ->
        installAssets(p, "Coin Pickup", "Jump", "Rotator (Blueprint)", "Collectible (Blueprint)", "Soft Particle")
        val bp = com.sengine.engine.blueprint.Blueprint()
        val u = bp.add("OnUpdate", 40f, 40f)
        val mv = bp.add("Platformer", 300f, 40f)
        bp.connect(u.id, "out", mv.id)
        val a = bp.add("OnButtonA", 40f, 220f)
        val snd = bp.add("PlaySound", 300f, 220f).also { it.params["file"] = "jump.wav" }
        bp.connect(a.id, "out", snd.id)
        val st = bp.add("OnStart", 40f, 380f)
        val lg = bp.add("Log", 300f, 380f).also { it.params["message"] = "\"Blueprint player ready!\"" }
        bp.connect(st.id, "out", lg.id)
        p.writeAsset("PlayerBP.bp", bp.toJson().toString(2))
        val s = Scene("Main")
        camera(s, 6f, 0xFF263238, follow = "Player")
        obj(s, "Info", 0f, 4.2f).text("Open PlayerBP.bp in the editor to see the nodes", 0.3f).also { it.get<TextRenderer>()!!.screenSpace = true; it.order = 100 }
        obj(s, "Ground", 0f, -3f, 30f, 1f).sprite(0xFF546E7A).box()
        obj(s, "Step", 5f, -1f, 4f, 0.5f).sprite(0xFF78909C).box()
        val pl = obj(s, "Player", 0f, -1.5f, 0.8f, 0.8f).sprite(0xFF29B6F6).box().body(friction = 0f).script("PlayerBP.bp", "speed=6, jump=11")
        pl.tag = "Player"
        for (i in 0 until 5) obj(s, "Gem", -6f + i * 3f, 0.5f, 0.5f, 0.5f).sprite(0xFFFFD54F, 2).circleCol(true).script("CollectibleBP.bp").also { it.order = 5 }
        obj(s, "Spinner", -8f, 1f, 1f, 1f).sprite(0xFFEC407A).script("RotatorBP.bp")
        p.saveScene(s)
        p.startScene = "Main"
    }
    // ---------------------------------------------------------------- flappy bird
    private val flappyBird = Template("Flappy Bird", "One-button classic: tap to flap through the pipe gaps.") { p ->
        p.writeAsset("FlapBird.js", """
var dead = false;
var started = false;
var score = 0;
function start() { dead = false; started = false; score = 0; }
function update(dt) {
    if (dead) {
        if (input.tapped || input.aDown) scene.reload();
        return;
    }
    var flap = input.tapped || input.aDown;
    if (!started) {
        self.setVelocity(0, 0);
        self.y = 2 + Math.sin(time.time * 2.5) * 0.2;
        if (flap) { started = true; self.vy = 7.6; audio.beep(); }
        return;
    }
    if (flap) { self.vy = 7.6; audio.beep(); }
    self.rotZ = Math.max(-25, Math.min(55, self.vy * 7));
}
function onCollision(other) {
    if (dead) return;
    if (other.tag == "Pipe" || other.name == "Ground" || other.name == "Ceiling") {
        dead = true;
        scene.shake(0.6);
        audio.beep();
        scene.find("ScoreText").text = "GAME OVER - Score: " + score + " - tap to retry";
    }
}
function onTrigger(other) {
    if (dead || other.tag != "score") return;
    score = score + 1;
    audio.beep();
    scene.find("ScoreText").text = "Score: " + score;
}
""".trimIndent())
        p.writeAsset("Pipes.js", """
function update(dt) {
    self.x -= 4.2 * dt;
    if (self.x < -16) self.x += 50;
}
""".trimIndent())
        val s = Scene("Main")
        val cam = camera(s, 12f, 0xFF5EC8F5)
        obj(s, "Ground", 0f, -11.5f, 70f, 2f).sprite(0xFF8BC34A, 0).box().body(type = 2).also { it.tag = "Ground" }
        obj(s, "Ceiling", 0f, 12.5f, 70f, 2f).sprite(0x00000000L, 0).box().body(type = 2).also { it.tag = "Ceiling" }
        obj(s, "Bird", -4f, 2f, 1.15f, 1.15f).sprite(0xFFFFD54F, 1).circleCol().body(bounce = 0.1f).script("FlapBird.js")
        val gap = 2.35f
        val pairs = listOf(6f to 0f, 16f to 1.8f, 26f to -1.7f, 36f to 1.2f, 46f to -1.1f)
        for ((gx, gy) in pairs) {
            val grp = obj(s, "PipePair", gx, 0f).script("Pipes.js")
            val topH = 11f - (gy + gap)
            obj(s, "PipeTop", 0f, gy + gap + topH / 2f, 1.7f, topH, parent = grp)
                .sprite(0xFF66BB6A, 0).box().body(type = 2).also { it.tag = "Pipe" }
            val botH = (gy - gap) + 10.5f
            obj(s, "PipeBottom", 0f, -10.5f + botH / 2f, 1.7f, botH, parent = grp)
                .sprite(0xFF66BB6A, 0).box().body(type = 2).also { it.tag = "Pipe" }
            obj(s, "ScoreZone", 0f, gy, parent = grp).circleCol(trigger = true).also { it.tag = "score" }
        }
        obj(s, "ScoreText", 0f, 10f, parent = cam).text("Score: 0", 1.3f).also { it.order = 100 }
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- chase
    private val chase = Template("Chase", "Top-down survival: outrun the hunters and grab every pickup.") { p ->
        p.writeAsset("ChaseHero.js", """
var hp = 3;
var score = 0;
var inv = 0;
function start() { hp = 3; score = 0; inv = 0; }
function update(dt) {
    var label = scene.find("ScoreText");
    if (hp <= 0) {
        self.setVelocity(0, 0);
        label.text = "CAUGHT! Score: " + score + " - tap to retry";
        if (input.tapped || input.aDown) scene.reload();
        return;
    }
    if (inv > 0) inv -= dt;
    self.setVelocity(input.axisX * 7, input.axisY * 7);
    label.text = "HP: " + hp + "   Score: " + score;
}
function addScore(n) { score = score + n; }
function onCollision(other) {
    if (hp <= 0 || inv > 0) return;
    if (other.tag == "Hunter") {
        hp = hp - 1;
        inv = 1.5;
        scene.shake(0.5);
        audio.beep();
        self.setPosition(-16, -10);
    }
}
""".trimIndent())
        p.writeAsset("Pickup.js", """
function onTrigger(other) {
    if (other.tag != "Hero") return;
    audio.beep();
    other.send("addScore", 1);
    self.setPosition(-18 + random() * 36, -12 + random() * 24);
}
""".trimIndent())
        val s = Scene("Main")
        val cam = camera(s, 13f, 0xFF14213D, follow = "Hero")
        obj(s, "WallT", 0f, 14.5f, 64f, 1.5f).sprite(0xFF1B3A2F, 0).box().body(type = 2)
        obj(s, "WallB", 0f, -14.5f, 64f, 1.5f).sprite(0xFF1B3A2F, 0).box().body(type = 2)
        obj(s, "WallL", -26f, 0f, 1.5f, 30f).sprite(0xFF1B3A2F, 0).box().body(type = 2)
        obj(s, "WallR", 26f, 0f, 1.5f, 30f).sprite(0xFF1B3A2F, 0).box().body(type = 2)
        for ((x, y) in listOf(-6f to 4f, 8f to -5f, 0f to 8f, 14f to 7f, -14f to -4f, 5f to 11f, -10f to -10f)) {
            obj(s, "Crate", x, y, 2.4f, 2.4f).sprite(0xFF8D6E63, 0).box().body(type = 2)
        }
        val hero = obj(s, "Hero", -16f, -10f, 1.3f, 1.3f).sprite(0xFF42A5F5, 1)
            .circleCol().body(gravity = 0f, friction = 0.2f).script("ChaseHero.js")
        hero.tag = "Hero"
        for ((x, y) in listOf(18f to 11f, -19f to 9f, 17f to -12f)) {
            val h = obj(s, "Hunter", x, y, 1.45f, 1.45f).sprite(0xFFEF5350, 1)
                .circleCol().body(gravity = 0f, friction = 0.2f)
            h.tag = "Hunter"
            h.add(Steering().also { st ->
                st.target = "Hero"; st.speed = 5.4f; st.acceleration = 16f; st.faceMovement = true
            })
        }
        for ((x, y) in listOf(-20f to -8f, -4f to -12f, 10f to 2f, 20f to 12f, 3f to -6f, -12f to 12f, 16f to -8f, 0f to 0f)) {
            obj(s, "Pickup", x, y, 1.05f, 1.05f).sprite(0xFFFFD54F, 1)
                .circleCol(trigger = true).script("Pickup.js")
        }
        obj(s, "ScoreText", 0f, 11.5f, parent = cam).text("HP: 3", 1.2f).also { it.order = 100 }
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- 3d open world
    private val openWorld = Template("3D Open World", "Rolling hills, forests, crystals and a free-roaming third-person hero.") { p ->
        installAssets(p, "Crystal")
        p.writeAsset("Hero.js", """
var score = 0;
function start() { score = 0; }
function update(dt) {
    var sp = 9;
    self.vx = input.axisX * sp;
    self.vz = -input.axisY * sp;
    if (input.aDown && self.grounded) { self.vy = 8.5; audio.beep(); }
    var label = scene.find("Hud");
    if (label) label.text = "Crystals: " + score;
}
function onTrigger(other) {
    if (other.tag != "Crystal") return;
    score = score + 1;
    audio.beep();
    other.setActive(false);
}
""".trimIndent())
        p.writeAsset("CrystalSpin.js", """
var y0 = 0;
function start() { y0 = self.y; }
function update(dt) {
    self.rotY += 70 * dt;
    self.y = y0 + Math.sin(time.time * 2 + self.x) * 0.3;
}
""".trimIndent())
        val s = Scene("Main")
        s.fog = true; s.fogStart = 60f; s.fogEnd = 180f
        val cam = obj3(s, "Main Camera", 0f, 6f, 12f)
        cam.add(Camera3D().also { it.follow = "Hero"; it.offsetY = 6f; it.offsetZ = 13f; it.fov = 70f })
        obj3(s, "Sun", 0f, 30f, 0f).also { it.rotX = -55f; it.rotY = 35f }
            .add(Light().also { it.kind = 0; it.intensity = 1.15f })
        obj3(s, "Fill", 0f, 10f, 0f)
            .add(Light().also { it.kind = 1; it.color = 0xFFBFD8FF.toInt(); it.intensity = 0.35f; it.range = 70f })
        val ter = obj3(s, "Terrain", 0f, 0f, 0f)
        ter.add(Terrain().also {
            it.size = 320f; it.resolution = 112; it.amplitude = 26f; it.frequency = 0.011f
            it.octaves = 5; it.seed = 21; it.collide = true
            it.color = 0xFF7CA85B.toInt(); it.tiling = 64f; it.specular = 0.15f
        })
        val terr = ter.get<Terrain>()!!
        val hero = obj3(s, "Hero", 0f, (terr.heightAtWorld(0f, 0f) ?: 0f) + 1.8f, 0f, 0.9f, 1.7f, 0.9f)
            .mesh(6, 0xFFFF7043).col3().body3(friction = 0.1f).script("Hero.js")
        hero.tag = "Player"
        val rnd = java.util.Random(21)
        for (i in 0 until 48) {
            val x = (rnd.nextFloat() * 2f - 1f) * 130f
            val z = (rnd.nextFloat() * 2f - 1f) * 130f
            val y = terr.heightAtWorld(x, z) ?: 0f
            val h = 2.6f + rnd.nextFloat() * 2.2f
            obj3(s, "Trunk", x, y + h * 0.4f, z, 0.35f, h * 0.8f, 0.35f)
                .mesh(3, 0xFF6D4C41).col3()
            obj3(s, "Canopy", x, y + h * 0.95f, z, h * 0.7f, h * 0.55f, h * 0.7f)
                .mesh(1, 0xFF43A047)
        }
        for (i in 0 until 14) {
            val x = (rnd.nextFloat() * 2f - 1f) * 120f
            val z = (rnd.nextFloat() * 2f - 1f) * 120f
            val y = terr.heightAtWorld(x, z) ?: 0f
            val sc = 0.9f + rnd.nextFloat() * 1.1f
            obj3(s, "Rock", x, y + sc * 0.25f, z, sc, sc * 0.8f, sc)
                .mesh(1, 0xFF9E9E9E).col3(sphere = true).body3(type = 2)
        }
        for (i in 0 until 16) {
            val x = (rnd.nextFloat() * 2f - 1f) * 125f
            val z = (rnd.nextFloat() * 2f - 1f) * 125f
            val y = (terr.heightAtWorld(x, z) ?: 0f) + 1.3f
            val c = obj3(s, "Crystal", x, y, z, 0.85f, 1.1f, 0.85f)
                .mesh(8, 0xFF7C4DFF, model = "Crystal.obj")
                .col3(sphere = true, trigger = true).script("CrystalSpin.js")
            c.tag = "Crystal"
            c.get<MeshRenderer>()!!.also { mr -> mr.emission = 0.35f }
        }
        obj(s, "Hud", 0f, 7.5f).text("Crystals: 0", 0.7f).also {
            it.get<TextRenderer>()!!.screenSpace = true; it.order = 100
        }
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- Big Edition showcase
    private val bigEdition = Template("Big Edition Showcase", "Prefab, material, atlas, tilemap, polygon physics, Canvas UI, spot light and orthographic camera.") { p ->
        p.writeAsset("BigEdition.mat", BigEditionAssets.MATERIAL)
        p.writeAsset("HeroAtlas.atlas", """{"texture":"","columns":4,"rows":1,"frames":{"idle":[0,1,0.25,0],"step":[0.25,1,0.5,0],"jump":[0.5,1,0.75,0],"fall":[0.75,1,1,0]}}""")
        p.writeAsset("Grass.tilemap", BigEditionAssets.TILEMAP)
        p.writeAsset("Notes.txt", "Big Edition notes.\nThis is a validated text data asset.")
        p.writeAsset("UIButtonDemo.js", BIG_EDITION_UI_SCRIPT)
        p.writeAsset("BigEditionDemo.js", BIG_EDITION_DEMO_SCRIPT)

        val s = Scene("Main")
        camera(s, 6f, 0xFF172033)
        val ground = obj(s, "Ground", -4f, -2.4f)
        ground.add(Tilemap().also {
            it.tileset = ""; it.map = "0,1,0,1;1,1,1,0;0,1,0,0"
            it.collide = true; it.palette = "#FF6D9E4B,#FF8D6E63,#FF4FC3F7,#FFFFC107"
        })

        val hero = obj(s, "Polygon Hero", 1.4f, 1.2f, 1.1f, 1.1f)
        hero.add(SpriteRenderer().also {
            it.shape = 2; it.color = 0xFFFFB74D.toInt(); it.material = "BigEdition.mat"
        })
        hero.add(Collider2D().also { it.shape = 2; it.vertices = "-0.5,-0.5; 0.5,-0.5; 0,0.6" })
        hero.add(Rigidbody2D().also { it.bounciness = 0.35f; it.friction = 0.45f })
        hero.add(PhysicsMaterial2D().also { it.density = 1.4f; it.bounciness = 0.5f; it.friction = 0.7f })
        hero.add(Joint2D().also { it.target = "Anchor"; it.length = 3f; it.mode = 1; it.stiffness = 14f; it.damping = 2f })
        hero.add(ScriptComponent().also { it.script = "BigEditionDemo.js" })
        val anchor = obj(s, "Anchor", -1.2f, 2.4f, 0.6f, 0.6f)
        anchor.add(SpriteRenderer().also { it.shape = 1; it.color = 0xFF80CBC4.toInt(); it.atlas = "HeroAtlas.atlas"; it.frame = "idle" })
        anchor.add(Collider2D().also { it.shape = 1 })
        anchor.add(Rigidbody2D().also { it.bodyType = 2 })

        val canvas = obj(s, "Canvas", 0f, 0f)
        canvas.add(UICanvas().also { it.referenceWidth = 1920f; it.referenceHeight = 1080f; it.sortOrder = 10 })
        val title = obj(s, "Title", 0f, 0f, parent = canvas)
        title.add(UIRect().also { it.anchorY = 0.88f; it.width = 0.55f; it.height = 0.08f })
        title.add(UIText().also { it.text = "BIG EDITION 3.0"; it.size = 0.055f; it.color = 0xFFFFD54F.toInt() })
        val panel = obj(s, "Panel", 0f, 0f, parent = canvas)
        panel.add(UIRect().also { it.anchorX = 0.2f; it.anchorY = 0.65f; it.width = 0.28f; it.height = 0.22f })
        panel.add(UIImage().also { it.color = 0xCC263238.toInt(); it.atlas = "HeroAtlas.atlas"; it.frame = "step" })
        val button = obj(s, "Button", 0f, 0f, parent = canvas)
        button.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.42f; it.width = 0.24f; it.height = 0.09f })
        button.add(UIButton().also { it.label = "SPAWN"; it.action = "onClick"; it.texture = "" })
        button.add(ScriptComponent().also { it.script = "BigEditionDemo.js" })
        val progress = obj(s, "Progress", 0f, 0f, parent = canvas)
        progress.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.28f; it.width = 0.42f; it.height = 0.045f })
        progress.add(UIProgressBar().also { it.value = 0.2f; it.fillColor = 0xFF4FC3F7.toInt() })

        val cube = obj(s, "Material Cube", -2f, 2f)
        cube.add(MeshRenderer().also { it.color = 0xFFFFFFFF.toInt(); it.material = "BigEdition.mat" })
        val ortho = obj(s, "Ortho Camera", 0f, 3f)
        ortho.z = 10f; ortho.rotX = -12f
        ortho.add(Camera3D().also { it.projection = 1; it.orthoSize = 8f; it.fov = 55f })
        val spot = obj(s, "Spot Light", 2f, 4f)
        spot.z = 6f; spot.rotX = -35f
        spot.add(Light().also {
            it.kind = 2; it.coneAngle = 38f; it.penumbra = 0.4f
            it.range = 24f; it.color = 0xFFFFC870.toInt(); it.intensity = 1.2f
        })

        p.writeAsset("BigEdition.prefab", PrefabAsset.capture(s, hero).toString(2))
        p.saveScene(s)
        p.writeAsset("Snapshot.scene", SceneSerializer.toJson(s).toString(2))
        p.startScene = "Main"
    }

    // ================================================================ v3.3.0 professional games

    // ---------------------------------------------------------------- top-down wave survival
    private val survival = Template(
        "Zombie Survival",
        "Top-down wave survival in a torch-lit arena: escalating hordes, auto-fire, pickups, particles and a saved high score."
    ) { p ->
        p.writeAsset("SurvivalHero.js", """
var hp = 5, maxHp = 5, inv = 0, fire = 0, dead = false;
function start() { hp = maxHp; inv = 0; fire = 0.5; dead = false; }
function update(dt) {
    if (dead) {
        self.setVelocity(0, 0);
        if (input.tapped || input.aDown) scene.reload();
        return;
    }
    if (inv > 0) {
        inv -= dt;
        self.scaleX = 1 + Math.sin(time.time * 42) * 0.14;
        self.scaleY = self.scaleX;
    } else { self.scaleX = 1; self.scaleY = 1; }
    self.setVelocity(input.axisX * 7.5, input.axisY * 7.5);
    fire -= dt;
    if (fire <= 0) {
        var t = nearestZombie();
        if (t) {
            fire = 0.3;
            var dx = t.worldX - self.worldX, dy = t.worldY - self.worldY;
            var len = Math.sqrt(dx * dx + dy * dy) || 1;
            var b = scene.spawn("Bullet", self.worldX, self.worldY);
            if (b) {
                b.setVelocity(dx / len * 17, dy / len * 17);
                b.rotation = angleDeg(dx, dy);
            }
            self.burst(2);
            audio.beep();
        }
    }
}
function nearestZombie() {
    var best = null, bd = 1e9;
    var list = scene.findAll("Zombie");
    for (var i = 0; i < list.length; i++) {
        var z = list[i];
        if (!z || !z.active) continue;
        var d = dist(self.worldX, self.worldY, z.worldX, z.worldY);
        if (d < bd) { bd = d; best = z; }
    }
    return bd < 30 ? best : null;
}
function onCollision(other) {
    if (dead || inv > 0) return;
    if (other.tag == "Zombie") {
        hp -= 1;
        inv = 1.3;
        scene.shake(0.55);
        audio.beep();
        self.burst(8);
        var d = scene.find("Director");
        if (d) d.send("onPlayerHit", hp);
        if (hp <= 0) { dead = true; self.setVelocity(0, 0); scene.shake(1.2); }
    }
}
function heal(n) {
    if (dead || hp >= maxHp) return false;
    hp = Math.min(maxHp, hp + n);
    return true;
}
function getHp() { return hp; }
function isDead() { return dead; }
""".trimIndent())
        p.writeAsset("Zombie.js", """
var hp = 2, speed = 3, flash = 0, dead = false;
function start() { hp = 2; flash = 0; dead = false; }
function update(dt) {
    if (dead) return;
    var hero = scene.find("Hero");
    if (!hero) { self.setVelocity(0, 0); return; }
    var dx = hero.worldX - self.worldX, dy = hero.worldY - self.worldY;
    var len = Math.sqrt(dx * dx + dy * dy) || 1;
    if (len < 30) self.setVelocity(dx / len * speed, dy / len * speed);
    else self.setVelocity(0, 0);
    if (flash > 0) {
        flash -= dt;
        var k = 1 + Math.max(0, flash) * 5;
        self.scaleX = 1.35 * k; self.scaleY = 1.35 * k;
    } else { self.scaleX = 1.35; self.scaleY = 1.35; }
}
function setSpeed(s) { speed = s; }
function setHp(h) { hp = h; }
function hit(dmg) {
    if (dead) return;
    hp -= dmg;
    flash = 0.1;
    self.burst(5);
    if (hp <= 0) {
        dead = true;
        self.burst(14);
        audio.beep();
        if (random() < 0.25) scene.spawn(random() < 0.2 ? "Heart" : "Soul", self.worldX, self.worldY);
        var d = scene.find("Director");
        if (d) d.send("addScore", 10);
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Bullet.js", """
var life = 1.5;
function start() { life = 1.5; }
function update(dt) {
    life -= dt;
    if (life <= 0) self.destroy();
}
function onTrigger(other) {
    if (other.tag == "Zombie") {
        other.send("hit", 1);
        self.destroy();
    } else if (other.tag == "Wall" || other.tag == "Crate") {
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Soul.js", """
function onTrigger(other) {
    if (other.tag != "Hero") return;
    var d = scene.find("Director");
    if (d) d.send("addScore", 15);
    self.burst(8);
    audio.beep();
    self.destroy();
}
""".trimIndent())
        p.writeAsset("Heart.js", """
function onTrigger(other) {
    if (other.tag != "Hero") return;
    var ok = other.send("heal", 1);
    if (ok === false) {
        var d = scene.find("Director");
        if (d) d.send("addScore", 5);
    }
    self.burst(8);
    audio.beep();
    self.destroy();
}
""".trimIndent())
        p.writeAsset("SurvivalDirector.js", """
var wave = 0, score = 0, state = "between", between = 2.5, toSpawn = 0, spawnT = 0, hi = 0, over = false;
function start() {
    wave = 0; score = 0; state = "between"; between = 2.5; over = false;
    hi = storage.getNumber("survivalHi", 0);
}
function update(dt) {
    var hero = scene.find("Hero");
    var wt = scene.find("WaveText");
    if (hero && hero.send("isDead")) {
        if (!over) {
            over = true;
            if (score > hi) { hi = score; storage.set("survivalHi", hi); }
        }
        if (wt) wt.text = "YOU DIED\nScore " + score + "   Best " + hi + "\nTap to retry";
        return;
    }
    if (state == "between") {
        between -= dt;
        if (wt) wt.text = "WAVE " + (wave + 1) + " in " + Math.max(0, Math.ceil(between));
        if (between <= 0) {
            wave += 1;
            state = "spawning";
            toSpawn = 2 + wave * 2;
            spawnT = 0;
            if (wt) wt.text = "WAVE " + wave;
            audio.beep();
        }
    } else if (state == "spawning") {
        spawnT -= dt;
        if (spawnT <= 0) {
            spawnT = Math.max(0.25, 1.1 - wave * 0.05);
            spawnOne();
            toSpawn -= 1;
            if (toSpawn <= 0) state = "fighting";
        }
    } else if (state == "fighting") {
        if (scene.count("Zombie") == 0) {
            state = "between";
            between = 3;
            score += wave * 25;
            if (wt) wt.text = "WAVE " + wave + " CLEARED  +" + (wave * 25);
        }
    }
    var hud = scene.find("HudText");
    if (hud && hero) hud.text = "HP " + hero.send("getHp") + " / 5    SOULS " + score + "    WAVE " + wave;
    var hiT = scene.find("HiText");
    if (hiT) hiT.text = "BEST " + hi;
}
function spawnOne() {
    var hero = scene.find("Hero");
    if (!hero) return;
    var ang = random(0, Math.PI * 2);
    var r = random(13, 17);
    var x = clamp(hero.worldX + Math.cos(ang) * r, -18.5, 18.5);
    var y = clamp(hero.worldY + Math.sin(ang) * r, -12.5, 12.5);
    var z = scene.spawn("Zombie", x, y);
    if (z) {
        z.send("setSpeed", Math.min(6.5, 2.7 + wave * 0.2));
        z.send("setHp", 2 + Math.floor(wave / 3));
    }
}
function addScore(n) { score += n; }
function onPlayerHit(hp) { }
function getScore() { return score; }
""".trimIndent())

        val s = Scene("Main")
        val cam = camera(s, 9f, 0xFF0D1320, follow = "Hero")
        cam.get<Camera2D>()!!.let {
            it.bounds = true
            it.boundMinX = -21f; it.boundMinY = -15f; it.boundMaxX = 21f; it.boundMaxY = 15f
            it.deadzone = 1.8f; it.smoothing = 9f
        }
        // Night mood: dim blue ambient + warm point lights (Light2D).
        obj(s, "Ambient", 0f, 0f).add(Light2D().also { l ->
            l.kind = 1; l.color = 0xFF46548C.toInt(); l.intensity = 0.42f
        })
        obj(s, "WallT", 0f, 14f, 44f, 2f).sprite(0xFF243044).box().body(type = 2).also { it.tag = "Wall" }
        obj(s, "WallB", 0f, -14f, 44f, 2f).sprite(0xFF243044).box().body(type = 2).also { it.tag = "Wall" }
        obj(s, "WallL", -21f, 0f, 2f, 30f).sprite(0xFF243044).box().body(type = 2).also { it.tag = "Wall" }
        obj(s, "WallR", 21f, 0f, 2f, 30f).sprite(0xFF243044).box().body(type = 2).also { it.tag = "Wall" }
        for ((x, y) in listOf(-6f to 5f, 7f to -4f, 0f to -8f, 12f to 7f, -13f to -6f, 4f to 10f)) {
            obj(s, "Crate", x, y, 2.2f, 2.2f).sprite(0xFF6D4C41).box().body(type = 2).also { it.tag = "Crate" }
        }
        for ((x, y) in listOf(-15f to 9f, 14f to -9f, 16f to 10f)) {
            val fire = obj(s, "Campfire", x, y, 1.1f, 1.1f).sprite(0xFFFF7043, 1)
            fire.add(Light2D().also { l ->
                l.kind = 0; l.radius = 6f; l.intensity = 1.15f
                l.color = 0xFFFFB74D.toInt(); l.flicker = 0.55f
            })
            fire.add(ParticleEmitter().also { e ->
                e.rate = 7f; e.lifetime = 1.1f; e.speed = 1.4f; e.direction = 90f; e.spread = 50f
                e.startSize = 0.22f; e.endSize = 0.02f
                e.startColor = 0xFFFFAB40.toInt(); e.endColor = 0x66FF3D00
                e.gravity = 2.5f; e.maxParticles = 40; e.additive = true; e.shape = 1
            })
        }
        val hero = obj(s, "Hero", -8f, -4f, 1.2f, 1.2f).sprite(0xFF42A5F5, 1)
            .circleCol().body(gravity = 0f, friction = 0.15f).script("SurvivalHero.js")
        hero.tag = "Hero"
        hero.add(ParticleEmitter().also { e ->
            e.rate = 0f; e.maxParticles = 30; e.startSize = 0.3f; e.endSize = 0.02f
            e.startColor = 0xFFFFAB40.toInt(); e.endColor = 0x00FF5722
            e.lifetime = 0.5f; e.speed = 4f; e.spread = 90f
        })
        obj(s, "Torch", 0f, 0f, parent = hero).add(Light2D().also { l ->
            l.kind = 0; l.radius = 7.5f; l.intensity = 1.25f; l.color = 0xFFFFD9A0.toInt()
        })
        val zt = obj(s, "Zombie", 0f, -60f, 1.35f, 1.35f).sprite(0xFF66BB6A, 1)
            .circleCol().body(gravity = 0f, friction = 0.2f).script("Zombie.js")
        zt.tag = "Zombie"
        zt.add(ParticleEmitter().also { e ->
            e.rate = 0f; e.maxParticles = 20; e.startSize = 0.35f; e.endSize = 0.05f
            e.startColor = 0xFFE53935.toInt(); e.endColor = 0x00B71C1C; e.lifetime = 0.6f; e.speed = 5f
        })
        zt.active = false
        val bt = obj(s, "Bullet", 0f, -62f, 0.5f, 0.28f).sprite(0xFFFFEB3B, 1)
            .circleCol(trigger = true).script("Bullet.js")
        bt.active = false
        val ht = obj(s, "Heart", 0f, -64f, 1f, 1f).sprite(0xFFEF5350, 1)
            .circleCol(trigger = true).script("Heart.js")
        ht.active = false
        for ((x, y) in listOf(-3f to 9f, 10f to 2f, -11f to 1f, 2f to -11f, 17f to -3f, -17f to 12f)) {
            obj(s, "Soul", x, y, 0.9f, 0.9f).sprite(0xFFBA68C8, 1).circleCol(trigger = true).script("Soul.js")
        }
        obj(s, "Director", 0f, 0f).script("SurvivalDirector.js")
        obj(s, "HudText", -7.6f, 5.4f, parent = cam).text("HP 5", 0.85f).also { it.order = 100 }
        obj(s, "HiText", 7.2f, 5.4f, parent = cam).text("BEST 0", 0.7f, 0xFFFFD54F).also { it.order = 100 }
        obj(s, "WaveText", 0f, 1.2f, parent = cam).text("", 1.7f, 0xFFFFD54F).also { it.order = 100 }
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- tilemap RPG with quests and saves
    private val rpg = Template(
        "RPG Quest",
        "Tilemap world with NPC dialogue, a quest chain, slime combat, XP levelling and persistent storage saves."
    ) { p ->
        p.writeAsset("RpgPlayer.js", """
var hp = 6, maxHp = 6, xp = 0, level = 1, crystals = 0, facing = 1, atk = 0, wasB = false, wasA = false, dead = false, inv = 0;
function start() {
    if (storage.has("rpg_quest")) {
        hp = Math.max(1, storage.getNumber("rpg_hp", maxHp));
        xp = storage.getNumber("rpg_xp", 0);
        level = storage.getNumber("rpg_lv", 1);
        maxHp = 6 + (level - 1);
        crystals = storage.getNumber("rpg_crystals", 0);
        self.setPosition(storage.getNumber("rpg_x", 0.5), storage.getNumber("rpg_y", 0.5));
    } else {
        hp = maxHp; xp = 0; level = 1; crystals = 0;
    }
    dead = false; inv = 0;
}
function update(dt) {
    var npc = scene.find("Elder");
    var nearNpc = !!npc && dist(self.worldX, self.worldY, npc.worldX, npc.worldY) < 2.6;
    if (dead) {
        self.setVelocity(0, 0);
        if (input.tapped) { checkpoint(); scene.reload(); }
        return;
    }
    if (inv > 0) inv -= dt;
    self.setVelocity(input.axisX * 5.5, input.axisY * 5.5);
    if (input.axisX > 0.1) facing = 1; else if (input.axisX < -0.1) facing = -1;
    atk -= dt;
    if (input.bDown && !wasB && atk <= 0) {
        atk = 0.35;
        var hits = scene.overlapCircle(self.worldX + facing * 1.1, self.worldY, 1.1, "Slime");
        if (hits) {
            for (var i = 0; i < hits.length; i++) hits[i].send("hurt", 1);
            audio.beep();
            scene.shake(0.25);
        }
    }
    wasB = input.bDown;
    if (input.aDown && !wasA && nearNpc) npc.send("interact");
    wasA = input.aDown;
    var st = scene.find("StatsText");
    if (st) st.text = "LV " + level + "   HP " + hp + "/" + maxHp + "   XP " + xp;
    var hint = scene.find("HintText");
    if (hint) hint.text = nearNpc ? "A: talk to the Elder    B: attack" : "Joystick: move    B: attack    A: talk";
}
function checkpoint() {
    storage.set("rpg_hp", maxHp);
    storage.set("rpg_x", 0.5);
    storage.set("rpg_y", 0.5);
}
function saveMe() {
    storage.set("rpg_x", self.worldX);
    storage.set("rpg_y", self.worldY);
    storage.set("rpg_hp", hp);
    storage.set("rpg_xp", xp);
    storage.set("rpg_lv", level);
    storage.set("rpg_crystals", crystals);
}
function damage(n) {
    if (inv > 0 || dead) return;
    hp -= n; inv = 1.0; scene.shake(0.4); audio.beep();
    if (hp <= 0) {
        hp = 0; dead = true;
        var t = scene.find("ToastText");
        if (t) t.text = "You died - tap to return to the shrine";
    }
}
function heal(n) { if (dead) return; hp = Math.min(maxHp, hp + n); }
function addXp(n) {
    xp += n;
    var need = level * 25;
    while (xp >= need) {
        xp -= need; level += 1; maxHp += 1; hp = maxHp;
        audio.beep();
        var t = scene.find("ToastText");
        if (t) t.text = "LEVEL UP!  LV " + level + "   max HP " + maxHp;
        need = level * 25;
    }
}
function addCrystal(n) { crystals += 1; }
function getCrystals() { return crystals; }
function isAlive() { return !dead; }
""".trimIndent())
        p.writeAsset("RpgElder.js", """
var open = false, page = 0, grace = 0, wasA = false;
var intro = ["Welcome, traveller.", "Slimes gather in the wilds.", "Bring me 3 crystals and I will reward you."];
var need = ["Search near water and stone.", "The forest hides 5 crystals.", "I feel their light from here."];
var done = ["You found them all!", "Take this blessing, hero.", "You have my gratitude forever."];
var bless = ["A true hero walks among us.", "Rest by the shrine whenever you like."];
function currentLines() {
    var q = storage.getNumber("rpg_quest", 0);
    if (q >= 3) return bless;
    if (q == 2) return done;
    if (q == 1) return need;
    return intro;
}
function interact() {
    if (open || grace > 0) return;
    open = true; page = 0; grace = 0.4;
    show();
}
function show() {
    var d = scene.find("DialogText");
    var ls = currentLines();
    if (d) d.text = "Elder:  " + ls[page] + "   [A]";
}
function update(dt) {
    var aNow = input.aDown;
    if (grace > 0) grace -= dt;
    if (open && aNow && !wasA && grace <= 0) {
        page += 1;
        var ls = currentLines();
        if (page >= ls.length) {
            open = false;
            grace = 0.5; // debounce: the same A press must not reopen the dialogue
            var d = scene.find("DialogText");
            if (d) d.text = "";
            finish();
        } else { show(); audio.beep(); }
    }
    wasA = aNow;
}
function finish() {
    var q = storage.getNumber("rpg_quest", 0);
    var p = scene.find("Player");
    if (q == 0) {
        storage.set("rpg_quest", 1);
    } else if (q == 2) {
        storage.set("rpg_quest", 3);
        if (p) { p.send("addXp", 50); p.send("heal", 99); }
        var t = scene.find("ToastText");
        if (t) t.text = "Quest complete!  +50 XP  full heal";
        audio.beep();
    }
}
""".trimIndent())
        p.writeAsset("Slime.js", """
var hp = 2, t = 0, dir = 0, flash = 0, dead = false;
function start() { t = random(0, 3); dir = random(0, Math.PI * 2); flash = 0; dead = false; }
function update(dt) {
    if (dead) return;
    t -= dt;
    if (t <= 0) { t = random(1, 2.4); dir = random(0, Math.PI * 2); }
    var player = scene.find("Player");
    var vx = 0, vy = 0;
    if (player) {
        var dx = player.worldX - self.worldX, dy = player.worldY - self.worldY;
        var len = Math.sqrt(dx * dx + dy * dy) || 1;
        if (len < 7.5) { vx = dx / len * 3.2; vy = dy / len * 3.2; }
        else { vx = Math.cos(dir) * 1.3; vy = Math.sin(dir) * 1.3; }
    }
    self.setVelocity(vx, vy);
    if (flash > 0) { flash -= dt; self.scaleX = 1 + flash * 3; self.scaleY = self.scaleX; }
    else { self.scaleX = 1; self.scaleY = 1; }
}
function hurt(d) {
    if (dead) return;
    hp -= d; flash = 0.12; self.burst(6);
    if (hp <= 0) {
        dead = true;
        self.burst(12);
        audio.beep();
        var p = scene.find("Player");
        if (p) p.send("addXp", 10);
        if (random() < 0.3) scene.spawn("Herb", self.worldX, self.worldY);
        self.destroy();
    }
}
function onCollision(other) {
    if (other.tag == "Player") other.send("damage", 1);
}
""".trimIndent())
        p.writeAsset("Crystal.js", """
function onTrigger(other) {
    if (other.tag != "Player") return;
    other.send("addCrystal", 1);
    var d = scene.find("Director");
    if (d) d.send("onCrystal");
    self.burst(10);
    audio.beep();
    self.destroy();
}
""".trimIndent())
        p.writeAsset("Herb.js", """
function onTrigger(other) {
    if (other.tag != "Player") return;
    other.send("heal", 2);
    self.burst(8);
    audio.beep();
    self.destroy();
}
""".trimIndent())
        p.writeAsset("RpgDirector.js", """
var saveT = 0;
function questLabel(q, cr) {
    if (q >= 3) return "Quest: blessed by the Elder";
    if (q == 2) return "Quest: return to the Elder (" + cr + "/3)";
    if (q == 1) return "Quest: collect crystals (" + cr + "/3)";
    return "Quest: speak with the Elder";
}
function start() { saveT = 3; }
function update(dt) {
    var p = scene.find("Player");
    var qt = scene.find("QuestText");
    if (p && qt) qt.text = questLabel(storage.getNumber("rpg_quest", 0), p.send("getCrystals"));
    saveT -= dt;
    if (saveT <= 0) {
        saveT = 5;
        if (p && p.send("isAlive")) p.send("saveMe");
    }
}
function onCrystal() {
    var p = scene.find("Player");
    var cr = p ? p.send("getCrystals") : 0;
    if (storage.getNumber("rpg_quest", 0) == 1 && cr >= 3) {
        storage.set("rpg_quest", 2);
        var t = scene.find("ToastText");
        if (t) t.text = "All crystals found! Return to the Elder.";
    }
    if (p) p.send("saveMe");
}
""".trimIndent())

        // ---- procedural overworld: 44x26 tile grid (grass / path / stone / water / trees)
        val mw = 44
        val mh = 26
        val grid = Array(mh) { IntArray(mw) { 0 } }
        fun fill(x0: Int, y0: Int, x1: Int, y1: Int, id: Int) {
            for (y in y0..y1) for (x in x0..x1) if (x in 0 until mw && y in 0 until mh) grid[y][x] = id
        }
        for (x in 0 until mw) { grid[0][x] = 2; grid[mh - 1][x] = 2 }
        for (y in 0 until mh) { grid[y][0] = 2; grid[y][mw - 1] = 2 }
        fill(2, 12, mw - 3, 13, 1)      // main path
        fill(21, 2, 22, mh - 3, 1)      // cross path
        fill(6, 4, 12, 8, 3)            // pond
        fill(30, 4, 36, 9, 2)           // stone ruins
        fill(31, 4, 31, 4, 1)           // doorway
        for ((x, y) in listOf(5 to 16, 9 to 20, 14 to 4, 17 to 21, 27 to 20, 35 to 18, 40 to 16, 4 to 6, 38 to 22, 24 to 7)) {
            if (grid[y][x] == 0) grid[y][x] = 4
        }
        for ((x, y) in listOf(16 to 17, 26 to 15, 34 to 21, 8 to 10, 19 to 5)) {
            if (grid[y][x] == 0) grid[y][x] = 2
        }
        val mapStr = grid.joinToString(";") { row -> row.joinToString(",") }

        val s = Scene("Main")
        val cam = camera(s, 8f, 0xFF17251C, follow = "Player")
        cam.get<Camera2D>()!!.let {
            it.bounds = true
            it.boundMinX = -21.5f; it.boundMinY = -12.5f; it.boundMaxX = 21.5f; it.boundMaxY = 12.5f
            it.smoothing = 7f; it.deadzone = 1.2f
        }
        obj(s, "Ambient", 0f, 0f).add(Light2D().also { l ->
            l.kind = 1; l.color = 0xFFFFFFFF.toInt(); l.intensity = 0.95f
        })
        val world = obj(s, "World", -22f, -13f)
        world.add(Tilemap().also {
            it.map = mapStr; it.columns = mw; it.rows = mh; it.tileSize = 1f
            it.collide = true; it.solidIds = "2,3,4"
            it.palette = "#FF5E9C4A,#FFD7A86E,#FF7E8C99,#FF4FA3C7,#FF2F6B33"
        })
        val shrine = obj(s, "Shrine", -2.5f, -2.5f, 1.5f, 1.5f).sprite(0xFFFFD54F, 3)
        shrine.add(Light2D().also { l ->
            l.kind = 0; l.radius = 8f; l.intensity = 1.0f; l.color = 0xFFFFE0B2.toInt(); l.flicker = 0.25f
        })
        shrine.add(ParticleEmitter().also { e ->
            e.rate = 3f; e.lifetime = 2f; e.speed = 0.9f; e.spread = 90f; e.direction = 90f
            e.startSize = 0.16f; e.endSize = 0.02f; e.startColor = 0xFFFFE082.toInt(); e.endColor = 0x00FFD54F
            e.gravity = -0.4f; e.maxParticles = 30; e.additive = true; e.shape = 1
        })
        val elder = obj(s, "Elder", 4.5f, -2.5f, 1.3f, 1.3f).sprite(0xFFBA68C8, 1)
            .circleCol().body(type = 2).script("RpgElder.js")
        elder.tag = "NPC"
        val player = obj(s, "Player", 0.5f, 0.5f, 1.15f, 1.15f).sprite(0xFF42A5F5, 1)
            .circleCol().body(gravity = 0f, friction = 0f).script("RpgPlayer.js")
        player.tag = "Player"
        for ((cx, cy) in listOf(10 to 13, 15 to 6, 33 to 13, 38 to 7, 22 to 4)) {
            obj(s, "Crystal", cx - 22f + 0.5f, cy - 13f + 0.5f, 1f, 1f)
                .sprite(0xFF26C6DA, 3).circleCol(trigger = true).script("Crystal.js")
        }
        for ((cx, cy) in listOf(12 to 18, 30 to 16, 17 to 8, 8 to 22)) {
            val sl = obj(s, "Slime", cx - 22f + 0.5f, cy - 13f + 0.5f, 1.2f, 1.2f)
                .sprite(0xFF8BC34A, 1).circleCol().body(gravity = 0f, friction = 0f).script("Slime.js")
            sl.tag = "Slime"
            sl.add(ParticleEmitter().also { e ->
                e.rate = 0f; e.maxParticles = 16; e.startSize = 0.3f; e.endSize = 0.04f
                e.startColor = 0xFF9CCC65.toInt(); e.endColor = 0x0033691E; e.lifetime = 0.5f; e.speed = 4f
            })
        }
        val herb = obj(s, "Herb", 0f, -70f, 1f, 1f).sprite(0xFF66BB6A, 3)
            .circleCol(trigger = true).script("Herb.js")
        herb.active = false
        obj(s, "Director", 0f, 0f).script("RpgDirector.js")
        obj(s, "QuestText", -7f, 5.6f, parent = cam).text("Quest: speak with the Elder", 0.72f, 0xFFFFD54F).also { it.order = 100 }
        obj(s, "StatsText", 7f, 5.6f, parent = cam).text("LV 1", 0.72f).also { it.order = 100 }
        obj(s, "ToastText", 0f, 2.4f, parent = cam).text("", 1.1f, 0xFFFFD54F).also { it.order = 101 }
        obj(s, "DialogText", 0f, -4.6f, parent = cam).text("", 0.85f).also { it.order = 101 }
        obj(s, "HintText", 0f, -6.6f, parent = cam).text("Joystick: move    B: attack    A: talk", 0.6f, 0xFF9E9E9E).also { it.order = 100 }
        p.saveScene(s)
        p.startScene = "Main"
    }

    // ---------------------------------------------------------------- flagship action platformer
    private val fortress = Template(
        "Shadow Fortress",
        "Flagship action platformer: three levels, patrolling/chasing/flying enemy AI, an AI companion, parallax skies, torchlight, particles, HUD and menus."
    ) { p ->
        p.writeAsset("FortressHero.js", """
var hp = 5, maxHp = 5, score = 0, coins = 0, inv = 0, atkCd = 0, wasB = false, facing = 1, dead = false, won = false;
function start() {
    score = storage.getNumber("ff_score", 0);
    coins = storage.getNumber("ff_coins", 0);
    hp = maxHp; inv = 0; dead = false; won = false; atkCd = 0;
    var lvl = storage.getNumber("ff_level", 1);
    var intro = scene.find("IntroText");
    if (intro) intro.text = "SHADOW FORTRESS   LEVEL " + lvl + "\nJoystick: move    A: jump    B: slash\nTap to start";
    var hud0 = scene.find("HudText");
    if (hud0) hud0.text = "";
    var ov = scene.find("OverlayText");
    if (ov) ov.text = "";
}
function update(dt) {
    var intro = scene.find("IntroText");
    if (intro && intro.text.length > 0) {
        self.setVelocity(0, self.vy);
        if (input.tapped || input.aDown || input.bDown) intro.text = "";
        updateHud();
        return;
    }
    if (won) {
        self.setVelocity(0, self.vy);
        if (input.tapped) {
            var lvl = storage.getNumber("ff_level", 1);
            if (lvl < 3) {
                storage.set("ff_level", lvl + 1);
                scene.load(lvl == 1 ? "Level2" : "Level3");
            } else {
                storage.set("ff_level", 1);
                storage.set("ff_score", 0);
                storage.set("ff_coins", 0);
                scene.load("Main");
            }
        }
        return;
    }
    if (dead) {
        self.setVelocity(0, self.vy);
        var ov = scene.find("OverlayText");
        if (ov) ov.text = "YOU DIED\nTap to retry";
        if (input.tapped) scene.reload();
        return;
    }
    if (inv > 0) {
        inv -= dt;
        self.scaleX = 1.25 + Math.sin(time.time * 44) * 0.1;
        self.scaleY = self.scaleX;
    } else { self.scaleX = 1.25; self.scaleY = 1.25; }
    if (input.axisX > 0.1) facing = 1; else if (input.axisX < -0.1) facing = -1;
    var vx = input.axisX * 7.5;
    var vy = self.vy;
    if (input.aDown && self.grounded) { vy = 11; audio.beep(); }
    if (!input.aDown && vy > 5) vy = 5; // variable jump height
    self.setVelocity(vx, vy);
    atkCd -= dt;
    if (input.bDown && !wasB && atkCd <= 0) {
        atkCd = 0.32;
        var hits = scene.overlapCircle(self.worldX + facing * 1.2, self.worldY + 0.1, 1.3, "Enemy");
        if (hits) {
            for (var i = 0; i < hits.length; i++) hits[i].send("hurt", 1);
            scene.shake(0.25);
        }
        var fx = scene.spawn("Slash", self.worldX + facing * 1.1, self.worldY);
        if (fx) fx.rotation = facing > 0 ? 0 : 180;
        audio.beep();
    }
    wasB = input.bDown;
    updateHud();
}
function updateHud() {
    var hud = scene.find("HudText");
    if (!hud) return;
    var hearts = "";
    for (var i = 0; i < maxHp; i++) hearts += i < hp ? "♥" : "♡";
    hud.text = hearts + "    ◆ " + coins + "    ★ " + score + "    LEVEL " + storage.getNumber("ff_level", 1);
}
function hurt(n) {
    if (dead || inv > 0 || won) return;
    hp -= n; inv = 1.2;
    scene.shake(0.6);
    audio.beep();
    self.setVelocity(-facing * 6, 7);
    if (hp <= 0) {
        hp = 0; dead = true;
        scene.shake(1.2);
        self.burst(20);
    }
}
function onCollision(other) {
    if (other.tag == "Enemy") hurt(1);
}
function addCoin(n) {
    coins += 1; score += 10;
    storage.set("ff_score", score);
    storage.set("ff_coins", coins);
    updateHud();
}
function addScore(n) {
    score += n;
    storage.set("ff_score", score);
    updateHud();
}
function levelComplete() {
    if (won || dead) return;
    won = true;
    var lvl = storage.getNumber("ff_level", 1);
    score += 100 * lvl;
    storage.set("ff_score", score);
    audio.beep();
    var ov = scene.find("OverlayText");
    if (lvl < 3) {
        if (ov) ov.text = "LEVEL " + lvl + " COMPLETE!\nBonus +" + (100 * lvl) + "\nTap for next level";
    } else {
        var best = storage.getNumber("ff_best", 0);
        if (score > best) { best = score; storage.set("ff_best", best); }
        if (ov) ov.text = "FORTRESS CONQUERED!\nScore " + score + "    Best " + best + "\nTap to play again";
    }
}
""".trimIndent())
        p.writeAsset("Patrol.js", """
var hp = 3, dir = 1, x0 = 0, range = 4, speed = 2.4, flash = 0, dead = false;
function start() { x0 = self.worldX; dir = random() < 0.5 ? -1 : 1; flash = 0; dead = false; }
function update(dt) {
    if (dead) return;
    if (self.worldX < x0 - range) dir = 1;
    if (self.worldX > x0 + range) dir = -1;
    self.setVelocity(dir * speed, self.vy);
    if (flash > 0) {
        flash -= dt;
        var k = 1 + Math.max(0, flash) * 3;
        self.scaleX = 1.2 * k; self.scaleY = self.scaleX;
    } else { self.scaleX = 1.2; self.scaleY = 1.2; }
}
function hurt(d) {
    if (dead) return;
    hp -= d; flash = 0.12; self.burst(6);
    if (hp <= 0) {
        dead = true;
        self.burst(16);
        audio.beep();
        var h = scene.find("Hero");
        if (h) h.send("addScore", 25);
        if (random() < 0.4) scene.spawn("Coin", self.worldX, self.worldY);
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Chaser.js", """
var hp = 3, dir = 1, x0 = 0, range = 4, flash = 0, dead = false;
function start() { x0 = self.worldX; dir = random() < 0.5 ? -1 : 1; flash = 0; dead = false; }
function update(dt) {
    if (dead) return;
    var p = scene.find("Hero");
    var vx = dir * 1.6;
    if (p) {
        var dx = p.worldX - self.worldX;
        var dy = p.worldY - self.worldY;
        if (Math.abs(dx) < 11 && Math.abs(dy) < 5.5) {
            vx = sign(dx) * 5.2;
            if (self.grounded && Math.abs(dx) > 1.6 && random() < 0.04) self.setVelocity(vx, 10.5);
        } else {
            if (self.worldX < x0 - range) dir = 1;
            if (self.worldX > x0 + range) dir = -1;
            vx = dir * 1.6;
        }
    }
    self.setVelocity(vx, self.vy);
    if (flash > 0) {
        flash -= dt;
        var k = 1 + Math.max(0, flash) * 3;
        self.scaleX = 1.3 * k; self.scaleY = self.scaleX;
    } else { self.scaleX = 1.3; self.scaleY = 1.3; }
}
function hurt(d) {
    if (dead) return;
    hp -= d; flash = 0.12; self.burst(6);
    if (hp <= 0) {
        dead = true;
        self.burst(18);
        audio.beep();
        var h = scene.find("Hero");
        if (h) h.send("addScore", 40);
        if (random() < 0.4) scene.spawn("Coin", self.worldX, self.worldY);
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Flyer.js", """
var hp = 2, t = 0, flash = 0, dead = false;
function start() { t = random(0, 6); flash = 0; dead = false; }
function update(dt) {
    if (dead) return;
    t += dt;
    var vx = Math.cos(t * 1.4) * 2.2;
    var vy = Math.sin(t * 2.3) * 1.6;
    var p = scene.find("Hero");
    if (p) {
        var dx = p.worldX - self.worldX, dy = p.worldY - self.worldY;
        var len = Math.sqrt(dx * dx + dy * dy) || 1;
        if (len < 9) { vx = dx / len * 4.4; vy = dy / len * 4.4; }
    }
    self.setVelocity(vx, vy);
    if (flash > 0) {
        flash -= dt;
        var k = 1 + Math.max(0, flash) * 3;
        self.scaleX = 1.15 * k; self.scaleY = self.scaleX;
    } else { self.scaleX = 1.15; self.scaleY = 1.15; }
}
function hurt(d) {
    if (dead) return;
    hp -= d; flash = 0.12; self.burst(6);
    if (hp <= 0) {
        dead = true;
        self.burst(16);
        audio.beep();
        var h = scene.find("Hero");
        if (h) h.send("addScore", 30);
        if (random() < 0.35) scene.spawn("Coin", self.worldX, self.worldY);
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Companion.js", """
var cool = 0, t = 0;
function update(dt) {
    var p = scene.find("Hero");
    if (!p) return;
    t += dt; cool -= dt;
    var behind = p.vx >= 0 ? -1 : 1;
    var gx = p.worldX + behind * 2.1;
    var gy = p.worldY + 1.5;
    var k = Math.min(1, dt * 4.5);
    self.x = self.x + (gx - self.x) * k;
    self.y = self.y + (gy - self.y) * k;
    self.rotation = Math.sin(t * 6) * 14;
    if (cool <= 0) {
        var e = nearestEnemy(8);
        if (e) {
            cool = 0.9;
            var dx = e.worldX - self.worldX, dy = e.worldY - self.worldY;
            var len = Math.sqrt(dx * dx + dy * dy) || 1;
            var b = scene.spawn("Bolt", self.worldX, self.worldY);
            if (b) {
                b.setVelocity(dx / len * 15, dy / len * 15);
                b.rotation = angleDeg(dx, dy);
            }
            audio.beep();
        }
    }
}
function nearestEnemy(maxD) {
    var list = scene.findAll("Enemy");
    var best = null, bd = maxD;
    for (var i = 0; i < list.length; i++) {
        var e = list[i];
        if (!e || !e.active) continue;
        var d = dist(self.worldX, self.worldY, e.worldX, e.worldY);
        if (d < bd) { bd = d; best = e; }
    }
    return best;
}
""".trimIndent())
        p.writeAsset("Bolt.js", """
var life = 1.6;
function start() { life = 1.6; }
function update(dt) {
    life -= dt;
    self.rotation += 540 * dt;
    if (life <= 0) self.destroy();
}
function onTrigger(other) {
    if (other.tag == "Enemy") {
        other.send("hurt", 1);
        self.destroy();
    } else if (other.tag == "Wall") {
        self.destroy();
    }
}
""".trimIndent())
        p.writeAsset("Coin.js", """
var y0 = 0, x0 = 0;
function start() { y0 = self.worldY; x0 = self.worldX; }
function update(dt) {
    self.rotation += 220 * dt;
    self.y = y0 + Math.sin(time.time * 4 + x0) * 0.16;
}
function onTrigger(other) {
    if (other.tag != "Hero") return;
    other.send("addCoin", 1);
    self.burst(8);
    audio.beep();
    self.destroy();
}
""".trimIndent())
        p.writeAsset("Slash.js", """
var life = 0.2;
function start() { life = 0.2; }
function update(dt) {
    life -= dt;
    self.rotation += 500 * dt;
    self.scaleX = 1.6 * (0.6 + life * 2);
    self.scaleY = self.scaleX;
    if (life <= 0) self.destroy();
}
""".trimIndent())
        p.writeAsset("Goal.js", """
function onTrigger(other) {
    if (other.tag == "Hero") other.send("levelComplete");
}
""".trimIndent())
        p.writeAsset("Spike.js", """
function onTrigger(other) {
    if (other.tag == "Hero") other.send("hurt", 1);
}
""".trimIndent())
        p.writeAsset("Parallax.js", """
var f = 0.3, ox = 0;
function start() { ox = self.x; }
function update(dt) {
    self.x = scene.cameraX * f + ox * (1 - f);
}
""".trimIndent())

        for (idx in 1..3) fortressLevel(p, idx)
        p.startScene = "Main"
    }

    /** Builds one Shadow Fortress level (1 = Main, 2 = Level2, 3 = Level3). */
    private fun fortressLevel(p: Project, idx: Int) {
        val s = Scene(if (idx == 1) "Main" else "Level$idx")
        val halfW = when (idx) { 1 -> 22f; 2 -> 32f; else -> 18f }
        val cam = camera(s, 9f, 0xFF0C1024, follow = "Hero")
        cam.get<Camera2D>()!!.let {
            it.bounds = true
            it.boundMinX = -halfW; it.boundMinY = -11f
            it.boundMaxX = halfW; it.boundMaxY = 12f
            it.deadzone = 2.4f; it.smoothing = 8f
        }
        obj(s, "Ambient", 0f, 0f).add(Light2D().also { l ->
            l.kind = 1; l.color = 0xFF46548C.toInt(); l.intensity = 0.5f
        })
        // parallax background layers (factor applied via script params)
        obj(s, "Skyline", 0f, 6.5f, 170f, 9f).sprite(0xFF141C36).also { it.order = -20 }
            .script("Parallax.js", "f=0.1")
        obj(s, "Hills", 0f, 1f, 170f, 4.5f).sprite(0xFF1E2A52, 1).also { it.order = -15 }
            .script("Parallax.js", "f=0.28")

        fun ground(x: Float, w: Float, y: Float = -6f) {
            obj(s, "Wall", x, y, w, 2f).sprite(0xFF37474F).box().body(type = 2).also { it.tag = "Wall" }
        }
        fun plat(x: Float, y: Float, w: Float = 4f) {
            obj(s, "Wall", x, y, w, 0.8f).sprite(0xFF455A64).box().body(type = 2).also { it.tag = "Wall" }
        }
        fun spike(x: Float, w: Float = 2.4f) {
            obj(s, "Spike", x, -4.55f, w, 0.7f).sprite(0xFFFF6F00, 2)
                .circleCol(trigger = true).script("Spike.js")
        }
        fun coin(x: Float, y: Float) {
            obj(s, "Coin", x, y, 0.9f, 0.9f).sprite(0xFFFFD54F, 1)
                .circleCol(trigger = true).script("Coin.js")
        }
        fun torch(x: Float, y: Float) {
            val t = obj(s, "Torch", x, y, 0.9f, 1.4f).sprite(0xFFFF7043, 2)
            t.add(Light2D().also { l ->
                l.kind = 0; l.radius = 7f; l.intensity = 1.2f
                l.color = 0xFFFFB74D.toInt(); l.flicker = 0.5f
            })
            t.add(ParticleEmitter().also { e ->
                e.rate = 5f; e.lifetime = 0.9f; e.speed = 1.2f; e.spread = 40f; e.direction = 90f
                e.startSize = 0.18f; e.endSize = 0.02f
                e.startColor = 0xFFFFAB40.toInt(); e.endColor = 0x66FF3D00
                e.gravity = 1.5f; e.maxParticles = 25; e.additive = true; e.shape = 1
            })
        }
        fun enemy(kind: String, x: Float, y: Float, range: Float = 4f) {
            val e = when (kind) {
                "chaser" -> obj(s, "Chaser", x, y, 1.3f, 1.3f).sprite(0xFFEC407A, 1)
                    .circleCol().body(gravity = 1.2f, friction = 0.1f).script("Chaser.js", "range=$range")
                "flyer" -> obj(s, "Flyer", x, y, 1.15f, 1.15f).sprite(0xFF7E57C2, 1)
                    .circleCol().body(gravity = 0f, friction = 0f).script("Flyer.js")
                else -> obj(s, "Patrol", x, y, 1.2f, 1.2f).sprite(0xFFEF5350, 1)
                    .circleCol().body(gravity = 1.2f, friction = 0.1f).script("Patrol.js", "range=$range")
            }
            e.tag = "Enemy"
            e.add(ParticleEmitter().also { pe ->
                pe.rate = 0f; pe.maxParticles = 16; pe.startSize = 0.3f; pe.endSize = 0.04f
                pe.startColor = 0xFFFF5252.toInt(); pe.endColor = 0x00B71C1C
                pe.lifetime = 0.5f; pe.speed = 4f
            })
        }
        fun goal(x: Float, y: Float) {
            obj(s, "GoalPole", x - 0.9f, y - 0.4f, 0.18f, 3.6f).sprite(0xFFB0BEC5)
            obj(s, "Goal", x, y, 1.6f, 2.6f).sprite(0xFF66BB6A, 0)
                .circleCol(trigger = true).script("Goal.js")
        }

        // inactive templates used by spawns
        val slash = obj(s, "Slash", 0f, -100f, 1.6f, 1.6f).sprite(0xFFFFFFFF, 3).script("Slash.js")
        slash.active = false
        val bolt = obj(s, "Bolt", 0f, -102f, 0.6f, 0.6f).sprite(0xFF40C4FF, 1)
            .circleCol(trigger = true).script("Bolt.js")
        bolt.active = false

        val hero = obj(s, "Hero", -halfW + 4f, -4f, 1.25f, 1.25f).sprite(0xFF42A5F5, 1)
            .circleCol().body(gravity = 1.35f, friction = 0.05f).script("FortressHero.js")
        hero.tag = "Hero"
        obj(s, "Lantern", 0f, 0.4f, parent = hero).add(Light2D().also { l ->
            l.kind = 0; l.radius = 8.5f; l.intensity = 1.2f; l.color = 0xFFCFE8FF.toInt()
        })
        val wisp = obj(s, "Wisp", -halfW + 6.5f, -1.5f, 0.9f, 0.9f).sprite(0xFF80D8FF, 1)
            .script("Companion.js")
        wisp.add(ParticleEmitter().also { e ->
            e.rate = 4f; e.lifetime = 0.8f; e.speed = 0.7f; e.spread = 360f; e.direction = 0f
            e.startSize = 0.2f; e.endSize = 0.02f
            e.startColor = 0xFF80D8FF.toInt(); e.endColor = 0x0040C4FF
            e.gravity = 0f; e.maxParticles = 20; e.additive = true; e.shape = 1
            e.turbulence = 1.6f; e.spin = 120f
        })

        when (idx) {
            1 -> {
                ground(0f, 46f)
                plat(-14f, -2f, 6f); plat(-6f, 1f, 5f); plat(2f, -1.5f, 5f)
                plat(10f, 1.5f, 6f); plat(16f, -1f, 4f)
                spike(6.5f)
                coin(-14f, -0.4f); coin(-6f, 2.6f); coin(2f, 0.1f); coin(10f, 3.1f)
                coin(-2f, -4.4f); coin(14f, -4.4f)
                enemy("patrol", -10f, -4.4f, 4f)
                enemy("patrol", 5f, -4.4f, 3f)
                enemy("flyer", 8f, 3.5f)
                torch(-18f, -4.2f); torch(0f, -4.2f); torch(18f, -4.2f)
                goal(19.5f, -3.8f)
            }
            2 -> {
                ground(-20f, 24f); ground(0f, 10f); ground(20f, 24f)
                plat(-26f, -2f, 5f); plat(-16f, 0.5f, 5f); plat(-10f, 3f, 4f)
                plat(-2f, -1f, 4f); plat(3f, 2.5f, 4f)
                plat(12f, -1.5f, 5f); plat(20f, 1f, 5f); plat(27f, 3.5f, 5f)
                spike(-13f); spike(16f); spike(24f)
                coin(-26f, -0.4f); coin(-16f, 2.1f); coin(-10f, 4.6f)
                coin(-2f, 0.5f); coin(3f, 4.1f); coin(12f, 0.1f)
                coin(20f, 2.6f); coin(27f, 5.1f); coin(-6.5f, -4.4f); coin(6.5f, -4.4f)
                enemy("patrol", -24f, -4.4f, 3.5f)
                enemy("patrol", -12f, -4.4f, 3f)
                enemy("chaser", 2f, -4.4f, 4f)
                enemy("patrol", 14f, -4.4f, 3f)
                enemy("flyer", -4f, 4f); enemy("flyer", 18f, 4.5f)
                torch(-28f, -4.2f); torch(-1f, -4.2f); torch(11f, -4.2f); torch(26f, -4.2f)
                goal(30f, -3.8f)
            }
            else -> {
                ground(0f, 34f)
                plat(-12f, -1.5f, 5f); plat(-5f, 1.5f, 5f); plat(2f, 4.5f, 5f); plat(9f, 7f, 6f)
                plat(-13f, 6f, 4f); plat(14f, 1f, 4f)
                spike(-8f); spike(6f); spike(0f, 2f)
                coin(-12f, 0.1f); coin(-5f, 3.1f); coin(2f, 6.1f); coin(9f, 8.6f)
                coin(-13f, 7.6f); coin(14f, 2.6f); coin(-3f, -4.4f); coin(11f, -4.4f)
                enemy("patrol", -14f, -4.4f, 3f)
                enemy("patrol", 4f, -4.4f, 3f)
                enemy("chaser", -2f, -4.4f, 5f)
                enemy("chaser", 12f, -4.4f, 3f)
                enemy("flyer", -8f, 4.5f); enemy("flyer", 6f, 6f); enemy("flyer", 14f, 4f)
                torch(-16f, -4.2f); torch(-4f, -4.2f); torch(8f, -4.2f); torch(16f, -4.2f)
                goal(11f, 8.6f)
            }
        }

        obj(s, "HudText", -8f, 5.6f, parent = cam).text("", 0.8f).also { it.order = 100 }
        obj(s, "IntroText", 0f, 1.8f, parent = cam).text("", 1.25f, 0xFFFFD54F).also { it.order = 102 }
        obj(s, "OverlayText", 0f, 1.2f, parent = cam).text("", 1.45f, 0xFFFFD54F).also { it.order = 103 }
        p.saveScene(s)
    }
}
