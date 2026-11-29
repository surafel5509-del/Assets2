// ============================================================================
//  SHADOW QUEST — HUD.js
//  Gameplay UI: health pips + red bar, energy bar, gold / gems / lives,
//  ability icons, boss health bar with phase text and attack telegraph,
//  banners (world intro, checkpoint, new power) and the pause screen.
// ============================================================================
var Q = require("Quest.js");
var hp = 5; var maxHp = 5;
var energy = 100; var maxEnergy = 100;
var gold = 0; var gems = 0; var lives = 3;
var shownHp = 5; var shownEnergy = 100;
var hpFlash = 0;
var lowPulse = 0;
var bossMax = 0; var bossHp = 0; var bossName = "";
var bossPhase = 1;
var telegraphTimer = 0;
var pauseOpen = false;
var bannerTimer = 0;
var worldId = 1;

function start() {
    var s = Q.loadSave();
    gold = s.gold; gems = s.gems; lives = s.lives;
    worldId = parseInt(scene.name.replace(/[^0-9]/g, "")) || 1;
    var p = scene.find("Player");
    if (p) {
        hp = 5; maxHp = 5;
    }
    var root = scene.find("PauseRoot");
    if (root) root.setActive(false);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(false);
    var bb = scene.find("BossBarRoot");
    if (bb) bb.setActive(false);
    hideBanner();
    setTitle();
}

function setTitle() {
    var w = Q.KINGDOM.worlds[worldId - 1];
    var name = scene.find("WorldNameText");
    if (name) { name.uiText = w.name; name.setColor(w.accent); }
    var sub = scene.find("WorldSubText");
    if (sub) sub.uiText = w.title.toUpperCase();
    var num = scene.find("WorldNumText");
    if (num) num.uiText = "WORLD " + Q.roman(worldId) + " / V";
}

// ---------------------------------------------------------------- stats
function setStats(st) {
    if (st.hp !== undefined) {
        if (st.hp < hp) hpFlash = 1;
        hp = st.hp;
    }
    if (st.maxHp !== undefined) maxHp = st.maxHp;
    if (st.energy !== undefined) energy = st.energy;
    if (st.maxEnergy !== undefined) maxEnergy = st.maxEnergy;
    if (st.gold !== undefined) gold = st.gold;
    if (st.gems !== undefined) gems = st.gems;
    if (st.lives !== undefined) lives = st.lives;
    setIcon("IconDoubleJump", st.doubleJump);
    setIcon("IconDash", st.dash);
    setIcon("IconPower", st.power);
}

function setIcon(name, on) {
    var go = scene.find(name);
    if (go) go.setColor(on ? "#9FE8FF" : "#44506A");
}

function refreshHud() {
    var p = scene.find("Player");
    if (p) p.send("refreshHud");
    var s = Q.loadSave();
    gold = s.gold; gems = s.gems; lives = s.lives;
}

// ---------------------------------------------------------------- per frame
function update(dt) {
    if (input.pauseDown) togglePause();
    // the on-screen pause control is pointless while an overlay is up
    var pauseBtn = scene.find("BtnPause");
    if (pauseBtn) {
        var blocked = pauseOpen;
        var go2 = scene.find("GameOverRoot"); if (go2 && go2.active) blocked = true;
        var go3 = scene.find("LevelClearRoot"); if (go3 && go3.active) blocked = true;
        if (pauseBtn.active == blocked) pauseBtn.setActive(!blocked);
    }
    shownHp = damp(shownHp, hp, 9, dt);
    shownEnergy = damp(shownEnergy, energy, 12, dt);
    hpFlash = Math.max(0, hpFlash - dt * 2.4);
    lowPulse += dt * 5;

    var hpBar = scene.find("HpFill");
    if (hpBar) {
        hpBar.uiProgress = Math.max(0, shownHp / Math.max(1, maxHp));
        hpBar.setColor(hp <= 2 && Math.sin(lowPulse) > 0 ? "#FF9A8A" : "#E35B4B");
    }
    for (var i = 0; i < 6; i++) {
        var pip = scene.find("HpPip" + i);
        if (pip) pip.setColor(i < Math.ceil(Math.max(0, hp)) ? "#FF6B5B" : "#3A2430");
    }
    var enBar = scene.find("EnergyFill");
    if (enBar) enBar.uiProgress = Math.max(0, shownEnergy / Math.max(1, maxEnergy));
    var goldT = scene.find("GoldText");
    if (goldT) goldT.uiText = Q.fmt(gold);
    var gemT = scene.find("GemText");
    if (gemT) gemT.uiText = "" + gems;
    var lifeT = scene.find("LivesText");
    if (lifeT) lifeT.uiText = "x" + Math.max(0, lives);

    // boss bar
    if (bossMax > 0) {
        var fill = scene.find("BossFill");
        if (fill) fill.uiProgress = Math.max(0, bossHp / bossMax);
        var txt = scene.find("BossHpText");
        if (txt) txt.uiText = Math.ceil(Math.max(0, bossHp)) + " / " + bossMax;
    }
    if (telegraphTimer > 0) {
        telegraphTimer -= dt;
        if (telegraphTimer <= 0) {
            var t = scene.find("BossTelegraph");
            if (t) t.setActive(false);
        }
    }
    if (bannerTimer > 0) {
        bannerTimer -= dt;
        if (bannerTimer <= 0) hideBanner();
    }
}

// ---------------------------------------------------------------- pause
function togglePause() {
    var root = scene.find("PauseRoot");
    if (!root) return;
    pauseOpen = !root.active;
    root.setActive(pauseOpen);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(pauseOpen);
    time.scale = pauseOpen ? 0 : 1;
    if (pauseOpen) audio.play("sfx_click.wav", 0.6);
}

function resume() {
    var root = scene.find("PauseRoot");
    if (root) root.setActive(false);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(false);
    pauseOpen = false;
    time.scale = 1;
}

// ---------------------------------------------------------------- banners
function showBanner(data) {
    // send() forwards a single argument: {title, sub, seconds}
    var root = scene.find("BannerRoot");
    var t = scene.find("BannerTitle");
    var s = scene.find("BannerSub");
    if (t) t.uiText = (data && data.title) ? data.title : ("" + (data || ""));
    if (s) s.uiText = (data && data.sub) ? data.sub : "";
    if (root) root.setActive(true);
    bannerTimer = (data && data.seconds) ? data.seconds : 2.6;
    if (data && data.color) { if (t) t.setColor(data.color); }
}

function hideBanner() {
    var root = scene.find("BannerRoot");
    if (root) root.setActive(false);
}

// ---------------------------------------------------------------- boss
function showBoss(data) {
    bossName = data.name || "GUARDIAN";
    bossMax = data.max || 40;
    bossHp = data.hp || bossMax;
    bossPhase = 1;
    var root = scene.find("BossBarRoot");
    if (root) root.setActive(true);
    var n = scene.find("BossName");
    if (n) n.uiText = bossName;
    // derive the phase from the health that was handed in (the bar can be
    // re-shown when a boss changes phase, so never hard-code phase I)
    bossPhase = 0;
    setBossHp(bossHp);
}

function setBossHp(v) {
    bossHp = Math.max(0, v);
    var ratio = bossMax > 0 ? bossHp / bossMax : 0;
    var ph = ratio > 0.6 ? 1 : (ratio > 0.3 ? 2 : 3);
    if (ph != bossPhase) {
        bossPhase = ph;
        var p = scene.find("BossPhaseText");
        if (p) p.uiText = ph == 3 ? "FINAL PHASE" : ("PHASE " + Q.roman(ph));
        if (p) p.setColor(ph == 3 ? "#FF6B8A" : "#C77DFF");
    }
}

function hideBoss() {
    var root = scene.find("BossBarRoot");
    if (root) root.setActive(false);
}

function telegraph(name) {
    var t = scene.find("BossTelegraph");
    if (!t) return;
    var pretty = {
        rootSlam: "ROOT SLAM", leafStorm: "LEAF STORM", summonSlime: "CALL OF THE GROVE",
        crystalSlam: "CRYSTAL SLAM", rockFall: "ROCKFALL", summonBat: "SWARM",
        burrowCharge: "BURROW CHARGE", sandSpit: "SAND SPIT", summonScorpion: "STINGERS",
        iceShards: "ICE SHARDS", frostNova: "FROST NOVA", summonWraith: "SOUL CALL",
        shadowSlash: "SHADOW SLASH", darkMeteor: "DARK METEOR", summonSkeleton: "RISE", voidWave: "VOID WAVE"
    }[name] || name;
    t.uiText = "\u25B6 " + pretty + " \u25C0";
    t.setActive(true);
    telegraphTimer = 0.9;
}

function onStop() { time.scale = 1; }

// ---------------------------------------------------------------- screens
function showGameOver(data) {
    var root = scene.find("GameOverRoot");
    if (root) root.setActive(true);
    var t = scene.find("GameOverStats");
    if (t) t.uiText = "GOLD  " + Q.fmt(data ? data.gold || 0 : 0) + "      LIVES LEFT  " + (data ? data.lives || 0 : 0);
    var s = scene.find("PauseRoot");
    if (s) s.setActive(false);
    time.scale = 1;
    audio.stopMusic();
    audio.play("sfx_gameover.wav");
}

function showLevelClear(data) {
    var root = scene.find("LevelClearRoot");
    if (root) root.setActive(true);
    var s = Q.loadSave();
    var t = scene.find("ClearTitle");
    if (t) t.uiText = (data && data.world >= 5) ? "THE KINGDOM IS SAVED" : "WORLD " + Q.roman((data ? data.world : 1)) + " CLEARED";
    var st = scene.find("ClearStats");
    if (st) st.uiText = "GOLD " + Q.fmt(s.gold) + "     GEMS " + s.gems + "     KILLS " + (s.kills || 0);
    var next = scene.find("BtnNextWorld");
    if (next) next.setActive(!!(data && data.world < 5));
    var vic = scene.find("BtnVictoryNext");
    if (vic) vic.setActive(!!(data && data.world >= 5));
    audio.stopMusic();
    audio.play("sfx_victory.wav");
}
