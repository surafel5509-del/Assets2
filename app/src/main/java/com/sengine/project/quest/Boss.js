// ============================================================================
//  SHADOW QUEST — Boss.js
//  One data-driven boss brain for all five guardians.
//  Params: kind, hp, world
//  Phases at 60% / 30% health add attacks and speed. Every attack is
//  telegraphed, has a clear recovery window, and is announced on the boss bar.
// ============================================================================
var Q = require("Quest.js");

var kind = "treant";
var maxHp = 40;
var hp = 40;
var phase = 1;
var dead = false;
var hero = null;
var homeX = 0;
var homeY = 0;
var state = "idle";
var stateTimer = 1.2;
var attackIndex = 0;
var flash = 0;
var nextAttack = 1.6;
var minionTimer = 7;
var subTimer = 0;
var shotsLeft = 0;
var volleyPhase = 0;
var spikeList = [];
var introDone = false;
var enraged = false;
var bob = 0;
// how close the hero must be for the arena to wake up
var ARENA = 15;
var world = 1;

var ATTACKS = {
    treant:  ["rootSlam", "leafStorm", "summonSlime"],
    golem:   ["crystalSlam", "rockFall", "summonBat"],
    wyrm:    ["burrowCharge", "sandSpit", "summonScorpion"],
    sentinel:["iceShards", "frostNova", "summonWraith"],
    king:    ["shadowSlash", "darkMeteor", "summonSkeleton", "voidWave"]
};

function start() {
    kind = (typeof self.kind !== "undefined" && self.kind) ? self.kind : "treant";
    if (typeof self.hp !== "undefined" && self.hp > 0) hp = self.hp;
    if (typeof self.world !== "undefined" && self.world > 0) world = self.world;
    maxHp = hp;
    homeX = self.worldX;
    homeY = self.worldY;
    hero = scene.find("Player");
    state = "intro";
    stateTimer = 2.0;
    // the bar stays hidden until the hero enters the arena (see update)
    self.setActive(true);
}

var WORLD_KEY = ["forest", "cave", "desert", "frozen", "castle"];

function bossName() {
    return { treant: "ELDER TREANT", golem: "GLOOM GOLEM", wyrm: "DUNE WYRM", sentinel: "FROST SENTINEL", king: "THE SHADOW KING" }[kind] || "GUARDIAN";
}

function targetX() { return hero ? hero.worldX : homeX; }
function targetY() { return hero ? hero.worldY : homeY; }

function update(dt) {
    if (dead) return;
    // Don't start the fight until the hero steps into the arena: the guardian
    // waits, unbothered, so exploration before the arena stays peaceful.
    if (!introDone) { homeX = self.worldX; homeY = self.worldY; }   // stay anchored where the arena placed us
    if (!introDone && hero && Math.abs(hero.worldX - homeX) > ARENA) {
        self.vx = 0;
        self.flipX = targetX() < self.worldX;
        var idle = { sentinel: true, king: true }[kind];
        if (idle) self.y = homeY + Math.sin(time.time * 1.6) * 0.25;
        return;
    }
    if (!introDone) {
        // arena wake-up: roar, music, shake, then the fight begins
        introDone = true;
        state = "idle";
        nextAttack = 1.2;
        var bar0 = scene.find("BossBar");
        if (bar0) bar0.send("show", { name: bossName(), hp: hp, max: maxHp });
        audio.playMusic("boss_" + WORLD_KEY[Math.max(0, Math.min(4, world - 1))] + ".wav");
        audio.play("sfx_boss_roar.wav");
        scene.shake(1.4);
    }
    bob += dt;
    flash = Math.max(0, flash - dt * 4);
    self.setShaderParam(flash * 0.8);
    if (!hero || hero.destroyed) hero = scene.find("Player");
    if (!hero) return;

    // phase transitions
    var ratio = hp / maxHp;
    if (phase == 1 && ratio <= 0.6) enterPhase(2);
    if (phase == 2 && ratio <= 0.3) enterPhase(3);

    // floaty idle bob for spectral bosses
    if (kind == "sentinel" || kind == "king") self.y = homeY + Math.sin(bob * 1.6) * 0.25;

    stateTimer -= dt;

    // face the hero
    if (state != "charge" && state != "slam") self.flipX = targetX() < self.worldX;

    if (state == "idle") {
        nextAttack -= dt;
        // slow drift toward the player
        var dx = targetX() - self.worldX;
        if (Math.abs(dx) > 3.5) self.vx = damp(self.vx, sign(dx) * (0.9 + phase * 0.25), 3, dt);
        else self.vx = damp(self.vx, 0, 6, dt);
        if (nextAttack <= 0) beginAttack();
        minionTimer -= dt;
        if (minionTimer <= 0 && phase >= 2) { summonMinion(); minionTimer = 9; }
    } else {
        self.vx = damp(self.vx, 0, 8, dt);
        runAttack(dt);
    }
}

function enterPhase(p) {
    phase = p;
    enraged = p == 3;
    state = "idle";
    nextAttack = 0.9;
    scene.shake(1.6);
    audio.play("sfx_boss_roar.wav");
    var banner = scene.find("BossPhase");
    if (banner) banner.send("show", p);
    Q.fxBurst(self.worldX, self.worldY, "#FF5B6B", 40);
    var bar = scene.find("BossBar");
    if (bar) bar.send("show", { name: bossName(), hp: hp, max: maxHp });
}

function beginAttack() {
    var list = ATTACKS[kind] || ATTACKS.treant;
    var name = list[attackIndex % list.length];
    // phase 3 always opens with the signature attack
    if (enraged && attackIndex == 0) name = list[0];
    attackIndex += 1;
    state = name;
    var bar = scene.find("BossBar");
    if (bar) bar.send("telegraph", name);
    var mult = phase == 1 ? 1 : (phase == 2 ? 1.25 : 1.5);
    switch (name) {
        case "rootSlam": case "crystalSlam": case "shadowSlash":
            stateTimer = 0.75; subTimer = 0; break;
        case "leafStorm": case "rockFall": case "iceShards": case "darkMeteor":
            stateTimer = 0.6; shotsLeft = 5 + phase; volleyPhase = 0; break;
        case "burrowCharge": case "sandSpit":
            stateTimer = 0.9; subTimer = 0; shotsLeft = 3 + phase; break;
        case "frostNova": case "voidWave":
            stateTimer = 0.7; subTimer = 0; break;
        case "summonSlime": case "summonBat": case "summonScorpion": case "summonWraith": case "summonSkeleton":
            stateTimer = 0.5; shotsLeft = 1 + phase; break;
    }
}

function runAttack(dt) {
    switch (state) {
        case "rootSlam": case "crystalSlam":
            if (self.grounded) self.vy = 11;
            if (self.vy < 0 && stateTimer <= 0.35 && subTimer == 0) {
                subTimer = 1;
                scene.shake(1.7);
                audio.play("sfx_hit.wav");
                var shock = scene.spawn("Shockwave", self.worldX, self.worldY - 1);
                if (shock) after(0.7, function () { if (shock) shock.destroy(); });
                // ground shock: damages the hero if grounded nearby
                if (hero && hero.grounded && Math.abs(targetX() - self.worldX) < 5.5) hero.send("hurt", 2);
                for (var i = -2; i <= 2; i++) {
                    var rock = scene.spawn("BossProjectile", self.worldX + i * 1.6, self.worldY + 1.2);
                    if (rock) { rock.setVelocity(i * 3.4, 8); rock.setColor("#FFB066"); }
                }
            }
            if (stateTimer <= 0) { state = "idle"; nextAttack = 1.5 - phase * 0.2; subTimer = 0; }
            break;

        case "shadowSlash":
            if (subTimer == 0 && stateTimer <= 0.4) {
                subTimer = 1;
                scene.shake(1.4);
                audio.play("sfx_sword.wav");
                var slash = scene.spawn("SlashFX", self.worldX + (self.flipX ? -2.2 : 2.2), self.worldY);
                if (slash) { slash.flipX = self.flipX; after(0.3, function () { if (slash) slash.destroy(); }); }
                if (hero && Math.abs(targetX() - self.worldX) < 3.4 && Math.abs(targetY() - self.worldY) < 2.4) hero.send("hurt", 2);
                for (var s = 0; s < 4; s++) {
                    var blade = scene.spawn("BossProjectile", self.worldX, self.worldY + 0.4);
                    if (blade) { blade.setVelocity((self.flipX ? -1 : 1) * (5 + s * 2), 1.4 + s); blade.setColor("#C05CC8"); }
                }
            }
            if (stateTimer <= 0) { state = "idle"; nextAttack = 1.2; subTimer = 0; }
            break;

        case "leafStorm": case "iceShards": case "darkMeteor":
            if (stateTimer <= 0 && shotsLeft > 0) {
                var pel = scene.spawn("BossProjectile", self.worldX + random(-2, 2), self.worldY + 7.5);
                if (pel) {
                    var tx = targetX() + random(-1.4, 1.4);
                    var a = Math.atan2(targetY() - (self.worldY + 7.5), tx - self.worldX);
                    pel.setVelocity(Math.cos(a) * 7.2, Math.sin(a) * 7.2);
                    pel.setColor(kind == "treant" ? "#59C16B" : (kind == "sentinel" ? "#7FD6E8" : "#C05CC8"));
                    after(3, function () { if (pel) pel.destroy(); });
                }
                shotsLeft -= 1;
                stateTimer = 0.22;
            }
            if (shotsLeft <= 0 && stateTimer <= 0) { state = "idle"; nextAttack = 1.3; }
            break;

        case "rockFall":
            if (shotsLeft > 0 && stateTimer <= 0) {
                var rock2 = scene.spawn("BossProjectile", targetX() + random(-1.5, 1.5), self.worldY + 8);
                if (rock2) { rock2.setVelocity(0, -9); rock2.setColor("#9AA6B8"); after(3, function () { if (rock2) rock2.destroy(); }); }
                shotsLeft -= 1;
                stateTimer = 0.28;
            }
            if (shotsLeft <= 0 && stateTimer <= 0) { state = "idle"; nextAttack = 1.4; }
            break;

        case "burrowCharge":
            if (subTimer == 0) { subTimer = 1; self.y = self.y; audio.play("sfx_boss_roar.wav", 0.4); }
            self.vx = (targetX() > self.worldX ? 1 : -1) * (9 + phase * 2);
            if (hero && Math.abs(targetX() - self.worldX) < 1.8 && Math.abs(targetY() - self.worldY) < 2) hero.send("hurt", 2);
            self.flipX = self.vx < 0;
            if (stateTimer <= 0) { state = "idle"; nextAttack = 1.1; subTimer = 0; self.vx = 0; }
            break;

        case "sandSpit":
            if (shotsLeft > 0 && stateTimer <= 0) {
                var waveN = 3;
                for (var w = 0; w < waveN; w++) {
                    var sp = scene.spawn("BossProjectile", self.worldX, self.worldY + 0.5);
                    if (sp) {
                        var ang = Math.atan2(targetY() - self.worldY, targetX() - self.worldX) + (w - 1) * 0.22;
                        sp.setVelocity(Math.cos(ang) * 8, Math.sin(ang) * 8);
                        sp.setColor("#E7C36A");
                        after(2.5, function () { if (sp) sp.destroy(); });
                    }
                }
                shotsLeft -= 1;
                stateTimer = 0.4;
            }
            if (shotsLeft <= 0 && stateTimer <= 0) { state = "idle"; nextAttack = 1.2; }
            break;

        case "frostNova": case "voidWave":
            if (subTimer == 0 && stateTimer <= 0) {
                subTimer = 1;
                scene.shake(1.3);
                var ring = scene.spawn("Shockwave", self.worldX, self.worldY);
                if (ring) { ring.setColor(state == "frostNova" ? "#7FD6E8" : "#C05CC8"); after(0.8, function () { if (ring) ring.destroy(); }); }
                for (var r = 0; r < 12; r++) {
                    var ang2 = r / 12 * Math.PI * 2;
                    var shard = scene.spawn("BossProjectile", self.worldX, self.worldY);
                    if (shard) {
                        shard.setVelocity(Math.cos(ang2) * 6.5, Math.sin(ang2) * 6.5);
                        shard.setColor(state == "frostNova" ? "#7FD6E8" : "#C05CC8");
                        after(2.4, function () { if (shard) shard.destroy(); });
                    }
                }
                if (hero && self.distanceTo(hero) < 3.2) hero.send("hurt", 2);
            }
            if (stateTimer <= -0.4) { state = "idle"; nextAttack = 1.2; subTimer = 0; }
            break;

        default:
            if (stateTimer <= 0) { summonMinion(); state = "idle"; nextAttack = 1.3; }
    }
}

function summonMinion() {
    var map = { treant: "EnemySlime", golem: "EnemyBat", wyrm: "EnemyScorpion", sentinel: "EnemyWraith", king: "EnemySkeleton" };
    var name = map[kind] || "EnemySlime";
    var m = scene.spawn(name, self.worldX + random(-3, 3), self.worldY + 1.5);
    if (m) {
        m.setActive(true);
        Q.fxBurst(m.worldX, m.worldY, "#C05CC8", 12);
    }
    audio.play("sfx_dash.wav", 0.5);
}

function damage(amount) {
    if (dead) return;
    hp -= (amount || 1);
    flash = 1;
    var bar = scene.find("BossBar");
    if (bar) bar.send("setHp", hp);
    if (hp <= 0) die();
}

function die() {
    dead = true;
    state = "dead";
    hp = 0;
    scene.shake(2.4);
    audio.stopMusic();
    audio.play("sfx_boss_die.wav");
    Q.fxBurst(self.worldX, self.worldY, "#FFD86F", 60);
    var player = scene.find("Player");
    if (player) { player.send("addGold", 120); player.send("addGem", 1); }
    var bar = scene.find("BossBar");
    if (bar) bar.send("hide");
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeOut", 0.9);
    after(1.6, function () {
        if (self) self.destroy();
        var player2 = scene.find("Player");
        if (player2) player2.send("bossDefeated");
    });
}

function onCollision(other) {
    if (other.tag == "Player") other.send("hurt", 2);
}

function onTrigger(other) {
    if (other.tag == "Player") other.send("hurt", 2);
}
