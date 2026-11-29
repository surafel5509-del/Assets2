package com.sengine.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.sengine.engine.Input
import kotlin.math.hypot
import kotlin.math.min

/**
 * Touch HUD for desktop-class 2D action games: a floating virtual stick on the
 * left and four circular action buttons (JUMP / ATTACK / DASH / POWER) on the
 * right. Every control is multi-touch and adapts to the view size, so the same
 * layout works on phones, tablets and foldables in both orientations.
 */
class GameControlsView(context: Context, private val input: () -> Input?) : View(context) {

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xEEFFFFFF.toInt(); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }

    private var joyPointer = -1
    private var aPointer = -1
    private var bPointer = -1
    private var cPointer = -1
    private var dPointer = -1
    private var knobX = 0f
    private var knobY = 0f
    private var age = 0f

    private val unit get() = min(width, height).toFloat()
    private val baseR get() = unit * 0.115f
    private val joyCx get() = baseR * 1.75f
    private val joyCy get() = height - baseR * 1.75f

    private val btnR get() = unit * 0.062f
    private val aCx get() = width - btnR * 1.45f
    private val aCy get() = height - btnR * 1.5f
    private val bCx get() = width - btnR * 3.15f
    private val bCy get() = height - btnR * 2.6f
    private val cCx get() = width - btnR * 1.9f
    private val cCy get() = height - btnR * 3.7f
    private val dCx get() = width - btnR * 4.6f
    private val dCy get() = height - btnR * 1.2f

    /** Fades controls while the player is idle so the art can breathe. */
    private var idle = 0f

    override fun onDraw(canvas: Canvas) {
        age += 0.05f
        val alpha = (235 - idle * 90).toInt().coerceIn(90, 235)

        // stick
        fill.shader = RadialGradient(joyCx, joyCy, baseR * 1.15f,
            0x33FFFFFF, 0x00000000, Shader.TileMode.CLAMP)
        canvas.drawCircle(joyCx, joyCy, baseR * 1.15f, fill)
        fill.shader = null

        ring.strokeWidth = baseR * 0.09f
        ring.color = withAlpha(0xFFB9C6D8.toInt(), alpha)
        canvas.drawCircle(joyCx, joyCy, baseR, ring)
        // directional ticks
        for (i in 0 until 4) {
            val a = Math.toRadians((i * 90).toDouble())
            val x0 = joyCx + (kotlin.math.cos(a) * baseR * 0.78f).toFloat()
            val y0 = joyCy + (kotlin.math.sin(a) * baseR * 0.78f).toFloat()
            val x1 = joyCx + (kotlin.math.cos(a) * baseR * 0.94f).toFloat()
            val y1 = joyCy + (kotlin.math.sin(a) * baseR * 0.94f).toFloat()
            canvas.drawLine(x0, y0, x1, y1, ring)
        }

        val kx = if (joyPointer >= 0) knobX else joyCx
        val ky = if (joyPointer >= 0) knobY else joyCy
        fill.color = withAlpha(if (joyPointer >= 0) 0xFFE8EEF7.toInt() else 0x99DDE6F2.toInt(), alpha)
        canvas.drawCircle(kx, ky, baseR * 0.42f, fill)
        fill.color = withAlpha(0xFF3A4556.toInt(), alpha)
        canvas.drawCircle(kx, ky, baseR * 0.26f, fill)

        drawButton(canvas, aCx, aCy, btnR, "A", 0xFF4CAF7D.toInt(), aPointer >= 0)
        drawButton(canvas, bCx, bCy, btnR, "B", 0xFFE0663F.toInt(), bPointer >= 0)
        drawButton(canvas, cCx, cCy, btnR * 0.86f, "C", 0xFF4E8FD8.toInt(), cPointer >= 0)
        drawButton(canvas, dCx, dCy, btnR * 0.86f, "D", 0xFFA05FC8.toInt(), dPointer >= 0)
    }

    private fun drawButton(canvas: Canvas, cx: Float, cy: Float, r: Float, text: String, color: Int, pressed: Boolean) {
        val pulse = if (pressed) 1.12f else 1f + 0.02f * kotlin.math.sin(age)
        fill.color = withAlpha(if (pressed) color else darken(color), if (pressed) 255 else 215)
        canvas.drawCircle(cx, cy, r * pulse, fill)
        ring.strokeWidth = r * 0.14f
        ring.color = withAlpha(lighten(color), 230)
        canvas.drawCircle(cx, cy, r * pulse, ring)
        glyph.textSize = r * 0.85f
        canvas.drawText(text, cx, cy + glyph.textSize * 0.36f, glyph)

        val names = mapOf("A" to "JUMP", "B" to "HIT", "C" to "DASH", "D" to "POWER")
        label.textSize = r * 0.34f
        label.color = withAlpha(0xFFFFFFFF.toInt(), if (pressed) 235 else 150)
        canvas.drawText(names[text] ?: "", cx, cy + r * 1.65f, label)
    }

    private fun darken(c: Int) = (c and 0x00FFFFFF) or (0xB0 shl 24)
    private fun lighten(c: Int): Int {
        val r = min(255, ((c shr 16 and 0xFF) * 1.45f).toInt())
        val g = min(255, ((c shr 8 and 0xFF) * 1.45f).toInt())
        val b = min(255, ((c and 0xFF) * 1.45f).toInt())
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun withAlpha(c: Int, a: Int) = (a.coerceIn(0, 255) shl 24) or (c and 0x00FFFFFF)

    private fun hit(x: Float, y: Float): Int = when {
        hypot(x - joyCx, y - joyCy) < baseR * 1.9f -> 1
        hypot(x - aCx, y - aCy) < btnR * 1.45f -> 2
        hypot(x - bCx, y - bCy) < btnR * 1.45f -> 3
        hypot(x - cCx, y - cCy) < btnR * 1.3f -> 4
        hypot(x - dCx, y - dCy) < btnR * 1.3f -> 5
        else -> 0
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val inp = input() ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                val id = e.getPointerId(i)
                idle = 0f
                when (hit(e.getX(i), e.getY(i))) {
                    1 -> if (joyPointer < 0) { joyPointer = id; updateJoy(e.getX(i), e.getY(i), inp) }
                    2 -> if (aPointer < 0) { aPointer = id; inp.rawA = true }
                    3 -> if (bPointer < 0) { bPointer = id; inp.rawB = true }
                    4 -> if (cPointer < 0) { cPointer = id; inp.rawC = true }
                    5 -> if (dPointer < 0) { dPointer = id; inp.rawD = true }
                    else -> if (e.actionMasked == MotionEvent.ACTION_DOWN) return false
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (joyPointer >= 0) {
                    val i = e.findPointerIndex(joyPointer)
                    if (i >= 0) updateJoy(e.getX(i), e.getY(i), inp)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val all = e.actionMasked != MotionEvent.ACTION_POINTER_UP
                val id = e.getPointerId(e.actionIndex)
                if (all || id == joyPointer) { joyPointer = -1; inp.joyX = 0f; inp.joyY = 0f }
                if (all || id == aPointer) { aPointer = -1; inp.rawA = false }
                if (all || id == bPointer) { bPointer = -1; inp.rawB = false }
                if (all || id == cPointer) { cPointer = -1; inp.rawC = false }
                if (all || id == dPointer) { dPointer = -1; inp.rawD = false }
            }
        }
        invalidate()
        return true
    }

    private fun updateJoy(x: Float, y: Float, inp: Input) {
        var dx = x - joyCx
        var dy = y - joyCy
        val d = hypot(dx, dy)
        if (d > baseR) { dx = dx / d * baseR; dy = dy / d * baseR }
        knobX = joyCx + dx; knobY = joyCy + dy
        inp.joyX = dx / baseR
        inp.joyY = -dy / baseR
    }

    fun reset() {
        joyPointer = -1; aPointer = -1; bPointer = -1; cPointer = -1; dPointer = -1
        input()?.let {
            it.joyX = 0f; it.joyY = 0f
            it.rawA = false; it.rawB = false; it.rawC = false; it.rawD = false
        }
        invalidate()
    }
}
