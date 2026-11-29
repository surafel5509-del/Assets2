// ============================================================================
//  SHADOW QUEST : THE LOST KINGDOM
//  Quest.js — shared quest data, save system and gameplay helpers.
//  Every gameplay script loads this with require("Quest.js").
// ============================================================================

var KINGDOM = {
    worlds: [
        { id: 1, name: "ENCHANTED FOREST",      title: "The Whispering Woods",   accent: "#59C16B", boss: "ELDER TREANT" },
        { id: 2, name: "DARK UNDERGROUND CAVE", title: "Halls of the Deep",      accent: "#7B8CE0", boss: "GLOOM GOLEM" },
        { id: 3, name: "FORGOTTEN DESERT",      title: "Sands of the Old Kings", accent: "#E7C36A", boss: "DUNE WYRM" },
        { id: 4, name: "FROZEN MOUNTAINS",      title: "Peaks of Endless Night", accent: "#7FD6E8", boss: "FROST SENTINEL" },
        { id: 5, name: "SHADOW KING'S CASTLE",  title: "The Final Throne",       accent: "#C05CC8", boss: "THE SHADOW KING" }
    ],
    /** Ability unlock found in each world. */
    unlocks: [
        { key: "doubleJump", label: "SPIRIT WINGS", desc: "Press JUMP again in the air", world: 1 },
        { key: "dash",       label: "SHADOW STEP",  desc: "Press DASH to blink forward", world: 2 },
        { key: "power",      label: "SOUL BURST",   desc: "Press POWER to unleash energy", world: 3 },
        { key: "damage2",    label: "RUNEBLADE",    desc: "Your blade cuts deeper", world: 4 }
    ]
};

function newSave() {
    return {
        world: 1,
        checkpoint: 0,
        maxWorld: 1,
        gold: 0,
        gems: 0,
        lives: 3,
        blade: 1,
        kills: 0,
        deaths: 0,
        playSeconds: 0,
        abilities: { doubleJump: false, dash: false, power: false, damage2: false },
        best: {},
        settings: { sfx: 1, music: 1, shake: 1 },
        introSeen: false
    };
}

function loadSave() {
    var s = null;
    try {
        var raw = assets.readText("save.txt");
        if (raw && raw.length > 4) s = JSON.parse(raw);
    } catch (e) { s = null; }
    if (!s || typeof s !== "object") s = newSave();
    var d = newSave();
    for (var k in d) if (s[k] === undefined) s[k] = d[k];
    if (!s.abilities) s.abilities = d.abilities;
    if (!s.settings) s.settings = d.settings;
    if (!s.best) s.best = {};
    if (!s.abilities) s.abilities = newSave().abilities;
    for (var a in d.abilities) if (s.abilities[a] === undefined) s.abilities[a] = false;
    return s;
}

/** Persists only genuinely new bests / progress; the caller sends deltas. */
function addProgress(dGold, dGems, dKills) {
    var s = loadSave();
    s.gold = Math.max(0, (s.gold || 0) + (dGold || 0));
    s.gems = Math.max(0, (s.gems || 0) + (dGems || 0));
    s.kills = (s.kills || 0) + (dKills || 0);
    writeSave(s);
    return s;
}

function writeSave(s) {
    try { assets.writeText("save.txt", JSON.stringify(s)); } catch (e) { warn("could not save progress"); }
}

function clearSave() {
    var s = newSave();
    writeSave(s);
    return s;
}

/** Per-world difficulty budget. */
function tuning(world) {
    return {
        hp: 4 + world,
        maxEnergy: 100,
        enemyHp: 1 + Math.floor((world - 1) / 2),
        bossHp: 30 + world * 12,
        coinValue: 5 + world * 2
    };
}

function applyAudioSettings(s) {
    try {
        audio.setSfxVolume(s.settings.sfx ? 1 : 0);
        audio.setMusicVolume(s.settings.music ? 0.9 : 0);
    } catch (e) {}
}

// ---------------------------------------------------------------- FX helpers
function floatText(x, y, msg, color) {
    var go = scene.spawn("FloatText", x, y);
    if (!go) return null;
    go.text = msg;
    if (color) go.setColor(color);
    go.send("rise");
    return go;
}

function fxBurst(x, y, color, amount) {
    var fx = scene.spawn("BurstFX", x, y);
    if (!fx) return null;
    if (color) fx.setColor(color);
    fx.burst(amount || 16);
    after(1.1, function () { if (fx) fx.destroy(); });
    return fx;
}

function fmt(n) {
    n = Math.floor(n || 0);
    var s = "" + n, out = "";
    while (s.length > 3) { out = "," + s.substring(s.length - 3) + out; s = s.substring(0, s.length - 3); }
    return s + out;
}

function roman(n) {
    var r = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"];
    return r[Math.max(0, Math.min(9, n - 1))];
}

function clamp01(v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

module.exports = {
    KINGDOM: KINGDOM,
    newSave: newSave,
    loadSave: loadSave,
    writeSave: writeSave,
    clearSave: clearSave,
    addProgress: addProgress,
    tuning: tuning,
    applyAudioSettings: applyAudioSettings,
    floatText: floatText,
    fxBurst: fxBurst,
    fmt: fmt,
    roman: roman,
    clamp01: clamp01
};
