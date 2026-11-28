package com.sengine.project

import com.sengine.engine.core.Animator
import com.sengine.engine.core.Camera2D
import com.sengine.engine.core.Collider2D
import com.sengine.engine.core.GameObject
import com.sengine.engine.core.ParticleEmitter
import com.sengine.engine.core.PrefabAsset
import com.sengine.engine.core.Rigidbody2D
import com.sengine.engine.core.Scene
import com.sengine.engine.core.ScriptComponent
import com.sengine.engine.core.SpriteRenderer
import com.sengine.engine.core.TextRenderer
import com.sengine.engine.core.Tilemap
import com.sengine.engine.core.UIButton
import com.sengine.engine.core.UICanvas
import com.sengine.engine.core.UIImage
import com.sengine.engine.core.UIProgressBar
import com.sengine.engine.core.UIRect
import com.sengine.engine.core.UIText

/**
 * Builds every SHADOW QUEST scene: the animated main menu plus the five
 * playable worlds. All gameplay content is authored here; levels expand from
 * ASCII maps at load time by LevelBuilder.js so scenes stay small in storage.
 */
object ShadowQuestScenes {

    private val Q_ROMAN = listOf("I", "II", "III", "IV", "V")

    // ---------------------------------------------------------------- CSS-ish palette
    private const val INK = 0xFF05070C.toInt()
    private const val PANEL = 0xF0101522.toInt()
    private const val EDGE = 0xFF2F4C66.toInt()
    private const val ACCENT = 0xFF6FE3C4.toInt()
    private const val GOLD = 0xFFFFD86F.toInt()
    private const val TEXT = 0xFFEAF2FA.toInt()
    private const val DIM = 0xFF8FA3B8.toInt()
    private const val RED = 0xFFE35B4B.toInt()
    private const val VIOLET = 0xFFC77DFF.toInt()

    // ---------------------------------------------------------------- helpers
    private fun obj(s: Scene, name: String, x: Float, y: Float, parent: GameObject? = null): GameObject {
        val go = s.create(name, parent)
        go.x = x; go.y = y
        return go
    }

    private fun GameObject.sprite(texture: String = "", color: Long = 0xFFFFFFFFL, order: Int = 0): GameObject {
        add(SpriteRenderer().also { it.texture = texture; it.color = color.toInt() })
        this.order = order
        return this
    }

    private fun GameObject.text(t: String, size: Float, color: Long = 0xFFFFFFFFL, order: Int = 200): GameObject {
        add(TextRenderer().also { it.text = t; it.size = size; it.color = color.toInt(); it.bold = true })
        this.order = order
        return this
    }

    private fun GameObject.script(name: String, params: String = ""): GameObject {
        add(ScriptComponent().also { it.script = name; it.params = params })
        return this
    }

    private fun GameObject.boxed(w: Float, h: Float, trigger: Boolean = false): GameObject {
        add(Collider2D().also { it.width = w; it.height = h; it.isTrigger = trigger })
        return this
    }

    private fun GameObject.body(type: Int = 0, gravity: Float = 1f, friction: Float = 0f): GameObject {
        add(Rigidbody2D().also { it.bodyType = type; it.gravityScale = gravity; it.friction = friction })
        return this
    }

    private fun GameObject.anim(clip: String, playOnStart: Boolean = true): GameObject {
        add(Animator().also { it.clip = clip; it.playOnStart = playOnStart })
        return this
    }

    private fun GameObject.emitter(
        rate: Float = 0f, lifetime: Float = 0.8f, speed: Float = 3f, direction: Float = 90f,
        spread: Float = 180f, startSize: Float = 0.3f, endSize: Float = 0f,
        startColor: Long = 0xFFFFFFFFL, endColor: Long = 0x00FFFFFFL, gravity: Float = 0f,
        texture: String = "", additive: Boolean = true, emitting: Boolean = false,
    ): GameObject {
        add(ParticleEmitter().also {
            it.rate = rate; it.lifetime = lifetime; it.speed = speed; it.direction = direction
            it.spread = spread; it.startSize = startSize; it.endSize = endSize
            it.startColor = startColor.toInt(); it.endColor = endColor.toInt()
            it.gravity = gravity; it.texture = texture; it.additive = additive; it.emitting = emitting
        })
        return this
    }

    // ---------------------------------------------------------------- UI helpers
    private class UI(val scene: Scene, val canvas: GameObject)

    private fun uiRoot(s: Scene, name: String): GameObject {
        val canvas = s.create(name)
        canvas.add(UICanvas().also { it.referenceWidth = 1920f; it.referenceHeight = 1080f; it.sortOrder = 100 })
        return canvas
    }

    /** Panel / image with a normalised rect. */
    private fun panel(s: Scene, parent: GameObject, name: String, ax: Float, ay: Float, w: Float, h: Float,
                      color: Long = PANEL.toLong(), texture: String = "", order: Int = 100): GameObject {
        val go = obj(s, name, 0f, 0f, parent)
        go.add(UIRect().also { it.anchorX = ax; it.anchorY = ay; it.width = w; it.height = h })
        go.add(UIImage().also { it.color = color.toInt(); it.texture = texture })
        go.order = order
        return go
    }

    private fun uiText(s: Scene, parent: GameObject, name: String, ax: Float, ay: Float, w: Float, h: Float,
                       text: String, size: Float, color: Long = TEXT.toLong(), align: Int = 1, order: Int = 120): GameObject {
        val go = obj(s, name, 0f, 0f, parent)
        go.add(UIRect().also { it.anchorX = ax; it.anchorY = ay; it.width = w; it.height = h })
        go.add(UIText().also { it.text = text; it.size = size; it.color = color.toInt(); it.align = align; it.bold = true })
        go.order = order
        return go
    }

    private fun uiBar(s: Scene, parent: GameObject, name: String, ax: Float, ay: Float, w: Float, h: Float,
                      fill: Int, bg: Int = 0xFF141C28.toInt(), value: Float = 1f, order: Int = 110): GameObject {
        val go = obj(s, name, 0f, 0f, parent)
        go.add(UIRect().also { it.anchorX = ax; it.anchorY = ay; it.width = w; it.height = h })
        go.add(UIProgressBar().also { it.fillColor = fill; it.backgroundColor = bg; it.value = value })
        go.order = order
        return go
    }

    private fun uiButton(s: Scene, parent: GameObject, name: String, ax: Float, ay: Float, w: Float, h: Float,
                         label: String, script: String, color: Long = 0xEE16324A, order: Int = 130): GameObject {
        val go = obj(s, name, 0f, 0f, parent)
        go.add(UIRect().also { it.anchorX = ax; it.anchorY = ay; it.width = w; it.height = h })
        go.add(UIButton().also {
            it.label = label; it.color = color.toInt(); it.pressedColor = ACCENT
            it.textColor = TEXT; it.action = "onClick"
        })
        go.add(ScriptComponent().also { it.script = script })
        go.order = order
        return go
    }

    // ================================================================ MENU
    fun buildMenu(p: Project) {
        val s = Scene("Menu")
        val cam = obj(s, "Main Camera", 0f, 0f)
        cam.add(Camera2D().also { it.size = 9f; it.background = INK; it.follow = "" })

        // ---- animated background
        obj(s, "SkyLayer", 0f, 0f).also { it.order = -100; it.scaleX = 30f; it.scaleY = 30f }
            .add(SpriteRenderer().also { it.texture = "bg_castle_sky.png"; it.color = 0xFFFFFFFF.toInt() })
        val layers = listOf("bg_castle_0.png", "bg_castle_1.png", "bg_castle_2.png")
        layers.forEachIndexed { i, tex ->
            obj(s, "MenuLayer$i", 0f, -1.2f + i * 0.7f).also {
                it.order = -90 + i; it.scaleX = 30f + i * 8; it.scaleY = 13f + i * 3
            }.add(SpriteRenderer().also { it.texture = tex; it.color = 0xFFFFFFFF.toInt() })
        }
        obj(s, "FogLayer", 0f, -2f).also { it.order = -40; it.scaleX = 30f; it.scaleY = 15f }
            .add(SpriteRenderer().also { it.texture = "fog_castle.png"; it.color = 0x55FFFFFF })
        obj(s, "Vignette", 0f, 0f).also { it.order = 900; it.scaleX = 32f; it.scaleY = 19f }
            .add(SpriteRenderer().also { it.texture = "vignette.png" })

        // drifting motes
        repeat(26) { i ->
            val m = obj(s, "Wisp", (-13 + (i % 13) * 2).toFloat(), (-6 + (i / 13) * 6 + (i % 5) * 0.8f))
            m.sprite("light_magic.png", 0xAAFFFFFF).also { it.order = -30; it.scaleX = 0.35f; it.scaleY = 0.35f }
            m.script("Mote.js", "mote=wisp")
        }

        // ---- title art
        val titleGroup = obj(s, "TitleGroup", 0f, 0f)
        val hero = obj(s, "MenuHero", -3.2f, -3.1f, parent = titleGroup)
        hero.sprite("hero_idle.png").also { it.order = 20; it.scaleX = 3.4f; it.scaleY = 3.4f }
        hero.anim("hero_idle.anim")
        hero.script("MenuHero.js")
        val glow = obj(s, "TitleGlow", 0f, 2.4f)
        glow.sprite("light_magic.png", 0x88C77DFF).also { it.order = 5; it.scaleX = 6f; it.scaleY = 6f }
        glow.script("Mote.js", "mote=glow")
        val logo = obj(s, "TitleLogo", 0f, 2.5f)
        logo.sprite("logo.png").also { it.order = 10; it.scaleX = 7.5f; it.scaleY = 2.4f }
        obj(s, "TitleText", 0f, 3.6f).text("SHADOW QUEST", 1.35f, 0xFFFFE6B0).also {
            it.order = 30; it.getAny<TextRenderer>()!!.screenSpace = false
        }
        obj(s, "TitleSub", 0f, 2.05f).text("THE LOST KINGDOM", 0.55f, 0xFFB7C9DA).also { it.order = 30 }

        // ---- menu UI canvas
        val canvas = uiRoot(s, "MenuCanvas")

        val root = obj(s, "MainMenuRoot", 0f, 0f, parent = canvas)

        // left column : play buttons
        val bx = 0.27f
        val labels = listOf(
            "BtnPlay" to "PLAY", "BtnContinue" to "CONTINUE", "BtnLevels" to "LEVELS",
            "BtnSettings" to "SETTINGS", "BtnCredits" to "CREDITS", "BtnQuit" to "QUIT",
        )
        labels.forEachIndexed { i, (name, label) ->
            val y = 0.60f - i * 0.074f
            panel(s, root, name + "Frame", bx, y, 0.252f, 0.070f, 0x551C2E44, "ui_slot.png", 125)
            uiButton(s, root, name, bx, y, 0.235f, 0.058f, label, "MenuButton.js")
        }

        // right column : player progress panel
        panel(s, root, "ProgressPanel", 0.77f, 0.50f, 0.36f, 0.42f, PANEL.toLong(), "ui_panel.png", 105)
        uiText(s, root, "ProgressTitle", 0.77f, 0.675f, 0.32f, 0.045f, "CHRONICLE", 0.028f, ACCENT.toLong())
        uiText(s, root, "TitleProgress", 0.77f, 0.625f, 0.32f, 0.042f, "KINGDOM I / V", 0.033f, TEXT.toLong())
        uiText(s, root, "TitleGold", 0.67f, 0.565f, 0.14f, 0.04f, "GOLD 0", 0.028f, GOLD.toLong())
        uiText(s, root, "TitleGems", 0.87f, 0.565f, 0.14f, 0.04f, "GEMS 0", 0.028f, 0xFF9FE8FF.toInt().toLong())
        uiText(s, root, "TitleHeroStats", 0.77f, 0.51f, 0.32f, 0.04f, "LIVES 3 · BLADE LV 1", 0.023f, DIM.toLong())
        uiText(s, root, "ControlsHint", 0.77f, 0.42f, 0.34f, 0.10f,
            "A / SPACE  JUMP & DOUBLE JUMP\nJ / B  ATTACK\nK / C  DASH\nL / D  SOUL BURST\nESC  PAUSE", 0.019f, 0xFFAFC0D0.toInt().toLong())

        // footer
        uiText(s, root, "MenuFooter", 0.5f, 0.055f, 0.9f, 0.04f,
            "S ENGINE  ·  SHADOW QUEST: THE LOST KINGDOM  ·  © 2026", 0.018f, 0xFF66788A.toInt().toLong())
        // ---- settings screen
        val settings = obj(s, "SettingsRoot", 0f, 0f, parent = canvas)
        settings.active = false
        panel(s, settings, "SettingsPanel", 0.5f, 0.52f, 0.62f, 0.66f, 0xF00C1420.toLong(), "ui_panel.png", 140)
        uiText(s, settings, "SettingsTitle", 0.5f, 0.80f, 0.5f, 0.07f, "SETTINGS", 0.05f, ACCENT.toLong(), order = 150)
        uiText(s, settings, "SettingsHint", 0.5f, 0.745f, 0.52f, 0.03f, "AUDIO, FEEDBACK & SAVED PROGRESS", 0.018f, DIM.toLong(), order = 150)
        val settingsRows = listOf(
            Triple("KeyFx", "SOUND FX", "SOUND FX"), Triple("KeyMusic", "MUSIC", "MUSIC"),
            Triple("KeyShake", "SCREEN SHAKE", "SCREEN SHAKE"),
        )
        settingsRows.forEachIndexed { i, (keyName, label, buttonLabel) ->
            val y = 0.665f - i * 0.075f
            uiText(s, settings, keyName + "Label", 0.37f, y, 0.24f, 0.04f, label, 0.026f, TEXT.toLong(), 2, order = 150)
            uiButton(s, settings, keyName + "Btn", 0.55f, y, 0.10f, 0.05f, buttonLabel, "MenuButton.js")
            uiText(s, settings, keyName + "State", 0.68f, y, 0.10f, 0.04f, "ON", 0.026f, 0xFF8CFFB0.toInt().toLong(), 0, order = 152)
        }
        uiText(s, settings, "ResetHint", 0.5f, 0.40f, 0.52f, 0.03f, "ERASES GOLD, GEMS, ABILITIES AND WORLD UNLOCKS", 0.016f, 0xFF8A6A6A.toInt().toLong(), order = 150)
        uiButton(s, settings, "BtnResetProgress", 0.44f, 0.345f, 0.22f, 0.055f, "RESET PROGRESS", "MenuButton.js", 0xEE4A1B22, 150)
        uiButton(s, settings, "BtnSettingsBack", 0.70f, 0.345f, 0.16f, 0.055f, "BACK", "MenuButton.js", 0xEE16324A, 150)

        // ---- level select
        val levels = obj(s, "LevelsRoot", 0f, 0f, parent = canvas)
        levels.active = false
        panel(s, levels, "LevelsPanel", 0.5f, 0.52f, 0.80f, 0.72f, 0xF00C1420.toLong(), "ui_panel.png", 140)
        uiText(s, levels, "LevelsTitle", 0.5f, 0.815f, 0.6f, 0.07f, "THE FIVE KINGDOMS", 0.045f, ACCENT.toLong(), order = 150)
        uiText(s, levels, "LevelsHint", 0.5f, 0.765f, 0.6f, 0.03f, "CLEAR A KINGDOM TO SEAL THE NEXT SEAL", 0.018f, DIM.toLong(), order = 150)
        val kingdomNames = listOf("ENCHANTED FOREST", "DARK CAVE", "FORGOTTEN DESERT", "FROZEN MOUNTAINS", "SHADOW KING'S CASTLE")
        kingdomNames.forEachIndexed { i, name ->
            val x = 0.19f + i * 0.155f
            panel(s, levels, "LevelCardBg$i", x, 0.60f, 0.14f, 0.24f, 0x66202E44, "ui_slot.png", 145)
            uiText(s, levels, "LevelNum" + (i + 1), x, 0.685f, 0.12f, 0.04f, Q_ROMAN[i], 0.034f, GOLD.toLong(), order = 152)
            val card = obj(s, "LevelCard" + (i + 1), 0f, 0f, parent = levels)
            card.add(UIRect().also { it.anchorX = x; it.anchorY = 0.60f; it.width = 0.14f; it.height = 0.24f })
            card.add(UIButton().also {
                it.label = ""; it.color = 0x33FFFFFF; it.pressedColor = 0x66FFFFFF
                it.action = "onClick"; it.textColor = 0
            })
            card.add(ScriptComponent().also { it.script = "MenuButton.js" })
            card.order = 151
            uiText(s, levels, "LevelName" + (i + 1), x, 0.585f, 0.135f, 0.05f, name, 0.013f, TEXT.toLong(), 1, order = 153)
            uiText(s, levels, "LevelState" + (i + 1), x, 0.535f, 0.135f, 0.03f, "SEALED", 0.013f, 0xFF5A6472.toInt().toLong(), 1, order = 153)
        }
        uiButton(s, levels, "BtnStartWorld", 0.42f, 0.40f, 0.30f, 0.07f, "START WORLD", "MenuButton.js")
        uiText(s, levels, "BtnStartWorldLabel", 0.42f, 0.325f, 0.42f, 0.03f, "", 0.017f, DIM.toLong(), order = 150)
        uiButton(s, levels, "BtnLevelsBack", 0.75f, 0.40f, 0.16f, 0.07f, "BACK", "MenuButton.js", 0xEE16324A, 150)

        // ---- credits
        val credits = obj(s, "CreditsRoot", 0f, 0f, parent = canvas)
        credits.active = false
        panel(s, credits, "CreditsPanel", 0.5f, 0.5f, 0.68f, 0.60f, 0xF00C1420.toLong(), "ui_panel.png", 140)
        uiText(s, credits, "CreditsTitle", 0.5f, 0.70f, 0.5f, 0.07f, "SHADOW QUEST", 0.05f, ACCENT.toLong(), order = 150)
        uiText(s, credits, "CreditsBody", 0.5f, 0.53f, 0.60f, 0.22f,
            "THE LOST KINGDOM\n\nDESIGN, ART & CODE  ·  S ENGINE TEAM\nMUSIC & SOUND  ·  SYNTHESIZED IN ENGINE\n\nMADE WITH S ENGINE 3.1\nEVERY SPRITE, TILE AND SOUND IS GENERATED AT RUNTIME", 0.020f, TEXT.toLong(), 1, order = 150)
        uiButton(s, credits, "BtnCreditsBack", 0.5f, 0.31f, 0.18f, 0.06f, "BACK", "MenuButton.js", 0xEE16324A, 150)

        obj(s, "UIController", 0f, 0f, parent = canvas).script("UIController.js", "screen=main")
        // fade overlay is part of the canvas so it covers the menu
        val fadeCanvas = uiRoot(s, "FadeCanvas")
        val fade = obj(s, "Fade", 0f, 0f, parent = fadeCanvas)
        fade.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 3f; it.height = 3f })
        fade.add(UIImage().also { it.color = 0xFF05070C.toInt() })
        fade.order = 500
        fade.script("Screen.js")
        s.gravityY = 0f
        p.saveScene(s)
    }

    // ================================================================ WORLD
    fun buildWorld(p: Project, world: Int) {
        val s = Scene("World$world")
        val meta = ShadowQuestAssets.World.values()[world - 1]
        val key = meta.name.lowercase()

        val cam = obj(s, "Main Camera", 8f, 3f)
        cam.add(Camera2D().also {
            it.size = 9.2f; it.background = INK; it.follow = ""; it.smoothing = 6f
        })
        cam.script("Camera.js", "world=$world")

        // ---- background (camera-space parallax handled by Camera.js)
        obj(s, "SkyLayer", 8f, 4f).also { it.order = -1000; it.scaleX = 30f; it.scaleY = 30f }
            .add(SpriteRenderer().also { it.texture = "bg_${key}_sky.png" })
        for (i in 0 until 3) {
            obj(s, "Parallax$i", 8f, 3f).also {
                it.order = -900 + i * 10; it.scaleX = 30f + i * 8; it.scaleY = 13f + i * 3
            }.add(SpriteRenderer().also { it.texture = "bg_${key}_$i.png" })
        }
        obj(s, "FogLayer", 8f, 1f).also { it.order = -800; it.scaleX = 30f; it.scaleY = 15f }
            .add(SpriteRenderer().also { it.texture = "fog_$key.png"; it.color = 0x66FFFFFF })

        // ---- decorative tilemap (filled by LevelBuilder.js)
        obj(s, "Ground", 0f, -5f).also { it.order = -100 }
            .add(Tilemap().also {
                it.tileset = "tiles_$key.png"; it.columns = 4; it.rows = 4; it.tileSize = 1f
                it.collide = false
                it.map = "0,1,2,3;1,2,3,0;2,3,0,1;3,0,1,2"
            })

        // ---- vignette + damage framing
        obj(s, "Vignette", 8f, 4f).also { it.order = 850; it.scaleX = 32f; it.scaleY = 19f }
            .add(SpriteRenderer().also { it.texture = "vignette.png"; it.color = 0xCCFFFFFF.toInt() })

        // ---- weather director (drives the camera-space particles)
        obj(s, "Weather", 0f, 0f).script("Weather.js", "world=$world")

        // ---- Solid (collision block template, used by LevelBuilder)
        val solid = obj(s, "Solid", 0f, -30f)
        solid.active = false; solid.order = 900
        solid.add(Collider2D().also {
            it.width = 1f; it.height = 1f
        })
        solid.add(SpriteRenderer().also { it.color = 0x00000000 })

        // ---- level builder (expands the ASCII map into the scene at start)
        obj(s, "LevelBuilder", 0f, 0f).script("LevelBuilder.js", "world=$world")

        // ---- PLAYER
        val player = obj(s, "Player", 3.5f, -3.5f)
        player.tag = "Player"
        player.order = 40
        player.add(SpriteRenderer().also { it.texture = "hero_idle.png"; it.shader = "HitFlash.glsl" })
        player.add(Animator().also { it.clip = "hero_idle.anim"; it.speed = 1f })
        player.add(Collider2D().also {
            it.width = 0.62f; it.height = 1.1f; it.offsetY = 0.1f; it.layer = 1; it.mask = 0xFFFF
        })
        player.add(Rigidbody2D().also {
            it.bodyType = 0; it.gravityScale = 1.35f; it.friction = 0f; it.maxSpeed = 26f; it.ccd = true
        })
        player.script("Player.js", "world=$world")

        // ---- template prefabs (inactive, used by scene.spawn at runtime)
        prefabEnemy(s, "EnemySlime", "slime.png", "slime.anim", 1.0f, "slime", 2, 1.6f)
        prefabEnemy(s, "EnemyBat", "bat.png", "bat.anim", 0.95f, "bat", 2, 2.2f)
        prefabEnemy(s, "EnemySkeleton", "skeleton.png", "skeleton.anim", 1.25f, "walker", 3, 1.5f)
        prefabEnemy(s, "EnemyScorpion", "scorpion.png", "scorpion.anim", 1.2f, "charger", 3, 1.8f)
        prefabEnemy(s, "EnemyMummy", "mummy.png", "mummy.anim", 1.3f, "walker", 4, 1.1f)
        prefabEnemy(s, "EnemyYeti", "yeti.png", "yeti.anim", 1.5f, "charger", 5, 1.5f)
        prefabEnemy(s, "EnemyWraith", "wraith.png", "wraith.anim", 1.2f, "wraith", 4, 1.2f)

        prefabBoss(s, world)

        // pickups
        prefabPickup(s, "CoinPickup", "coin.png", "coin.anim", 0.55f, "coin", 1, tag = "Coin", w = 0.5f)
        prefabPickup(s, "GemPickup", "gem.png", "gem.anim", 0.8f, "gem", 1, tag = "Gem", w = 0.7f)
        prefabPickup(s, "HeartPickup", "heart_pickup.png", "heart_pickup.anim", 0.75f, "heart", 1, tag = "Heart", w = 0.7f)
        prefabPickup(s, "EnergyPickup", "energy_pickup.png", "energy_pickup.anim", 0.7f, "energy", 1, tag = "Energy", w = 0.7f)

        // treasure chest
        val chest = obj(s, "Chest", 0f, -20f)
        chest.tag = "Chest"; chest.order = 20
        chest.add(SpriteRenderer().also { it.texture = "prop_chest_closed.png" })
        chest.add(Collider2D().also { it.width = 1.0f; it.height = 0.9f; it.isTrigger = true })
        chest.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        chest.script("Pickup.js", "kind=chest")
        chest.active = false

        // checkpoint
        val cp = obj(s, "Checkpoint", 0f, -20f)
        cp.tag = "Checkpoint"; cp.order = 15
        cp.add(SpriteRenderer().also { it.texture = "prop_crystal.png"; it.color = 0xFF6E7A8A.toInt() })
        cp.add(Animator().also { it.clip = "prop_crystal.anim" })
        cp.add(Collider2D().also { it.width = 1.1f; it.height = 1.6f; it.isTrigger = true })
        cp.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        cp.script("Props.js", "kind=checkpoint")
        cp.active = false

        // ability shrine
        val shrine = obj(s, "AbilityShrine", 0f, -20f)
        shrine.tag = "Unlock"; shrine.order = 18
        shrine.add(SpriteRenderer().also { it.texture = "prop_crystal.png"; it.color = 0xFFC77DFF.toInt() })
        shrine.add(Animator().also { it.clip = "prop_crystal.anim" })
        shrine.add(Collider2D().also { it.width = 1.3f; it.height = 1.8f; it.isTrigger = true })
        shrine.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        shrine.add(ParticleEmitter().also {
            it.rate = 14f; it.lifetime = 1.0f; it.speed = 1.4f; it.direction = 90f; it.spread = 60f
            it.startSize = 0.22f; it.endSize = 0f; it.startColor = 0xFFC77DFF.toInt(); it.endColor = 0x00C77DFF
            it.texture = "spark.png"; it.additive = true
        })
        val ability = when (world) {
            1 -> "doubleJump"; 2 -> "dash"; 3 -> "power"; else -> "damage2"
        }
        shrine.script("Props.js", "kind=unlock, ability=$ability")
        shrine.active = false

        // breakable crate
        val crate = obj(s, "Crate", 0f, -20f)
        crate.tag = "Breakable"; crate.order = 12
        crate.add(SpriteRenderer().also { it.texture = "prop_chest_closed.png"; it.color = 0xFFC89B6A.toInt() })
        crate.add(Collider2D().also { it.width = 0.95f; it.height = 0.95f })
        crate.script("Props.js", "kind=breakable")
        crate.active = false

        // torch
        val torch = obj(s, "Torch", 0f, -20f)
        torch.order = 14
        torch.add(SpriteRenderer().also { it.texture = "prop_torch.png" })
        torch.add(Animator().also { it.clip = "prop_torch.anim" })
        torch.add(ParticleEmitter().also {
            it.rate = 26f; it.lifetime = 0.7f; it.speed = 1.2f; it.direction = 90f; it.spread = 26f
            it.startSize = 0.18f; it.endSize = 0f; it.startColor = 0xFFFFC870.toInt(); it.endColor = 0x00FF6A00
            it.texture = "ember.png"; it.additive = true; it.gravity = -0.6f
        })
        torch.active = false

        val pillar = obj(s, "Pillar01", 0f, -20f)
        pillar.order = 8
        pillar.add(SpriteRenderer().also { it.texture = "prop_pillar.png"; it.color = 0xFFB8C4D0.toInt() })
        pillar.scaleX = 1.4f; pillar.scaleY = 1.4f
        pillar.active = false

        val flag = obj(s, "Flag", 0f, -20f)
        flag.order = 16
        flag.add(SpriteRenderer().also { it.texture = "prop_flag.png" })
        flag.active = false

        val portal = obj(s, "ExitPortal", 0f, -20f)
        portal.tag = "LevelEnd"; portal.order = 22
        portal.add(SpriteRenderer().also { it.texture = "light_magic.png"; it.color = 0xFFC77DFF.toInt() })
        portal.scaleX = 2.2f; portal.scaleY = 3.2f
        portal.add(Collider2D().also { it.width = 1.6f; it.height = 2.6f; it.isTrigger = true })
        portal.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        portal.add(ParticleEmitter().also {
            it.rate = 30f; it.lifetime = 1.2f; it.speed = 2.4f; it.direction = 90f; it.spread = 360f
            it.startSize = 0.3f; it.endSize = 0f; it.startColor = 0xFFE0B0FF.toInt(); it.endColor = 0x00C77DFF
            it.texture = "spark.png"; it.additive = true
        })
        portal.script("Props.js", "kind=exit")
        portal.active = false

        // spikes
        val spike = obj(s, "Spike", 0f, -20f)
        spike.tag = "Hazard"; spike.order = 11
        spike.add(SpriteRenderer().also { it.texture = "spark.png"; it.color = 0xFFFF6B5B.toInt() })
        spike.scaleX = 0.7f; spike.scaleY = 0.9f
        spike.add(Collider2D().also { it.width = 0.9f; it.height = 0.6f; it.isTrigger = true })
        spike.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        spike.active = false

        // ---- FX templates
        val floatText = obj(s, "FloatText", 0f, -20f)
        floatText.active = false; floatText.order = 60
        floatText.add(TextRenderer().also { it.text = "+1"; it.size = 0.45f; it.color = GOLD; it.bold = true })
        floatText.script("FX.js", "fx=floattext")

        val burst = obj(s, "BurstFX", 0f, -20f)
        burst.active = false; burst.order = 55
        burst.add(ParticleEmitter().also {
            it.emitting = false; it.rate = 0f; it.spread = 360f; it.speed = 5f; it.lifetime = 0.6f
            it.startSize = 0.34f; it.endSize = 0f; it.startColor = 0xFFFFD86F.toInt(); it.endColor = 0x00FF9A4D
            it.texture = "spark.png"; it.additive = true; it.gravity = -3f
        })

        val slash = obj(s, "SlashFX", 0f, -20f)
        slash.active = false; slash.order = 50
        slash.sprite("slash_fx.png", 0xFFFFFFFF)
        slash.script("FX.js", "fx=slash")

        val shock = obj(s, "Shockwave", 0f, -20f)
        shock.active = false; shock.order = 48
        shock.sprite("spark.png", 0xFFFFFFFF)
        shock.script("FX.js", "fx=shockwave")

        val proj = obj(s, "BossProjectile", 0f, -20f)
        proj.active = false; proj.order = 45
        proj.sprite("ember.png", 0xFFFF9A4D)
        proj.scaleX = 0.8f; proj.scaleY = 0.8f
        proj.add(Collider2D().also { it.width = 0.7f; it.height = 0.7f; it.isTrigger = true })
        proj.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        proj.script("FX.js", "fx=projectile")

        val bolt = obj(s, "EnemyBolt", 0f, -20f)
        bolt.active = false; bolt.order = 44
        bolt.sprite("light_magic.png", 0xFFC77DFF)
        bolt.scaleX = 0.5f; bolt.scaleY = 0.5f
        bolt.add(Collider2D().also { it.width = 0.5f; it.height = 0.5f; it.isTrigger = true })
        bolt.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        bolt.script("FX.js", "fx=bolt")

        // ---- weather motes (templates for Weather.js)
        moteTemplate(s, "Firefly", "light_halo.png", 0xAAC8FF9A.toInt())
        moteTemplate(s, "Ember", "ember.png", 0xCCFF9A4D.toInt())
        moteTemplate(s, "SandMote", "dust.png", 0x88F0D090.toInt())
        moteTemplate(s, "Snowflake", "snow.png", 0xCCFFFFFF.toInt())
        moteTemplate(s, "Wisp", "light_magic.png", 0x99C77DFF.toInt())
        moteTemplate(s, "RainDrop", "raindrop.png", 0xBBBFD4E8.toInt())
        moteTemplate(s, "Ash", "ember.png", 0xAA888888.toInt())
        moteTemplate(s, "Drip", "dust.png", 0x889FC8FF.toInt())

        // ---- HUD
        buildHud(s, world, meta)

        p.saveScene(s)
    }

    // ---------------------------------------------------------------- prefabs
    private fun prefabEnemy(s: Scene, name: String, tex: String, clip: String, scale: Float, kind: String, hp: Int, speed: Float) {
        val e = obj(s, name, 0f, -20f)
        e.tag = "Enemy"; e.active = false; e.order = 25
        e.scaleX = scale; e.scaleY = scale
        e.add(SpriteRenderer().also { it.texture = tex; it.shader = "HitFlash.glsl" })
        e.add(Animator().also { it.clip = clip })
        e.add(Collider2D().also {
            it.width = 0.85f; it.height = 0.85f; it.layer = 2; it.mask = 0xFFFF
        })
        e.add(Rigidbody2D().also {
            it.bodyType = if (kind == "bat" || kind == "wraith") 1 else 0
            it.gravityScale = if (kind == "bat" || kind == "wraith") 0f else 1f
            it.friction = 0f
        })
        e.script("Enemy.js", "kind=$kind, hp=$hp, speed=$speed, goldValue=${4 + hp * 2}")
    }

    private fun prefabBoss(s: Scene, world: Int) {
        data class B(val name: String, val tex: String, val clip: String, val kind: String, val hp: Int, val scale: Float)
        val b = listOf(
            B("BossTreant", "boss_treant.png", "boss_treant.anim", "treant", 80, 2.2f),
            B("BossGolem", "boss_golem.png", "boss_golem.anim", "golem", 100, 2.2f),
            B("BossWyrm", "boss_wyrm.png", "boss_wyrm.anim", "wyrm", 120, 2.0f),
            B("BossSentinel", "boss_sentinel.png", "boss_sentinel.anim", "sentinel", 145, 2.2f),
            B("BossKing", "boss_king.png", "boss_king.anim", "king", 180, 2.6f),
        )[world - 1]
        // every world scene declares all five bosses; only its own is activated
        for (candidate in listOf(
            B("BossTreant", "boss_treant.png", "boss_treant.anim", "treant", 80, 2.2f),
            B("BossGolem", "boss_golem.png", "boss_golem.anim", "golem", 100, 2.2f),
            B("BossWyrm", "boss_wyrm.png", "boss_wyrm.anim", "wyrm", 120, 2.0f),
            B("BossSentinel", "boss_sentinel.png", "boss_sentinel.anim", "sentinel", 145, 2.2f),
            B("BossKing", "boss_king.png", "boss_king.anim", "king", 180, 2.6f),
        )) {
            val go = obj(s, candidate.name, 0f, -30f)
            go.tag = "Boss"; go.active = false; go.order = 30
            go.scaleX = candidate.scale; go.scaleY = candidate.scale
            go.add(SpriteRenderer().also { it.texture = candidate.tex; it.shader = "HitFlash.glsl" })
            go.add(Animator().also { it.clip = candidate.clip })
            go.add(Collider2D().also { it.width = 1.6f; it.height = 2.0f; it.layer = 2; it.mask = 0xFFFF })
            go.add(Rigidbody2D().also {
                it.bodyType = if (candidate.kind == "sentinel" || candidate.kind == "king") 1 else 0
                it.gravityScale = if (candidate.kind == "sentinel" || candidate.kind == "king") 0f else 1f
                it.friction = 0f
            })
            go.script("Boss.js", "kind=${candidate.kind}, hp=${candidate.hp}, world=$world")
        }
        // expose the active boss under the canonical name "Boss" used by scripts
        val anchor = obj(s, "Boss", 0f, -30f)
        anchor.active = false
        anchor.scaleX = 0.01f; anchor.scaleY = 0.01f
        anchor.add(SpriteRenderer().also { it.color = 0x00000000 })
        anchor.add(Collider2D().also { it.width = 0.01f; it.height = 0.01f; it.isTrigger = true })
        anchor.script("Props.js", "kind=bossanchor")
    }

    private fun prefabPickup(s: Scene, name: String, tex: String, clip: String, scale: Float, kind: String, value: Int,
                             tag: String, w: Float) {
        val go = obj(s, name, 0f, -20f)
        go.tag = tag; go.active = false; go.order = 20
        go.scaleX = scale; go.scaleY = scale
        go.add(SpriteRenderer().also { it.texture = tex })
        go.add(Animator().also { it.clip = clip })
        go.add(Collider2D().also { it.width = w; it.height = w; it.isTrigger = true; it.layer = 3; it.mask = 0xFFFF })
        go.add(Rigidbody2D().also { it.bodyType = 2; it.gravityScale = 0f })
        go.script("Pickup.js", "kind=$kind, value=$value")
    }

    private fun moteTemplate(s: Scene, name: String, tex: String, color: Int) {
        val m = obj(s, name, 0f, -20f)
        m.active = false; m.order = -20
        m.add(SpriteRenderer().also { it.texture = tex; it.color = color })
        m.scaleX = 0.4f; m.scaleY = 0.4f
        m.script("Mote.js", "mote=" + name.lowercase())
    }

    // ---------------------------------------------------------------- HUD
    private fun buildHud(s: Scene, world: Int, meta: ShadowQuestAssets.World) {
        val canvas = uiRoot(s, "HudCanvas")

        // top-left: health + energy
        panel(s, canvas, "HpPanel", 0.155f, 0.925f, 0.27f, 0.115f, 0xB00A1118.toLong(), "ui_panel_wide.png", 200)
        uiText(s, canvas, "WorldNameText", 0.155f, 0.968f, 0.24f, 0.032f, meta.title.uppercase(), 0.022f, meta.accent.toLong(), order = 210)
        uiText(s, canvas, "WorldSubText", 0.155f, 0.945f, 0.24f, 0.026f, "WORLD " + meta.id, 0.017f, DIM.toLong(), order = 210)
        uiBar(s, canvas, "HpFill", 0.155f, 0.905f, 0.24f, 0.026f, RED, 0xFF2A0F14.toInt(), 1f, 205)
        for (i in 0 until 6) {
            val pip = obj(s, "HpPip$i", 0f, 0f, parent = canvas)
            pip.add(UIRect().also { it.anchorX = 0.045f + i * 0.019f; it.anchorY = 0.868f; it.width = 0.014f; it.height = 0.022f })
            pip.add(UIImage().also { it.color = RED; it.shape = 0 })
            pip.order = 215
        }
        uiBar(s, canvas, "EnergyFill", 0.155f, 0.845f, 0.20f, 0.017f, 0xFF4E8FD8.toInt(), 0xFF0F1A2A.toInt(), 1f, 205)
        uiText(s, canvas, "EnergyLabel", 0.048f, 0.845f, 0.06f, 0.02f, "SOUL", 0.016f, 0xFF7FD6E8.toInt().toLong(), order = 215)

        // ability icons
        val icons = listOf("IconDoubleJump", "IconDash", "IconPower")
        icons.forEachIndexed { i, name ->
            val g = obj(s, name, 0f, 0f, parent = canvas)
            g.add(UIRect().also { it.anchorX = 0.055f + i * 0.045f; it.anchorY = 0.80f; it.width = 0.034f; it.height = 0.052f })
            g.add(UIImage().also { it.texture = "ui_slot.png"; it.color = 0xFF44506A.toInt() })
            g.order = 212
            val dot = obj(s, name + "Dot", 0f, 0f, parent = g)
            dot.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 0.6f; it.height = 0.6f })
            dot.add(UIImage().also { it.texture = "spark.png"; it.color = 0xFF44506A.toInt() })
            dot.order = 213
        }

        // top-right: currency + world number
        panel(s, canvas, "CurrencyPanel", 0.86f, 0.93f, 0.235f, 0.09f, 0xB00A1118.toLong(), "ui_panel_wide.png", 200)
        val coin = obj(s, "GoldIcon", 0f, 0f, parent = canvas)
        coin.add(UIRect().also { it.anchorX = 0.755f; it.anchorY = 0.93f; it.width = 0.022f; it.height = 0.038f })
        coin.add(UIImage().also { it.texture = "coin.png" })
        coin.order = 215
        uiText(s, canvas, "GoldText", 0.815f, 0.93f, 0.09f, 0.036f, "0", 0.026f, GOLD.toLong(), 0, order = 216)
        val gem = obj(s, "GemIcon", 0f, 0f, parent = canvas)
        gem.add(UIRect().also { it.anchorX = 0.905f; it.anchorY = 0.93f; it.width = 0.02f; it.height = 0.036f })
        gem.add(UIImage().also { it.texture = "gem.png" })
        gem.order = 215
        uiText(s, canvas, "GemText", 0.945f, 0.93f, 0.04f, 0.036f, "0", 0.026f, 0xFF9FE8FF.toInt().toLong(), 0, order = 216)
        uiText(s, canvas, "LivesText", 0.86f, 0.885f, 0.10f, 0.028f, "x3", 0.022f, 0xFFFF8A80.toInt().toLong(), 2, order = 216)
        uiText(s, canvas, "WorldNumText", 0.86f, 0.885f, 0.13f, 0.028f, "WORLD " + meta.id, 0.018f, DIM.toLong(), 0, order = 216)

        // boss bar (hidden until a boss starts)
        val bossRoot = obj(s, "BossBarRoot", 0f, 0f, parent = canvas)
        bossRoot.active = false
        bossRoot.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 0f; it.height = 0f })
        panel(s, bossRoot, "BossPanel", 0.5f, 0.845f, 0.52f, 0.10f, 0xC0080C14.toLong(), "ui_panel_wide.png", 240)
        uiText(s, bossRoot, "BossName", 0.5f, 0.872f, 0.48f, 0.032f, "GUARDIAN", 0.024f, VIOLET.toLong(), order = 250)
        uiBar(s, bossRoot, "BossFill", 0.5f, 0.845f, 0.47f, 0.022f, 0xFFB03C9A.toInt(), 0xFF2A1026.toInt(), 1f, 245)
        uiText(s, bossRoot, "BossPhaseText", 0.5f, 0.822f, 0.3f, 0.024f, "PHASE I", 0.016f, 0xFFC77DFF.toInt().toLong(), order = 250)
        uiText(s, bossRoot, "BossHpText", 0.5f, 0.822f, 0.47f, 0.024f, "", 0.015f, DIM.toLong(), 2, order = 250)
        val tele = obj(s, "BossTelegraph", 0f, 0f, parent = bossRoot)
        tele.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.775f; it.width = 0.44f; it.height = 0.04f })
        tele.add(UIText().also { it.text = ""; it.size = 0.024f; it.color = 0xFFFFB0B0.toInt(); it.align = 1; it.bold = true })
        tele.order = 252; tele.active = false

        // HUD controller
        obj(s, "HUD", 0f, 0f, parent = canvas).script("HUD.js")
        obj(s, "GameManager", 0f, 0f).script("GameManager.js", "world=$world")
        // protocol proxies: gameplay scripts talk to these stable names and the
        // director forwards to the HUD / banner, keeping UI layout private.
        obj(s, "BossBar", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "BossPhase", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "IntroCard", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "CheckpointBanner", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "AbilityBanner", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "GameOverScreen", 0f, 0f).script("GameManager.js", "world=$world")
        obj(s, "LevelClearScreen", 0f, 0f).script("GameManager.js", "world=$world")
        val gmCanvas = uiRoot(s, "BannerCanvas")
        val banner = obj(s, "BannerRoot", 0f, 0f, parent = gmCanvas)
        // banner (world intro / checkpoint / new power)
        banner.active = false
        panel(s, banner, "BannerPanel", 0.5f, 0.62f, 0.64f, 0.14f, 0xCC0A1220.toLong(), "ui_panel_wide.png", 260)
        uiText(s, banner, "BannerTitle", 0.5f, 0.638f, 0.6f, 0.06f, "", 0.04f, ACCENT.toLong(), order = 265)
        uiText(s, banner, "BannerSub", 0.5f, 0.60f, 0.6f, 0.04f, "", 0.022f, DIM.toLong(), order = 265)


        // touch-accessible pause control (top strip, clear of the action buttons)
        // kept in the top strip: the touch action buttons own the bottom corners
        uiButton(s, canvas, "BtnPause", 0.62f, 0.958f, 0.05f, 0.045f, "PAUSE", "PauseButton.js", 0xCC14202E, 220)

        // ---- pause menu
        val dim = obj(s, "PauseDim", 0f, 0f, parent = canvas)
        dim.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 3f; it.height = 3f })
        dim.add(UIImage().also { it.color = 0xB0050810.toInt() })
        dim.order = 300
        dim.active = false

        val pauseRoot = obj(s, "PauseRoot", 0f, 0f, parent = canvas)
        pauseRoot.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 0.5f; it.height = 0.62f })
        pauseRoot.add(UIImage().also { it.texture = "ui_panel.png"; it.color = 0xF00C1420.toInt() })
        pauseRoot.order = 310
        pauseRoot.active = false
        uiText(s, pauseRoot, "PauseTitle", 0.5f, 0.72f, 0.4f, 0.08f, "PAUSED", 0.055f, ACCENT.toLong(), order = 320)
        val pauseButtons = listOf("RESUME", "RESTART", "SOUND: ON", "MAIN MENU")
        pauseButtons.forEachIndexed { i, label ->
            uiButton(s, pauseRoot, "PauseBtn$i", 0.5f, 0.61f - i * 0.085f, 0.30f, 0.062f, label, "PauseController.js")
        }

        // ---- game over
        val go = obj(s, "GameOverRoot", 0f, 0f, parent = uiRoot(s, "OverlayCanvas"))
        go.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 3f; it.height = 3f })
        go.add(UIImage().also { it.color = 0xE0050810.toInt() })
        go.order = 400
        go.active = false
        uiText(s, go, "GameOverTitle", 0.5f, 0.62f, 0.9f, 0.12f, "YOU HAVE FALLEN", 0.075f, 0xFFFF6B5B.toInt().toLong(), order = 410)
        uiText(s, go, "GameOverStats", 0.5f, 0.52f, 0.9f, 0.06f, "", 0.028f, DIM.toLong(), order = 410)
        uiButton(s, go, "BtnRetry", 0.5f, 0.40f, 0.26f, 0.068f, "RETRY", "PauseController.js")
        uiButton(s, go, "BtnQuitMenu", 0.5f, 0.315f, 0.26f, 0.062f, "MAIN MENU", "PauseController.js")

        // ---- level clear / victory
        val clear = obj(s, "LevelClearRoot", 0f, 0f, parent = uiRoot(s, "ClearCanvas"))
        clear.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 3f; it.height = 3f })
        clear.add(UIImage().also { it.color = 0xF0060A12.toInt() })
        clear.order = 400
        clear.active = false
        uiText(s, clear, "ClearTitle", 0.5f, 0.66f, 0.9f, 0.12f, "WORLD CLEARED", 0.07f, GOLD.toLong(), order = 410)
        uiText(s, clear, "ClearStats", 0.5f, 0.56f, 0.9f, 0.06f, "", 0.026f, DIM.toLong(), order = 410)
        uiButton(s, clear, "BtnNextWorld", 0.5f, 0.44f, 0.28f, 0.07f, "NEXT WORLD", "PauseController.js")
        uiButton(s, clear, "BtnVictoryNext", 0.5f, 0.44f, 0.30f, 0.07f, "RETURN TO MENU", "PauseController.js")
        uiButton(s, clear, "BtnClearMenu", 0.5f, 0.35f, 0.26f, 0.06f, "MAIN MENU", "PauseController.js")

        // ---- fade overlay (rendered last)
        val fadeCanvas = uiRoot(s, "FadeCanvas")
        val fade = obj(s, "Fade", 0f, 0f, parent = fadeCanvas)
        fade.add(UIRect().also { it.anchorX = 0.5f; it.anchorY = 0.5f; it.width = 3f; it.height = 3f })
        fade.add(UIImage().also { it.color = 0xFF05070C.toInt() })
        fade.order = 500
        fade.script("Screen.js")
    }
}
