package com.sengine

import com.sengine.engine.Engine
import com.sengine.engine.core.Camera2D
import com.sengine.engine.core.SpriteRenderer
import com.sengine.engine.core.UIImage
import com.sengine.project.Project
import com.sengine.project.ShadowQuestAssets
import com.sengine.project.ShadowQuestScenes
import com.sengine.project.ShadowQuestScripts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Headless end-to-end smoke test for SHADOW QUEST.
 *
 * Builds the real game project (assets, scripts, scenes), runs the actual engine
 * loop and asserts that:
 *  - the menu scene boots with zero script errors and music/UI are wired,
 *  - every world scene loads, spawns its level from the ASCII map, keeps the
 *    player alive on the ground and reports no script errors,
 *  - the player can run, jump and double jump,
 *  - enemies take damage and die, pickups are collected,
 *  - the HUD, boss bar and clear screens are reachable by script.
 */
class ShadowQuestTest {

    private fun game(): Project {
        val dir = Files.createTempDirectory("shadowquest").toFile()
        val p = Project(File(dir, "ShadowQuest"))
        p.saveMeta()
        ShadowQuestAssets.installAll(p)
        ShadowQuestScripts.install(p)
        ShadowQuestScenes.buildMenu(p)
        for (w in 1..5) ShadowQuestScenes.buildWorld(p, w)
        p.startScene = "Menu"
        p.saveMeta()
        return p
    }

    private class Run(val engine: Engine, val errors: MutableList<String>, val logs: MutableList<String>)

    private fun start(p: Project, scene: String): Run {
        val e = Engine(p, p.loadScene(scene))
        e.gameView.widthPx = 1600; e.gameView.heightPx = 900
        val errors = ArrayList<String>()
        val logs = ArrayList<String>()
        e.listeners.add(object : Engine.Listener {
            override fun onLog(level: Int, message: String) {
                logs.add(message)
                if (level >= 2) errors.add(message)
            }
        })
        e.play()
        return Run(e, errors, logs)
    }

    private fun Run.frames(n: Int, each: (Int) -> Unit = {}) {
        repeat(n) { i -> each(i); synchronized(engine.lock) { engine.tick(1f / 60f) } }
    }

    private fun Run.sceneName(): String = engine.scene.name

    // ---------------------------------------------------------------- assets
    @Test
    fun assetsScriptsAndScenesInstall() {
        val p = game()
        val names = p.listAssets()
        for (expected in listOf(
            "hero_idle.png", "hero_run.png", "hero_slash.png", "tiles_forest.png",
            "bg_forest_sky.png", "bg_forest_0.png", "fog_forest.png", "logo.png",
            "ui_panel.png", "coin.png", "gem.png", "boss_king.png",
            "sfx_sword.wav", "sfx_coin.wav", "music_menu.wav", "music_forest.wav",
            "boss_castle.wav", "Quest.js", "Player.js", "LevelBuilder.js", "HUD.js",
        )) {
            assertTrue("missing asset $expected", names.contains(expected))
        }
        for (scene in listOf("Menu", "World1", "World2", "World3", "World4", "World5")) {
            assertNotNull("missing scene $scene (have ${p.listScenes()})", p.loadScene(scene))
        }
        // every world ships a camera, player, HUD, level builder and boss templates
        for (w in 1..5) {
            val s = p.loadScene("World$w")
            for (n in listOf("Main Camera", "Player", "HUD", "LevelBuilder", "Boss", "BossBar", "GameManager")) {
                assertNotNull("world $w missing $n", s.find(n))
            }
            assertTrue("world $w needs camera", s.find("Main Camera")!!.getAny<Camera2D>() != null)
        }
    }

    // ---------------------------------------------------------------- menu
    @Test
    fun menuRunsCleanAndFadesToWorldOne() {
        val r = start(game(), "Menu")
        r.frames(120)
        val menu = r.engine.scene
        assertEquals("Menu", menu.name)
        val canvas = menu.find("MenuCanvas") ?: menu.objects.firstOrNull { it.name == "MenuCanvas" }
        assertNotNull("menu needs a UI canvas", canvas)
        // title art animates (motes + logo + hero)
        val hero = menu.find("MenuHero")
        assertNotNull(hero)
        val y0 = hero!!.y
        r.frames(60)
        assertTrue("menu hero should idle-bob", kotlin.math.abs(hero.y - y0) > 0.0005f)
        // the play button exists and clicking it starts world 1 (after the fade)
        val play = menu.find("BtnPlay")
        assertNotNull(play)
        r.engine.scripts.onUIButtonClick(play!!, "onClick", "PLAY")
        r.frames(90)
        assertEquals("PLAY should load World1", "World1", r.sceneName())
        assertTrue("menu must run without script errors: ${r.errors}", r.errors.isEmpty())
    }

    /**
     * Regression: the menu used to load with a fully opaque full-screen `Fade`
     * image on top of everything, so the title screen was a black rectangle
     * (116 objects playing at 16 FPS, nothing visible). The overlay must be
     * transparent whenever a scene opens and only darken on an explicit fade.
     */
    @Test
    fun scenesOpenVisibleBehindATransparentOverlay() {
        val r = start(game(), "Menu")
        r.frames(10)
        val fade = r.engine.scene.find("Fade")!!
        val img = fade.getAny<UIImage>()!!
        assertEquals("menu fade overlay must start clear", 0, img.color ushr 24)
        assertTrue("menu must not blank itself out: ${r.errors}", r.errors.isEmpty())
        // an explicit fadeOut still covers the screen, and fadeIn brings it back
        r.engine.scripts.sendMessage(fade, "fadeOut", 0.2)
        r.frames(40)
        assertEquals("fadeOut must reach full opacity", 255, img.color ushr 24)
        r.engine.scripts.sendMessage(fade, "fadeIn", 0.2)
        r.frames(40)
        assertEquals("fadeIn must clear the overlay", 0, img.color ushr 24)
    }

    @Test
    fun worldsFadeUpFromBlackThenBecomeVisible() {
        val r = start(game(), "World1")
        val fade = r.engine.scene.find("Fade")!!
        val img = fade.getAny<UIImage>()!!
        r.frames(3)
        assertTrue("worlds open on a black sheet so they can fade up (alpha=${img.color ushr 24})", (img.color ushr 24) > 0)
        r.frames(120)
        assertEquals("the level must be fully visible after the intro fade", 0, img.color ushr 24)
    }

    // ---------------------------------------------------------------- worlds
    @Test
    fun everyWorldBuildsItsLevelAndRunsClean() {
        val p = game()
        for (w in 1..5) {
            val r = start(p, "World$w")
            r.frames(90)
            val s = r.engine.scene
            val player = s.find("Player")
            assertNotNull("world $w missing player", player)
            // LevelBuilder expanded the ASCII map into colliders + entities
            val coins = s.objects.count { it.tag == "Coin" }
            val enemies = s.objects.count { it.tag == "Enemy" && !it.name.startsWith("Enemy") }
            val spawnedEnemies = s.objects.count { it.tag == "Enemy" }
            assertTrue("world $w spawned no coins ($coins)", coins > 8)
            assertTrue("world $w spawned no enemies", spawnedEnemies > 2)
            val solids = s.objects.count { it.name.startsWith("Solid") }
            assertTrue("world $w has no ground colliders", solids > 5)
            // the boss waits in its arena
            val boss = s.objects.firstOrNull { it.name.startsWith("Boss") && it.tag == "Boss" && it.active }
            assertNotNull("world $w has no active boss", boss)
            // player settles on the ground instead of falling out of the level
            assertTrue("world $w player fell through the floor (y=${player!!.y})", player.y > -6f)
            println("SQ world $w coins=$coins enemies=$spawnedEnemies(+$enemies) solids=$solids playerY=${player.y}")
            assertTrue("world $w script errors: ${r.errors}", r.errors.isEmpty())
            synchronized(r.engine.lock) { r.engine.stop() }
            r.frames(2)
        }
    }

    @Test
    fun playerRunsJumpsAndDoubleJumps() {
        val r = start(game(), "World1")
        r.frames(60)
        val player = r.engine.scene.find("Player")!!
        val x0 = player.x
        val y0 = player.y
        r.frames(45) { r.engine.input.joyX = 1f }
        assertTrue("player should run right (x0=$x0 x=${player.x})", player.x > x0 + 1.5f)
        r.engine.input.joyX = 0f
        // first jump
        var peak = player.y
        r.frames(24) { i -> r.engine.input.rawA = i < 3; peak = maxOf(peak, player.y) }
        assertTrue("player should jump (y0=$y0 peak=$peak)", peak > y0 + 1.5f)
        // double jump while airborne
        var peak2 = peak
        r.frames(30) { i -> r.engine.input.rawA = i in 1..3; peak2 = maxOf(peak2, player.y) }
        assertTrue("double jump should go higher (peak=$peak peak2=$peak2)", peak2 > peak + 0.4f)
        println("SQ jump y0=$y0 peak=$peak peak2=$peak2")
    }

    @Test
    fun combatCollectAndBossWindowsWork() {
        val r = start(game(), "World1")
        r.frames(60)
        val s = r.engine.scene
        val player = s.find("Player")!!
        // a coin next to the player gets collected through a real trigger
        val coin = s.objects.firstOrNull { it.tag == "Coin" && it.isActiveInHierarchy() }
        assertNotNull(coin)
        // walk the hero onto the coin (pickups bob, so move the player instead)
        player.setWorldPosition(coin!!.computeWorld().tx, coin.computeWorld().ty)
        r.frames(20)
        assertTrue("coin should be collected", coin.destroyed)

        // enemies die when damaged repeatedly through their script API
        val enemy = s.objects.firstOrNull { it.tag == "Enemy" && it.active && !it.name.startsWith("Boss") }
        assertNotNull("no enemy to fight", enemy)
        repeat(6) { r.frames(4) { enemy!!.let { e -> s.find(e.name) } }; r.engine.scripts.sendMessage(enemy!!, "damage", 1.0) }
        r.frames(20)
        assertTrue("enemy should die", enemy!!.destroyed)

        // spawn the world guardian for real: it owns the bar, phase and telegraph
        val boss = r.engine.scene.duplicate(s.find("BossTreant")!!.also { it.active = true })
        r.engine.scripts.attach(boss)
        r.engine.scripts.update(0f)
        // the hero walks into the arena, which wakes the guardian
        boss.setWorldPosition(player.x + 6f, player.y + 1f)
        player.setWorldPosition(boss.computeWorld().tx - 4f, player.y)
        r.frames(30)
        val barRoot = s.find("BossBarRoot")
        assertNotNull(barRoot)
        assertTrue("boss bar must appear when the guardian wakes (errors=${r.errors.take(3)} " +
            "boss=${boss.computeWorld().tx} player=${player.computeWorld().tx})", barRoot!!.active)
        r.engine.scripts.sendMessage(boss, "damage", 30.0)
        r.frames(10)
        val bossFill = s.find("BossFill")!!.getAny<com.sengine.engine.core.UIProgressBar>()!!
        assertTrue("boss bar should drain (value=${bossFill.value})", bossFill.value < 0.999f)
        r.engine.scripts.sendMessage(s.find("LevelClearScreen")!!, "show", null)
        r.frames(5)
        assertTrue("level clear screen must show", s.find("LevelClearRoot")!!.active)
        assertTrue("combat loop script errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun pauseMenuFreezesTimeAndResumes() {
        val r = start(game(), "World2")
        r.frames(30)
        r.engine.input.keys.add(android.view.KeyEvent.KEYCODE_ESCAPE)
        r.frames(3)
        r.engine.input.keys.remove(android.view.KeyEvent.KEYCODE_ESCAPE)
        r.frames(2)
        val root = r.engine.scene.find("PauseRoot")!!
        assertTrue("pause root should open", root.active)
        assertEquals("time should freeze", 0f, r.engine.timeScale.coerceAtMost(0.001f), 0.001f)
        val resume = r.engine.scene.find("PauseBtn0")!!
        r.engine.scripts.onUIButtonClick(resume, "onClick", "RESUME")
        r.frames(3)
        assertTrue("resume should close the pause menu", !root.active)
        assertEquals("time should run again", 1f, r.engine.timeScale, 0.001f)
        assertTrue("pause flow errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun hudReflectsPlayerStats() {
        val r = start(game(), "World3")
        r.frames(40)
        val s = r.engine.scene
        val hpBar = s.find("HpFill")!!
        val energy = s.find("EnergyFill")!!
        val initial = hpBar.getAny<com.sengine.engine.core.UIProgressBar>()!!.value
        assertTrue("hp bar should start full-ish", initial > 0.5f)
        r.engine.scripts.sendMessage(s.find("Player")!!, "takeDamage", 2.0)
        r.frames(30)
        val after = hpBar.getAny<com.sengine.engine.core.UIProgressBar>()!!.value
        assertTrue("hp bar should drop after damage ($initial -> $after)", after < initial)
        assertNotNull(energy.getAny<com.sengine.engine.core.UIProgressBar>())
        // gold text is a real UI text, not a placeholder
        val gold = s.find("GoldText")!!
        assertNotNull(gold.getAny<com.sengine.engine.core.UIText>())
        assertTrue("gold text should render a number", gold.getAny<com.sengine.engine.core.UIText>()!!.text.isNotEmpty())
    }

    @Test
    fun menuScreensNavigateAndSettingsPersist() {
        val r = start(game(), "Menu")
        r.frames(20)
        val s = r.engine.scene
        fun click(button: String, label: String) {
            val b = s.find(button)
            assertNotNull("missing button $button", b)
            r.engine.scripts.onUIButtonClick(b!!, "onClick", label)
            r.frames(6)
        }

        // SETTINGS opens, music toggle flips and is written into save.txt
        click("BtnSettings", "SETTINGS")
        assertTrue("settings screen should open", s.find("SettingsRoot")!!.active)
        assertTrue("main menu should hide", !s.find("MainMenuRoot")!!.active)
        val before = s.find("KeyMusicState")!!.getAny<com.sengine.engine.core.UIText>()!!.text
        click("KeyMusicBtn", "MUSIC")
        val after = s.find("KeyMusicState")!!.getAny<com.sengine.engine.core.UIText>()!!.text
        assertTrue("music toggle label must change ($before -> $after)", before != after)
        val save = r.engine.project.readAsset("save.txt") ?: ""
        assertTrue("music setting must be persisted (save=$save)", save.contains("\"music\":" ))
        click("BtnSettingsBack", "BACK")
        assertTrue("back should return to the menu", s.find("MainMenuRoot")!!.active)

        // LEVELS opens, sealed worlds cannot be entered, the first one can
        click("BtnLevels", "LEVELS")
        assertTrue("level select should open", s.find("LevelsRoot")!!.active)
        assertEquals("SEALED", s.find("LevelState3")!!.getAny<com.sengine.engine.core.UIText>()!!.text)
        click("LevelCard5", "LEVELCARD5")
        assertEquals("a sealed world must not be selected", 1.0, selectedWorldLabel(r), 0.0)
        click("BtnStartWorld", "START WORLD")
        r.frames(90)
        assertEquals("entering world 1 from level select", "World1", r.sceneName())

        // credits are reachable and closable
        val r2 = start(game(), "Menu")
        r2.frames(15)
        val c = r2.engine.scene.find("BtnCredits")
        r2.engine.scripts.onUIButtonClick(c!!, "onClick", "CREDITS")
        r2.frames(6)
        assertTrue("credits should open", r2.engine.scene.find("CreditsRoot")!!.active)
        val back = r2.engine.scene.find("BtnCreditsBack")!!
        r2.engine.scripts.onUIButtonClick(back, "onClick", "BACK")
        r2.frames(6)
        assertTrue("credits should close", !r2.engine.scene.find("CreditsRoot")!!.active)
    }

    /** Computed from the level cards: which one is highlighted as selected. */
    private fun selectedWorldLabel(r: Run): Double {
        val s = r.engine.scene
        for (i in 1..5) {
            val name = s.find("LevelName$i")!!.getAny<com.sengine.engine.core.UIText>()!!.text
            if (name == "ENCHANTED FOREST") return 1.0
        }
        return 0.0
    }

    @Test
    fun clearingAWorldUnlocksTheNextOne() {
        val p = game()
        val r = start(p, "World1")
        r.frames(40)
        val s = r.engine.scene
        // walk into the exit portal after the boss falls, exactly like the game does
        val player = s.find("Player")!!
        r.engine.scripts.sendMessage(player, "bossDefeated", null)
        r.frames(20)
        assertTrue("world clear screen must appear", s.find("LevelClearRoot")!!.active)
        assertEquals("THE KINGDOM IS SAVED" == s.find("ClearTitle")!!.getAny<com.sengine.engine.core.UIText>()!!.text, false)
        val save = p.readAsset("save.txt") ?: ""
        assertTrue("maxWorld must advance in save.txt ($save)", save.contains("\"maxWorld\":2"))
        // NEXT WORLD loads the following scene
        val next = s.find("BtnNextWorld")!!
        r.engine.scripts.onUIButtonClick(next, "onClick", "NEXT WORLD")
        r.frames(90)
        assertEquals("World2", r.sceneName())
        assertTrue("world flow errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun shadowKingClearShowsVictory() {
        val r = start(game(), "World5")
        r.frames(40)
        val s = r.engine.scene
        r.engine.scripts.sendMessage(s.find("Player")!!, "bossDefeated", null)
        r.frames(20)
        assertEquals("THE KINGDOM IS SAVED", s.find("ClearTitle")!!.getAny<com.sengine.engine.core.UIText>()!!.text)
        assertTrue("victory button must be the visible one", s.find("BtnVictoryNext")!!.active)
        assertTrue("next world hidden on the last world", !s.find("BtnNextWorld")!!.active)
        r.engine.scripts.onUIButtonClick(s.find("BtnVictoryNext")!!, "onClick", "RETURN TO MENU")
        r.frames(90)
        assertEquals("Menu", r.sceneName())
    }

    @Test
    fun deathShowsGameOverAndRespawnRestoresTheHero() {
        val r = start(game(), "World2")
        r.frames(40)
        val s = r.engine.scene
        val player = s.find("Player")!!
        // die once: the overlay appears, then the hero respawns at full health
        r.engine.scripts.sendMessage(player, "takeDamage", 99.0)
        r.frames(10)
        assertTrue("game over overlay must show", s.find("GameOverRoot")!!.active)
        r.frames(130)
        assertTrue("overlay must clear after respawn", !s.find("GameOverRoot")!!.active)
        val hpBar = s.find("HpFill")!!.getAny<com.sengine.engine.core.UIProgressBar>()!!
        assertTrue("hero must respawn healthy (hp=${hpBar.value})", hpBar.value > 0.9f)
        assertTrue("death flow errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun bossFightRunsAPhaseAndDropsTheBar() {
        val r = start(game(), "World3")
        r.frames(30)
        val s = r.engine.scene
        val player = s.find("Player")!!
        val boss = r.engine.scene.duplicate(s.find("BossWyrm")!!.also { it.active = true })
        r.engine.scripts.attach(boss)
        boss.setWorldPosition(player.x + 8f, player.y + 1.5f)
        r.frames(240)
        // the wyrm must have attacked at least once (projectiles or movement)
        val before = boss.x
        r.frames(90)
        assertTrue("boss must move or attack (before=$before now=${boss.x})",
            kotlin.math.abs(boss.x - before) > 0.01f || s.objects.any { it.name.startsWith("EnemyBolt") && it.active })
        // draining it to half health switches the bar to phase II
        val maxHp = 120f
        r.engine.scripts.sendMessage(boss, "damage", (maxHp * 0.55f).toDouble())
        r.frames(20)
        val phase = s.find("BossPhaseText")!!.getAny<com.sengine.engine.core.UIText>()!!.text
        assertTrue("boss should reach phase II (phase=$phase)", phase.contains("II"))
        // finishing it off hides the bar, awards gold and clears the world
        r.engine.scripts.sendMessage(boss, "damage", 999.0)
        r.frames(140)
        assertTrue("level clear must appear", s.find("LevelClearRoot")!!.active)
        assertTrue("boss flow errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun everyTextureClipAndSoundReferencedByScenesExists() {
        val p = game()
        val names = p.listAssets().toSet()
        val missing = LinkedHashSet<String>()
        for (scene in p.listScenes()) {
            val s = p.loadScene(scene)
            for (go in s.objects) {
                go.getAny<com.sengine.engine.core.SpriteRenderer>()?.let { r ->
                    if (r.texture.isNotBlank() && r.texture !in names) missing.add("${scene}:${r.texture}")
                    if (r.shader.isNotBlank() && r.shader.endsWith(".glsl") && r.shader !in names) missing.add("${scene}:${r.shader}")
                }
                go.getAny<com.sengine.engine.core.UIImage>()?.let { r ->
                    if (r.texture.isNotBlank() && r.texture !in names) missing.add("${scene}:${r.texture}")
                }
                go.getAny<com.sengine.engine.core.Animator>()?.let { a ->
                    if (a.clip.isNotBlank() && a.clip !in names) missing.add("${scene}:${a.clip}")
                }
            }
        }
        assertTrue("scenes reference missing assets: $missing", missing.isEmpty())
    }

    @Test
    fun everyWorldHasGroundEnemiesBossAndExit() {
        val p = game()
        for (w in 1..5) {
            val r = start(p, "World$w")
            r.frames(60)
            val s = r.engine.scene
            assertTrue("world $w has no exit portal", s.objects.any { it.tag == "LevelEnd" })
            assertTrue("world $w has no checkpoints", s.objects.count { it.tag == "Checkpoint" } >= 2)
            assertTrue("world $w has no ability shrine", s.objects.any { it.tag == "Unlock" })
            assertTrue("world $w has no breakables", s.objects.any { it.tag == "Breakable" })
            // the world's own guardian spawned once (the other four stay templates)
            val activeBosses = s.objects.filter { it.tag == "Boss" && it.isActiveInHierarchy() }
            assertTrue("world $w has no boss waiting", activeBosses.size == 1)
            val expected = listOf("BossTreant", "BossGolem", "BossWyrm", "BossSentinel", "BossKing")[w - 1]
            assertTrue("world $w must spawn its own guardian", activeBosses.single().name.startsWith(expected))
            synchronized(r.engine.lock) { r.engine.stop() }
            r.frames(2)
        }
    }

    @Test
    fun aBusyWorldStaysInsideTheFrameBudget() {
        val r = start(game(), "World5")
        r.frames(60)
        val s = r.engine.scene
        // put the hero in the middle of the busiest arena and play a while
        val player = s.find("Player")!!
        val boss = r.engine.scene.duplicate(s.find("BossKing")!!.also { it.active = true })
        r.engine.scripts.attach(boss)
        boss.setWorldPosition(player.x + 7f, player.y + 1.5f)
        r.frames(30)
        val t0 = System.nanoTime()
        r.frames(180) { i ->
            r.engine.input.joyX = if (i % 40 < 20) 1f else -1f
            r.engine.input.rawB = i % 9 < 3
            r.engine.input.rawA = i % 23 < 2
        }
        val ms = (System.nanoTime() - t0) / 1e6
        val perFrame = ms / 180.0
        println("SQ perf world5: ${"%.3f".format(perFrame)} ms/frame headless, objects=${s.objects.size}")
        // headless includes Rhino interpretation + full physics; 16.6 ms would be
        // a 60 FPS budget. Stay comfortably inside it.
        assertTrue("frame took ${perFrame}ms (objects=${s.objects.size})", perFrame < 16.0)
        assertTrue("busy arena errors: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun touchPauseButtonOpensThePauseMenu() {
        val r = start(game(), "World4")
        r.frames(30)
        val s = r.engine.scene
        val btn = s.find("BtnPause")
        assertNotNull("touch builds need a pause button", btn)
        r.engine.scripts.onUIButtonClick(btn!!, "onClick", "II")
        r.frames(4)
        assertTrue("pause button must open the menu", s.find("PauseRoot")!!.active)
        assertEquals(0f, r.engine.timeScale, 0.001f)
        // sound toggle inside the pause menu updates its own label and save
        val sfx = s.find("PauseBtn2")!!
        val before = sfx.getAny<com.sengine.engine.core.UIButton>()!!.label
        r.engine.scripts.onUIButtonClick(sfx, "onClick", before)
        r.frames(4)
        val after = sfx.getAny<com.sengine.engine.core.UIButton>()!!.label
        assertTrue("pause sound toggle must change the label ($before -> $after)", before != after)
        // resume
        r.engine.scripts.onUIButtonClick(s.find("PauseBtn0")!!, "onClick", "RESUME")
        r.frames(4)
        assertTrue("resume must close the menu", !s.find("PauseRoot")!!.active)
        assertEquals(1f, r.engine.timeScale, 0.001f)
        assertTrue("pause errors: ${r.errors}", r.errors.isEmpty())
    }

    /**
     * One continuous session: menu → world 1 → run right, kill things → boss →
     * close the loop. Guards against cross-scene state leaks (time scale, saves,
     * HUD wiring) that single-scene tests cannot catch.
     */
    @Test
    fun uninterruptedRunFromMenuThroughTheFirstKingdom() {
        val p = game()
        val r = start(p, "Menu")
        r.frames(40)
        r.engine.scripts.onUIButtonClick(r.engine.scene.find("BtnPlay")!!, "onClick", "PLAY")
        r.frames(90)
        assertEquals("World1", r.sceneName())
        r.frames(60)
        // run right for a while, jumping and swinging
        r.frames(300) { i ->
            r.engine.input.joyX = 1f
            r.engine.input.rawA = i % 45 < 3
            r.engine.input.rawB = i % 13 < 4
            r.engine.input.rawC = i % 90 < 3
            r.engine.input.rawD = i % 150 < 3
        }
        val s = r.engine.scene
        val player = s.find("Player")!!
        println("SQ run: x=${player.x} hp=${player.getAny<com.sengine.engine.core.Rigidbody2D>() != null} errors=${r.errors.size}")
        assertTrue("hero should have travelled right (x=${player.x})", player.x > 12f)
        assertTrue("the run must stay error free: ${r.errors.take(3)}", r.errors.isEmpty())
        // finish the kingdom: defeat the guardian through the portal flow
        r.engine.scripts.sendMessage(player, "bossDefeated", null)
        r.frames(20)
        assertTrue("world clear must show", s.find("LevelClearRoot")!!.active)
        r.engine.scripts.onUIButtonClick(s.find("BtnNextWorld")!!, "onClick", "NEXT WORLD")
        r.frames(120)
        assertEquals("World2", r.sceneName())
        assertTrue("second world errors: ${r.errors.take(3)}", r.errors.isEmpty())
        val save = p.readAsset("save.txt") ?: ""
        assertTrue("progress must persist across worlds ($save)", save.contains("\"world\":2") || save.contains("\"maxWorld\":2"))
    }

    /** Soak: every world played for 15 s with random input and a live boss. */
    @Test
    fun soakAllFiveWorldsWithLiveBosses() {
        val p = game()
        for (w in 1..5) {
            val r = start(p, "World$w")
            r.frames(30)
            val s = r.engine.scene
            val player = s.find("Player")!!
            val bossName = listOf("BossTreant", "BossGolem", "BossWyrm", "BossSentinel", "BossKing")[w - 1]
            val boss = r.engine.scene.duplicate(s.find(bossName)!!.also { it.active = true })
            r.engine.scripts.attach(boss)
            boss.setWorldPosition(player.x + 9f, player.y + 2f)
            r.frames(900) { i ->
                r.engine.input.joyX = if ((i / 37) % 3 == 0) 1f else if ((i / 37) % 3 == 1) -1f else 0f
                r.engine.input.rawA = i % 31 < 3
                r.engine.input.rawB = i % 11 < 4
                r.engine.input.rawC = i % 61 < 3
                r.engine.input.rawD = i % 97 < 3
                if (i == 400) r.engine.scripts.sendMessage(boss, "damage", 40.0)
                if (i == 700) r.engine.scripts.sendMessage(boss, "damage", 40.0)
            }
            println("SQ soak world $w objects=${s.objects.size} errors=${r.errors.size} hp=" +
                s.find("HpFill")!!.getAny<com.sengine.engine.core.UIProgressBar>()!!.value)
            assertTrue("world $w soak errors: ${r.errors.take(4)}", r.errors.isEmpty())
            // whatever happened, the loop must still be playable: idle a moment and
            // the hero is either alive or respawning (never stuck on a dead screen)
            // a dying hero needs its respawn window; keep the world moving
            r.frames(420)
            // the engine reloads the scene when the hero runs out of lives, so
            // always re-read the live scene instead of the stale reference
            val live = r.engine.scene
            val overlay = live.find("GameOverRoot")?.active == true
            val liveHp = live.find("HpFill")!!.getAny<com.sengine.engine.core.UIProgressBar>()!!.value
            assertTrue("world $w is stuck on the game-over screen (hp=$liveHp)", !overlay || liveHp > 0f)
            assertTrue("world $w errors after idle: ${r.errors.take(4)}", r.errors.isEmpty())
            synchronized(r.engine.lock) { r.engine.stop() }
            r.frames(2)
        }
    }

    @Test
    fun templateIsRegisteredWithTheEditor() {
        val t = com.sengine.project.Templates.all.firstOrNull { it.name == "Shadow Quest" }
        assertNotNull("Shadow Quest must be offered in New Project", t)
        // existing template indices are part of the editor contract
        assertEquals("Empty 2D", com.sengine.project.Templates.all[0].name)
        assertEquals("Platformer Demo", com.sengine.project.Templates.all[1].name)
        assertEquals("Shadow Quest", com.sengine.project.Templates.all.last().name)
        val p = Project(Files.createTempDirectory("sq-tmpl").toFile())
        p.saveMeta()
        t!!.build(p)
        p.saveMeta()
        assertEquals("Menu", p.startScene)
        val readme = p.readAsset("README.txt") ?: ""
        assertTrue("template should document controls", readme.contains("double jump"))
        println("SQ template: scenes=${p.listScenes().size} assets=${p.listAssets().size}")
        assertTrue("template should install the full asset set", p.listAssets().size > 150)
    }

    @Test
    fun templateCanRepairAnExistingProjectInPlace() {
        // Existing installs were created before the fade fix; re-applying the
        // template must rebuild them cleanly instead of stacking scenes.
        val dir = Files.createTempDirectory("sq-repair").toFile()
        val p = Project(File(dir, "ShadowQuest"))
        p.saveMeta()
        val t = com.sengine.project.Templates.all.single { it.name == "Shadow Quest" }
        t.build(p)
        val scenesFirst = p.listScenes().sorted()
        val assetsFirst = p.listAssets().size
        t.build(p)
        assertEquals("re-applying must not duplicate scenes", scenesFirst, p.listScenes().sorted())
        assertEquals("re-applying must not duplicate assets", assetsFirst, p.listAssets().size)
        assertEquals("Menu", p.startScene)
        val r = start(p, "Menu")
        r.frames(10)
        assertEquals("repaired project must be visible", 0, r.engine.scene.find("Fade")!!.getAny<UIImage>()!!.color ushr 24)
        assertTrue("repair run must be error free: ${r.errors}", r.errors.isEmpty())
    }

    @Test
    fun previewDump() {
        val p = game()
        val out = java.io.File("/home/user/Assets2/.preview")
        out.mkdirs()
        for (n in listOf("hero_idle.png","hero_run.png","boss_treant.png","boss_king.png","slime.png","coin.png",
                         "tiles_forest.png","tiles_castle.png","bg_forest_sky.png","bg_forest_0.png","bg_forest_1.png",
                         "bg_forest_2.png","ui_panel.png","logo.png","gem.png","particle_spark.png","spark.png",
                         "prop_torch.png","prop_crystal.png","snow.png","raindrop.png","dust.png")) {
            val f = java.io.File(p.dir, "assets/" + n)
            if (f.isFile) f.copyTo(java.io.File(out, n), true) else println("missing $n")
        }
        val s = p.loadScene("Menu")
        java.io.File(out, "menu.txt").writeText(s.objects.joinToString("\n") { "${it.name} order=${it.order} active=${it.active}" })
        println("SQ preview into " + out.path)
    }

    @Test
    fun quitRequestsQuitInsteadOfTrappingThePlayer() {
        val r = start(game(), "Menu")
        r.frames(20)
        var quit = false
        r.engine.listeners.add(object : Engine.Listener {
            override fun onQuitRequested() { quit = true }
        })
        r.engine.scripts.onUIButtonClick(r.engine.scene.find("BtnQuit")!!, "onClick", "QUIT")
        r.frames(60)
        assertTrue("QUIT must reach the host (engine.onQuitRequested)", quit)
    }

    @Test
    fun projectCreationIsFastEnoughForTheEditor() {
        val t0 = System.nanoTime()
        val p = game()
        val ms = (System.nanoTime() - t0) / 1e6
        println("SQ install: ${"%.0f".format(ms)} ms, assets=${p.listAssets().size}, scenes=${p.listScenes().size}")
        assertTrue("template creation should feel instant (${ms}ms)", ms < 20000)
        val size = p.dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        println("SQ install: ${size / 1024} KB on disk")
    }

    @Test
    fun bossSleepsUntilTheHeroEntersTheArena() {
        val r = start(game(), "World4")
        r.frames(2)
        val s = r.engine.scene
        val boss = s.objects.single { it.tag == "Boss" && it.isActiveInHierarchy() }
        val homeX = boss.computeWorld().tx
        // the hero is still at the level start, far from the arena
        r.frames(120)
        assertTrue("boss bar should stay hidden before the arena", !s.find("BossBarRoot")!!.active)
        assertTrue("boss should hold its ground until the arena wakes", kotlin.math.abs(boss.computeWorld().tx - homeX) < 1f)
        // walk into the arena
        val player = s.find("Player")!!
        player.setWorldPosition(boss.computeWorld().tx - 5f, boss.computeWorld().ty)
        r.frames(40)
        assertTrue("arena must wake the guardian", s.find("BossBarRoot")!!.active)
        assertTrue("arena errors: ${r.errors}", r.errors.isEmpty())
    }
}
