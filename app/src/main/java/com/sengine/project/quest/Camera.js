// ============================================================================
//  SHADOW QUEST — Camera.js
//  Cinematic side-scrolling camera: smooth follow with look-ahead, vertical
//  soft-lock, boss-arena framing, plus the parallax background and weather
//  layers that live in camera space. Params: world
// ============================================================================
var world = 1;
var target = null;
var shakeT = 0;
var baseSize = 9.2;
var zoomPulse = 0;
var sky = null;
var layers = [];
var fog = null;
var vignette = null;
var weather = [];
var lookAhead = 0;

function start() {
    world = (typeof self.world !== "undefined" && self.world) ? self.world : 1;
    var key = ["forest", "cave", "desert", "frozen", "castle"][Math.max(0, Math.min(4, world - 1))];
    target = scene.find("Player");
    sky = scene.find("SkyLayer");
    fog = scene.find("FogLayer");
    vignette = scene.find("Vignette");
    layers = [scene.find("Parallax0"), scene.find("Parallax1"), scene.find("Parallax2")];
    if (sky) sky.setTexture("bg_" + key + "_sky.png");
    for (var i = 0; i < layers.length; i++) if (layers[i]) layers[i].setTexture("bg_" + key + "_" + i + ".png");
    if (fog) fog.setTexture("fog_" + key + ".png");
    self.setSize(baseSize);
    spawnWeather();
}

function spawnWeather() {
    var kinds = ["Firefly", "Ember", "SandMote", "Snowflake", "Wisp"];
    var name = kinds[Math.max(0, Math.min(4, world - 1))];
    for (var i = 0; i < 30; i++) {
        var p = scene.spawn(name, random(-14, 14), random(-8, 8));
        if (p) { p.active = true; weather.push({ go: p, x: p.x, y: p.y, sp: random(0.4, 1.6), ph: random(0, 6.28) }); }
    }
}

function update(dt) {
    if (!target || target.destroyed) target = scene.find("Player");
    if (!target) return;
    // look-ahead in the facing direction gives the player more view space
    lookAhead = lerp(lookAhead, (target.flipX ? -1 : 1) * 1.6, clamp(dt * 3, 0, 1));
    var tx2 = target.worldX + lookAhead;
    var ty2 = target.worldY + 1.2;
    self.x = lerp(self.x, tx2, clamp(dt * 6, 0, 1));
    self.y = lerp(self.y, ty2, clamp(dt * 4, 0, 1));
    if (self.x < 10) self.x = 10;

    // boss zoom-out
    var boss = scene.find("Boss");
    zoomPulse = lerp(zoomPulse, boss && !boss.destroyed && boss.distanceTo(target) < 16 ? 1 : 0, clamp(dt * 2, 0, 1));
    self.setSize(baseSize + zoomPulse * 1.6);

    // parallax
    var cx = self.worldX, cy = self.worldY;
    if (sky) { sky.setPosition(cx, cy); sky.scaleSet(30, 30); }
    // far layers stay glued to the camera (they are backdrops, not world pieces);
    // near layers drift a little so the depth reads while you run
    var pf = [0.0, 0.015, 0.035];
    var py = [0.0, 0.01, 0.025];
    for (var i = 0; i < layers.length; i++) {
        var l = layers[i];
        if (!l) continue;
        l.setPosition(cx + (cx * pf[i]), cy * py[i] - 1.2 + i * 0.7);
        l.scaleSet(30 + i * 8, 13 + i * 3);
    }
    if (fog) {
        fog.setPosition(cx, cy - 2);
        fog.scaleSet(30, 15);
        fog.setColor(alpha("#FFFFFF", 0.18 + 0.1 * Math.sin(time.time * 0.5)));
    }
    if (vignette) { vignette.setPosition(cx, cy); vignette.scaleSet(32, 19); }

    // weather drifts around the camera
    for (var n = 0; n < weather.length; n++) {
        var w = weather[n];
        if (!w.go || w.go.destroyed) continue;
        w.ph += dt;
        w.y += (world == 4 ? -1.1 : (world == 2 ? 0.8 : -0.6)) * w.sp * dt * 2.2;
        w.x += Math.sin(w.ph * 0.7) * 0.8 * dt * 2 + (world == 3 ? 2.4 * dt : 0);
        if (w.y < cy - 9) { w.y = cy + 9; w.x = cx + random(-14, 14); }
        if (w.y > cy + 9) { w.y = cy - 9; w.x = cx + random(-14, 14); }
        if (w.x > cx + 15) w.x = cx - 15;
        if (w.x < cx - 15) w.x = cx + 15;
        w.go.setPosition(w.x, w.y);
    }
}

function alpha(hex, a) {
    var r = parseInt(hex.substring(1, 3), 16);
    var g = parseInt(hex.substring(3, 5), 16);
    var b = parseInt(hex.substring(5, 7), 16);
    var al = Math.round(Math.max(0, Math.min(1, a)) * 255);
    function h2(v) { var s = v.toString(16).toUpperCase(); return s.length < 2 ? "0" + s : s; }
    return "#" + h2(al) + h2(r) + h2(g) + h2(b);
}
