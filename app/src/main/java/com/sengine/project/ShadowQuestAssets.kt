package com.sengine.project

import com.sengine.engine.anim.AnimationClip
import com.sengine.engine.render.PngCodec
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * SHADOW QUEST — procedural pixel-art pipeline.
 *
 * Everything the game draws is generated here at build time with a shared
 * indexed palette and a single 16x16 "hand pixeled" authoring grid, then
 * written to the project as PNG + .anim assets. No Android Bitmap calls are
 * used, so the very same art is produced on device and in headless tests.
 *
 * Worlds: 1 Enchanted Forest · 2 Dark Cave · 3 Forgotten Desert ·
 *         4 Frozen Mountains · 5 Shadow King's Castle
 */
object ShadowQuestAssets {

    // ---------------------------------------------------------------- palette
    /** Global 9-colour ramp shared by every world, so the art reads as one game. */
    val PAL = mapOf(
        '.' to 0x00000000,
        'k' to 0xFF10101C.toInt(), // outline / deepest shadow
        'K' to 0xFF1E2135.toInt(), // dark cloth
        'w' to 0xFFF6F2E8.toInt(), // highlight
        'W' to 0xFFD9D4C8.toInt(), // light metal
        's' to 0xFFE9B08C.toInt(), // skin
        'S' to 0xFFB97A5C.toInt(), // skin shadow
        'm' to 0xFF7A8394.toInt(), // mid grey
        'M' to 0xFF3D4557.toInt(), // dark grey
        // world accents
        'a' to 0xFF59C16B.toInt(), 'A' to 0xFF2E8B57.toInt(), 'z' to 0xFF17331F.toInt(),
        'b' to 0xFF4A7BC8.toInt(), 'B' to 0xFF2A4A80.toInt(),
        'c' to 0xFF7B5CD6.toInt(), 'C' to 0xFF4A2F8C.toInt(),
        'd' to 0xFFD9C27A.toInt(), 'D' to 0xFF9C8543.toInt(),
        'e' to 0xFFE0663F.toInt(), 'E' to 0xFF8E2E16.toInt(),
        'f' to 0xFF7FD6E8.toInt(), 'F' to 0xFF3A8FA8.toInt(),
        'o' to 0xFFEF8B3C.toInt(), 'O' to 0xFFB3561B.toInt(),
        'p' to 0xFFC05CC8.toInt(), 'P' to 0xFF6C2A78.toInt(),
        'x' to 0xFF8A5A32.toInt(), 'X' to 0xFF4E3120.toInt(),
    )

    private fun ink(ch: Char): Int = PAL[ch] ?: 0

    // ---------------------------------------------------------------- worlds
    enum class World(val id: Int, val title: String, val subtitle: String, val accent: Int) {
        FOREST(1, "ENCHANTED FOREST", "The Whispering Woods", 0xFF59C16B.toInt()),
        CAVE(2, "DARK UNDERGROUND CAVE", "Halls of the Deep", 0xFF7B8CE0.toInt()),
        DESERT(3, "FORGOTTEN DESERT", "Sands of the Old Kings", 0xFFE7C36A.toInt()),
        FROZEN(4, "FROZEN MOUNTAINS", "Peaks of Endless Night", 0xFF7FD6E8.toInt()),
        CASTLE(5, "SHADOW KING'S CASTLE", "The Final Throne", 0xFFC05CC8.toInt()),
    }

    // ================================================================ helpers

    private class Canvas(val w: Int, val h: Int) {
        val px = IntArray(w * h)
        fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        fun get(x: Int, y: Int): Int = if (x in 0 until w && y in 0 until h) px[y * w + x] else 0
        fun blend(x: Int, y: Int, c: Int, a: Float) {
            if (x !in 0 until w || y !in 0 until h) return
            val d = px[y * w + x]
            val da = (d ushr 24) and 255
            val na = ((c ushr 24) and 255) * a.coerceIn(0f, 1f)
            val outA = na + da * (1f - na / 255f)
            if (outA <= 0f) { px[y * w + x] = 0; return }
            fun mix(c1: Int, c2: Int, s: Int): Int {
                val v1 = (c1 shr s) and 255; val v2 = (c2 shr s) and 255
                return (((v1 * na + v2 * da * (1f - na / 255f)) / outA)).toInt().coerceIn(0, 255)
            }
            px[y * w + x] = (outA.toInt().coerceIn(0, 255) shl 24) or (mix(c, d, 16) shl 16) or (mix(c, d, 8) shl 8) or mix(c, d, 0)
        }
        fun rect(x: Int, y: Int, ww: Int, hh: Int, c: Int) {
            for (yy in y until y + hh) for (xx in x until x + ww) set(xx, yy, c)
        }
        fun copyFrom(o: Canvas, ox: Int, oy: Int) {
            for (y in 0 until o.h) for (x in 0 until o.w) {
                val c = o.get(x, y)
                if ((c ushr 24) and 255 > 0) set(ox + x, oy + y, c)
            }
        }
        fun png(): ByteArray = PngCodec.encode(w, h, px)
    }

    private fun rgb(r: Int, g: Int, b: Int, a: Int = 255): Int =
        (a.coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    private fun shade(c: Int, f: Float): Int {
        fun ch(s: Int) = (((c shr s) and 255) * f).toInt().coerceIn(0, 255)
        return (c and 0xFF000000.toInt()) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((((a shr s) and 255) * (1 - t)) + (((b shr s) and 255) * t)).toInt().coerceIn(0, 255)
        return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun hex(c: Int) = String.format("#%08X", c)

    /** Pixel matrix from an ASCII grid + palette. Spaces/'.' are transparent. */
    private fun art(rows: List<String>, pal: Map<Char, Int> = PAL): Canvas {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val c = Canvas(w, h)
        for (y in 0 until h) for (x in 0 until w) {
            val ch = rows[y].getOrElse(x) { '.' }
            if (ch != '.' && ch != ' ') c.set(x, y, pal[ch] ?: 0)
        }
        return c
    }

    /** Horizontal flip of a pixel canvas (for mirrored run frames). */
    private fun flipX(src: Canvas): Canvas {
        val o = Canvas(src.w, src.h)
        for (y in 0 until src.h) for (x in 0 until src.w) o.set(src.w - 1 - x, y, src.get(x, y))
        return o
    }

    /** Slides a canvas by (dx, dy), filling the gap with transparent pixels. */
    private fun offset(src: Canvas, dx: Int, dy: Int): Canvas {
        val o = Canvas(src.w, src.h)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            val c = src.get(x - dx, y - dy)
            if ((c ushr 24) and 255 > 0) o.set(x, y, c)
        }
        return o
    }

    private fun strip(frames: List<Canvas>): Canvas {
        val fw = frames.maxOf { it.w }
        val fh = frames.maxOf { it.h }
        val out = Canvas(fw * frames.size, fh)
        frames.forEachIndexed { i, f -> out.copyFrom(f, i * fw, 0) }
        return out
    }

    private fun writeStrip(p: Project, sheet: String, clip: String, frames: List<Canvas>, fps: Float, loop: Boolean) {
        p.writeBinaryAsset(sheet, strip(frames).png())
        val anim = AnimationClip(sheet, frames.size, 1, (0 until frames.size).toMutableList(), fps, loop)
        p.writeAsset(clip, anim.toJson().toString(2))
    }

    // ================================================================ character
    // 16x16 hero: hooded warrior "Aren" — teal cloak, leather, silver blade.

    private val HERO_HEAD = listOf(
        "................",
        ".....kkkk.......",
        "....kbbbbk......",
        "...kbWbbbbk.....",
        "...kbwbbbbk.....",
        "...kbbbbbbk.....",
        "...ksskssk......",
        "....kssssk......",
    )
    private val HERO_BODY = listOf(
        "...kkKKKKkk.....",
        "..kbbKKKKbbk....",
        "..kbbkKKkbbk....",
        "..ksskKKkssk....",
        "...kkccccck.....",
    )
    private val HERO_LEGS_IDLE = listOf(
        "....kMMk.kMk....",
        "...kMMMk.kMMk...",
        "...kXXXk.kXXXk..",
        "....kkk...kkk...",
    )

    private fun heroIdle(): Canvas = art(HERO_HEAD + HERO_BODY + HERO_LEGS_IDLE)

    private fun heroFrame(bodyRows: List<String>, legRows: List<String>, dy: Int = 0): Canvas =
        art(HERO_HEAD + bodyRows + legRows).let { if (dy == 0) it else offset(it, 0, dy) }

    private fun heroJump(): Canvas = heroFrame(
        listOf("...kkKKKKkk.....", "..kbbKKKKbbk....", "..kbbkKKkbbk....", "..ksskKKkssk....", "...kkccccck....."),
        listOf("...kMMk..kMMk...", "..kXXXk..kXXXk..", "..kkkk....kkk...", "................"),
        dy = -1,
    )

    private fun heroFall(): Canvas = heroFrame(
        listOf("...kkKKKKkk.....", "..kbbKKKKbbk....", "..kbbkKKkbbk....", "..ksskKKkssk....", "...kkccccck....."),
        listOf("....kMMkkMMk....", "...kXXXkkXXXk...", "...kkk...kkk....", "................"),
    )

    private fun heroSlash(i: Int): Canvas {
        val slash = when (i) {
            0 -> listOf("................", ".......ww.......", "......wWWk......", ".....kwWk.......", "................")
            1 -> listOf("..........wwW...", "........wwWWk...", "......wwWk......", "....kwWk........", "..kwwk..........")
            2 -> listOf(".......wwWWWk...", "....wwWWWk......", "..kwwWk.........", "................", "................")
            else -> listOf("....wwWWWk......", "..wwWWk.........", "kwWk............", "................", "................")
        }
        val base = art(HERO_HEAD + HERO_BODY + HERO_LEGS_IDLE)
        base.copyFrom(art(slash), 0, 0)
        // sword blade core
        if (i >= 1) {
            base.set(13, 8, ink('w')); base.set(14, 7, ink('w')); base.set(12, 9, ink('W'))
        }
        return base
    }

    private fun heroHurt(): Canvas {
        val c = heroIdle()
        for (y in 0 until c.h) for (x in 0 until c.w) {
            val p = c.get(x, y)
            if ((p ushr 24) and 255 > 0) c.set(x, y, mix(p, 0xFFFFFFFF.toInt(), 0.55f))
        }
        return c
    }

    // ================================================================ enemies

    private fun slime(f: Int): Canvas {
        // forest slime: squash + stretch with a glossy highlight
        val squash = when (f) { 0 -> 0; 1 -> -1; 2 -> 0; else -> 1 }
        val w = 14 - abs(squash)
        val h = 9 + squash
        val c = Canvas(16, 16)
        val cx = 8
        val baseY = 15
        for (y in 0 until h) {
            val t = y / (h - 1f)
            val half = (w * 0.5f * (0.55f + 0.45f * (1f - t)).coerceIn(0f, 1f)).toInt()
            for (x in cx - half..cx + half - 1) {
                val edge = x == cx - half || x == cx + half - 1
                val col = when {
                    y < 2 -> ink('a')
                    t > 0.78f -> ink('z')
                    else -> if (edge) ink('A') else ink('a')
                }
                c.set(x, baseY - h + 1 + y, col)
            }
        }
        // outline
        for (y in 0 until 16) for (x in 0 until 16) {
            if ((c.get(x, y) ushr 24) and 255 == 0) continue
            if ((c.get(x - 1, y) ushr 24) and 255 == 0 || (c.get(x + 1, y) ushr 24) and 255 == 0 ||
                (c.get(x, y - 1) ushr 24) and 255 == 0 || (c.get(x, y + 1) ushr 24) and 255 == 0
            ) c.set(x, y, ink('k'))
        }
        // highlight + eyes
        c.set(5, baseY - h + 3, ink('w')); c.set(6, baseY - h + 3, ink('A'))
        if (f != 3) {
            c.set(6, baseY - h + 5, ink('k')); c.set(9, baseY - h + 5, ink('k'))
        }
        return c
    }

    private fun bat(f: Int): Canvas {
        val c = Canvas(16, 16)
        val up = f % 2 == 0
        val wingY = if (up) 4 else 8
        // body
        c.rect(7, 7, 3, 5, ink('P'))
        c.rect(7, 6, 3, 2, ink('c'))
        c.set(7, 10, ink('k')); c.set(9, 10, ink('k'))
        // wings
        val span = if (up) listOf(1 to 3, 2 to 4, 3 to 5, 4 to 6) else listOf(1 to 9, 2 to 8, 3 to 8, 4 to 7)
        for ((dx, y) in span) {
            c.set(7 - dx, y, ink('C')); c.set(7 - dx, y + 1, ink('c'))
            c.set(8 + dx, y, ink('C')); c.set(8 + dx, y + 1, ink('c'))
        }
        c.rect(2, if (up) 2 else 9, 3, 2, ink('C'))
        c.rect(11, if (up) 2 else 9, 3, 2, ink('C'))
        return c
    }

    private fun skeleton(f: Int): Canvas {
        val c = Canvas(16, 16)
        // skull
        c.rect(5, 2, 6, 5, ink('W'))
        c.set(5, 2, 0); c.set(10, 2, 0)
        c.rect(6, 7, 4, 1, ink('m'))
        c.set(6, 4, ink('k')); c.set(9, 4, ink('k')); c.set(7, 6, ink('k')); c.set(8, 6, ink('k'))
        // ribcage
        c.rect(6, 8, 4, 4, ink('W'))
        for (y in 9..11) { c.set(6, y, ink('m')); c.set(9, y, ink('m')) }
        // arms + legs swing
        val sw = f % 2
        c.rect(4, 8 + sw, 1, 4, ink('W'))
        c.rect(11, 9 - sw, 1, 4, ink('W'))
        c.rect(6, 12, 1, 4, ink('W')); c.rect(9, 12, 1, 4, ink('W'))
        c.set(5, 15 + 0 - sw, ink('W')); c.set(10, 15 - 0 + sw - 1, ink('W'))
        // outline
        outline(c, ink('k'))
        return c
    }

    private fun scorpion(f: Int): Canvas {
        val c = Canvas(20, 14)
        val bob = if (f % 2 == 0) 0 else 1
        // body
        c.rect(5, 7 + bob, 8, 4, ink('d'))
        c.rect(5, 7 + bob, 8, 1, ink('D'))
        // claws
        c.rect(2, 8 + bob, 3, 2, ink('d')); c.rect(15, 8 + bob, 3, 2, ink('d'))
        c.set(1, 9 + bob, ink('D')); c.set(18, 9 + bob, ink('D'))
        // tail
        val ty = if (f % 2 == 0) 3 else 5
        c.rect(15, ty, 2, 2, ink('D')); c.rect(13, ty - 2, 2, 2, ink('d')); c.rect(11, ty - 3, 2, 2, ink('e'))
        // legs
        for (i in 0 until 3) { c.set(6 + i * 2, 12, ink('X')); c.set(7 + i * 2, 13, ink('X')) }
        // eyes
        c.set(5, 8 + bob, ink('k')); c.set(6, 8 + bob, ink('k'))
        return c
    }

    private fun mummy(f: Int): Canvas {
        val c = Canvas(16, 18)
        val sw = if (f % 2 == 0) 0 else 1
        c.rect(5, 2, 6, 6, ink('W'))
        c.rect(4, 8, 8, 7, ink('W'))
        for (y in 2 until 15 step 2) c.rect(4, y, 8, 1, ink('m'))
        c.set(6, 5, ink('k')); c.set(9, 5, ink('k'))
        c.rect(3, 9 + sw, 2, 4, ink('W'))
        c.rect(11, 9 - sw, 2, 4, ink('W'))
        c.rect(5, 15, 2, 3, ink('W')); c.rect(9, 15, 2, 3, ink('W'))
        outline(c, ink('k'))
        return c
    }

    private fun yeti(f: Int): Canvas {
        val c = Canvas(20, 20)
        val step = if (f % 2 == 0) 0 else 1
        c.rect(4, 2, 12, 13, ink('W'))
        c.rect(6, 0, 8, 3, ink('W'))
        // face
        c.rect(7, 4, 6, 5, ink('s'))
        c.set(8, 6, ink('k')); c.set(11, 6, ink('k'))
        c.rect(8, 8, 4, 1, ink('k'))
        // fur
        for (x in 4 until 16 step 2) { c.set(x, 15, ink('m')); c.set(x + 1, 16, ink('m')) }
        c.rect(3, 6, 1, 7, ink('W')); c.rect(16, 7, 1, 7, ink('W'))
        c.rect(6, 15, 3, 4, ink('W')); c.rect(11, 15, 3, 4, ink('W'))
        if (step == 1) { c.rect(6, 19, 3, 1, ink('k')); c.rect(11, 17, 3, 1, ink('k')) }
        outline(c, ink('k'))
        return c
    }

    private fun wraith(f: Int): Canvas {
        val c = Canvas(16, 20)
        val sway = if (f % 2 == 0) 0 else 1
        for (y in 2 until 18) {
            val t = y / 17f
            val half = (5 * (1f - t * 0.45f)).toInt()
            val off = if (y > 12) sway else 0
            for (x in 8 - half + off..8 + half - 0 + off) c.set(x, y, if (t < 0.35f) ink('P') else ink('p'))
        }
        c.rect(6, 4, 5, 3, ink('k'))
        c.set(7, 5, ink('e')); c.set(9, 5, ink('e'))
        c.rect(3, 8, 2, 5, ink('P')); c.rect(12, 8, 2, 5, ink('P'))
        fade(c, 13, 20)
        return c
    }

    private fun fade(c: Canvas, fromY: Int, toY: Int) {
        for (y in fromY until toY) {
            val a = (1f - (y - fromY) / (toY - fromY).toFloat()).coerceIn(0f, 1f)
            for (x in 0 until c.w) {
                val p = c.get(x, y)
                val pa = (p ushr 24) and 255
                if (pa == 0) continue
                c.set(x, y, (p and 0x00FFFFFF) or ((pa * a).toInt() shl 24))
            }
        }
    }

    // ---------------------------------------------------------------- bosses

    private fun forestGuardian(f: Int): Canvas {
        // "Elder Treant" — 48x48
        val c = Canvas(48, 48)
        val sway = if (f % 2 == 0) 0 else 1
        // trunk
        for (y in 20 until 46) {
            val half = 7 + (y - 20) / 6
            for (x in 24 - half until 24 + half) c.set(x, y, if (x < 24) ink('X') else ink('x'))
        }
        // glowing runes on the trunk
        for (i in 0 until 4) { c.set(20 + (i % 2) * 8, 26 + i * 4, ink('a')); c.set(21 + (i % 2) * 8, 26 + i * 4, ink('w')) }
        // canopy
        val blobs = listOf(24 to 12, 14 to 16, 34 to 16, 24 to 6 + sway, 18 to 9, 30 to 9)
        for ((bx, by) in blobs) {
            for (y in -7..7) for (x in -7..7) {
                if (x * x + y * y > 49) continue
                val d = sqrt((x * x + y * y).toFloat()) / 7f
                val col = when {
                    d > 0.86f -> ink('z')
                    (x + y) < -4 -> ink('a')
                    else -> ink('A')
                }
                c.set(bx + x, by + y, col)
            }
        }
        // face
        c.rect(18, 24, 4, 4, ink('k')); c.rect(28, 24, 4, 4, ink('k'))
        c.set(19, 25, ink('e')); c.set(29, 25, ink('e'))
        c.rect(21, 32, 8, 2, ink('k'))
        // branch arms
        for (i in 0 until 6) {
            c.set(17 - i, 24 + i + sway, ink('x'))
            c.set(31 + i, 24 + i + sway, ink('X'))
        }
        return c
    }

    private fun caveWarden(f: Int): Canvas {
        // "Gloom Golem" — crystal plated brute, 48x48
        val c = Canvas(48, 48)
        val bob = if (f % 2 == 0) 0 else 1
        c.rect(12, 16 + bob, 24, 24, ink('m'))
        c.rect(14, 12 + bob, 20, 6, ink('m'))
        c.rect(12, 16 + bob, 24, 3, ink('m'))
        // crystals
        for ((x, y, h) in listOf(Triple(16, 10, 8), Triple(24, 6, 12), Triple(32, 10, 8))) {
            for (i in 0 until h) {
                val half = max(0, 2 - i / 3)
                for (dx in -half..half) c.set(x + dx, y + bob + i, if (dx == 0) ink('C') else ink('c'))
            }
        }
        // eyes
        c.rect(18, 22 + bob, 4, 3, ink('c')); c.rect(28, 22 + bob, 4, 3, ink('c'))
        c.set(19, 23 + bob, ink('w')); c.set(29, 23 + bob, ink('w'))
        // arms
        c.rect(6, 20 + bob, 6, 16, ink('m')); c.rect(36, 20 + bob, 6, 16, ink('m'))
        c.rect(6, 32 + bob, 6, 4, ink('M')); c.rect(36, 32 + bob, 6, 4, ink('M'))
        // legs
        c.rect(16, 40 + bob, 7, 7, ink('M')); c.rect(25, 40 + bob, 7, 7, ink('M'))
        return c
    }

    private fun sandWyrm(f: Int): Canvas {
        // "Dune Wyrm" — 56x40 serpent
        val c = Canvas(56, 40)
        val pts = listOf(6 to 26, 13 to 18, 20 to 24, 27 to 14, 34 to 20, 41 to 12, 48 to 16)
        for ((i, pt) in pts.withIndex()) {
            val (x, y) = pt
            val r = if (i == pts.size - 1) 7 else 5 - (i / 2)
            for (yy in -r..r) for (xx in -r..r) {
                if (xx * xx + yy * yy > r * r) continue
                c.set(x + xx + (if (f % 2 == 0) 0 else 0), y + yy, if (yy < 0) ink('D') else ink('d'))
            }
        }
        // head
        c.rect(44, 8, 11, 9, ink('d'))
        c.rect(46, 10, 3, 3, ink('k')); c.rect(51, 10, 3, 3, ink('e'))
        c.rect(45, 15, 8, 2, ink('X'))
        c.set(45, 16, ink('w')); c.set(52, 16, ink('w'))
        // spines
        for (i in 0 until 6) c.set(10 + i * 6, 6 + (i % 3) * 2, ink('O'))
        return c
    }

    private fun iceQueen(f: Int): Canvas {
        // "Frost Sentinel" — 44x48
        val c = Canvas(44, 48)
        val float = if (f % 2 == 0) 0 else 1
        // cloak
        for (y in 16 until 46) {
            val half = 12 + (y - 16) / 5
            for (x in 22 - half until 22 + half) c.set(x, y + float, if (x < 22) ink('F') else ink('f'))
        }
        fade(c, 38, 47)
        // torso + head
        c.rect(16, 14 + float, 12, 10, ink('W'))
        c.rect(18, 6 + float, 8, 8, ink('W'))
        c.rect(19, 8 + float, 6, 3, ink('f'))
        c.set(20, 9 + float, ink('w')); c.set(23, 9 + float, ink('w'))
        // crown
        for (i in 0 until 5) c.rect(17 + i * 2, 3 + float + (if (i % 2 == 0) 0 else 1), 1, 3, ink('f'))
        // ice shards
        for ((x, y) in listOf(6 to 22, 38 to 24, 10 to 34, 34 to 32)) {
            for (i in 0 until 6) { c.set(x, y - i, ink('f')); if (i < 3) c.set(x + 1, y - i, ink('F')) }
        }
        return c
    }

    private fun shadowKing(f: Int): Canvas {
        // "The Shadow King" — 52x52, final boss
        val c = Canvas(52, 52)
        val float = if (f % 2 == 0) 0 else 1
        // cloak
        for (y in 14 until 51) {
            val half = 10 + (y - 14) / 4
            for (x in 26 - half until 26 + half) {
                val edge = x < 26 - half + 3 || x > 26 + half - 4
                c.set(x, y + float, if (edge) ink('P') else ink('p'))
            }
        }
        fade(c, 44, 52)
        // armour
        c.rect(16, 16 + float, 20, 16, ink('K'))
        c.rect(20, 20 + float, 12, 3, ink('e'))
        c.rect(22, 26 + float, 8, 6, ink('M'))
        // head + crown
        c.rect(20, 6 + float, 12, 11, ink('K'))
        c.rect(22, 10 + float, 3, 3, ink('e')); c.rect(27, 10 + float, 3, 3, ink('e'))
        for (i in 0 until 5) c.rect(19 + i * 3, 0 + float, 2, 6, ink('d'))
        c.rect(19, 5 + float, 17, 2, ink('D'))
        // shoulder spikes
        for (i in 0 until 4) { c.set(14 - i, 18 + float - i, ink('M')); c.set(38 + i, 18 + float - i, ink('M')) }
        // blade
        c.rect(46, 20 + float, 2, 20, ink('W'))
        c.rect(44, 18 + float, 6, 3, ink('m'))
        return c
    }

    private fun outline(c: Canvas, col: Int) {
        val src = Canvas(c.w, c.h)
        for (y in 0 until c.h) for (x in 0 until c.w) src.set(x, y, c.get(x, y))
        for (y in 0 until c.h) for (x in 0 until c.w) {
            if ((src.get(x, y) ushr 24) and 255 != 0) continue
            val n = (src.get(x - 1, y) ushr 24) and 255 != 0 || (src.get(x + 1, y) ushr 24) and 255 != 0 ||
                (src.get(x, y - 1) ushr 24) and 255 != 0 || (src.get(x, y + 1) ushr 24) and 255 != 0
            if (n) c.set(x, y, col)
        }
    }

    // ================================================================ tiles

    /** 16x16 tile textures, hand pixeled then tiled by the tilemap renderer. */
    private fun tileTexture(world: World, variant: Int): Canvas {
        val c = Canvas(16, 16)
        val r = Random(world.id * 97 + variant * 13)
        when (world) {
            World.FOREST -> {
                val dirt = ink('X'); val grass = ink('A'); val grass2 = ink('a')
                for (y in 0 until 16) for (x in 0 until 16) {
                    c.set(x, y, if (r.nextFloat() < 0.18f) shade(dirt, 0.88f) else dirt)
                }
                if (variant < 4) {
                    // row 0 of the atlas: grass-capped surface tiles
                    for (x in 0 until 16) {
                        val top = 3 + (r.nextFloat() * 2).toInt()
                        for (y in 0 until top) c.set(x, y, if (y == 0) grass2 else grass)
                        c.set(x, top, ink('z'))
                    }
                } else {
                    // deeper rows: packed earth with stones, no cap
                    repeat(6) { val px = r.nextInt(16); val py = r.nextInt(16); c.set(px, py, shade(dirt, 1.3f)) }
                    repeat(3) { val px = r.nextInt(16); val py = r.nextInt(16); c.set(px, py, shade(dirt, 0.72f)) }
                }
                repeat(4) { c.set(r.nextInt(16), 6 + r.nextInt(9), shade(dirt, 1.25f)) }
            }
            World.CAVE -> {
                for (y in 0 until 16) for (x in 0 until 16) {
                    val v = 0.72f + (r.nextFloat() * 0.3f)
                    c.set(x, y, shade(ink('M'), v))
                }
                repeat(5) { c.set(r.nextInt(16), r.nextInt(16), ink('m')) }
                repeat(2) { c.set(r.nextInt(16), r.nextInt(16), ink('C')) }
            }
            World.DESERT -> {
                for (y in 0 until 16) for (x in 0 until 16) {
                    val ripple = sin((x + variant * 3) * 0.9f) * 0.06f
                    c.set(x, y, shade(ink('d'), 0.86f + ripple + r.nextFloat() * 0.1f))
                }
                if (variant < 4) for (x in 0 until 16) c.set(x, 0, shade(ink('d'), 1.12f))
                repeat(3) { c.set(r.nextInt(16), r.nextInt(16), ink('D')) }
            }
            World.FROZEN -> {
                for (y in 0 until 16) for (x in 0 until 16) {
                    val ice = mix(ink('F'), ink('f'), r.nextFloat())
                    c.set(x, y, if (r.nextFloat() < 0.1f) ink('w') else ice)
                }
                if (variant < 4) for (x in 0 until 16) c.set(x, 0, ink('w'))
                // cracks
                var cx = r.nextInt(16)
                for (y in 2 until 14) { if (r.nextFloat() < 0.6f) cx = (cx + r.nextInt(3) - 1).coerceIn(0, 15); c.set(cx, y, shade(ink('F'), 0.7f)) }
            }
            World.CASTLE -> {
                for (y in 0 until 16) for (x in 0 until 16) {
                    val brick = ((x / 8) + (y / 8)) % 2 == 0
                    val base = if (brick) ink('K') else shade(ink('K'), 1.2f)
                    c.set(x, y, if (x % 8 == 0 || y % 8 == 0) ink('k') else shade(base, 0.92f + r.nextFloat() * 0.16f))
                }
                if (variant < 4) for (x in 0 until 16) c.set(x, 0, shade(ink('K'), 1.45f))
                repeat(2) { c.set(r.nextInt(16), r.nextInt(16), ink('p')) }
            }
        }
        return c
    }

    // ================================================================ backgrounds

    private fun skyGradient(w: Int, h: Int, stops: List<Int>): Canvas {
        val c = Canvas(w, h)
        val n = stops.size - 1
        for (y in 0 until h) {
            val t = y / (h - 1f) * n
            val i = t.toInt().coerceIn(0, n - 1)
            c.rect(0, y, w, 1, mix(stops[i], stops[i + 1], t - i))
        }
        return c
    }

    /** Distant parallax layer: silhouettes with soft atmospheric fade. */
    private fun parallaxLayer(world: World, w: Int, h: Int, layer: Int): Canvas {
        val c = Canvas(w, h)
        val r = Random(world.id * 31 + layer * 7)
        val base = when (world) {
            World.FOREST -> listOf(0xFF3C6E52.toInt(), 0xFF2A5340.toInt(), 0xFF1B3729.toInt())
            World.CAVE -> listOf(0xFF2B3550.toInt(), 0xFF20283C.toInt(), 0xFF141A28.toInt())
            World.DESERT -> listOf(0xFFB08A55.toInt(), 0xFF8F6B3E.toInt(), 0xFF6B4E2C.toInt())
            World.FROZEN -> listOf(0xFF9FBFD8.toInt(), 0xFF7A9BB8.toInt(), 0xFF55738F.toInt())
            World.CASTLE -> listOf(0xFF3A2B4E.toInt(), 0xFF2A1F3A.toInt(), 0xFF1A1426.toInt())
        }
        val col = base[layer.coerceIn(0, 2)]
        // horizon line pattern per world
        for (x in 0 until w) {
            val t = x / w.toFloat()
            val height = when (world) {
                World.FOREST -> h * 0.30f + (sin(t * 9f) * 8 + sin(t * 23f) * 4)
                World.CAVE -> h * 0.42f + (sin(t * 6f) * 14 + sin(t * 17f) * 6)
                World.DESERT -> h * 0.34f + (sin(t * 4f) * 12 + sin(t * 11f) * 5)
                World.FROZEN -> h * 0.28f + (sin(t * 7f) * 16 + sin(t * 19f) * 7)
                World.CASTLE -> h * 0.36f + (sin(t * 5f) * 6 + sin(t * 13f) * 3)
            }
            for (y in height.toInt() until h) c.set(x, y, shade(col, 1f - (y - height) / h * 0.25f))
        }
        // details
        when (world) {
            World.FOREST -> {
                for (i in 0 until 14) {
                    val x = r.nextInt(w); val th = 30 + r.nextInt(40)
                    for (yy in 0 until th) c.rect(x, (h * 0.3f).toInt() - yy / 2, 3, 1, shade(col, 0.8f))
                    for (dy in 0 until 16) for (dx in -14..14) {
                        if (dx * dx + dy * dy * 2 < 220) c.set(x + dx, (h * 0.3f).toInt() - th / 2 + dy - 8, shade(col, 1.15f))
                    }
                }
            }
            World.CAVE -> {
                for (i in 0 until 24) {
                    val x = r.nextInt(w)
                    val len = 10 + r.nextInt(26)
                    for (y in 0 until len) c.rect(x, y, 1 + (len - y) / 12, 1, shade(col, 1.2f))
                }
                for (i in 0 until 10) c.set(r.nextInt(w), r.nextInt((h * 0.3f).toInt()), ink('C'))
            }
            World.DESERT -> {
                for (i in 0 until 3) {
                    val cx = r.nextInt(w); val cy = (h * 0.18f).toInt()
                    for (dx in -18..18) for (dy in -10..10) {
                        if ((dx * dx) / 324f + (dy * dy) / 100f < 1f) c.set(cx + dx, cy + dy, shade(col, 1.2f))
                    }
                }
            }
            World.FROZEN -> {
                for (i in 0 until 8) {
                    val x = r.nextInt(w); val peak = 40 + r.nextInt(60)
                    for (yy in 0 until peak) {
                        val half = (peak - yy) / 3
                        for (dx in -half..half) c.set(x + dx, (h * 0.3f).toInt() - yy + peak, shade(col, if (yy < peak * 0.2f) 2.2f else 1f))
                    }
                }
            }
            World.CASTLE -> {
                for (i in 0 until 6) {
                    val x = r.nextInt(w)
                    val tw = 14 + r.nextInt(22)
                    c.rect(x, (h * 0.36f).toInt() - 70, tw, 70, shade(col, 0.9f))
                    for (b in 0 until 3) c.rect(x + 2 + b * (tw / 3), (h * 0.36f).toInt() - 76, 4, 8, shade(col, 1.1f))
                    c.set(x + tw / 2, (h * 0.36f).toInt() - 50, ink('o'))
                }
            }
        }
        return c
    }

    private fun fogOverlay(w: Int, h: Int, color: Int): Canvas {
        val c = Canvas(w, h)
        val r = Random(5)
        for (y in 0 until h) {
            val t = y / (h - 1f)
            val a = (255 * (0.12f + 0.5f * t.pow(2))).toInt()
            for (x in 0 until w) {
                val wave = (sin(x * 0.05f + y * 0.12f) * 0.5f + 0.5f) * 0.25f + 0.75f
                c.set(x, y, (color and 0x00FFFFFF) or (((a * wave).toInt().coerceIn(0, 255)) shl 24))
            }
        }
        // soft blobs
        repeat(40) {
            val cx = r.nextInt(w); val cy = r.nextInt(h); val rad = 20 + r.nextInt(60)
            for (dy in -rad..rad) for (dx in -rad..rad) {
                val d = sqrt((dx * dx + dy * dy).toFloat()) / rad
                if (d > 1f) continue
                c.blend(cx + dx, cy + dy, color, (1 - d) * 0.08f)
            }
        }
        return c
    }

    private fun vignette(w: Int, h: Int): Canvas {
        val c = Canvas(w, h)
        for (y in 0 until h) for (x in 0 until w) {
            val nx = (x / (w - 1f) - 0.5f) * 2f
            val ny = (y / (h - 1f) - 0.5f) * 2f
            val d = sqrt(nx * nx + ny * ny) / 1.414f
            val a = (d.pow(2.4f) * 210).toInt().coerceIn(0, 255)
            c.set(x, y, (a shl 24))
        }
        return c
    }

    private fun lightHalo(size: Int, color: Int): Canvas {
        val c = Canvas(size, size)
        val half = size / 2f
        for (y in 0 until size) for (x in 0 until size) {
            val dx = (x - half + 0.5f) / half
            val dy = (y - half + 0.5f) / half
            val d = sqrt(dx * dx + dy * dy)
            if (d > 1f) continue
            val a = (exp(-d * d * 3.2f) * (1f - d) * 255).toInt().coerceIn(0, 255)
            c.set(x, y, (color and 0x00FFFFFF) or (a shl 24))
        }
        return c
    }

    private fun sparkle(size: Int): Canvas {
        val c = Canvas(size, size)
        val half = size / 2f
        for (y in 0 until size) for (x in 0 until size) {
            val dx = abs(x - half + 0.5f) / half
            val dy = abs(y - half + 0.5f) / half
            val star = (max(0f, 1 - dx * 9f) * (1 - dy)).coerceAtLeast(0f) +
                (max(0f, 1 - dy * 9f) * (1 - dx)).coerceAtLeast(0f)
            val core = exp(-(dx * dx + dy * dy) * 26f)
            val a = ((star + core).coerceIn(0f, 1f) * 255).toInt()
            c.set(x, y, (a shl 24) or 0xFFFFFF)
        }
        return c
    }

    private fun dustPuff(size: Int, color: Int): Canvas {
        val c = Canvas(size, size)
        val half = size / 2f
        val r = Random(9)
        for (y in 0 until size) for (x in 0 until size) {
            val dx = (x - half + 0.5f) / half
            val dy = (y - half + 0.5f) / half
            val d = sqrt(dx * dx + dy * dy)
            val n = (sin(dx * 9f) * cos(dy * 7f) * 0.15f)
            val a = (exp(-d * d * 3f) * (1f - d).coerceAtLeast(0f) * (0.6f + n) * 255).toInt().coerceIn(0, 255)
            c.set(x, y, (color and 0x00FFFFFF) or (a shl 24))
        }
        return c
    }

    // ================================================================ props

    private fun propChest(open: Boolean): Canvas {
        val c = Canvas(20, 18)
        c.rect(2, 7, 16, 9, ink('x'))
        c.rect(2, 7, 16, 1, ink('d'))
        c.rect(2, 15, 16, 1, ink('X'))
        c.rect(2, 3, 16, 5, if (open) 0 else ink('x'))
        c.rect(9, 4, 2, 11, ink('d'))
        c.rect(8, 8, 4, 4, ink('D'))
        c.set(9, 9, ink('w')); c.set(10, 9, ink('w')); c.set(9, 10, ink('w'))
        if (open) {
            c.rect(2, 3, 16, 1, ink('d'))
            for (i in 0 until 6) c.set(4 + i * 2, 4 + (i % 2), ink('w'))
        }
        outline(c, ink('k'))
        return c
    }

    private fun propSign(): Canvas {
        val c = Canvas(16, 20)
        c.rect(6, 10, 3, 9, ink('x'))
        c.rect(1, 3, 14, 8, ink('d'))
        c.rect(1, 3, 14, 1, ink('D'))
        c.rect(3, 6, 9, 1, ink('X')); c.rect(3, 8, 7, 1, ink('X'))
        outline(c, ink('k'))
        return c
    }

    private fun propPillar(): Canvas {
        val c = Canvas(16, 40)
        c.rect(3, 0, 10, 4, ink('m'))
        c.rect(4, 4, 8, 32, ink('M'))
        for (y in 6 until 34 step 6) { c.rect(4, y, 8, 1, shade(ink('M'), 1.3f)) }
        c.rect(2, 36, 12, 4, ink('m'))
        outline(c, ink('k'))
        return c
    }

    private fun propTorch(f: Int): Canvas {
        val c = Canvas(12, 20)
        c.rect(4, 10, 4, 9, ink('x'))
        c.rect(3, 18, 6, 2, ink('X'))
        val fy = 2 + (f % 3)
        for (y in fy until 10) {
            val t = (y - fy) / (10f - fy)
            val half = (3 * (1 - t * 0.3f)).toInt()
            for (x in 6 - half..6 + half) {
                c.set(x, y, when {
                    t < 0.3f -> ink('w')
                    t < 0.65f -> ink('o')
                    else -> ink('O')
                })
            }
        }
        return c
    }

    private fun propFlag(): Canvas {
        val c = Canvas(18, 24)
        c.rect(1, 0, 1, 24, ink('m'))
        for (y in 0 until 11) {
            val w = 14 - abs(y - 5)
            c.rect(2, 1 + y, w, 1, if (y % 3 == 0) ink('e') else ink('E'))
        }
        c.rect(5, 4, 5, 3, ink('d'))
        return c
    }

    private fun propCrystal(f: Int): Canvas {
        val c = Canvas(14, 18)
        val glow = if (f % 2 == 0) 1.15f else 1f
        for (y in 2 until 18) {
            val t = y / 17f
            val half = (5 * sin(t * 3.14f)).toInt()
            for (x in 7 - half..7 + half) c.set(x, y, shade(if (x < 7) ink('C') else ink('c'), glow))
        }
        c.set(5, 6, ink('w')); c.set(6, 5, ink('w'))
        return c
    }

    private fun propLever(): Canvas {
        val c = Canvas(14, 18)
        c.rect(3, 13, 8, 4, ink('M'))
        c.rect(6, 4, 2, 10, ink('m'))
        c.rect(4, 1, 6, 4, ink('e'))
        outline(c, ink('k'))
        return c
    }

    // ================================================================ UI kit

    private fun panel(w: Int, h: Int, fillC: Int, borderC: Int, glow: Int = -1): Canvas {
        val c = Canvas(w, h)
        c.rect(0, 0, w, h, fillC)
        c.rect(0, 0, w, 2, borderC)
        c.rect(0, h - 2, w, 2, borderC)
        c.rect(0, 0, 2, h, borderC)
        c.rect(w - 2, 0, 2, h, borderC)
        // corner brackets
        val l = min(w, h) / 6
        for (i in 0 until l) {
            c.set(2 + i, 2, glow); c.set(2, 2 + i, glow)
            c.set(w - 3 - i, 2, glow); c.set(w - 3, 2 + i, glow)
            c.set(2 + i, h - 3, glow); c.set(2, h - 3 - i, glow)
            c.set(w - 3 - i, h - 3, glow); c.set(w - 3, h - 3 - i, glow)
        }
        // subtle inner highlight
        for (x in 3 until w - 3) c.set(x, 3, mix(fillC, 0xFFFFFFFF.toInt(), 0.06f))
        return c
    }

    private fun barFill(colorA: Int, colorB: Int): Canvas {
        val c = Canvas(64, 12)
        for (y in 0 until 12) for (x in 0 until 64) {
            val t = y / 11f
            c.set(x, y, mix(colorA, colorB, t))
        }
        for (x in 0 until 64) c.set(x, 0, mix(colorA, 0xFFFFFFFF.toInt(), 0.45f))
        for (x in 0 until 64) c.set(x, 11, shade(colorB, 0.7f))
        return c
    }

    // ================================================================ audio

    private object Audio {
        const val RATE = 22050

        fun wav(samples: FloatArray): ByteArray {
            val o = java.io.ByteArrayOutputStream(44 + samples.size * 2)
            fun u32(v: Int) { o.write(v and 0xFF); o.write((v shr 8) and 0xFF); o.write((v shr 16) and 0xFF); o.write((v shr 24) and 0xFF) }
            fun u16(v: Int) { o.write(v and 0xFF); o.write((v shr 8) and 0xFF) }
            o.write("RIFF".toByteArray()); u32(36 + samples.size * 2); o.write("WAVE".toByteArray())
            o.write("fmt ".toByteArray()); u32(16); u16(1); u16(1); u32(RATE); u32(RATE * 2); u16(2); u16(16)
            o.write("data".toByteArray()); u32(samples.size * 2)
            for (s in samples) u16((s.coerceIn(-1f, 1f) * 30000).toInt())
            return o.toByteArray()
        }

        private fun buf(sec: Float) = FloatArray((sec * RATE).toInt())
        private fun saw(ph: Double) = ((ph % 1.0) * 2 - 1).toFloat()
        private fun sq(ph: Double) = if ((ph % 1.0) < 0.5) 1f else -1f
        private fun tri(ph: Double) = (4 * abs((ph % 1.0) - 0.5) - 1).toFloat()

        private fun tone(b: FloatArray, start: Float, dur: Float, f0: Float, f1: Float, vol: Float, wave: Int = 0, vibrato: Float = 0f) {
            var ph = 0.0
            val s0 = (start * RATE).toInt(); val n = (dur * RATE).toInt()
            for (i in 0 until n) {
                val idx = s0 + i
                if (idx >= b.size) break
                val t = i / n.toFloat()
                val vib = if (vibrato > 0f) 1f + sin(i * 0.0009f) * vibrato else 1f
                val f = (f0 + (f1 - f0) * t) * vib
                ph += f / RATE
                val v = when (wave) { 1 -> sq(ph) * 0.55f; 2 -> tri(ph); 3 -> saw(ph) * 0.5f; else -> sin(ph * 2 * Math.PI).toFloat() }
                val atk = minOf(1f, i / (0.004f * RATE))
                val env = atk * (1 - t).pow(1.4f)
                b[idx] += v * env * vol
            }
        }

        private fun noise(b: FloatArray, start: Float, dur: Float, vol: Float, lp: Float) {
            val r = Random(3); var y = 0f
            val s0 = (start * RATE).toInt(); val n = (dur * RATE).toInt()
            for (i in 0 until n) {
                val idx = s0 + i; if (idx >= b.size) break
                val t = i / n.toFloat()
                y += (r.nextFloat() * 2 - 1 - y) * lp
                b[idx] += y * vol * (1 - t) * (1 - t)
            }
        }

        fun sword() = buf(0.20f).also {
            noise(it, 0f, 0.16f, 0.8f, 0.75f)
            tone(it, 0f, 0.16f, 900f, 2400f, 0.28f, 3)
        }.let(::wav)

        fun hit() = buf(0.22f).also {
            noise(it, 0f, 0.12f, 1.0f, 0.35f)
            tone(it, 0f, 0.22f, 180f, 70f, 0.55f, 1)
        }.let(::wav)

        fun jump() = buf(0.18f).also { tone(it, 0f, 0.18f, 300f, 720f, 0.45f, 2) }.let(::wav)
        fun land() = buf(0.14f).also { noise(it, 0f, 0.10f, 0.5f, 0.2f); tone(it, 0f, 0.12f, 120f, 60f, 0.3f) }.let(::wav)
        fun coin() = buf(0.34f).also { tone(it, 0f, 0.07f, 1046f, 1046f, 0.4f, 1); tone(it, 0.06f, 0.26f, 1568f, 1568f, 0.4f, 1) }.let(::wav)
        fun gem() = buf(0.6f).also {
            listOf(880f, 1174f, 1568f, 2093f).forEachIndexed { i, f -> tone(it, i * 0.08f, 0.2f, f, f, 0.32f, 0) }
        }.let(::wav)
        fun dash(): ByteArray { val b = buf(0.22f); noise(b, 0f, 0.2f, 0.55f, 0.6f); tone(b, 0f, 0.18f, 700f, 180f, 0.25f, 3); return wav(b) }
        fun power() = buf(0.8f).also {
            for (i in 0 until 8) { val g = Math.pow(1.19, i.toDouble()).toFloat(); tone(it, i * 0.07f, 0.22f, 300f * g, 320f * g, 0.32f, 2) }
        }.let(::wav)
        fun hurt() = buf(0.35f).also { tone(it, 0f, 0.3f, 520f, 120f, 0.5f, 3); noise(it, 0f, 0.2f, 0.5f, 0.5f) }.let(::wav)
        fun enemyDie() = buf(0.45f).also {
            tone(it, 0f, 0.4f, 420f, 90f, 0.45f, 1); noise(it, 0f, 0.35f, 0.6f, 0.3f)
        }.let(::wav)
        fun bossRoar() = buf(1.4f).also {
            tone(it, 0f, 1.2f, 130f, 60f, 0.6f, 3, 0.35f)
            tone(it, 0.1f, 1.0f, 98f, 44f, 0.45f, 1, 0.2f)
            noise(it, 0f, 1.3f, 0.7f, 0.12f)
        }.let(::wav)
        fun bossDie() = buf(1.8f).also {
            for (i in 0 until 5) noise(it, i * 0.22f, 0.5f, 0.8f, 0.18f)
            tone(it, 0f, 1.6f, 200f, 30f, 0.6f, 2)
        }.let(::wav)
        fun click() = buf(0.06f).also { tone(it, 0f, 0.06f, 1600f, 1100f, 0.35f, 1) }.let(::wav)
        fun hover() = buf(0.05f).also { tone(it, 0f, 0.05f, 2200f, 2400f, 0.16f) }.let(::wav)
        fun checkpoint() = buf(0.9f).also {
            listOf(523f, 659f, 784f, 1046f).forEachIndexed { i, f -> tone(it, i * 0.1f, 0.4f, f, f, 0.3f, 2) }
        }.let(::wav)
        fun equip() = buf(0.7f).also {
            listOf(392f, 523f, 659f, 880f, 1046f).forEachIndexed { i, f -> tone(it, i * 0.09f, 0.3f, f, f, 0.28f, 1) }
            noise(it, 0f, 0.3f, 0.3f, 0.9f)
        }.let(::wav)
        fun gameOver() = buf(1.8f).also {
            listOf(440f, 415f, 392f, 330f, 262f).forEachIndexed { i, f -> tone(it, i * 0.26f, if (i == 4) 0.9f else 0.3f, f, f * 0.97f, 0.4f, 2) }
        }.let(::wav)
        fun victory() = buf(2.4f).also {
            listOf(523f, 659f, 784f, 1046f, 1318f, 1568f).forEachIndexed { i, f ->
                tone(it, i * 0.16f, if (i == 5) 1.2f else 0.24f, f, f, 0.34f, 1)
            }
            tone(it, 0.9f, 1.3f, 523f, 523f, 0.22f, 2)
        }.let(::wav)
        fun chest() = buf(0.7f).also {
            tone(it, 0f, 0.3f, 260f, 200f, 0.3f, 3)
            noise(it, 0f, 0.2f, 0.4f, 0.5f)
            listOf(784f, 1046f, 1318f).forEachIndexed { i, f -> tone(it, 0.18f + i * 0.08f, 0.25f, f, f, 0.3f, 0) }
        }.let(::wav)

        /** Seamless ~24 s loop, 4 bars of 8 beats: bass + arpeggio + pad + perc. */
        fun music(world: World): ByteArray {
            val bpm = when (world) {
                World.FOREST -> 96f
                World.CAVE -> 84f
                World.DESERT -> 104f
                World.FROZEN -> 76f
                World.CASTLE -> 112f
            }
            val beat = 60f / bpm
            val bars = 4
            val b = buf(beat * 8 * bars)
            // scale + chord movement per world (minor / phrygian flavours)
            val roots = when (world) {
                World.FOREST -> listOf(57, 57, 60, 55)      // A minor walk
                World.CAVE -> listOf(50, 50, 53, 48)        // D minor dark
                World.DESERT -> listOf(52, 55, 50, 57)      // E phrygian
                World.FROZEN -> listOf(55, 53, 50, 52)      // G minor
                World.CASTLE -> listOf(45, 45, 48, 43)      // A minor low
            }
            val scale = listOf(0, 2, 3, 5, 7, 8, 10)
            fun hz(m: Int) = (440.0 * Math.pow(2.0, (m - 69) / 12.0)).toFloat()
            val leadVoice = when (world) { World.FROZEN -> 0; World.CAVE -> 2; World.CASTLE -> 1; else -> 2 }
            val r = Random(world.id * 17)
            for (bar in 0 until bars) {
                val root = roots[bar % roots.size]
                val t0 = bar * 8 * beat
                // bass
                for (i in 0 until 8 step 2) {
                    tone(b, t0 + i * beat, beat * 1.6f, hz(root - 12), hz(root - 12), 0.30f, 2)
                }
                // pad chord (slow)
                val chord = listOf(0, 3, 7).map { root + it }
                for (n in chord) tone(b, t0, beat * 7.8f, hz(n), hz(n), 0.055f, 0)
                // arpeggio
                for (i in 0 until 8) {
                    val deg = scale[(i * 2 + bar) % scale.size]
                    val oct = if (i % 4 == 3) 12 else 0
                    val n = root + deg + oct + 12
                    tone(b, t0 + i * beat, beat * 0.85f, hz(n), hz(n), 0.11f, leadVoice)
                }
                // melody hook (bars 2 & 4)
                if (bar % 2 == 1) {
                    val mel = listOf(0, 4, 3, 2, 4, 6, 4, 0)
                    for (i in 0 until 8) {
                        if (r.nextFloat() < 0.25f) continue
                        val n = root + 12 + scale[mel[i] % scale.size] + (if (mel[i] >= scale.size) 12 else 0)
                        tone(b, t0 + i * beat, beat * 0.7f, hz(n), hz(n), 0.10f, 0)
                    }
                }
                // percussion
                for (i in 0 until 8) {
                    if (i == 0 || i == 4) { tone(b, t0 + i * beat, 0.14f, 110f, 48f, 0.30f); noise(b, t0 + i * beat, 0.06f, 0.16f, 0.2f) }
                    else if (i % 2 == 1) noise(b, t0 + i * beat, 0.035f, 0.09f, 0.9f)
                }
            }
            return wav(b)
        }

        /** Boss theme: faster, heavier, with a driving ostinato. */
        fun bossMusic(world: World): ByteArray {
            val beat = 60f / 138f
            val bars = 4
            val b = buf(beat * 4 * 8 * bars)
            val root = when (world) { World.CASTLE -> 45; World.FROZEN -> 50; World.DESERT -> 52; World.CAVE -> 48; World.FOREST -> 45 }
            fun hz(m: Int) = (440.0 * Math.pow(2.0, (m - 69) / 12.0)).toFloat()
            for (bar in 0 until bars * 2) {
                val t0 = bar * 4 * beat
                val shift = if (bar % 4 == 3) 5 else 0
                for (i in 0 until 8) {
                    tone(b, t0 + i * beat * 0.5f, beat * 0.45f, hz(root - 12 + shift), hz(root - 12 + shift), 0.22f, 1)
                }
                val arp = listOf(0, 7, 3, 10, 5, 12, 10, 7)
                for (i in 0 until 8) {
                    tone(b, t0 + i * beat * 0.5f, beat * 0.4f, hz(root + 12 + arp[i] + shift), hz(root + 12 + arp[i] + shift), 0.09f, 3)
                }
                tone(b, t0, beat * 3.5f, hz(root + 7), hz(root + 7), 0.05f, 0)
                for (i in 0 until 4) {
                    tone(b, t0 + i * beat, 0.16f, 120f, 44f, 0.34f)
                    noise(b, t0 + i * beat, 0.05f, 0.20f, 0.25f)
                }
                if (bar % 2 == 1) noise(b, t0 + 3.5f * beat, 0.14f, 0.30f, 0.5f)
            }
            return wav(b)
        }

        /** Menu theme: slow, mysterious, sparse. */
        fun menuMusic(): ByteArray {
            val beat = 60f / 72f
            val b = buf(beat * 8 * 4)
            val roots = listOf(45, 48, 43, 45)
            fun hz(m: Int) = (440.0 * Math.pow(2.0, (m - 69) / 12.0)).toFloat()
            for (bar in 0 until 4) {
                val t0 = bar * 8 * beat
                val root = roots[bar]
                tone(b, t0, beat * 7.5f, hz(root - 12), hz(root - 12), 0.16f, 2)
                listOf(0, 7, 12, 15).forEachIndexed { i, n ->
                    tone(b, t0 + i * beat * 2, beat * 1.8f, hz(root + 12 + n), hz(root + 12 + n), 0.10f, 0)
                }
                listOf(0, 3, 7).forEach { n -> tone(b, t0, beat * 7.8f, hz(root + n), hz(root + n), 0.04f, 0) }
                noise(b, t0 + 6 * beat, 0.1f, 0.06f, 0.8f)
            }
            return wav(b)
        }
    }

    // ================================================================ install

    /**
     * Writes every SHADOW QUEST asset into [p]. Returns the manifest of what was
     * generated so tests can assert completeness.
     */
    fun installAll(p: Project): List<String> {
        val written = ArrayList<String>()

        fun bin(name: String, data: ByteArray) { p.writeBinaryAsset(name, data); written.add(name) }
        fun img(name: String, c: Canvas) = bin(name, c.png())
        fun txt(name: String, s: String) { p.writeAsset(name, s); written.add(name) }

        // ---- hero
        writeStrip(p, "hero_idle.png", "hero_idle.anim", List(4) { heroIdle() }, 6f, true)
        written += listOf("hero_idle.png", "hero_idle.anim")
        writeStrip(p, "hero_run.png", "hero_run.anim", List(6) { i -> heroRunFrame(i) }, 12f, true)
        written += listOf("hero_run.png", "hero_run.anim")
        writeStrip(p, "hero_jump.png", "hero_jump.anim", listOf(heroJump()), 1f, false)
        written += listOf("hero_jump.png", "hero_jump.anim")
        writeStrip(p, "hero_fall.png", "hero_fall.anim", listOf(heroFall()), 1f, false)
        written += listOf("hero_fall.png", "hero_fall.anim")
        writeStrip(p, "hero_slash.png", "hero_slash.anim", List(4) { heroSlash(it) }, 16f, false)
        written += listOf("hero_slash.png", "hero_slash.anim")
        writeStrip(p, "hero_hurt.png", "hero_hurt.anim", listOf(heroHurt()), 1f, false)
        written += listOf("hero_hurt.png", "hero_hurt.anim")

        // ---- enemies
        writeStrip(p, "slime.png", "slime.anim", List(4) { slime(it) }, 8f, true)
        writeStrip(p, "bat.png", "bat.anim", List(2) { bat(it) }, 10f, true)
        writeStrip(p, "skeleton.png", "skeleton.anim", List(4) { skeleton(it) }, 8f, true)
        writeStrip(p, "scorpion.png", "scorpion.anim", List(2) { scorpion(it) }, 7f, true)
        writeStrip(p, "mummy.png", "mummy.anim", List(2) { mummy(it) }, 5f, true)
        writeStrip(p, "yeti.png", "yeti.anim", List(2) { yeti(it) }, 6f, true)
        writeStrip(p, "wraith.png", "wraith.anim", List(2) { wraith(it) }, 5f, true)
        written += listOf("slime.png", "slime.anim", "bat.png", "bat.anim", "skeleton.png", "skeleton.anim",
            "scorpion.png", "scorpion.anim", "mummy.png", "mummy.anim", "yeti.png", "yeti.anim", "wraith.png", "wraith.anim")

        // ---- bosses (one-shot idle loops)
        writeStrip(p, "boss_treant.png", "boss_treant.anim", List(2) { forestGuardian(it) }, 3f, true)
        writeStrip(p, "boss_golem.png", "boss_golem.anim", List(2) { caveWarden(it) }, 3f, true)
        writeStrip(p, "boss_wyrm.png", "boss_wyrm.anim", List(2) { sandWyrm(it) }, 4f, true)
        writeStrip(p, "boss_sentinel.png", "boss_sentinel.anim", List(2) { iceQueen(it) }, 3f, true)
        writeStrip(p, "boss_king.png", "boss_king.anim", List(2) { shadowKing(it) }, 3f, true)
        written += listOf("boss_treant.png", "boss_treant.anim", "boss_golem.png", "boss_golem.anim",
            "boss_wyrm.png", "boss_wyrm.anim", "boss_sentinel.png", "boss_sentinel.anim",
            "boss_king.png", "boss_king.anim")

        // ---- tiles (one 4x4 tileset per world -> 16 variants)
        for (w in World.values()) {
            val sheet = Canvas(64, 64)
            for (v in 0 until 16) sheet.copyFrom(tileTexture(w, v), (v % 4) * 16, (v / 4) * 16)
            img("tiles_${w.name.lowercase()}.png", sheet)
            written += "tiles_${w.name.lowercase()}.png"
        }

        // ---- parallax backgrounds (3 layers each) + sky + fog + vignette
        for (w in World.values()) {
            val key = w.name.lowercase()
            val sky = when (w) {
                World.FOREST -> listOf(0xFF12261E.toInt(), 0xFF1E4234.toInt(), 0xFF3A6B4E.toInt(), 0xFF7FA36B.toInt())
                World.CAVE -> listOf(0xFF080B14.toInt(), 0xFF111726.toInt(), 0xFF1E2740.toInt(), 0xFF2C3856.toInt())
                World.DESERT -> listOf(0xFF3B2412.toInt(), 0xFF7A4A22.toInt(), 0xFFC08A4A.toInt(), 0xFFF0CC8A.toInt())
                World.FROZEN -> listOf(0xFF0C1526.toInt(), 0xFF1B2C46.toInt(), 0xFF3D5C7E.toInt(), 0xFF8FB4CE.toInt())
                World.CASTLE -> listOf(0xFF0A0512.toInt(), 0xFF160B22.toInt(), 0xFF2B1438.toInt(), 0xFF4A1E52.toInt())
            }
            img("bg_${key}_sky.png", skyGradient(256, 256, sky))
            for (layer in 0 until 3) img("bg_${key}_$layer.png", parallaxLayer(w, 320, 160, layer))
            img("fog_$key.png", fogOverlay(256, 128, when (w) {
                World.FOREST -> 0xFFA8C8A0.toInt()
                World.CAVE -> 0xFF556699.toInt()
                World.DESERT -> 0xFFE8C080.toInt()
                World.FROZEN -> 0xFFD8EEFF.toInt()
                World.CASTLE -> 0xFF663377.toInt()
            }))
            written += listOf("bg_${key}_sky.png", "bg_${key}_0.png", "bg_${key}_1.png", "bg_${key}_2.png", "fog_$key.png")
        }
        img("vignette.png", vignette(256, 256))
        img("light_halo.png", lightHalo(128, 0xFFFFFFFF.toInt()))
        img("light_warm.png", lightHalo(128, 0xFFFFD8A0.toInt()))
        img("light_cool.png", lightHalo(128, 0xFF9FC8FF.toInt()))
        img("light_magic.png", lightHalo(128, 0xFFC89CFF.toInt()))
        img("spark.png", sparkle(32))
        img("dust.png", dustPuff(48, 0xFFE8DCC8.toInt()))
        img("ember.png", dustPuff(32, 0xFFFF9A4D.toInt()))
        img("snow.png", dustPuff(24, 0xFFFFFFFF.toInt()))
        img("raindrop.png", run {
            val c = Canvas(3, 12)
            for (y in 0 until 12) { c.set(1, y, 0xCCDCE8FF.toInt()); if (y % 3 != 0) c.set(0, y, 0x66DCE8FF) }
            c
        })
        img("slash_fx.png", run {
            val c = Canvas(48, 48)
            for (a in 0 until 90) {
                val ang = Math.toRadians(200.0 + a)
                val r0 = 14f; val r1 = 22f - a * 0.05f
                for (r in r0.toInt()..r1.toInt()) {
                    val x = (24 + cos(ang) * r).toInt()
                    val y = (24 + sin(ang) * r).toInt()
                    val alpha = (255 * (1 - a / 90f)).toInt()
                    c.blend(x, y, 0xFFFFFFFF.toInt(), alpha / 255f)
                }
            }
            c
        })
        written += listOf("vignette.png", "light_halo.png", "light_warm.png", "light_cool.png", "light_magic.png",
            "spark.png", "dust.png", "ember.png", "snow.png", "raindrop.png", "slash_fx.png")

        // ---- props
        img("prop_chest_closed.png", propChest(false))
        img("prop_chest_open.png", propChest(true))
        img("prop_sign.png", propSign())
        img("prop_pillar.png", propPillar())
        img("prop_flag.png", propFlag())
        img("prop_lever.png", propLever())
        writeStrip(p, "prop_torch.png", "prop_torch.anim", List(3) { propTorch(it) }, 8f, true)
        writeStrip(p, "prop_crystal.png", "prop_crystal.anim", List(2) { propCrystal(it) }, 3f, true)
        written += listOf("prop_chest_closed.png", "prop_chest_open.png", "prop_sign.png", "prop_pillar.png",
            "prop_flag.png", "prop_lever.png", "prop_torch.png", "prop_torch.anim", "prop_crystal.png", "prop_crystal.anim")

        // ---- pickups
        writeStrip(p, "coin.png", "coin.anim", List(6) { coinFrame(it) }, 12f, true)
        writeStrip(p, "gem.png", "gem.anim", List(4) { gemFrame(it) }, 8f, true)
        writeStrip(p, "heart_pickup.png", "heart_pickup.anim", List(2) { heartFrame(it) }, 3f, true)
        writeStrip(p, "energy_pickup.png", "energy_pickup.anim", List(2) { orbFrame(it) }, 4f, true)
        written += listOf("coin.png", "coin.anim", "gem.png", "gem.anim", "heart_pickup.png", "heart_pickup.anim",
            "energy_pickup.png", "energy_pickup.anim")

        // ---- UI kit
        img("ui_panel.png", panel(160, 96, 0xE0182233.toInt(), 0xFF3A5A78.toInt(), 0xFF6FE3C4.toInt()))
        img("ui_panel_wide.png", panel(256, 64, 0xE0182233.toInt(), 0xFF3A5A78.toInt(), 0xFF6FE3C4.toInt()))
        img("ui_button.png", panel(160, 40, 0xEE243A52.toInt(), 0xFF5B8FB9.toInt(), 0xFF9FE8FF.toInt()))
        img("ui_button_hover.png", panel(160, 40, 0xEE2F5476.toInt(), 0xFF9FE8FF.toInt(), 0xFFFFFFFF.toInt()))
        img("ui_slot.png", panel(28, 28, 0xCC0E1622.toInt(), 0xFF3A5A78.toInt(), 0xFF4E7A9A.toInt()))
        img("ui_bar_frame.png", panel(200, 16, 0xEE0E1622.toInt(), 0xFF3A5A78.toInt(), 0xFF6FE3C4.toInt()))
        img("ui_bar_hp.png", barFill(0xFFE35B4B.toInt(), 0xFFFF8A65.toInt()))
        img("ui_bar_energy.png", barFill(0xFF3E8ED8.toInt(), 0xFF7FD6E8.toInt()))
        img("ui_bar_boss.png", barFill(0xFF8E2E6E.toInt(), 0xFFE05CC8.toInt()))
        written += listOf("ui_panel.png", "ui_panel_wide.png", "ui_button.png", "ui_button_hover.png", "ui_slot.png",
            "ui_bar_frame.png", "ui_bar_hp.png", "ui_bar_energy.png", "ui_bar_boss.png")

        // ---- logo (title art)
        img("logo.png", logoArt())
        written += "logo.png"

        // ---- audio
        bin("sfx_sword.wav", Audio.sword())
        bin("sfx_hit.wav", Audio.hit())
        bin("sfx_jump.wav", Audio.jump())
        bin("sfx_land.wav", Audio.land())
        bin("sfx_coin.wav", Audio.coin())
        bin("sfx_gem.wav", Audio.gem())
        bin("sfx_dash.wav", Audio.dash())
        bin("sfx_power.wav", Audio.power())
        bin("sfx_hurt.wav", Audio.hurt())
        bin("sfx_enemy_die.wav", Audio.enemyDie())
        bin("sfx_boss_roar.wav", Audio.bossRoar())
        bin("sfx_boss_die.wav", Audio.bossDie())
        bin("sfx_click.wav", Audio.click())
        bin("sfx_hover.wav", Audio.hover())
        bin("sfx_checkpoint.wav", Audio.checkpoint())
        bin("sfx_equip.wav", Audio.equip())
        bin("sfx_gameover.wav", Audio.gameOver())
        bin("sfx_victory.wav", Audio.victory())
        bin("sfx_chest.wav", Audio.chest())
        written += listOf("sfx_sword.wav", "sfx_hit.wav", "sfx_jump.wav", "sfx_land.wav", "sfx_coin.wav", "sfx_gem.wav",
            "sfx_dash.wav", "sfx_power.wav", "sfx_hurt.wav", "sfx_enemy_die.wav", "sfx_boss_roar.wav", "sfx_boss_die.wav",
            "sfx_click.wav", "sfx_hover.wav", "sfx_checkpoint.wav", "sfx_equip.wav", "sfx_gameover.wav",
            "sfx_victory.wav", "sfx_chest.wav")

        bin("music_menu.wav", Audio.menuMusic())
        for (w in World.values()) bin("music_${w.name.lowercase()}.wav", Audio.music(w))
        for (w in World.values()) bin("boss_${w.name.lowercase()}.wav", Audio.bossMusic(w))
        written += listOf("music_menu.wav") + World.values().map { "music_${it.name.lowercase()}.wav" } +
            World.values().map { "boss_${it.name.lowercase()}.wav" }

        // ---- shader: hit flash and glow used by the game
        txt("HitFlash.glsl", """
// Shadow Quest hit flash. uParam: 0 normal .. 1 white
vec4 effect(vec4 color, vec2 uv) {
    float t = clamp(uParam, 0.0, 1.0);
    vec3 c = mix(color.rgb, vec3(1.0), t);
    return vec4(c, color.a);
}
""".trimStart())
        txt("Glow.glsl", """
// Soft additive glow. uParam: intensity
vec4 effect(vec4 color, vec2 uv) {
    float p = 1.0 + 0.35 * sin(uTime * 3.0) * uParam;
    return vec4(color.rgb * p, color.a);
}
""".trimStart())
        written += listOf("HitFlash.glsl", "Glow.glsl")

        return written
    }

    // hero run frame builder (legs alternate; cloak sways)
    private fun heroRunFrame(i: Int): Canvas {
        val legs = when (i % 6) {
            0 -> listOf("....kMMk.kMk....", "...kMMMk.kMMk...", "...kXXXk..kXXk..", "....kkk...kk....")
            1 -> listOf(".....kMMkkMk....", "....kMMMkkMk....", "...kXXXk..kXk...", "...kkkk....kk...")
            2 -> listOf(".....kMMk.kMk...", "....kMMMk.kMMk..", "....kXXXk.kXXk..", ".....kkk..kkk...")
            3 -> listOf("....kMMk.kMk....", "...kMMMk.kMMk...", "...kXXXk..kXXk..", "....kkk...kk....")
            4 -> listOf("...kMMk...kMk...", "..kMMMk...kMMk..", "..kXXXk...kXXk..", "...kkk....kk....")
            else -> listOf("....kMMk.kMk....", "...kMMMkkMMk....", "...kXXXkkXXk....", "....kkk.kkk.....")
        }
        val c = art(HERO_HEAD + HERO_BODY + legs)
        // swaying cape behind the torso
        val sway = if (i % 2 == 0) 1 else 2
        for (y in 8 until 13) for (x in 2 until 4) c.set(x + (y - 8) / 2 - sway + 1, y, ink('K'))
        return c
    }

    private fun coinFrame(i: Int): Canvas {
        val c = Canvas(12, 12)
        val scale = abs(cos(i * PI / 6.0)).toFloat().coerceAtLeast(0.18f)
        for (y in 0 until 12) for (x in 0 until 12) {
            val dx = (x - 5.5f) / (scale * 4.2f)
            val dy = (y - 5.5f) / 4.6f
            val d = dx * dx + dy * dy
            if (d > 1f) continue
            val edge = d > 0.72f
            c.set(x, y, when {
                edge -> ink('D')
                dx < -0.15f && dy < -0.1f -> ink('w')
                else -> ink('d')
            })
        }
        return c
    }

    private fun gemFrame(i: Int): Canvas {
        val c = Canvas(12, 14)
        val shine = i % 4
        for (y in 0 until 14) {
            val t = y / 13f
            val half = (5 * sin(t * PI).coerceAtLeast(0.0)).toInt().coerceAtLeast(if (y in 3..10) 1 else 0)
            for (x in 6 - half..6 + half - 1) c.set(x, y, if (x < 6) ink('C') else ink('c'))
        }
        c.set(4 + shine % 3, 4, ink('w')); c.set(5, 5, ink('w'))
        outline(c, ink('k'))
        return c
    }

    private fun heartFrame(i: Int): Canvas {
        val c = Canvas(12, 11)
        val pulse = if (i % 2 == 0) 1f else 0.9f
        val rows = listOf(
            ".kk..kk.", "kRRkRRRk", "kRRRRRRk", "kRRRRRRk", ".kRRRRk.", "..kRRk..", "...kk...",
        )
        val s = 12
        val art = art(rows)
        for (y in 0 until art.h) for (x in 0 until art.w) {
            val p = art.get(x, y)
            val a = (p ushr 24) and 255
            if (a == 0) continue
            val col = if ((p and 0x00FFFFFF) == (ink('R') and 0x00FFFFFF)) mix(ink('R'), 0xFFFFFFFF.toInt(), 0.25f) else p
            c.set(x + 2, y + 2, if (pulse < 1f) shade(col, 0.9f) else col)
        }
        return c
    }

    private fun orbFrame(i: Int): Canvas {
        val c = Canvas(10, 10)
        for (y in 0 until 10) for (x in 0 until 10) {
            val dx = x - 4.5f; val dy = y - 4.5f
            val d = sqrt(dx * dx + dy * dy) / 4.4f
            if (d > 1f) continue
            c.set(x, y, when {
                d > 0.8f -> ink('B')
                d < 0.35f -> ink('w')
                else -> mix(ink('f'), ink('c'), d + i * 0.12f)
            })
        }
        return c
    }

    /** Painterly logo built from pixel blocks (rendered as a sprite). */
    /** Hand-drawn 5x7 pixel wordmark for the title screen. */
    private val LOGO_FONT: Map<Char, String> = mapOf(
        'S' to "01111/10000/10000/01110/00001/00001/11110",
        'H' to "10001/10001/10001/11111/10001/10001/10001",
        'A' to "01110/10001/10001/11111/10001/10001/10001",
        'D' to "11110/10001/10001/10001/10001/10001/11110",
        'O' to "01110/10001/10001/10001/10001/10001/01110",
        'W' to "10001/10001/10001/10101/10101/11011/10001",
        'Q' to "01110/10001/10001/10001/10101/10011/01111",
        'U' to "10001/10001/10001/10001/10001/10001/01110",
        'E' to "11111/10000/10000/11110/10000/10000/11111",
        'T' to "11111/00100/00100/00100/00100/00100/00100",
    )

    private fun logoArt(): Canvas {
        val scale = 6
        val text = "SHADOW QUEST"
        val cell = 5 * scale + scale      // glyph + spacing
        val wOut = text.length * cell + 24
        val hOut = 7 * scale + 34
        val c = Canvas(wOut, hOut)
        // soft nebula glow behind the wordmark
        for (y in 0 until hOut) for (x in 0 until wOut) {
            val dx = (x - wOut / 2f) / (wOut / 2f)
            val dy = (y - hOut / 2f) / (hOut / 2f)
            val d = sqrt(dx * dx + dy * dy)
            if (d < 1f) c.blend(x, y, if (d < 0.55f) 0xFF3A1E5E.toInt() else 0xFF141B33.toInt(), (1f - d) * 0.55f)
        }
        // shadow pass, then outline, then gradient body — reads at HUD size too
        for (pass in 0 until 3) {
            var px = 12
            for (ch in text) {
                if (ch == ' ') { px += cell; continue }
                val rows = (LOGO_FONT[ch] ?: "").split('/')
                for (r in rows.indices) {
                    for (gx in rows[r].indices) {
                        if (rows[r][gx] != '1') continue
                        val x0 = px + gx * scale
                        val y0 = 14 + r * scale
                        when (pass) {
                            0 -> c.rect(x0 + 3, y0 + 5, scale, scale, 0x66000000)
                            1 -> c.rect(x0 - 2, y0 - 2, scale + 4, scale + 4, 0xFF0A0F1A.toInt())
                            else -> {
                                val t = (r * scale + gx) / (7f * scale + 5f)
                                c.rect(x0, y0, scale, scale, mix(0xFFFFE6B0.toInt(), 0xFF6FE3C4.toInt(), t))
                            }
                        }
                    }
                }
                px += cell
            }
        }
        // sparkle dust
        val rnd = Random(7)
        repeat(70) {
            val x = rnd.nextInt(wOut); val y = rnd.nextInt(hOut)
            if (c.get(x, y) == 0) c.set(x, y, ((rnd.nextInt(120) + 90) shl 24) or 0xFFFFFF)
        }
        return c
    }
}
