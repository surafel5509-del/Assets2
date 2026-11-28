// ============================================================================
//  SHADOW QUEST — Weather.js
//  Camera-space precipitation and ambience that follows the player, so it is
//  always on screen on any resolution. Params: world
//  Forest: rain + fireflies · Cave: ash + dripping water · Desert: sandstorm
//  Frozen: snowfall · Castle: embers + shadow wisps
// ============================================================================
var world = 1;
var drops = [];
var cam = null;
var spawnTimer = 0;

function start() {
    world = (typeof self.world !== "undefined" && self.world) ? self.world : 1;
    cam = scene.camera;
    var n = 44;
    for (var i = 0; i < n; i++) drops.push(newDrop(true));
}

function newDrop(anywhere) {
    var cam2 = scene.camera;
    var cx = cam2 ? cam2.worldX : 0;
    var cy = cam2 ? cam2.worldY : 0;
    return {
        go: null,
        template: templateName(),
        x: cx + random(-14, 14),
        y: cy + (anywhere ? random(-9, 9) : random(6, 10)),
        v: 0
    };
}

// weather particle template for this world
function templateName() {
    if (world == 1) return "RainDrop";
    if (world == 5) return "Ash";
    if (world == 3) return "SandMote";
    if (world == 4) return "Snowflake";
    return "Drip";
}

function update(dt) {
    cam = scene.camera;
    if (!cam) return;
    var cx = cam.worldX, cy = cam.worldY;
    var isRain = world == 1 || world == 5;
    var isSnow = world == 4;
    var isSand = world == 3;
    for (var i = 0; i < drops.length; i++) {
        var d = drops[i];
        if (!d.go || d.go.destroyed) {
            d.go = scene.spawn(d.template, d.x, d.y);
            if (!d.go) continue;
            d.go.setActive(true);
            d.go.order = 840;      // above gameplay, below the vignette
            d.v = random(0.7, 1.5);
        }
        if (isRain) {
            d.y -= (11 + d.v * 8) * dt;
            d.x += 1.6 * dt;
        } else if (isSnow) {
            d.y -= (1.6 + d.v) * dt;
            d.x += Math.sin(time.time * 1.3 + i) * 1.4 * dt;
        } else if (isSand) {
            d.y -= (0.4 + d.v * 0.4) * dt;
            d.x += (3.2 + d.v * 2) * dt;
        } else {
            d.y -= (0.9 + d.v * 0.6) * dt;
            d.x += Math.sin(time.time + i) * 0.5 * dt;
        }
        // wrap around the camera
        if (d.y < cy - 10) { d.y = cy + 10; d.x = cx + random(-14, 14); }
        if (d.x > cx + 15) d.x = cx - 15;
        if (d.x < cx - 15) d.x = cx + 15;
        d.go.setPosition(d.x, d.y);
        d.go.scaleSet(d.v * (isRain ? 0.5 : 1), d.v * (isRain ? 1.1 : 1));
    }
}
