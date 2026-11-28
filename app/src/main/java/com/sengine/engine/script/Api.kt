package com.sengine.engine.script

import com.sengine.engine.Engine
import com.sengine.engine.core.AssetKind
import com.sengine.engine.core.AssetValidator
import com.sengine.engine.core.Camera2D
import com.sengine.engine.core.Collider2D
import com.sengine.engine.core.Component
import com.sengine.engine.core.GameObject
import com.sengine.engine.core.ParticleEmitter
import com.sengine.engine.core.PrefabAsset
import com.sengine.engine.core.Rigidbody2D
import com.sengine.engine.core.SceneSerializer
import com.sengine.engine.core.SpriteRenderer
import com.sengine.engine.core.TextRenderer
import com.sengine.project.Project
import org.json.JSONObject
import org.mozilla.javascript.Context
import java.io.File
import kotlin.math.sqrt

/*
 * Objects exposed to JavaScript. Getter/setter pairs become JS properties
 * (e.g. getX()/setX() -> transform.x).
 */

class SObject(private val go: GameObject, private val engine: Engine, private val sys: ScriptSystem) {
    fun getId(): Double = go.id.toDouble()
    fun getName(): String = go.name
    fun setName(v: String) { go.name = v }
    fun getTag(): String = go.tag
    fun setTag(v: String) { go.tag = v }
    fun getActive(): Boolean = go.active
    fun setActive(v: Boolean) { go.active = v }
    fun getOrder(): Double = go.order.toDouble()
    fun setOrder(v: Double) { go.order = v.toInt() }

    fun getX(): Double = go.x.toDouble()
    fun setX(v: Double) { go.x = v.toFloat() }
    fun getY(): Double = go.y.toDouble()
    fun setY(v: Double) { go.y = v.toFloat() }
    fun getRotation(): Double = go.rotation.toDouble()
    fun setRotation(v: Double) { go.rotation = v.toFloat() }
    fun getScaleX(): Double = go.scaleX.toDouble()
    fun setScaleX(v: Double) { go.scaleX = v.toFloat() }
    fun getScaleY(): Double = go.scaleY.toDouble()
    fun setScaleY(v: Double) { go.scaleY = v.toFloat() }
    fun getWorldX(): Double = go.computeWorld().tx.toDouble()
    fun getWorldY(): Double = go.computeWorld().ty.toDouble()

    fun setPosition(x: Double, y: Double) { go.x = x.toFloat(); go.y = y.toFloat() }
    fun setWorldPosition(x: Double, y: Double) { go.setWorldPosition(x.toFloat(), y.toFloat()) }
    fun move(dx: Double, dy: Double) { go.x += dx.toFloat(); go.y += dy.toFloat() }
    fun rotate(deg: Double) { go.rotation += deg.toFloat() }

    // physics
    private val rb3 get() = go.getAny<com.sengine.engine.core.Rigidbody3D>()
    fun getVx(): Double = (rb3?.vx ?: go.getAny<Rigidbody2D>()?.vx ?: 0f).toDouble()
    fun setVx(v: Double) { rb3?.let { it.vx = v.toFloat(); return }; go.getAny<Rigidbody2D>()?.vx = v.toFloat() }
    fun getVy(): Double = (rb3?.vy ?: go.getAny<Rigidbody2D>()?.vy ?: 0f).toDouble()
    fun setVy(v: Double) { rb3?.let { it.vy = v.toFloat(); return }; go.getAny<Rigidbody2D>()?.vy = v.toFloat() }
    fun getVz(): Double = (rb3?.vz ?: 0f).toDouble()
    fun setVz(v: Double) { rb3?.vz = v.toFloat() }
    fun isGrounded(): Boolean = rb3?.grounded ?: go.getAny<Rigidbody2D>()?.grounded ?: false
    fun addForce(fx: Double, fy: Double) {
        rb3?.let { it.vx += (fx / it.mass).toFloat(); it.vy += (fy / it.mass).toFloat(); return }
        val rb = go.getAny<Rigidbody2D>() ?: return
        rb.vx += (fx / rb.mass).toFloat(); rb.vy += (fy / rb.mass).toFloat()
    }
    fun addForce(fx: Double, fy: Double, fz: Double) {
        val rb = rb3 ?: return addForce(fx, fy)
        rb.vx += (fx / rb.mass).toFloat(); rb.vy += (fy / rb.mass).toFloat(); rb.vz += (fz / rb.mass).toFloat()
    }
    /** Instant velocity change (kg*m/s divided by mass) — punches, bullets, knocks. */
    fun addImpulse(fx: Double, fy: Double) {
        rb3?.let { it.vx += (fx / it.mass).toFloat(); it.vy += (fy / it.mass).toFloat(); return }
        val rb = go.getAny<Rigidbody2D>() ?: return
        rb.vx += (fx / rb.mass).toFloat(); rb.vy += (fy / rb.mass).toFloat()
    }
    fun addImpulse(fx: Double, fy: Double, fz: Double) {
        val rb = rb3 ?: return addImpulse(fx, fy)
        rb.vx += (fx / rb.mass).toFloat(); rb.vy += (fy / rb.mass).toFloat(); rb.vz += (fz / rb.mass).toFloat()
    }
    /** Normal of the surface under this 3D body ([x,y,z], up when airborne). */
    fun getGroundNormal(): Any? {
        val rb = rb3 ?: return sys.newArray(listOf(0.0, 1.0, 0.0))
        return sys.newArray(listOf(rb.groundNx.toDouble(), rb.groundNy.toDouble(), rb.groundNz.toDouble()))
    }
    /** Sets the collision layer (0..15) of this object's collider. */
    fun setLayer(layer: Int) {
        go.getAny<Collider2D>()?.layer = layer
        go.getAny<com.sengine.engine.core.Collider3D>()?.layer = layer
    }
    /** Sets the collision mask bits of this object's collider. */
    fun setMask(mask: Int) {
        go.getAny<Collider2D>()?.mask = mask and 0xFFFF
        go.getAny<com.sengine.engine.core.Collider3D>()?.mask = mask and 0xFFFF
    }
    fun setVelocity(vx: Double, vy: Double) {
        rb3?.let { it.vx = vx.toFloat(); it.vy = vy.toFloat(); return }
        val rb = go.getAny<Rigidbody2D>() ?: return
        rb.vx = vx.toFloat(); rb.vy = vy.toFloat()
    }
    fun setVelocity(vx: Double, vy: Double, vz: Double) {
        val rb = rb3 ?: return setVelocity(vx, vy)
        rb.vx = vx.toFloat(); rb.vy = vy.toFloat(); rb.vz = vz.toFloat()
    }

    // ---- 3D transform
    fun getZ(): Double = go.z.toDouble()
    fun setZ(v: Double) { go.z = v.toFloat() }
    fun getRotX(): Double = go.rotX.toDouble()
    fun setRotX(v: Double) { go.rotX = v.toFloat() }
    fun getRotY(): Double = go.rotY.toDouble()
    fun setRotY(v: Double) { go.rotY = v.toFloat() }
    fun getRotZ(): Double = go.rotation.toDouble()
    fun setRotZ(v: Double) { go.rotation = v.toFloat() }
    fun getScaleZ(): Double = go.scaleZ.toDouble()
    fun setScaleZ(v: Double) { go.scaleZ = v.toFloat() }
    fun getWorldZ(): Double = go.computeWorld3()[14].toDouble()
    fun setPosition(x: Double, y: Double, z: Double) { go.x = x.toFloat(); go.y = y.toFloat(); go.z = z.toFloat() }
    fun move(dx: Double, dy: Double, dz: Double) { go.x += dx.toFloat(); go.y += dy.toFloat(); go.z += dz.toFloat() }
    fun rotate(rx: Double, ry: Double, rz: Double) { go.rotX += rx.toFloat(); go.rotY += ry.toFloat(); go.rotation += rz.toFloat() }
    fun distanceTo3(o: SObject): Double {
        val a = go.computeWorld3(); val b = o.go.computeWorld3()
        val dx = a[12] - b[12]; val dy = a[13] - b[13]; val dz = a[14] - b[14]
        return Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble())
    }
    /** Local forward (-Z) direction in world space as [x, y, z]. */
    fun forward(): Any? {
        val d = com.sengine.engine.math.Mat4.dir(go.computeWorld3(), 0f, 0f, -1f)
        return sys.newArray(listOf(d[0].toDouble(), d[1].toDouble(), d[2].toDouble()))
    }

    // ---- animation
    fun play(clip: String) {
        val a = go.getAny<com.sengine.engine.core.Animator>() ?: return
        if (a.current == clip && a.playing && !a.finished) return
        a.current = clip; a.time = 0f; a.frame = 0; a.finished = false; a.playing = true
    }
    fun stopAnimation() { go.getAny<com.sengine.engine.core.Animator>()?.playing = false }
    fun getAnimation(): String = go.getAny<com.sengine.engine.core.Animator>()?.current ?: ""
    fun isAnimationFinished(): Boolean = go.getAny<com.sengine.engine.core.Animator>()?.finished ?: true
    fun setAnimSpeed(v: Double) { go.getAny<com.sengine.engine.core.Animator>()?.speed = v.toFloat() }

    // ---- Phase 3 track-based 3D / rigged animation
    fun playModelAnimation(clip: String) {
        val a = go.getAny<com.sengine.engine.core.ModelAnimator>() ?: go.add(com.sengine.engine.core.ModelAnimator())
        a.clip = clip; a.time = 0f; a.playing = true
    }
    fun stopModelAnimation() { go.getAny<com.sengine.engine.core.ModelAnimator>()?.playing = false }
    fun setModelAnimationSpeed(v: Double) { go.getAny<com.sengine.engine.core.ModelAnimator>()?.speed = v.toFloat().coerceIn(0f, 8f) }
    fun setModelAnimationTime(v: Double) { go.getAny<com.sengine.engine.core.ModelAnimator>()?.time = v.toFloat().coerceAtLeast(0f) }

    // ---- rendering
    fun setShaderParam(v: Double) {
        go.getAny<com.sengine.engine.core.MeshRenderer>()?.shaderParam = v.toFloat()
        go.getAny<SpriteRenderer>()?.shaderParam = v.toFloat()
        go.getAny<com.sengine.engine.core.UIImage>()?.shaderParam = v.toFloat()
    }
    /** Applies a .mat asset to this object's mesh or sprite renderer. */
    fun setMaterial(name: String) {
        go.getAny<com.sengine.engine.core.MeshRenderer>()?.material = name
        go.getAny<SpriteRenderer>()?.material = name
    }
    /** Selects a named UV rectangle from the SpriteRenderer's .atlas asset. */
    fun setSpriteFrame(name: String) { go.getAny<SpriteRenderer>()?.frame = name }
    /** Assigns a .ttf/.otf asset to TextRenderer and UIText components. */
    fun setFont(name: String) {
        go.getAny<TextRenderer>()?.font = name
        go.getAny<com.sengine.engine.core.UIText>()?.font = name
    }
    /** Light cone angle in degrees; also switches the Light to Spot mode. */
    fun setSpotCone(deg: Double) {
        go.getAny<com.sengine.engine.core.Light>()?.let {
            it.kind = 2
            it.coneAngle = deg.toFloat().coerceIn(1f, 89f)
        }
    }
    /** Switches Camera3D to orthographic projection with the given half-height. */
    fun setOrthoSize(v: Double) {
        go.getAny<com.sengine.engine.core.Camera3D>()?.let {
            it.projection = 1
            it.orthoSize = v.toFloat().coerceAtLeast(0.01f)
        }
    }
    fun setMeshColor(hex: String) {
        val c = try { Component.parseColor(hex) } catch (e: Exception) { return }
        go.getAny<com.sengine.engine.core.MeshRenderer>()?.color = c
    }
    /** True when the two objects' real colliders intersect (box/circle, offsets, scale). */
    fun overlaps(other: SObject): Boolean = engine.physics.overlaps(go, other.go)

    // rendering
    fun getText(): String = go.getAny<TextRenderer>()?.text ?: go.getAny<com.sengine.engine.core.UIText>()?.text ?: ""
    fun setText(v: Any?) {
        val text = Context.toString(v)
        go.getAny<TextRenderer>()?.text = text
        go.getAny<com.sengine.engine.core.UIText>()?.text = text
    }
    fun getUIText(): String = go.getAny<com.sengine.engine.core.UIText>()?.text ?: go.getAny<TextRenderer>()?.text ?: ""
    fun setUIText(v: Any?) {
        val text = Context.toString(v)
        go.getAny<com.sengine.engine.core.UIText>()?.text = text
        go.getAny<TextRenderer>()?.text = text
    }
    fun getUIProgress(): Double = go.getAny<com.sengine.engine.core.UIProgressBar>()?.value?.toDouble() ?: 0.0
    fun setUIProgress(v: Double) { go.getAny<com.sengine.engine.core.UIProgressBar>()?.value = v.toFloat() }
    // Rhino treats getUIProgress as the property "UIProgress"; lower-case aliases
    // make the documented self.uiProgress / self.uiText names work as expected.
    fun getUiProgress(): Double = getUIProgress()
    fun setUiProgress(v: Double) = setUIProgress(v)
    fun getUiText(): String = getUIText()
    fun setUiText(v: Any?) = setUIText(v)
    fun isUIClicked(): Boolean = go.getAny<com.sengine.engine.core.UIButton>()?.clicked ?: false
    fun setUIImage(name: String) { go.getAny<com.sengine.engine.core.UIImage>()?.texture = name }
    fun setUIVisible(v: Boolean) {
        listOfNotNull<Component>(
            go.getAny<com.sengine.engine.core.UIRect>(), go.getAny<com.sengine.engine.core.UIImage>(),
            go.getAny<com.sengine.engine.core.UIText>(), go.getAny<com.sengine.engine.core.UIButton>(),
            go.getAny<com.sengine.engine.core.UIProgressBar>(),
        ).forEach { it.enabled = v }
    }
    /** Sets a UI rect's anchor and size as canvas fractions. */
    fun setUIRect(x: Double, y: Double, w: Double, h: Double) {
        go.getAny<com.sengine.engine.core.UIRect>()?.let {
            it.anchorX = x.toFloat().coerceIn(-1f, 2f)
            it.anchorY = y.toFloat().coerceIn(-1f, 2f)
            it.width = w.toFloat().coerceIn(0f, 4f)
            it.height = h.toFloat().coerceIn(0f, 4f)
        }
    }
    fun getTile(col: Int, row: Int): Double = go.getAny<com.sengine.engine.core.Tilemap>()?.getTile(col, row)?.toDouble() ?: -1.0
    fun setTile(col: Int, row: Int, id: Int): Boolean = go.getAny<com.sengine.engine.core.Tilemap>()?.setTile(col, row, id) ?: false
    fun tileAtWorld(x: Double, y: Double): Double =
        go.getAny<com.sengine.engine.core.Tilemap>()?.tileAtWorld(x.toFloat(), y.toFloat())?.toDouble() ?: -1.0
    /** Replaces the Collider2D with a convex polygon described by "x,y; x,y; ...". */
    fun setColliderVertices(vertices: String) {
        go.getAny<Collider2D>()?.let {
            it.shape = 2
            it.vertices = vertices
        }
    }
    fun setJointLength(v: Double) { go.getAny<com.sengine.engine.core.Joint2D>()?.length = v.toFloat().coerceAtLeast(0.01f) }
    fun getJointLength(): Double = go.getAny<com.sengine.engine.core.Joint2D>()?.length?.toDouble() ?: 0.0
    fun setJointTarget(name: String) { go.getAny<com.sengine.engine.core.Joint2D>()?.target = name }
    fun isJointStressed(): Boolean = go.getAny<com.sengine.engine.core.Joint2D>()?.stressed ?: false
    fun isJointBroken(): Boolean = go.getAny<com.sengine.engine.core.Joint2D>()?.broken ?: false
    fun setJointEnabled(v: Boolean) { go.getAny<com.sengine.engine.core.Joint2D>()?.enabled = v }
    fun getColor(): String {
        val c = go.getAny<SpriteRenderer>()?.color ?: go.getAny<TextRenderer>()?.color
            ?: go.getAny<com.sengine.engine.core.Light>()?.color ?: -1
        return String.format("#%08X", c)
    }
    fun setColor(hex: String) {
        val c = try { Component.parseColor(hex) } catch (e: Exception) { return }
        go.getAny<SpriteRenderer>()?.color = c
        go.getAny<TextRenderer>()?.color = c
        go.getAny<com.sengine.engine.core.Light>()?.color = c
        go.getAny<com.sengine.engine.core.UIImage>()?.color = c
        go.getAny<com.sengine.engine.core.UIButton>()?.color = c
        go.getAny<com.sengine.engine.core.UIProgressBar>()?.fillColor = c
    }
    /** Light intensity (0..4 typical). */
    fun setIntensity(v: Double) { go.getAny<com.sengine.engine.core.Light>()?.intensity = v.toFloat() }
    /** Camera3D sky gradient colors, e.g. self.setSky("#FF2A6FD4", "#FFBFD8F0"). */
    fun setSky(top: Any?, horizon: Any?) {
        val cam = go.getAny<com.sengine.engine.core.Camera3D>() ?: return
        try { cam.skyTop = Component.parseColor(Context.toString(top)) } catch (_: Exception) {}
        try { cam.skyHorizon = Component.parseColor(Context.toString(horizon)) } catch (_: Exception) {}
    }
    fun getVisible(): Boolean = go.getAny<SpriteRenderer>()?.enabled
        ?: go.getAny<com.sengine.engine.core.UIImage>()?.enabled
        ?: go.getAny<com.sengine.engine.core.UIButton>()?.enabled
        ?: go.getAny<com.sengine.engine.core.UIText>()?.enabled ?: false
    fun setVisible(v: Boolean) {
        go.getAny<SpriteRenderer>()?.enabled = v
        go.getAny<TextRenderer>()?.enabled = v
        go.getAny<com.sengine.engine.core.UIImage>()?.enabled = v
        go.getAny<com.sengine.engine.core.UIText>()?.enabled = v
        go.getAny<com.sengine.engine.core.UIButton>()?.enabled = v
        go.getAny<com.sengine.engine.core.UIProgressBar>()?.enabled = v
    }
    fun setTexture(name: String) {
        go.getAny<SpriteRenderer>()?.texture = name
        go.getAny<com.sengine.engine.core.UIImage>()?.texture = name
    }
    fun getFlipX(): Boolean = go.getAny<SpriteRenderer>()?.flipX ?: false
    fun setFlipX(v: Boolean) { go.getAny<SpriteRenderer>()?.flipX = v }

    // particles
    fun burst(n: Double) { go.getAny<ParticleEmitter>()?.let { it.pendingBurst += n.toInt() } }
    fun setEmitting(v: Boolean) { go.getAny<ParticleEmitter>()?.emitting = v }

    // camera
    fun getSize(): Double = (go.getAny<Camera2D>()?.size ?: 0f).toDouble()
    fun setSize(v: Double) { go.getAny<Camera2D>()?.size = v.toFloat() }

    // hierarchy & lifecycle
    fun getParent(): Any? = go.parent?.let { sys.toJs(it) }
    fun child(name: String): Any? = engine.scene.childrenOf(go).firstOrNull { it.name == name }?.let { sys.toJs(it) }
    fun destroy() { go.destroyed = true }
    /** Raw engine object — advanced use (pooling, engine helpers). */
    fun unwrap(): GameObject = go
    fun hasComponent(type: String): Boolean = go.components.any { it.type.equals(type, true) }
    fun setComponentEnabled(type: String, v: Boolean) {
        go.components.filter { it.type.equals(type, true) }.forEach { it.enabled = v }
    }
    fun distanceTo(o: SObject): Double {
        val a = go.computeWorld(); val b = o.go.computeWorld()
        val dx = a.tx - b.tx; val dy = a.ty - b.ty
        return sqrt((dx * dx + dy * dy).toDouble())
    }
    fun send(fn: String, arg: Any?): Any? = sys.sendMessage(go, fn, arg)
    fun send(fn: String): Any? = sys.sendMessage(go, fn, null)
    fun `is`(o: SObject?): Boolean = o != null && o.go === go
    override fun toString() = "GameObject(${go.name})"
}

/** Safe, project-local text asset bridge. Binary assets and path traversal are rejected. */
class SAssets(private val engine: Engine, private val sys: ScriptSystem) {
    private fun safeName(name: String): String? {
        if (!Project.isSafeName(name)) return null
        val kind = AssetKind.of(name) ?: return null
        if (kind.binary) return null
        return name
    }

    fun readText(name: String): String? = safeName(name)?.let { engine.project.readAsset(it) }
    fun writeText(name: String, text: String): Boolean {
        val n = safeName(name) ?: return false
        if (AssetValidator.validate(n, text) != null) return false
        return try { engine.project.writeAsset(n, text); true } catch (_: Exception) { false }
    }
    fun exists(name: String): Boolean = safeName(name)?.let { engine.project.assetFile(it).isFile } ?: false
    fun validate(name: String): String? {
        val n = safeName(name) ?: return "invalid text asset name"
        val text = engine.project.readAsset(n) ?: return "missing asset"
        return AssetValidator.validate(n, text)
    }
    /** Lists text assets; pass a kind such as "PREFAB", "SCENE" or "all". */
    fun list(kind: String): Any? {
        val k = if (kind.isBlank() || kind.equals("all", ignoreCase = true)) null
        else AssetKind.ofName(kind) ?: return sys.newArray(emptyList())
        return sys.newArray(engine.project.listAssets(k))
    }
}

class SScene(private val engine: Engine, private val sys: ScriptSystem) {
    private fun prefabName(name: String): String =
        if (name.endsWith(".prefab", ignoreCase = true)) name else "$name.prefab"

    private fun spawnPrefabGo(name: String, x: Float, y: Float, z: Float?): GameObject? {
        val n = prefabName(name)
        val text = engine.project.readAsset(n) ?: run { engine.log(1, "Prefab not found: $n"); return null }
        val copy = PrefabAsset.instantiate(engine.scene, text, x, y, z)
            ?: run { engine.log(1, "Invalid prefab: $n"); return null }
        sys.attach(copy)
        return copy
    }

    /** Instantiates a .prefab asset, preserving its hierarchy and component data. */
    fun spawnPrefab(name: String, x: Double, y: Double): Any? =
        spawnPrefabGo(name, x.toFloat(), y.toFloat(), null)?.let { sys.toJs(it) }
    fun spawnPrefab(name: String, x: Double, y: Double, z: Double): Any? =
        spawnPrefabGo(name, x.toFloat(), y.toFloat(), z.toFloat())?.let { sys.toJs(it) }

    /** Saves the live scene as a reusable .scene snapshot asset. */
    fun saveSnapshot(name: String): Boolean {
        val n = if (name.endsWith(".scene", ignoreCase = true)) name else "$name.scene"
        return SAssets(engine, sys).writeText(n, SceneSerializer.toJson(engine.scene).toString(2))
    }

    fun getName(): String = engine.scene.name
    fun find(name: String): Any? = engine.scene.find(name)?.let { sys.toJs(it) }
    fun findAll(tag: String): Any? =
        sys.newArray(engine.scene.objects.filter { it.tag == tag && !it.destroyed && it.isActiveInHierarchy() }.map { sys.toJs(it) })
    fun count(tag: String): Double =
        engine.scene.objects.count { it.tag == tag && !it.destroyed && it.isActiveInHierarchy() }.toDouble()
    private fun spawnGo(name: String, x: Float, y: Float, z: Float?): GameObject? {
        val template = engine.scene.find(name) ?: run { engine.log(1, "spawn: '$name' not found"); return null }
        val copy = engine.scene.duplicate(template, null)
        copy.active = true
        if (z != null) copy.setWorldPosition3(x, y, z) else copy.setWorldPosition(x, y)
        for (d in listOf(copy) + engine.scene.objects.filter { copy.isAncestorOf(it) }) {
            d.components.forEach { it.resetRuntime() }
        }
        engine.scene.updateTransforms()
        sys.attach(copy)
        return copy
    }
    fun spawn(name: String, x: Double, y: Double): Any? = spawnGo(name, x.toFloat(), y.toFloat(), null)?.let { sys.toJs(it) }
    fun spawn(name: String): Any? {
        val t = engine.scene.find(name) ?: return null
        val w = t.computeWorld()
        return spawn(name, w.tx.toDouble(), w.ty.toDouble())
    }
    fun spawn(name: String, x: Double, y: Double, z: Double): Any? = spawnGo(name, x.toFloat(), y.toFloat(), z.toFloat())?.let { sys.toJs(it) }
    fun shake(amount: Double) = engine.shake(amount.toFloat())

    // ---- camera rig (2D): follow, smooth zoom, level bounds, deadzone
    private fun cam2(): com.sengine.engine.core.Camera2D? = engine.mainCamera()?.get()
    val cameraSize: Double get() = cam2()?.size?.toDouble() ?: 5.0
    val cameraX: Double get() = engine.mainCamera()?.world?.tx?.toDouble() ?: 0.0
    val cameraY: Double get() = engine.mainCamera()?.world?.ty?.toDouble() ?: 0.0
    fun cameraFollow(target: String, smoothing: Double) {
        val c = cam2() ?: return
        c.follow = target; c.smoothing = smoothing.toFloat()
    }
    fun cameraFollow(target: String) = cameraFollow(target, 5.0)
    /** Eases the camera's ortho size towards [size] at [speed] — cinematic zoom. */
    fun cameraZoomTo(size: Double, speed: Double) {
        val c = cam2() ?: return
        c.zoomTarget = size.toFloat().coerceAtLeast(0.1f); c.zoomSpeed = speed.toFloat().coerceAtLeast(0.1f)
    }
    fun cameraZoomTo(size: Double) = cameraZoomTo(size, 4.0)
    /** Clamps the camera centre to a world rectangle (level edges). */
    fun cameraBounds(minX: Double, minY: Double, maxX: Double, maxY: Double) {
        val c = cam2() ?: return
        c.bounds = true
        c.boundMinX = minX.toFloat(); c.boundMinY = minY.toFloat()
        c.boundMaxX = maxX.toFloat(); c.boundMaxY = maxY.toFloat()
    }
    fun cameraDeadzone(radius: Double) { cam2()?.deadzone = radius.toFloat().coerceAtLeast(0f) }
    fun cameraPanTo(x: Double, y: Double) {
        val go = engine.mainCamera() ?: return
        go.setWorldPosition(x.toFloat(), y.toFloat())
    }

    // ---- tilemap access (grid games, procedural edits)
    private fun tilemapComp(name: String): com.sengine.engine.core.Tilemap? =
        engine.scene.find(name)?.get()
    /** Tile id at grid cell, or -1 when empty/out of bounds. */
    fun getTile(map: String, col: Double, row: Double): Double =
        tilemapComp(map)?.getTile(col.toInt(), row.toInt())?.toDouble() ?: -1.0
    /** Paints/removes a tile at grid cell (id -1 erases). */
    fun setTile(map: String, col: Double, row: Double, id: Double) {
        tilemapComp(map)?.setTile(col.toInt(), row.toInt(), id.toInt())
    }
    /** Tile id at a world position across all tilemaps (-1 = none). */
    fun tileAt(x: Double, y: Double): Double {
        for (go in engine.scene.objects) {
            val tm = go.get<com.sengine.engine.core.Tilemap>() ?: continue
            if (!go.isActiveInHierarchy()) continue
            val id = tm.tileAtWorld(x.toFloat(), y.toFloat())
            if (id >= 0) return id.toDouble()
        }
        return -1.0
    }
    /** True when any colliding tilemap blocks the world position. */
    fun solidAt(x: Double, y: Double): Boolean {
        for (go in engine.scene.objects) {
            val tm = go.get<com.sengine.engine.core.Tilemap>() ?: continue
            if (!go.isActiveInHierarchy() || !tm.collide) continue
            val id = tm.tileAtWorld(x.toFloat(), y.toFloat())
            if (id >= 0 && tm.isCollidable(id)) return true
        }
        return false
    }

    // ---- screen info (UI layout from scripts)
    val screenWidth: Double get() = engine.gameView.widthPx.toDouble()
    val screenHeight: Double get() = engine.gameView.heightPx.toDouble()

    /** Calls `fn(arg)` on every object's scripts (event-bus style messaging). */
    fun broadcast(fn: String, arg: Any?): Any? {
        var result: Any? = null
        for (go in engine.scene.objects) result = sys.sendMessage(go, fn, arg) ?: result
        return result
    }
    fun broadcast(fn: String): Any? = broadcast(fn, null)

    // ---- object pooling: pool("Enemy", 16) once, then obtain()/release()
    fun pool(name: String, size: Double) = engine.poolDefine(name, size.toInt())
    fun obtain(name: String, x: Double, y: Double): Any? =
        engine.poolObtain(name, x.toFloat(), y.toFloat(), null)?.let { sys.toJs(it) }
    fun obtain(name: String, x: Double, y: Double, z: Double): Any? =
        engine.poolObtain(name, x.toFloat(), y.toFloat(), z.toFloat())?.let { sys.toJs(it) }
    fun release(o: Any?): Boolean {
        val go = (o as? SObject)?.unwrap() ?: return false
        return engine.poolRelease(go)
    }

    // ---- queries
    /** Sorted multi-hit 2D ray cast: every collider along the ray, nearest first. */
    fun raycastAll2D(ox: Double, oy: Double, dx: Double, dy: Double, maxDist: Double): Any? =
        sys.newArray(engine.physics.raycastAll(engine.scene, ox.toFloat(), oy.toFloat(), dx.toFloat(), dy.toFloat(), maxDist.toFloat())
            .map { sys.toJs(it.second) })
    /** Sorted multi-hit 3D ray cast (colliders + terrain), nearest first. */
    fun raycastAll(ox: Double, oy: Double, oz: Double, dx: Double, dy: Double, dz: Double, maxDist: Double): Any? =
        sys.newArray(engine.physics3D.raycastAll(engine.scene, ox.toFloat(), oy.toFloat(), oz.toFloat(),
            dx.toFloat(), dy.toFloat(), dz.toFloat(), maxDist.toFloat()).map { sys.toJs(it.second) })
    /** All colliders overlapping a world-space circle (optional tag filter). */
    fun overlapCircle(x: Double, y: Double, r: Double): Any? =
        sys.newArray(engine.physics.overlapCircle(engine.scene, x.toFloat(), y.toFloat(), r.toFloat()).map { sys.toJs(it) })
    fun overlapCircle(x: Double, y: Double, r: Double, tag: String): Any? =
        sys.newArray(engine.physics.overlapCircle(engine.scene, x.toFloat(), y.toFloat(), r.toFloat(), tag).map { sys.toJs(it) })
    /** All colliders overlapping a world-space sphere (optional tag filter). */
    fun overlapSphere(x: Double, y: Double, z: Double, r: Double): Any? =
        sys.newArray(engine.physics3D.overlapSphere(engine.scene, x.toFloat(), y.toFloat(), z.toFloat(), r.toFloat()).map { sys.toJs(it) })
    fun overlapSphere(x: Double, y: Double, z: Double, r: Double, tag: String): Any? =
        sys.newArray(engine.physics3D.overlapSphere(engine.scene, x.toFloat(), y.toFloat(), z.toFloat(), r.toFloat(), tag).map { sys.toJs(it) })

    /** 2D ray cast against colliders; returns the first object hit or null. */
    fun raycast2D(ox: Double, oy: Double, dx: Double, dy: Double, maxDist: Double): Any? {
        val l = Math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-9)
        return engine.physics.raycast(engine.scene, ox.toFloat(), oy.toFloat(),
            (dx / l).toFloat(), (dy / l).toFloat(), maxDist.toFloat())?.let { sys.toJs(it) }
    }
    /** World height of the first Terrain at (x, z); 0 when there is none. */
    fun terrainHeight(x: Double, z: Double): Double {
        for (go in engine.scene.objects) {
            if (!go.isActiveInHierarchy()) continue
            val t = go.get<com.sengine.engine.core.Terrain>() ?: continue
            if (!t.enabled) continue
            val h = t.heightAtWorld(x.toFloat(), z.toFloat()) ?: continue
            return h.toDouble()
        }
        return 0.0
    }
    /** Enables distance fog (start, end in world units). */
    fun setFog(start: Double, end: Double) {
        engine.scene.fog = true
        engine.scene.fogStart = start.toFloat()
        engine.scene.fogEnd = end.toFloat()
    }
    fun setFogColor(hex: String) {
        try { engine.scene.fogColor = Component.parseColor(hex) } catch (_: Exception) {}
    }
    /** 3D raycast against Collider3D objects; returns the first object hit or null. */
    fun raycast(ox: Double, oy: Double, oz: Double, dx: Double, dy: Double, dz: Double, maxDist: Double): Any? {
        val l = Math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-9)
        return engine.physics3D.raycast(engine.scene, ox.toFloat(), oy.toFloat(), oz.toFloat(),
            (dx / l).toFloat(), (dy / l).toFloat(), (dz / l).toFloat(), maxDist.toFloat())?.let { sys.toJs(it) }
    }
    fun getCamera3D(): Any? = engine.mainCamera3D()?.let { sys.toJs(it) }
    fun getGravity3D(): Double = engine.scene.gravity3D.toDouble()
    fun setGravity3D(v: Double) { engine.scene.gravity3D = v.toFloat() }
    fun load(sceneName: String) = engine.requestLoadScene(sceneName)
    fun reload() = engine.requestLoadScene(engine.scene.name)
    fun getCamera(): Any? = engine.mainCamera()?.let { sys.toJs(it) }
    fun getGravityX(): Double = engine.scene.gravityX.toDouble()
    fun setGravityX(v: Double) { engine.scene.gravityX = v.toFloat() }
    fun getGravityY(): Double = engine.scene.gravityY.toDouble()
    fun setGravityY(v: Double) { engine.scene.gravityY = v.toFloat() }
}

/** Plain public fields (Rhino exposes them with their exact names, e.g. input.aDown). */
class SInput(private val engine: Engine) {
    @JvmField var axisX = 0.0
    @JvmField var axisY = 0.0
    @JvmField var a = false
    @JvmField var b = false
    @JvmField var aDown = false
    @JvmField var bDown = false
    /** True while the given key code (android.view.KeyEvent.KEYCODE_*) is held. */
    fun key(code: Double): Boolean = engine.input.keys.contains(code.toInt())
    /** True while W (or D-pad up) is held — convenience for movement. */
    @JvmField var up = false
    @JvmField var down = false
    @JvmField var left = false
    @JvmField var right = false
    @JvmField var touching = false
    @JvmField var tapped = false
    @JvmField var touchX = 0.0
    @JvmField var touchY = 0.0

    fun sync() {
        val i = engine.input
        axisX = i.axisX.toDouble(); axisY = i.axisY.toDouble()
        a = i.a; b = i.b; aDown = i.aDown; bDown = i.bDown
        up = i.axisY > 0.5f; down = i.axisY < -0.5f
        left = i.axisX < -0.5f; right = i.axisX > 0.5f
        touching = i.touching; tapped = i.tapped
        touchX = i.touchX.toDouble(); touchY = i.touchY.toDouble()
    }
}

class STime(private val engine: Engine) {
    fun getTime(): Double = engine.time
    fun getFrame(): Double = engine.frame.toDouble()
    fun getFps(): Double = engine.fps.toDouble()
    /** Seconds since the previous frame (the dt passed to update). */
    fun getDelta(): Double = engine.lastDt.toDouble()
    /** Global time scale (0 = paused, 0.5 = slow motion, 2 = fast forward). */
    fun getScale(): Double = engine.timeScale.toDouble()
    fun setScale(v: Double) { engine.timeScale = v.toFloat().coerceIn(0f, 4f) }
}

class SAudio(private val engine: Engine) {
    fun play(name: String) = engine.audio.play(name)
    fun play(name: String, volume: Double) = engine.audio.play(name, volume.toFloat())
    fun beep() = engine.audio.beep()
    fun stopAll() = engine.audio.stopAll()

    // ---- 3D positional audio
    /** Plays a sound at a world position; returns a handle for stop3d/move3d. */
    fun play3d(name: String, x: Double, y: Double, z: Double): Any? =
        engine.audio.play3d(name, x.toFloat(), y.toFloat(), z.toFloat()).toDouble()
    fun play3d(name: String, x: Double, y: Double, z: Double, volume: Double): Any? =
        engine.audio.play3d(name, x.toFloat(), y.toFloat(), z.toFloat(), volume.toFloat()).toDouble()
    fun play3dLoop(name: String, x: Double, y: Double, z: Double): Any? =
        engine.audio.play3d(name, x.toFloat(), y.toFloat(), z.toFloat(), 1f, true).toDouble()
    fun stop3d(handle: Double) = engine.audio.stop3d(handle.toInt())
    fun move3d(handle: Double, x: Double, y: Double, z: Double) =
        engine.audio.move3d(handle.toInt(), x.toFloat(), y.toFloat(), z.toFloat())
    /** Manual listener override (normally the engine follows the camera). */
    fun setListener(x: Double, y: Double, z: Double) =
        engine.audio.setListener(x.toFloat(), y.toFloat(), z.toFloat(), 1f, 0f, 0f)
    fun setFalloff(minDist: Double, maxDist: Double) {
        engine.audio.minDist3 = minDist.toFloat()
        engine.audio.maxDist3 = maxDist.toFloat()
    }

    // ---- music + buses
    fun playMusic(name: String) = engine.audio.playMusic(name)
    fun playMusic(name: String, loop: Boolean) = engine.audio.playMusic(name, loop)
    fun pauseMusic() = engine.audio.pauseMusic()
    fun resumeMusic() = engine.audio.resumeMusic()
    fun stopMusic() = engine.audio.stopMusic()
    fun setMusicVolume(v: Double) { engine.audio.musicVolume = v.toFloat() }
    fun setSfxVolume(v: Double) { engine.audio.sfxVolume = v.toFloat() }
}

class SConsole(private val engine: Engine) {
    fun log(o: Any?) = engine.log(0, Context.toString(o))
    fun warn(o: Any?) = engine.log(1, "⚠ " + Context.toString(o))
    fun error(o: Any?) = engine.log(2, "✖ " + Context.toString(o))
}

/**
 * Persistent key/value storage for the current project (save games, settings,
 * progress). Backed by `storage.json` in the project folder — it travels with
 * project exports. Values may be strings, numbers, booleans or null.
 */
class SStorage(private val engine: Engine) {
    private val map = LinkedHashMap<String, Any?>()
    private var loaded = false

    private fun file(): File = File(engine.project.dir, "storage.json")

    private fun ensure() {
        if (loaded) return
        loaded = true
        try {
            val f = file()
            if (!f.isFile) return
            val o = JSONObject(f.readText())
            for (k in o.keys()) {
                val v = o.get(k)
                map[k] = if (v === JSONObject.NULL) null else v
            }
        } catch (_: Exception) {
            engine.log(1, "storage: could not load save data")
        }
    }

    private fun persist() {
        try {
            val o = JSONObject()
            for ((k, v) in map) o.put(k, v ?: JSONObject.NULL)
            val f = file()
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, ".storage.json.tmp")
            tmp.writeText(o.toString())
            if (f.exists()) f.delete()
            tmp.renameTo(f)
        } catch (e: Exception) {
            engine.log(1, "storage: save failed (${e.message})")
        }
    }

    private fun norm(v: Any?): Any? = when (v) {
        null, is String, is Boolean, is Int, is Long, is Double, is Float -> v
        is Number -> v.toDouble()
        else -> Context.toString(v)
    }

    fun set(key: String, value: Any?) { ensure(); map[key] = norm(value); persist() }
    fun get(key: String): Any? { ensure(); return map[key] }
    fun getNumber(key: String, def: Double): Double =
        (get(key) as? Number)?.toDouble() ?: def
    fun getString(key: String, def: String): String =
        (get(key) as? String) ?: def
    fun getBool(key: String, def: Boolean): Boolean =
        (get(key) as? Boolean) ?: def
    fun has(key: String): Boolean { ensure(); return map.containsKey(key) }
    fun remove(key: String) { ensure(); map.remove(key); persist() }
    fun clear() { ensure(); map.clear(); persist() }
    fun keys(): Array<String> { ensure(); return map.keys.toTypedArray() }
    fun count(): Double { ensure(); return map.size.toDouble() }
}
