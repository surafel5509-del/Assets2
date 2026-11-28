package com.sengine

import com.sengine.engine.Engine
import com.sengine.engine.core.Camera2D
import com.sengine.engine.core.ComponentRegistry
import com.sengine.engine.core.Light2D
import com.sengine.engine.core.ParticleEmitter
import com.sengine.engine.core.Scene
import com.sengine.engine.core.TextRenderer
import com.sengine.engine.core.Tilemap
import com.sengine.project.AssetZipImporter
import com.sengine.project.Project
import com.sengine.project.Templates
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

/**
 * v3.3.0 acceptance: light system, camera rig, particle upgrades, tile system,
 * ZIP asset import, storage/camera/tile script APIs and the three
 * professional game templates (headless simulations included).
 */
class ProfessionalGamesTest {

    private fun project(templateName: String? = null): Project {
        val dir = Files.createTempDirectory("sengine-pro").toFile()
        val p = Project(File(dir, "Test"))
        p.saveMeta()
        if (templateName != null) Templates.all.first { it.name == templateName }.build(p)
        p.saveMeta()
        return p
    }

    private class Run(val engine: Engine, val errors: MutableList<String>)

    private fun start(p: Project, scene: String = "Main"): Run {
        val e = Engine(p, p.loadScene(scene))
        e.gameView.widthPx = 1600; e.gameView.heightPx = 900
        val errors = ArrayList<String>()
        e.listeners.add(object : Engine.Listener {
            override fun onLog(level: Int, message: String) {
                if (level >= 2) { errors.add(message); println("PRO log[2]: $message") }
            }
        })
        e.play()
        return Run(e, errors)
    }

    private fun Run.frames(n: Int, each: (Int) -> Unit = {}) {
        repeat(n) { i -> each(i); synchronized(engine.lock) { engine.tick(1f / 60f) } }
    }

    private fun Run.text(name: String): String =
        engine.scene.find(name)?.getAny<TextRenderer>()?.text ?: ""

    private fun Run.tap() {
        engine.input.tapPending = true
        frames(2)
    }

    // ---------------------------------------------------------------- registry / components

    @Test
    fun professionalTemplatesAreAppendedWithoutShiftingOldIndices() {
        val names = Templates.all.map { it.name }
        // ProjectsActivity uses indices 1 and 2 — they must not move.
        assertEquals("Empty 2D", names[0])
        assertEquals("Platformer Demo", names[1])
        assertEquals("Space Shooter", names[2])
        assertTrue("Zombie Survival missing", names.contains("Zombie Survival"))
        assertTrue("RPG Quest missing", names.contains("RPG Quest"))
        assertTrue("Shadow Fortress missing", names.contains("Shadow Fortress"))
        assertEquals(14, names.size)
    }

    @Test
    fun lightCameraParticleAndTileComponentsAreRegistered() {
        assertNotNull("Light2D must be addable", ComponentRegistry.create("Light2D"))
        val cam = Camera2D()
        val camProps = cam.props().map { it.name }
        assertTrue(camProps.contains("Bounds"))
        assertTrue(camProps.contains("Deadzone"))
        assertTrue(camProps.contains("Zoom Speed"))
        val pe = ParticleEmitter()
        val peProps = pe.props().map { it.name }
        assertTrue(peProps.contains("Shape"))
        assertTrue(peProps.contains("Drag"))
        assertTrue(peProps.contains("Turbulence"))
        assertTrue(peProps.contains("Spin"))
        assertTrue(Tilemap().props().map { it.name }.contains("Solid Ids"))
        assertEquals(listOf("Cone", "Explode", "Box"), ParticleEmitter.SHAPES)
    }

    @Test
    fun tilemapSolidIdsCellQueriesAndScriptFacingApi() {
        val tm = Tilemap()
        tm.map = "0,1,2;1,0,1;2,1,0"
        tm.columns = 3; tm.rows = 3; tm.tileSize = 1f
        tm.solidIds = "2"
        assertTrue(tm.isCollidable(2))
        assertFalse(tm.isCollidable(0))
        assertFalse(tm.isCollidable(-1))
        tm.solidIds = ""
        assertTrue("blank solidIds = every placed tile solid", tm.isCollidable(0))
        tm.solidIds = "1, 3"
        assertTrue(tm.isCollidable(3))
        assertFalse(tm.isCollidable(2))
        tm.solidIds = "2"

        val s = Scene("Main")
        val go = s.create("Map")
        go.add(tm)
        s.updateTransforms()
        assertTrue(tm.setTile(1, 1, 2))
        assertEquals(2, tm.getTile(1, 1))
        val cell = tm.cellAtWorld(0.5f, 0.5f)
        assertNotNull("point inside map resolves to a cell", cell)
        assertEquals(0, cell!![0]); assertEquals(0, cell[1])
        assertNull("outside the map is null", tm.cellAtWorld(50f, 50f))
        assertEquals(tm.getTile(0, 0), tm.tileAtWorld(0.5f, 0.5f))
        // round-trip via serializer keeps the new prop
        val back = com.sengine.engine.core.SceneSerializer.fromJson(
            JSONObject(com.sengine.engine.core.SceneSerializer.toJson(s).toString())
        )
        val tmBack = back.find("Map")!!.get<Tilemap>()!!
        assertEquals("2", tmBack.solidIds)
    }

    // ---------------------------------------------------------------- zip asset import

    private fun zipOf(entries: List<Pair<String, ByteArray>>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((name, bytes) in entries) {
                z.putNextEntry(ZipEntry(name))
                z.write(bytes)
                z.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    @Test
    fun assetSourceZipImportsLooseAssetsSafely() {
        val p = project()
        val bytes = zipOf(
            listOf(
                "sprites/hero.png" to byteArrayOf(137.toByte(), 80, 78, 71),
                "audio/jump.wav" to "RIFF".toByteArray(),
                "data/levels.json" to "{\"waves\":3}".toByteArray(),
                "readme.txt" to "hello".toByteArray(),
                "notes.xyz" to "unknown kind".toByteArray(),
                "__MACOSX/junk.txt" to "junk".toByteArray(),
                "../evil.txt" to "zip slip".toByteArray(),
            )
        )
        val r = AssetZipImporter.importBytes(p, bytes, "assets.zip")
        assertTrue("flattened sprite imported", r.imported.contains("sprites_hero.png"))
        assertTrue(p.assetFile("sprites_hero.png").isFile)
        assertTrue(r.imported.contains("audio_jump.wav"))
        assertTrue(r.imported.contains("data_levels.json"))
        assertTrue(r.imported.contains("readme.txt"))
        assertFalse("unknown extension skipped", r.imported.contains("notes.xyz"))
        assertTrue("at least the unknown kind was skipped", r.skipped >= 1)
        assertFalse("zip-slip must not escape the project", File(p.dir.parentFile, "evil.txt").exists())
        assertFalse(File(p.dir, "evil.txt").exists())
        // second import never overwrites: names are made unique
        val r2 = AssetZipImporter.importBytes(p, bytes, "assets.zip")
        assertTrue(r2.imported.contains("readme_1.txt"))
        assertEquals("hello", p.assetFile("readme.txt").readText())
        assertTrue(r2.imported.contains("sprites_hero_1.png"))
    }

    // ---------------------------------------------------------------- headless game simulations

    @Test
    fun zombieSurvivalRunsWavesWithLightsParticlesAndCameraBounds() {
        val p = project("Zombie Survival")
        val r = start(p)
        // roam for ~9 seconds: wave 1 starts at 2.5 s and spawns the horde
        r.frames(60 * 9) { i -> r.engine.input.joyX = if ((i / 60) % 2 == 0) 1f else -1f }
        val zombies = r.engine.scene.objects.count { it.tag == "Zombie" && it.isActiveInHierarchy() }
        println("PRO survival zombies=$zombies errors=${r.errors}")
        assertTrue("wave should have spawned zombies", zombies > 0)
        assertTrue("HUD shows wave state", r.text("HudText").contains("WAVE"))
        assertTrue("wave banner shown", r.text("WaveText").isNotEmpty())
        val camGo = r.engine.mainCamera()!!
        val cam = camGo.get<Camera2D>()!!
        assertTrue("camera uses world bounds", cam.bounds)
        assertTrue("camera x clamped", abs(camGo.world.tx) <= 21.01f)
        assertTrue("camera y clamped", abs(camGo.world.ty) <= 15.01f)
        // smooth zoom reaches its target and disarms
        cam.zoomTarget = 5f; cam.zoomSpeed = 60f
        r.frames(60)
        assertTrue("zoom eases to target", abs(cam.size - 5f) < 0.05f)
        assertEquals("zoom target disarms when reached", 0f, cam.zoomTarget, 0.001f)
        assertTrue("no script errors: ${r.errors}", r.errors.isEmpty())
        r.engine.stop()
    }

    @Test
    fun rpgQuestDialogueCrystalsAndStorageSaveWork() {
        val p = project("RPG Quest")
        val r = start(p)
        r.frames(30)
        val player = r.engine.scene.find("Player")!!
        val elder = r.engine.scene.find("Elder")!!
        synchronized(r.engine.lock) { player.x = elder.x + 1.2f; player.y = elder.y }
        r.frames(5)

        fun pressA() {
            r.engine.input.rawA = true
            r.frames(3)
            r.engine.input.rawA = false
            r.frames(32)
        }
        pressA() // open the dialogue
        assertTrue("dialogue opens", r.text("DialogText").contains("Elder"))
        pressA(); pressA(); pressA() // three pages -> finish
        assertEquals("", r.text("DialogText"))
        val save = JSONObject(File(p.dir, "storage.json").readText())
        assertEquals("intro quest accepted", 1, save.getInt("rpg_quest"))

        // collect a crystal -> inventory + autosave
        val crystal = r.engine.scene.objects.first { it.name == "Crystal" }
        synchronized(r.engine.lock) { player.x = crystal.x; player.y = crystal.y }
        r.frames(10)
        val save2 = JSONObject(File(p.dir, "storage.json").readText())
        assertEquals("crystal persisted", 1, save2.getInt("rpg_crystals"))
        assertTrue("quest HUD tracks progress", r.text("QuestText").contains("crystals"))
        // tile collision is live: map exists and blocks
        val map = r.engine.scene.find("World")!!.get<Tilemap>()!!
        assertTrue(map.collide)
        assertTrue(map.isCollidable(2))
        assertFalse(map.isCollidable(1))
        assertTrue("no script errors: ${r.errors}", r.errors.isEmpty())
        r.engine.stop()
    }

    @Test
    fun shadowFortressFlowsThroughAllThreeLevels() {
        val p = project("Shadow Fortress")
        val r = start(p)
        r.frames(30)
        assertTrue("intro menu shows", r.text("IntroText").contains("SHADOW FORTRESS"))
        r.tap()
        assertEquals("intro dismissed", "", r.text("IntroText"))
        assertTrue("HUD renders hearts + level", r.text("HudText").contains("LEVEL 1"))

        fun reachGoal(expectedNext: String?, victory: Boolean) {
            val goal = r.engine.scene.find("Goal")!!
            val hero = r.engine.scene.find("Hero")!!
            synchronized(r.engine.lock) { hero.x = goal.x; hero.y = goal.y }
            r.frames(12)
            val ov = r.text("OverlayText")
            println("PRO fortress overlay='$ov' scene=${r.engine.scene.name}")
            if (victory) assertTrue("victory screen: $ov", ov.contains("CONQUERED"))
            else assertTrue("level complete screen: $ov", ov.contains("COMPLETE"))
            if (!victory) {
                r.tap()
                r.frames(15)
                assertEquals("loads next level", expectedNext, r.engine.scene.name)
                r.frames(20)
                assertTrue("intro shows for the new level", r.text("IntroText").contains("SHADOW FORTRESS"))
                r.tap()
                r.frames(5)
            }
        }
        reachGoal("Level2", victory = false)
        reachGoal("Level3", victory = false)
        reachGoal(null, victory = true)
        // AI companion + parallax + enemies ran without errors the whole way
        assertNotNull(r.engine.scene.find("Wisp"))
        assertTrue("no script errors: ${r.errors}", r.errors.isEmpty())
        r.engine.stop()
    }

    // ---------------------------------------------------------------- docs / versions

    @Test
    fun apiDocDocumentsV330Surface() {
        val doc = com.sengine.engine.script.ApiReference.API_DOC
        listOf(
            "runtime v3.3.0", "STORAGE", "SCENE CAMERA RIG", "SCENE TILEMAPS",
            "cameraFollow", "cameraZoomTo", "cameraBounds", "cameraDeadzone",
            "solidAt", "tileAt", "storage.set", "getNumber", "PROFESSIONAL RUNTIME",
        ).forEach { assertTrue("API_DOC missing $it", doc.contains(it)) }
        val gradle = File(System.getProperty("sengine.repo"), "app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"3.3.0\""))
        assertTrue(gradle.contains("versionCode = 7"))
        assertEquals("S Engine 3.3.0", com.sengine.project.Project.ENGINE_VERSION)
    }
}
