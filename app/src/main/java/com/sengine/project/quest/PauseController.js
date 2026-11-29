// ============================================================================
//  SHADOW QUEST — PauseController.js
//  Owns the in-game overlay screens: pause, game over, world clear and
//  victory. Every button is wired; nothing is a placeholder.
// ============================================================================
var Q = require("Quest.js");
var world = 1;
var lastGold = 0;

function start() {
    world = parseInt((scene.name || "").replace(/[^0-9]/g, "")) || 1;
    var s = Q.loadSave();
    var btn = scene.find("PauseBtn2");
    if (btn) btn.setLabel(s.settings.sfx ? "SOUND: ON" : "SOUND: OFF");
}

// ---------------------------------------------------------------- buttons
function onClick(label) {
    label = ("" + label).toUpperCase();
    audio.play("sfx_click.wav", 0.8);
    switch (label) {
        case "RESUME": resume(); break;
        case "RESTART": reload(true); break;
        case "RETRY": reload(false); break;
        case "MAIN MENU": toMenu(); break;
        case "NEXT WORLD": nextWorld(); break;
        case "RETURN TO MENU": toMenu(); break;
        case "SETTINGS": case "SOUND: ON": case "SOUND: OFF": toggleSfx(); break;
        default: break;
    }
}


function resume() {
    time.scale = 1;
    hide("PauseRoot");
    hide("PauseDim");
    var hud = scene.find("HUD");
    if (hud) hud.send("resume");
}

function reload(resetLives) {
    time.scale = 1;
    var s = Q.loadSave();
    if (resetLives) s.lives = 3;
    s.world = world;
    Q.writeSave(s);
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.4);
    after(0.45, function () { scene.reload(); });
}

function nextWorld() {
    time.scale = 1;
    var s = Q.loadSave();
    var next = Math.min(5, world + 1);
    s.world = next;
    s.checkpoint = 0;
    s.lives = 3;
    s.maxWorld = Math.max(s.maxWorld || 1, next);
    Q.writeSave(s);
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.5);
    after(0.55, function () { scene.load("World" + next); });
}

function toMenu() {
    time.scale = 1;
    var s = Q.loadSave();
    s.world = world;
    s.maxWorld = Math.max(s.maxWorld || 1, world);
    Q.writeSave(s);
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.5);
    after(0.55, function () { scene.load("Menu"); });
}

/** Toggles sound effects straight from the pause menu, label and save included. */
function toggleSfx() {
    var s = Q.loadSave();
    s.settings.sfx = s.settings.sfx ? 0 : 1;
    Q.writeSave(s);
    Q.applyAudioSettings(s);
    var btn = scene.find("PauseBtn2");
    if (btn) btn.setLabel(s.settings.sfx ? "SOUND: ON" : "SOUND: OFF");
    var hud = scene.find("HUD");
    if (hud) hud.send("showBanner", {
        title: s.settings.sfx ? "SOUND ON" : "SOUND OFF",
        sub: "CHANGE MUSIC IN THE MAIN MENU", seconds: 1.6
    });
}

/** Called by the player after a respawn so the overlay clears itself. */
function onRespawn() {
    hide("GameOverRoot");
    time.scale = 1;
}

function hide(name) {
    var go = scene.find(name);
    if (go) go.setActive(false);
}

// ---------------------------------------------------------------- events
function onToggle() {
    var root = scene.find("PauseRoot");
    if (!root) return;
    if (root.active) { resume(); return; }
    time.scale = 0;
    root.setActive(true);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(true);
}

function onStop() { time.scale = 1; }
