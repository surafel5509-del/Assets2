// ============================================================================
//  SHADOW QUEST — Screen.js
//  Full-screen fade transitions (black overlay) used between scenes,
//  on respawn and on level clear. Params: none.
// ============================================================================
var target = 1;
var alpha = 1;
var speed = 2;
var active = true;

function start() { setAlpha(1); }

function colorWithAlpha(hex, a) {
    var r = parseInt(hex.substring(1, 3), 16);
    var g = parseInt(hex.substring(3, 5), 16);
    var b = parseInt(hex.substring(5, 7), 16);
    var al = Math.round(Math.max(0, Math.min(1, a)) * 255);
    function h2(v) { var s = v.toString(16).toUpperCase(); return s.length < 2 ? "0" + s : s; }
    return "#" + h2(al) + h2(r) + h2(g) + h2(b);
}

function setAlpha(a) {
    alpha = Math.max(0, Math.min(1, a));
    self.setColor(colorWithAlpha("#05060A", alpha));
}

function fadeIn(sec) { target = 0; speed = 1 / Math.max(0.15, sec || 0.6); active = true; }
function fadeOut(sec) { target = 1; speed = 1 / Math.max(0.15, sec || 0.6); active = true; }
function clear() { target = 0; setAlpha(0); active = false; }

function update(dt) {
    if (!active) return;
    if (alpha < target) setAlpha(Math.min(target, alpha + speed * dt));
    else if (alpha > target) setAlpha(Math.max(target, alpha - speed * dt));
    if (alpha == target) active = false;
}
