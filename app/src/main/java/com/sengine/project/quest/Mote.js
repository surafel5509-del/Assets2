// ============================================================================
//  SHADOW QUEST — Mote.js
//  Lightweight drifting particle (firefly / ember / sand / snow / wisp).
//  Weather.js moves the objects; this script only animates twinkle + glow.
//  Params: mote=firefly|ember|sand|snow|wisp|glow
// ============================================================================
var kind = "firefly";
var phase = 0;
var baseScale = 1;

function start() {
    if (typeof self.mote !== "undefined" && self.mote) kind = self.mote;
    else if (typeof self.kindOf !== "undefined" && self.kindOf) kind = self.kindOf;
    phase = random(0, 6.28);
    baseScale = self.scaleX;
    self.setColor(baseColor(0.8));
}

function baseColor(a) {
    var c = {
        firefly: [0xC8, 0xFF, 0x9A],
        ember:   [0xFF, 0x9A, 0x4D],
        sand:    [0xF0, 0xD0, 0x90],
        snow:    [0xFF, 0xFF, 0xFF],
        wisp:    [0xC7, 0x7D, 0xFF],
        glow:    [0xC7, 0x7D, 0xFF]
    }[kind] || [255, 255, 255];
    var al = Math.round(Math.max(0, Math.min(1, a)) * 255);
    function h2(v) { var s = v.toString(16).toUpperCase(); return s.length < 2 ? "0" + s : s; }
    return "#" + h2(al) + h2(c[0]) + h2(c[1]) + h2(c[2]);
}

function update(dt) {
    phase += dt;
    var tw = 0.4 + 0.6 * Math.abs(Math.sin(phase * 1.7));
    self.setColor(baseColor(tw));
    var pulse = 1 + 0.18 * Math.sin(phase * 2.4);
    self.scaleSet(baseScale * pulse, baseScale * pulse);
}
