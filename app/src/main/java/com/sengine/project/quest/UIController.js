// ============================================================================
//  SHADOW QUEST — UIController.js
//  One controller for every Canvas-UI screen: main menu, pause, settings,
//  level select, game over and victory. Buttons report their label here;
//  screens are GameObjects tagged "UIScreen" and toggled by name.
//  Params: screen=main|pause|gameover|victory|settings|levels
// ============================================================================
var Q = require("Quest.js");
var screen = "main";
var save = null;
var inGame = false;
var menuMusicOn = false;
var titleTimer = 0;
var cursor = 0;
var menuItems = [];
var selectedWorld = 1;

function start() {
    if (typeof self.screen !== "undefined" && self.screen) screen = self.screen;
    save = Q.loadSave();
    Q.applyAudioSettings(save);
    if (screen == "main") {
        show("main");
        startMenuMusic();
        refreshContinue();
    }
    if (screen == "pause") showOnly("pauseRoot");
    if (screen == "gameover") showOnly("none");
    if (screen == "victory") showOnly("none");
}

function startMenuMusic() {
    menuMusicOn = true;
    try { audio.playMusic("music_menu.wav"); } catch (e) {}
}

function stopMenuMusic() {
    menuMusicOn = false;
    try { audio.stopMusic(); } catch (e) {}
}

// ---------------------------------------------------------------- screens
function show(name) {
    if (name == "settings") refreshSettings();
    if (name == "levels") refreshLevels();
    screen = name;
    var roots = ["MainMenuRoot", "SettingsRoot", "LevelsRoot", "PauseRoot", "GameOverRoot", "VictoryRoot", "CreditsRoot"];
    for (var i = 0; i < roots.length; i++) {
        var go = scene.find(roots[i]);
        if (go) go.setActive(roots[i] == rootFor(name));
    }
    if (name == "main") { refreshContinue(); refreshTitleStats(); }
    titleTimer = 0;
}

function rootFor(name) {
    return {
        main: "MainMenuRoot", settings: "SettingsRoot", levels: "LevelsRoot",
        pause: "PauseRoot", gameover: "GameOverRoot", victory: "VictoryRoot", credits: "CreditsRoot"
    }[name] || "";
}

function showOnly(name) {
    if (name == "none") { show("__none"); return; }
    show(name.replace("Root", "").toLowerCase());
}

// ---------------------------------------------------------------- buttons
function onClick(label) {
    label = ("" + label).toUpperCase();
    audio.play("sfx_click.wav", 0.8);
    switch (label) {
        case "PLAY": case "NEW GAME": startGame(); break;
        case "CONTINUE": continueGame(); break;
        case "LEVELS": show("levels"); break;
        case "SETTINGS": show("settings"); break;
        case "CREDITS": show("credits"); break;
        case "CLOSE": show("main"); break;
        case "QUIT": case "EXIT": quit(); break;
        case "RESUME": resumeGame(); break;
        case "RESTART": restartWorld(); break;
        case "RETRY": retryWorld(); break;
        case "MAIN MENU": goMenu(); break;
        case "NEXT WORLD": nextWorld(); break;
        case "NEXT LEVEL": nextLevel(); break;
        case "SOUND FX": case "SFX": toggleSetting("sfx"); break;
        case "MUSIC": toggleSetting("music"); break;
        case "SCREEN SHAKE": toggleSetting("shake"); break;
        case "RESET PROGRESS": resetProgress(); break;
        case "WORLD 1": selectWorld(1); break;
        case "WORLD 2": selectWorld(2); break;
        case "WORLD 3": selectWorld(3); break;
        case "WORLD 4": selectWorld(4); break;
        case "WORLD 5": selectWorld(5); break;
        case "START WORLD": case "ENTER": startSelectedWorld(); break;
        case "LEVELCARD1": selectWorld(1); break;
        case "LEVELCARD2": selectWorld(2); break;
        case "LEVELCARD3": selectWorld(3); break;
        case "LEVELCARD4": selectWorld(4); break;
        case "LEVELCARD5": selectWorld(5); break;
        case "BACK":
            if (screen == "levels" || screen == "credits" || screen == "settings") show("main");
            else if (screen == "pause") show("pause");
            else show("main");
            break;
        case "PAUSE": requestPause(); break;
        default: break;
    }
}

function requestPause() {
    var player = scene.find("Player");
    var paused = scene.find("PauseRoot");
    if (paused && paused.active) { resumeGame(); return; }
    time.scale = 0;
    var p = scene.find("PauseRoot");
    if (p) p.setActive(true);
    var fade = scene.find("PauseDim");
    if (fade) fade.setActive(true);
    if (player) player.setVelocity(0, 0);
}

function resumeGame() {
    time.scale = 1;
    var p = scene.find("PauseRoot");
    if (p) p.setActive(false);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(false);
}

function startGame() {
    save = Q.clearSave();
    save.introSeen = true;
    save.world = 1;
    save.maxWorld = 1;
    Q.writeSave(save);
    launch(1);
}

function continueGame() {
    save = Q.loadSave();
    launch(Math.max(1, Math.min(save.maxWorld, save.world)));
}

function startSelectedWorld() {
    save = Q.loadSave();
    if (selectedWorld > save.maxWorld) { audio.play("sfx_hurt.wav", 0.5); return; }
    save.world = selectedWorld;
    save.checkpoint = 0;
    Q.writeSave(save);
    launch(selectedWorld);
}

function selectWorld(i) {
    save = Q.loadSave();
    if (i > save.maxWorld) { audio.play("sfx_hurt.wav", 0.4); return; }
    selectedWorld = i;
    audio.play("sfx_click.wav", 0.5);
    refreshLevels();
}

function launch(world) {
    stopMenuMusic();
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.5);
    after(0.55, function () { scene.load("World" + world); });
}

function quit() {
    save = Q.loadSave();
    Q.writeSave(save);
    stopMenuMusic();
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.6);
    // Standalone APK: close the activity. Editor / preview: stay in the menu.
    after(0.65, function () {
        if (typeof self.quitGame === "function") {
            try { self.quitGame(); return; } catch (e) {}
        }
        scene.load("Menu");
    });
}

function restartWorld() {
    var player = scene.find("Player");
    save = Q.loadSave();
    Q.writeSave(save);
    scene.reload();
}

function retryWorld() {
    save = Q.loadSave();
    save.lives = 3;
    Q.writeSave(save);
    scene.reload();
}

function nextWorld() {
    save = Q.loadSave();
    var w = Math.min(5, (save.world || 1) + 1);
    save.world = w;
    save.checkpoint = 0;
    save.lives = 3;
    Q.writeSave(save);
    if (w <= save.maxWorld || w <= 5) scene.load("World" + w);
}

function nextLevel() {
    save = Q.loadSave();
    if (save.world >= 5) { show("victory"); return; }
    save.world = save.world + 1;
    save.checkpoint = 0;
    save.maxWorld = Math.max(save.maxWorld, save.world);
    Q.writeSave(save);
    scene.load("World" + save.world);
}

function goMenu() {
    stopMenuMusic();
    time.scale = 1;
    scene.load("Menu");
}

function toggleSetting(key) {
    save = Q.loadSave();
    save.settings[key] = save.settings[key] ? 0 : 1;
    Q.writeSave(save);
    Q.applyAudioSettings(save);
    refreshSettings();
}

function resetProgress() {
    save = Q.clearSave();
    Q.applyAudioSettings(save);
    refreshSettings();
    refreshContinue();
    audio.play("sfx_power.wav", 0.6);
}

// ---------------------------------------------------------------- refresh
function refreshContinue() {
    var s = Q.loadSave();
    var btn = scene.find("BtnContinue");
    if (btn) {
        btn.active = s.maxWorld > 1 || s.world > 1 || s.gold > 0 || s.gems > 0;
        btn.send("setLabel", "CONTINUE");
    }
    refreshTitleStats();
}

function refreshTitleStats() {
    var s = Q.loadSave();
    var gold = scene.find("TitleGold");
    if (gold) gold.uiText = "GOLD " + Q.fmt(s.gold);
    var gems = scene.find("TitleGems");
    if (gems) gems.uiText = "GEMS " + s.gems;
    var prog = scene.find("TitleProgress");
    if (prog) prog.uiText = "KINGDOM " + Q.roman(s.maxWorld) + " / V";
    var hero = scene.find("TitleHeroStats");
    if (hero) hero.uiText = "LIVES " + s.lives + "   ·   BLADE LV " + (1 + (s.abilities.damage2 ? 1 : 0));
}

function refreshSettings() {
    var s = Q.loadSave();
    setToggle("KeyFx", s.settings.sfx);
    setToggle("KeyMusic", s.settings.music);
    setToggle("KeyShake", s.settings.shake);
}

function setToggle(name, on) {
    var go = scene.find(name + "State");
    if (go) {
        go.uiText = on ? "ON" : "OFF";
        go.setColor(on ? "#8CFFB0" : "#FF8A8A");
    }
}

function refreshLevels() {
    var s = Q.loadSave();
    for (var i = 1; i <= 5; i++) {
        var card = scene.find("LevelCard" + i);
        var name = scene.find("LevelName" + i);
        var stateGo = scene.find("LevelState" + i);
        var info = Q.KINGDOM.worlds[i - 1];
        var unlocked = i <= s.maxWorld;
        if (name) {
            name.uiText = unlocked ? info.name : "LOCKED";
            name.setColor(unlocked ? info.accent : "#5A6472");
        }
        if (stateGo) {
            stateGo.uiText = unlocked ? (i < s.maxWorld ? "CLEARED" : "AVAILABLE") : "SEALED";
            stateGo.setColor(unlocked ? (i < s.maxWorld ? "#8CFFB0" : "#FFD86F") : "#5A6472");
        }
        if (card) card.setColor(i == selectedWorld ? "#FFFFFFFF" : "#99FFFFFF");
    }
    var start = scene.find("BtnStartWorld");
    if (start) {
        var isUnlocked = selectedWorld <= s.maxWorld;
        start.setColor(isUnlocked ? "#FFFFFFFF" : "#66FFFFFF");
        var st = scene.find("BtnStartWorldLabel");
        if (st) st.uiText = isUnlocked ? ("ENTER " + Q.KINGDOM.worlds[selectedWorld - 1].name) : "WORLD SEALED";
    }
}

// ---------------------------------------------------------------- in-world HUD buttons
function pauseRequested() {
    time.scale = 0;
    var p = scene.find("PauseRoot");
    if (p) p.setActive(true);
    var dim = scene.find("PauseDim");
    if (dim) dim.setActive(true);
}

function update(dt) {
    if (screen == "main") {
        titleTimer += dt;
        var logo = scene.find("TitleLogo");
        if (logo) {
            logo.y = 0.35 + Math.sin(titleTimer * 1.2) * 0.12;
            logo.rotation = Math.sin(titleTimer * 0.7) * 1.2;
        }
        var glow = scene.find("TitleGlow");
        if (glow) {
            glow.scaleSet(6 + Math.sin(titleTimer) * 0.3, 6 + Math.sin(titleTimer) * 0.3);
            glow.rotation = -titleTimer * 6;
        }
    }
}

function onDestroy() {}
