package com.sengine.engine

import android.view.KeyEvent
import com.sengine.engine.render.View2D
import java.util.concurrent.ConcurrentHashMap

/**
 * Unified input: virtual joystick + four action buttons on touch devices,
 * WASD / arrows / space / J / K / L / Esc on hardware keyboards and gamepads.
 *
 * Raw values are written from the UI thread; [beginFrame] converts them into
 * the per-frame edge-triggered state that scripts read.
 */
class Input {
    // raw state written from the UI thread
    @Volatile var joyX = 0f
    @Volatile var joyY = 0f
    @Volatile var rawA = false
    @Volatile var rawB = false
    @Volatile var rawC = false
    @Volatile var rawD = false
    @Volatile var rawTouching = false
    @Volatile var rawTouchSX = 0f
    @Volatile var rawTouchSY = 0f
    @Volatile var tapPending = false
    val keys: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    // per-frame state read by scripts
    var axisX = 0f; private set
    var axisY = 0f; private set
    var a = false; private set
    var b = false; private set
    var aDown = false; private set
    var bDown = false; private set
    var c = false; private set
    var d = false; private set
    var cDown = false; private set
    var dDown = false; private set
    var pauseDown = false; private set
    var touching = false; private set
    var tapped = false; private set
    var touchX = 0f; private set
    var touchY = 0f; private set

    private var prevA = false
    private var prevB = false
    private var prevC = false
    private var prevD = false
    private var prevEscape = false

    private fun held(code: Int) = code in keys

    fun beginFrame(view: View2D) {
        var kx = 0f
        var ky = 0f
        if (KeyEvent.KEYCODE_A in keys || KeyEvent.KEYCODE_DPAD_LEFT in keys) kx -= 1f
        if (KeyEvent.KEYCODE_D in keys || KeyEvent.KEYCODE_DPAD_RIGHT in keys) kx += 1f
        if (KeyEvent.KEYCODE_S in keys || KeyEvent.KEYCODE_DPAD_DOWN in keys) ky -= 1f
        if (KeyEvent.KEYCODE_W in keys || KeyEvent.KEYCODE_DPAD_UP in keys) ky += 1f
        axisX = (joyX + kx).coerceIn(-1f, 1f)
        axisY = (joyY + ky).coerceIn(-1f, 1f)

        val jump = rawA || held(KeyEvent.KEYCODE_SPACE) || held(KeyEvent.KEYCODE_BUTTON_A) ||
            held(KeyEvent.KEYCODE_W) || held(KeyEvent.KEYCODE_DPAD_UP)
        val attack = rawB || held(KeyEvent.KEYCODE_J) || held(KeyEvent.KEYCODE_Z) ||
            held(KeyEvent.KEYCODE_BUTTON_B) || held(KeyEvent.KEYCODE_BUTTON_X)
        val dash = rawC || held(KeyEvent.KEYCODE_K) || held(KeyEvent.KEYCODE_X) ||
            held(KeyEvent.KEYCODE_SHIFT_LEFT) || held(KeyEvent.KEYCODE_BUTTON_R1)
        val special = rawD || held(KeyEvent.KEYCODE_L) || held(KeyEvent.KEYCODE_C) ||
            held(KeyEvent.KEYCODE_BUTTON_Y) || held(KeyEvent.KEYCODE_BUTTON_L1)
        val esc = held(KeyEvent.KEYCODE_ESCAPE) || held(KeyEvent.KEYCODE_P) ||
            held(KeyEvent.KEYCODE_BUTTON_START) || held(KeyEvent.KEYCODE_MENU)

        aDown = jump && !prevA
        bDown = attack && !prevB
        cDown = dash && !prevC
        dDown = special && !prevD
        pauseDown = esc && !prevEscape
        prevA = jump; prevB = attack; prevC = dash; prevD = special; prevEscape = esc
        a = jump; b = attack; c = dash; d = special

        touching = rawTouching
        tapped = tapPending
        tapPending = false
        touchX = view.screenToWorldX(rawTouchSX)
        touchY = view.screenToWorldY(rawTouchSY)
    }

    fun clear() {
        joyX = 0f; joyY = 0f; rawA = false; rawB = false; rawC = false; rawD = false
        rawTouching = false; tapPending = false
        keys.clear()
        a = false; b = false; aDown = false; bDown = false
        c = false; d = false; cDown = false; dDown = false; pauseDown = false
        prevA = false; prevB = false; prevC = false; prevD = false; prevEscape = false
        tapped = false; touching = false
    }
}
