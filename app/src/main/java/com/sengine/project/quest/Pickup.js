// ============================================================================
//  SHADOW QUEST — Pickup.js
//  Coins, gems, hearts, energy orbs and treasure chests.
//  Params: kind=coin|gem|heart|energy|chest, value
// ============================================================================
var Q = require("Quest.js");
var kind = "coin";
var value = 1;
var baseY = 0;
var phase = 0;
var taken = false;

function start() {
    if (typeof self.kind !== "undefined" && self.kind) kind = self.kind;
    if (typeof self.value !== "undefined" && self.value) value = self.value;
    baseY = self.y;
    phase = random(0, 6.28);
    if (kind == "chest") {
        self.play("prop_chest_closed.png");
    }
}

function update(dt) {
    if (taken) return;
    if (kind == "chest") return;
    self.y = baseY + Math.sin(time.time * 2.4 + phase) * 0.12;
    if (kind == "gem") self.rotation = Math.sin(time.time * 1.5 + phase) * 8;
}

function collect() {
    if (taken) return;
    taken = true;
    var player = scene.find("Player");
    if (kind == "coin") {
        audio.play("sfx_coin.wav", 0.7);
        if (player) player.send("addGold", value);
        Q.floatText(self.worldX, self.worldY + 0.6, "+" + value, "#FFD86F");
        Q.fxBurst(self.worldX, self.worldY, "#FFD86F", 8);
    } else if (kind == "gem") {
        audio.play("sfx_gem.wav");
        if (player) { player.send("addGem", value); player.send("addGold", 25); }
        Q.floatText(self.worldX, self.worldY + 0.7, "GEM +1", "#9FE8FF");
        Q.fxBurst(self.worldX, self.worldY, "#7FD6E8", 20);
        scene.shake(0.5);
    } else if (kind == "heart") {
        audio.play("sfx_power.wav", 0.7);
        if (player) player.send("heal", 1);
        Q.floatText(self.worldX, self.worldY + 0.6, "+1 HP", "#FF8A80");
        Q.fxBurst(self.worldX, self.worldY, "#FF6B5B", 12);
    } else if (kind == "energy") {
        audio.play("sfx_gem.wav", 0.6);
        if (player) player.send("addEnergy", 40);
        Q.floatText(self.worldX, self.worldY + 0.6, "+40 EN", "#7FD6E8");
        Q.fxBurst(self.worldX, self.worldY, "#7FD6E8", 10);
    }
    self.destroy();
}

function open() {
    if (taken) return;
    taken = true;
    audio.play("sfx_chest.wav");
    self.play("prop_chest_open.png");
    var player = scene.find("Player");
    var gold = 30 + randomInt(0, 40);
    if (player) { player.send("addGold", gold); }
    Q.floatText(self.worldX, self.worldY + 1.2, "+" + gold + " GOLD", "#FFD86F");
    Q.fxBurst(self.worldX, self.worldY + 0.4, "#FFD86F", 26);
    scene.shake(0.4);
    // chance for a heart or a gem bonus
    if (random() < 0.4) {
        var h = scene.spawn("HeartPickup", self.worldX + 0.9, self.worldY + 0.4);
        if (h) h.setActive(true);
    }
    if (random() < 0.25) {
        var g = scene.spawn("GemPickup", self.worldX - 0.9, self.worldY + 0.4);
        if (g) g.setActive(true);
    }
    // chests stay open, no collision
    self.setColliderEnabled(false);
}

function onTrigger(other) {
    if (other.tag == "Player") collect();
}
