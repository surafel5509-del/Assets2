// ============================================================================
//  SHADOW QUEST — FX.js
//  Shared effect brain for: floating combat text, screen shockwaves, blade
//  slash arcs, boss projectiles, enemy bolts and torch flicker.
//  The template object's params select the behaviour: fx=floattext|shockwave|
//  slash|projectile|bolt|torch
// ============================================================================
var fxKind = "floattext";
var life = 0;
var vx = 0;
var vy = 0;
var spin = 0;
var baseX = 0;
var baseY = 0;

function start() {
    if (typeof fx !== "undefined" && fx) fxKind = fx;
    baseX = self.x;
    baseY = self.y;
    if (fxKind == "floattext") { if (!self.text) self.text = "!"; self.setColor("#FFE9A0"); }
    if (fxKind == "shockwave") { self.scaleSet(0.4, 0.4); self.setColor("#FFFFFF"); }
    if (fxKind == "projectile" || fxKind == "bolt") spin = random(160, 320) * (random() < 0.5 ? -1 : 1);
}

function rise() { vy = 2.8; life = 1.1; }

function colorWithAlpha(hex, a) {
    var r = parseInt(hex.substring(1, 3), 16);
    var g = parseInt(hex.substring(3, 5), 16);
    var b = parseInt(hex.substring(5, 7), 16);
    var al = Math.round(Math.max(0, Math.min(1, a)) * 255);
    function h2(v) { var s = v.toString(16).toUpperCase(); return s.length < 2 ? "0" + s : s; }
    return "#" + h2(al) + h2(r) + h2(g) + h2(b);
}

function update(dt) {
    if (fxKind == "floattext") {
        life -= dt;
        self.y += vy * dt;
        vy = moveToward(vy, -0.3, 5 * dt);
        if (life <= 0) self.destroy();
    } else if (fxKind == "shockwave") {
        life += dt;
        var s = 0.5 + life * 10;
        self.scaleSet(s, s);
        self.setColor(colorWithAlpha("#9FE8FF", Math.max(0, 1 - life * 1.7)));
        if (life > 0.62) self.destroy();
    } else if (fxKind == "slash") {
        life += dt;
        self.scaleSet(2.6 + life * 4, 2.6 + life * 4);
        self.setColor(colorWithAlpha("#FFFFFF", Math.max(0, 1 - life * 4.4)));
        if (life > 0.24) self.destroy();
    } else if (fxKind == "projectile" || fxKind == "bolt") {
        life += dt;
        self.rotation += spin * dt;
        if (life > 3.2) { self.destroy(); return; }
        if (life > 0.12) {
            var hit = scene.raycast2D(self.worldX, self.worldY, 0, -1, 0.7);
            if (hit) {
                var f = scene.spawn("BurstFX", self.worldX, self.worldY);
                if (f) { f.setColor("#FF9A4D"); f.burst(12); after(0.8, function () { if (f) f.destroy(); }); }
                self.destroy();
            }
        }
    } else if (fxKind == "torch") {
        self.scaleSet(1.15 + 0.1 * Math.sin(time.time * 9 + baseX), 1.35 + 0.14 * Math.sin(time.time * 7 + baseX));
    }
}

function onCollision(other) {
    if (fxKind != "projectile" && fxKind != "bolt") return;
    if (other.tag == "Player") {
        other.send("hurt", fxKind == "projectile" ? 2 : 1);
        self.destroy();
    }
}
