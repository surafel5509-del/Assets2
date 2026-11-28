// ============================================================================
//  SHADOW QUEST — Player.js
//  Hero controller: run, jump, double jump, dash, sword combo, soul burst,
//  health + energy, checkpoints, damage feedback and animation state machine.
//  Params: speed, jump, world
// ============================================================================
var Q = require("Quest.js");

var save = null;
var tun = null;

var world = 1;
var hp = 5;
var maxHp = 5;
var energy = 100;
var maxEnergy = 100;
var gold = 0;
var gems = 0;
var lives = 3;

var facing = 1;
var coyote = 0;
var jumpBuffer = 0;
var jumpsLeft = 2;
var airTime = 0;
var attackTimer = 0;
var attackCooldown = 0;
var combo = 0;
var comboWindow = 0;
var dashTimer = 0;
var dashCooldown = 0;
var dashDir = 1;
var invuln = 0;
var knockTimer = 0;
var powerTimer = 0;
var hurtFlash = 0;
var dead = false;
var victory = false;
var spawnX = 0;
var spawnY = 0;
var checkpointIndex = 0;
var respawnTimer = 0;
var gameOverTimer = 0;
var walkDust = 0;
var groundedLast = false;
var heroScale = 1;
var landingSquash = 0;

var RUN_SPEED = 6.4;
var JUMP_V = 13.2;
var DASH_V = 17;
var GRAVITY_HOLD = 0.78;

function start() {
    if (typeof speed === "undefined") var speed = RUN_SPEED;
    RUN_SPEED = speed || RUN_SPEED;
    if (typeof jump !== "undefined" && jump) JUMP_V = jump;
    save = Q.loadSave();
    world = (typeof self.world !== "undefined" && self.world) ? self.world : world;
    var t = Q.tuning(world);
    tun = t;
    maxHp = t.hp + (save.abilities.damage2 ? 1 : 0);
    maxEnergy = t.maxEnergy;
    hp = maxHp;
    energy = maxEnergy;
    gold = save.gold;
    gems = save.gems;
    lives = save.lives;
    spawnX = self.worldX;
    spawnY = self.worldY;
    Q.applyAudioSettings(save);
    playWorldMusic();
    broadcastHud("refresh");
    // world intro card
    var card = scene.find("IntroCard");
    if (card) card.send("show", world);
    // fade in from black
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeIn", 0.7);
}

function playWorldMusic() {
    try { audio.setMusicVolume(save.settings.music ? 0.85 : 0); } catch (e) {}
    if (!save.settings.music) return;
    audio.playMusic("music_" + worldName(world) + ".wav");
}

function startMusic() { playWorldMusic(); }

function worldName(w) {
    var table = ["forest", "cave", "desert", "frozen", "castle"];
    return table[Math.max(0, Math.min(4, w - 1))];
}

function broadcastHud(fn) { scene.broadcast(fn); }

// ---------------------------------------------------------------- main loop
function update(dt) {
    save.playSeconds += dt;
    if (dead || victory) { tickTimers(dt); return; }
    tickTimers(dt);

    var ax = input.axisX;
    if (Math.abs(ax) < 0.18) ax = 0;

    // ---- horizontal movement (with dash + knockback overrides)
    if (dashTimer > 0) {
        self.vx = dashDir * DASH_V;
        self.vy = 0;
        energy = Math.max(0, energy - 22 * dt);
        if (energy <= 0) dashTimer = 0;
    } else if (knockTimer > 0) {
        self.vy = Math.min(self.vy, 6);
    } else {
        var target = ax * RUN_SPEED;
        var accel = self.grounded ? 22 : 14;
        self.vx = moveToward(self.vx, target, accel * 12 * dt);
        if (ax !== 0) facing = ax > 0 ? 1 : -1;
        // variable jump height: releasing jump cuts the rise
        if (!input.a && self.vy > 3.2) self.vy = moveToward(self.vy, 3.2, 60 * dt);
    }

    // ---- jump / double jump
    if (input.aDown) jumpBuffer = 0.14;
    jumpBuffer = Math.max(0, jumpBuffer - dt);
    if (self.grounded) {
        coyote = 0.11;
        jumpsLeft = save.abilities.doubleJump ? 2 : 1;
    } else {
        coyote = Math.max(0, coyote - dt);
    }
    if (jumpBuffer > 0 && dashTimer <= 0) {
        if (coyote > 0) {
            doJump(false);
        } else if (jumpsLeft > 0 && save.abilities.doubleJump) {
            doJump(true);
        }
    }

    // ---- dash
    if (input.cDown && save.abilities.dash && dashCooldown <= 0 && energy >= 18 && dashTimer <= 0) {
        dashTimer = 0.19;
        dashCooldown = 0.55;
        dashDir = facing;
        invuln = Math.max(invuln, 0.2);
        audio.play("sfx_dash.wav");
        var fx = scene.spawn("BurstFX", self.worldX, self.worldY);
        if (fx) { fx.setColor("#7FD6E8"); fx.burst(14); after(0.8, function () { if (fx) fx.destroy(); }); }
    }

    // ---- attack (3-hit combo)
    if (input.bDown && attackCooldown <= 0 && dashTimer <= 0) {
        attackTimer = 0.24;
        attackCooldown = 0.26;
        combo = comboWindow > 0 ? (combo % 3) + 1 : 1;
        comboWindow = 0.55;
        audio.play("sfx_sword.wav");
        var sx = self.worldX + facing * 0.85;
        var sy = self.worldY + 0.1;
        var slash = scene.spawn("SlashFX", sx, sy);
        if (slash) {
            slash.flipX = facing < 0;
            slash.rotation = facing < 0 ? 180 : 0;
            after(0.22, function () { if (slash) slash.destroy(); });
        }
        strike(sx, sy);
    }
    attackTimer = Math.max(0, attackTimer - dt);
    attackCooldown = Math.max(0, attackCooldown - dt);
    comboWindow = Math.max(0, comboWindow - dt);
    dashTimer = Math.max(0, dashTimer - dt);
    dashCooldown = Math.max(0, dashCooldown - dt);

    // ---- soul burst (costs energy, damages everything nearby)
    if (input.dDown && save.abilities.power && energy >= 45) {
        energy -= 45;
        powerTimer = 0.45;
        audio.play("sfx_power.wav");
        scene.shake(1.2);
        var ring = scene.spawn("Shockwave", self.worldX, self.worldY);
        if (ring) after(0.6, function () { if (ring) ring.destroy(); });
        var hits = scene.overlapCircle(self.worldX, self.worldY, 3.6, "Enemy");
        for (var i = 0; i < hits.length; i++) {
            var e = hits[i];
            if (e && e.send) e.send("damage", 2 + (save.abilities.damage2 ? 1 : 0));
        }
        var boss = scene.find("Boss");
        if (boss && boss.distanceTo(self) < 4.6) boss.send("damage", 3);
    }
    powerTimer = Math.max(0, powerTimer - dt);

    // ---- passive regeneration + timers
    if (attackTimer <= 0) energy = Math.min(maxEnergy, energy + 9 * dt);
    invuln = Math.max(0, invuln - dt);
    knockTimer = Math.max(0, knockTimer - dt);
    hurtFlash = Math.max(0, hurtFlash - dt * 4);
    if (hurtFlash > 0) self.setShaderParam(hurtFlash * 0.9);
    else if (invuln > 0) self.setShaderParam(0.35 + 0.25 * Math.sin(time.time * 40));
    else self.setShaderParam(0);

    // ---- animation state machine
    animate(ax);

    // ---- fall out of the world
    if (self.worldY < -14) { takeDamage(99); }

    // ---- dust when landing / running
    if (!groundedLast && self.grounded) {
        audio.play("sfx_land.wav", 0.6);
        landingSquash = 1;
        var d = scene.spawn("BurstFX", self.worldX, self.worldY - 0.6);
        if (d) { d.setColor("#D8C8A8"); d.burst(8); after(0.6, function () { if (d) d.destroy(); }); }
    }
    landingSquash = Math.max(0, landingSquash - dt * 4);
    groundedLast = self.grounded;
    if (self.grounded && Math.abs(self.vx) > 3) {
        walkDust -= dt;
        if (walkDust <= 0) {
            walkDust = 0.13;
            var puff = scene.spawn("BurstFX", self.worldX - facing * 0.4, self.worldY - 0.7);
            if (puff) { puff.setColor("#C8B898"); puff.burst(3); after(0.4, function () { if (puff) puff.destroy(); }); }
        }
    }

    // squash & stretch
    var sx2 = 1, sy2 = 1;
    if (dashTimer > 0) { sx2 = 1.16; sy2 = 0.9; }
    else if (!self.grounded) { sy2 = self.vy > 0 ? 1.08 : 0.95; sx2 = 2 - sy2; }
    if (landingSquash > 0) { sy2 = 1 - 0.22 * landingSquash; sx2 = 1 + 0.18 * landingSquash; }
    self.scaleX = heroScale * sx2;
    self.scaleY = heroScale * sy2;
    self.flipX = facing < 0;

    // ---- HUD push
    pushHud();
}

function tickTimers(dt) {
    if (respawnTimer > 0) {
        respawnTimer -= dt;
        if (respawnTimer <= 0) doRespawn();
    }
    if (dead && respawnTimer <= 0) {
        // safety net: never leave the player on the game-over overlay forever
        gameOverTimer += dt;
        if (gameOverTimer > 4) doRespawn();
    }
}

function doJump(isDouble) {
    self.vy = isDouble ? JUMP_V * 0.88 : JUMP_V;
    jumpBuffer = 0;
    coyote = 0;
    if (isDouble) {
        jumpsLeft = 0;
        audio.play("sfx_jump.wav", 0.9);
        var fx = scene.spawn("BurstFX", self.worldX, self.worldY - 0.4);
        if (fx) { fx.setColor("#9FE8FF"); fx.burst(12); after(0.7, function () { if (fx) fx.destroy(); }); }
        self.play("hero_fall.anim");
    } else {
        if (save.abilities.doubleJump) jumpsLeft = 1;
        audio.play("sfx_jump.wav");
        self.play("hero_jump.anim");
    }
}

function animate(ax) {
    if (dashTimer > 0) { self.play("hero_run.anim"); return; }
    if (attackTimer > 0) { self.play("hero_slash.anim"); return; }
    if (!self.grounded) {
        self.play(self.vy > 0 ? "hero_jump.anim" : "hero_fall.anim");
        return;
    }
    if (Math.abs(ax) > 0.18) {
        self.play("hero_run.anim");
        self.setAnimSpeed(0.85 + Math.abs(self.vx) / RUN_SPEED * 0.5);
    } else {
        self.play("hero_idle.anim");
        self.setAnimSpeed(1);
    }
}

/** Sword swing: damages every enemy inside the arc in front of the hero. */
function strike(sx, sy) {
    var dmg = 1 + (save.abilities.damage2 ? 1 : 0) + Math.floor(save.blade / 3);
    var hits = scene.overlapCircle(sx, sy, 1.55, "Enemy");
    var hitAny = false;
    for (var i = 0; i < hits.length; i++) {
        var e = hits[i];
        if (!e) continue;
        e.send("damage", dmg);
        e.send("knock", facing);
        hitAny = true;
        Q.floatText(e.worldX, e.worldY + 0.9, "-" + dmg, "#FFD86F");
        Q.fxBurst(e.worldX, e.worldY, "#FFB066", 10);
    }
    // breakable crates and pots
    var props = scene.overlapCircle(sx, sy, 1.55, "Breakable");
    for (var j = 0; j < props.length; j++) {
        if (props[j]) props[j].send("breakIt");
    }
    if (hitAny) {
        audio.play("sfx_hit.wav", 0.8);
        scene.shake(0.35 + combo * 0.12);
        energy = Math.min(maxEnergy, energy + 3);
    }
}

// ---------------------------------------------------------------- damage
function hurt(amount) {
    takeDamage(amount || 1);
}

function takeDamage(amount) {
    if (dead || victory) return;
    if (invuln > 0 && amount < 90) return;
    hp -= amount;
    invuln = 1.15;
    hurtFlash = 1;
    knockTimer = 0.22;
    audio.play("sfx_hurt.wav");
    scene.shake(1.1);
    var fx = scene.spawn("BurstFX", self.worldX, self.worldY);
    if (fx) { fx.setColor("#FF6B5B"); fx.burst(20); after(0.8, function () { if (fx) fx.destroy(); }); }
    self.vx = -facing * 5.5;
    self.vy = 6.5;
    if (hp <= 0) die();
    pushHud();
}

function die() {
    dead = true;
    lives -= 1;
    save.lives = lives;
    save.deaths = (save.deaths || 0) + 1;
    Q.writeSave(save);
    audio.play("sfx_gameover.wav");
    audio.stopMusic();
    self.play("hero_hurt.anim");
    self.setVelocity(0, 4);
    self.setColliderVertices("-0.3,-0.5; 0.3,-0.5; 0.3,0.5; -0.3,0.5");
    scene.shake(1.6);
    var fx = scene.spawn("BurstFX", self.worldX, self.worldY);
    if (fx) { fx.setColor("#FF5B6B"); fx.burst(40); after(1.2, function () { if (fx) fx.destroy(); }); }
    broadcastHud("gameOver");
    gameOverTimer = 0;
    var go = scene.find("GameOverScreen");
    if (go) go.send("show", { lives: lives, gold: gold });
    respawnTimer = 1.6;
}

function doRespawn() {
    dead = false;
    respawnTimer = 0;
    var manager = scene.find("GameManager");
    if (lives <= 0) {
        // out of lives: keep progress, reload the world from its first checkpoint
        save.lives = 3;
        save.gold = Math.max(0, save.gold - 40);
        Q.writeSave(save);
        scene.reload();
        return;
    }
    hp = maxHp;
    energy = maxEnergy;
    invuln = 1.6;
    self.setWorldPosition(spawnX, spawnY);
    self.setVelocity(0, 0);
    self.setColliderVertices("-0.3,-0.55; 0.3,-0.55; 0.3,0.55; -0.3,0.55");
    var fade = scene.find("Fade");
    if (fade) fade.send("fadeIn", 0.5);
    var overlay = scene.find("GameOverScreen");
    if (overlay) overlay.send("onRespawn");
    playWorldMusic();
    broadcastHud("refresh");
    pushHud();
}

// ---------------------------------------------------------------- pickups
function addGold(n) {
    gold += n;
    save.gold = (save.gold || 0) + n;
    Q.writeSave(save);
    pushHud();
}

function addGem(n) {
    gems += n;
    save.gems = (save.gems || 0) + n;
    Q.writeSave(save);
    pushHud();
}

function addLife() {
    lives += 1;
    save.lives = lives;
    Q.writeSave(save);
    pushHud();
}

function heal(n) {
    hp = Math.min(maxHp, hp + n);
    pushHud();
}

function addEnergy(n) {
    energy = Math.min(maxEnergy, energy + n);
    pushHud();
}

/** Ability grant coming from a shrine (single-argument send()). */
function grantAbility(data) {
    if (!data) return;
    unlock(data.key, data.label);
}

function unlock(key, label) {
    save.abilities[key] = true;
    Q.writeSave(save);
    maxHp = Q.tuning(world).hp + (save.abilities.damage2 ? 1 : 0);
    hp = Math.min(maxHp, hp + 2);
    audio.play("sfx_equip.wav");
    var banner = scene.find("AbilityBanner");
    if (banner) banner.send("show", { key: key, label: label });
    pushHud();
}

// ---------------------------------------------------------------- checkpoints
/** Checkpoint activation coming from a prop (single-argument send()). */
function activateCheckpoint(data) {
    if (!data) return;
    setCheckpoint(data.x, data.y, data.index);
}

function setCheckpoint(x, y, index) {
    spawnX = x;
    spawnY = y;
    checkpointIndex = index;
    save.checkpoint = index;
    save.world = world;
    save.maxWorld = Math.max(save.maxWorld, world);
    Q.writeSave(save);
    audio.play("sfx_checkpoint.wav");
    var banner = scene.find("CheckpointBanner");
    if (banner) banner.send("show", index);
}

function hasAbility(key) { return !!save.abilities[key]; }

// ---------------------------------------------------------------- world end
function bossDefeated() {
    if (victory) return;
    victory = true;
    save.maxWorld = Math.max(save.maxWorld, Math.min(5, world + 1));
    save.world = Math.min(5, world);
    save.lives = Math.max(save.lives, 3);
    Q.writeSave(save);
    audio.stopMusic();
    audio.play("sfx_victory.wav");
    var screen = scene.find("LevelClearScreen");
    if (screen) screen.send("show", { world: world });
}

function pushHud() {
    var hud = scene.find("HUD");
    if (hud) hud.send("setStats", {
        hp: hp, maxHp: maxHp, energy: energy, maxEnergy: maxEnergy,
        gold: gold, gems: gems, lives: lives,
        doubleJump: save.abilities.doubleJump,
        dash: save.abilities.dash,
        power: save.abilities.power
    });
}

function getGold() { return gold; }
function getLives() { return lives; }
function getHp() { return hp; }
function refreshHud() { pushHud(); }

function onTrigger(other) {
    if (other.tag == "Coin") { other.send("collect"); }
    else if (other.tag == "Gem") { other.send("collect"); }
    else if (other.tag == "Heart") { other.send("collect"); }
    else if (other.tag == "Energy") { other.send("collect"); }
    else if (other.tag == "Checkpoint") { other.send("activate"); }
    else if (other.tag == "Chest") { other.send("open"); }
    else if (other.tag == "Unlock") { other.send("grant"); }
    else if (other.tag == "FinalUnlock") { other.send("grant"); }
    else if (other.tag == "LevelEnd") { bossDefeated(); }
    else if (other.tag == "Hazard") { takeDamage(1); }
    else if (other.tag == "Pit") { takeDamage(99); }
}

function onCollision(other) {
    if (other.tag == "Enemy" || other.tag == "Boss") { takeDamage(other.tag == "Boss" ? 2 : 1); }
    if (other.tag == "Hazard") takeDamage(1);
}

function onStop() {
    if (save) Q.writeSave(save);
}
