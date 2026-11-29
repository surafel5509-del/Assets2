// ============================================================================
//  SHADOW QUEST — GameManager.js
//  One director script shared by every HUD proxy object. The proxy acts on
//  behalf of its own GameObject name, so the gameplay scripts can simply do
//  scene.find("BossBar").send("show", {...}) without knowing the HUD layout.
//
//  BossBar            show({name,hp,max}) / setHp(v) / telegraph(name) / hide()
//  BossPhase          show(phaseIndex)
//  IntroCard          show(world)
//  CheckpointBanner   show(index)
//  AbilityBanner      show({key,label})
//  GameOverScreen     show({lives,gold})
//  LevelClearScreen   show({world})
//  GameManager        world director (intro banner, boss music)
// ============================================================================
var Q = require("Quest.js");
var kind = "";
var world = 1;
var introTimer = 0.9;
var cleared = false;
var bossActive = false;

function start() {
    kind = self.name || "GameManager";
    world = (typeof self.world !== "undefined" && self.world) ? self.world : 0;
    if (!world) world = parseInt((scene.name || "").replace(/[^0-9]/g, "")) || 1;
}

function key() {
    return ["forest", "cave", "desert", "frozen", "castle"][Math.max(0, Math.min(4, world - 1))];
}

function hud() { return scene.find("HUD"); }

// ---------------------------------------------------------------- boss bar
function show(data) {
    if (kind == "BossBar") {
        bossActive = true;
        var h = hud();
        if (h) h.send("showBoss", data);
        var root = scene.find("BossBarRoot");
        if (root) root.setActive(true);
        audio.playMusic("boss_" + key() + ".wav");
        return;
    }
    if (kind == "BossPhase") {
        var p = (typeof data === "number") ? data : 1;
        var h2 = hud();
        if (h2) h2.send("showBanner", {
            title: p >= 3 ? "FINAL PHASE" : "PHASE " + Q.roman(p),
            sub: "THE GUARDIAN GROWS RESTLESS", seconds: 2.0
        });
        scene.shake(0.8);
        return;
    }
    if (kind == "IntroCard") {
        var w = (typeof data === "number") ? data : world;
        var info = Q.KINGDOM.worlds[Math.max(0, Math.min(4, (w || 1) - 1))];
        var h3 = hud();
        if (h3) h3.send("showBanner", { title: info.name, sub: info.title.toUpperCase(), seconds: 3.2 });
        return;
    }
    if (kind == "CheckpointBanner") {
        var h4 = hud();
        if (h4) h4.send("showBanner", { title: "CHECKPOINT " + Q.roman((data || 0) + 1), sub: "PROGRESS RECORDED", seconds: 1.8 });
        return;
    }
    if (kind == "AbilityBanner") {
        var label = (data && data.label) ? data.label : "NEW POWER";
        var h5 = hud();
        if (h5) h5.send("showBanner", { title: label.toUpperCase(), sub: "A NEW POWER AWAKENS", seconds: 3.0 });
        return;
    }
    if (kind == "GameOverScreen") {
        var h6 = hud();
        if (h6) h6.send("showGameOver", data || {});
        return;
    }
    if (kind == "LevelClearScreen") {
        if (cleared) return;
        cleared = true;
        var h7 = hud();
        if (h7) h7.send("showLevelClear", data && data.world !== undefined ? data : { world: world });
        return;
    }
    // plain GameManager banner
    var h8 = hud();
    if (h8) h8.send("showBanner", { title: "" + data, sub: "", seconds: 2.4 });
}

function setHp(v) {
    var h = hud();
    if (h) h.send("setBossHp", v);
}

function telegraph(name) {
    var h = hud();
    if (h) h.send("telegraph", name);
}

function hide() {
    bossActive = false;
    var h = hud();
    if (h) h.send("hideBoss");
    var root = scene.find("BossBarRoot");
    if (root) root.setActive(false);
    if (cleared) return;
    // hand the music back to the world theme when the guardian falls
    audio.playMusic("music_" + key() + ".wav");
}

// ---------------------------------------------------------------- director
function update(dt) {
    if (kind != "GameManager") return;
    if (introTimer > 0) {
        introTimer -= dt;
        if (introTimer <= 0) {
            var info = Q.KINGDOM.worlds[world - 1];
            var h = hud();
            if (h) h.send("showBanner", { title: info.name, sub: info.title.toUpperCase(), seconds: 3.0 });
        }
    }
}

/** Player respawned: clear the game-over overlay. */
function onRespawn() {
    var root = scene.find("GameOverRoot");
    if (root) root.setActive(false);
    time.scale = 1;
}

function onStop() {}
