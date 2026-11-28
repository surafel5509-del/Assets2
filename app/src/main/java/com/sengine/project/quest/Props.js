// ============================================================================
//  SHADOW QUEST — Props.js
//  Interactive world objects: checkpoints, ability shrines, breakable crates
//  and pottery, hazard flames and the level-exit portal.
//  Params: kind=checkpoint|unlock|breakable|hazard|exit, index, ability
// ============================================================================
var Q = require("Quest.js");
var kind = "checkpoint";
var index = 0;
var ability = "";
var active = false;
var broken = false;
var baseY = 0;
var started = false;

function start() {
    if (typeof self.kind !== "undefined" && self.kind) kind = self.kind;
    if (typeof self.index !== "undefined") index = self.index;
    if (typeof self.ability !== "undefined" && self.ability) ability = self.ability;
    baseY = self.y;
    if (kind == "checkpoint") {
        self.setColor("#6E7A8A");
        started = false;
    }
    if (kind == "unlock") {
        self.play("prop_crystal.anim");
    }
    if (kind == "exit") {
        self.setColor("#C77DFF");
    }
    if (kind == "hazard") {
        self.play("prop_torch.anim");
    }
    // Restore activation state from the save file so checkpoints stay lit.
    var save = Q.loadSave();
    if (kind == "checkpoint" && save.world == world() && save.checkpoint >= index && index > 0) {
        activate(true);
    }
}

function world() {
    var w = 1;
    try { w = parseInt(scene.name.replace(/[^0-9]/g, "")) || 1; } catch (e) {}
    return w;
}

function update(dt) {
    if (kind == "checkpoint") {
        self.y = baseY + (active ? Math.sin(time.time * 2) * 0.06 : 0);
    } else if (kind == "unlock") {
        self.y = baseY + Math.sin(time.time * 1.6) * 0.18;
        self.rotation = Math.sin(time.time * 0.8) * 4;
    } else if (kind == "exit") {
        self.rotation += 30 * dt;
        self.scaleSet(2.2 + Math.sin(time.time * 3) * 0.12, 3.2 + Math.sin(time.time * 3) * 0.14);
    } else if (kind == "hazard") {
        // hazards pulse and emit embers
        if (random() < 0.08) {
            var e = scene.spawn("BurstFX", self.worldX + random(-0.4, 0.4), self.worldY + 0.6);
            if (e) { e.setColor("#FF9A4D"); e.burst(2); after(0.5, function () { if (e) e.destroy(); }); }
        }
    }
}

function activate(silent) {
    if (kind != "checkpoint") return;
    active = true;
    self.setColor("#FFD86F");
    self.setShaderParam(0.35);
    if (!silent) {
        var flag = scene.find("CheckpointFlag_" + index);
        if (flag) flag.setColor("#FFD86F");
        var player = scene.find("Player");
        if (player) player.send("activateCheckpoint", { x: self.worldX, y: self.worldY + 1.2, index: index });
        var b = scene.find("CheckpointBanner");
        if (b) b.send("show", index);
        audio.play("sfx_checkpoint.wav");
        Q.fxBurst(self.worldX, self.worldY, "#FFD86F", 18);
    }
}

function grant() {
    if (broken) return;
    broken = true;
    var player = scene.find("Player");
    if (kind == "unlock" || kind == "finalUnlock") {
        audio.play("sfx_equip.wav");
        if (player) player.send("grantAbility", { key: ability, label: abilityLabel() });
        Q.fxBurst(self.worldX, self.worldY, "#C77DFF", 40);
        scene.shake(1.0);
        self.destroy();
    }
}

function abilityLabel() {
    return {
        doubleJump: "SPIRIT WINGS",
        dash: "SHADOW STEP",
        power: "SOUL BURST",
        damage2: "RUNEBLADE"
    }[ability] || "NEW POWER";
}

function breakIt() {
    if (broken || kind != "breakable") return;
    broken = true;
    audio.play("sfx_hit.wav", 0.6);
    Q.fxBurst(self.worldX, self.worldY, "#C8A070", 16);
    var player = scene.find("Player");
    var gold = 5 + randomInt(0, 12);
    if (player) player.send("addGold", gold);
    Q.floatText(self.worldX, self.worldY + 0.6, "+" + gold, "#FFD86F");
    if (random() < 0.35) {
        var h = scene.spawn("HeartPickup", self.worldX, self.worldY + 0.2);
        if (h) h.setActive(true);
    }
    self.destroy();
}

function onTrigger(other) {
    if (other.tag != "Player") return;
    if (kind == "checkpoint") activate(false);
    else if (kind == "unlock" || kind == "finalUnlock") grant();
    else if (kind == "exit") other.send("bossDefeated");
}

function onCollision(other) {
    if (kind == "hazard" && other.tag == "Player") other.send("hurt", 1);
}
