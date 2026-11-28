// ============================================================================
//  SHADOW QUEST — Enemy.js
//  One script, five behaviours (kind param):
//    slime · bat · walker (skeleton/mummy) · charger (scorpion/yeti) · wraith
//  Params: kind, hp, speed, range, gold
// ============================================================================
var Q = require("Quest.js");

var maxHp = 2;
var hp = 2;
var speed = 1.8;
var homeX = 0;
var homeY = 0;
var dirSign = 1;
var state = "patrol";
var stateTimer = 0;
var flash = 0;
var dead = false;
var hero = null;
var hopTimer = 0;
var chargeCooldown = 0;
var shootTimer = 0;
var bobPhase = 0;
var gold = 3;
var lastHit = -1;

function start() {
    if (!hp || hp < 1) hp = 2;
    if (typeof self.hp !== "undefined" && self.hp > 0) hp = self.hp;
    maxHp = hp;
    homeX = self.worldX;
    homeY = self.worldY;
    bobPhase = random(0, 6.28);
    if (typeof goldValue !== "undefined") gold = goldValue;
    self.setShaderParam(0);
    hero = scene.find("Player");
}

function enemyKind() { return (typeof self.kind !== "undefined" && self.kind) ? self.kind : "slime"; }

function update(dt) {
    if (dead) return;
    // off-screen enemies keep their physics but skip AI until the hero is close
    if (hero && Math.abs(hero.worldX - self.worldX) > 26) {
        self.setVelocity(0, self.vy);
        return;
    }
    flash = Math.max(0, flash - dt * 5);
    self.setShaderParam(flash);
    if (!hero || hero.destroyed) hero = scene.find("Player");

    var d = hero ? self.distanceTo(hero) : 99;
    var ex = hero ? hero.worldX : 0;
    var ey = hero ? hero.worldY : 0;
    var k = enemyKind();

    stateTimer -= dt;
    if (k == "slime") {
        hopTimer -= dt;
        if (state == "patrol") {
            self.setVelocity(Math.sin(time.time * 1.6 + bobPhase) * speed * 0.7, self.vy);
            self.flipX = Math.cos(time.time * 1.6 + bobPhase) < 0;
            if (d < 7) { state = "chase"; stateTimer = 1.4; }
        } else if (state == "chase") {
            var dir = ex > self.worldX ? 1 : -1;
            if (self.grounded) self.vx = dir * speed * 1.5;
            self.flipX = dir < 0;
            if (hopTimer <= 0 && self.grounded) {
                self.vy = 7.5;
                hopTimer = 0.9;
            }
            if (stateTimer <= 0) { state = "patrol"; }
        }
        if (Math.abs(self.worldX - homeX) > 9) self.setWorldPosition(homeX, self.worldY);
    } else if (k == "bat") {
        if (d < 9) {
            var ax = ex - self.worldX;
            var ay = ey + 1.2 - self.worldY;
            var len = Math.max(0.2, Math.sqrt(ax * ax + ay * ay));
            self.vx = damp(self.vx, ax / len * speed * 1.9, 3, dt);
            self.vy = damp(self.vy, ay / len * speed * 1.9 + Math.sin(time.time * 4 + bobPhase) * 0.8, 3, dt);
            self.flipX = self.vx < 0;
            state = "chase";
        } else {
            self.vx = damp(self.vx, Math.sin(time.time * 0.7 + bobPhase) * speed, 2, dt);
            self.vy = damp(self.vy, Math.sin(time.time * 1.3 + bobPhase) * 1.2, 2, dt);
            state = "patrol";
        }
        if (self.worldY < -12) self.destroy();
    } else if (k == "walker") {
        if (stateTimer <= 0) {
            if (d < 8) { state = "chase"; stateTimer = 2.2; }
            else { state = "patrol"; stateTimer = 1.5; }
        }
        if (state == "chase") {
            dirSign = ex > self.worldX ? 1 : -1;
        } else {
            if (self.worldX > homeX + 3.2) dirSign = -1;
            if (self.worldX < homeX - 3.2) dirSign = 1;
        }
        self.vx = dirSign * speed;
        self.flipX = dirSign < 0;
        // turn at ledges: probe below the leading foot
        var probe = scene.raycast2D(self.worldX + dirSign * 0.7, self.worldY - 0.6, 0, -1, 1.6);
        if (!probe && self.grounded) dirSign = -dirSign;
        if (self.worldY < -12) self.destroy();
    } else if (k == "charger") {
        chargeCooldown = Math.max(0, chargeCooldown - dt);
        if (state == "patrol") {
            self.vx = damp(self.vx, dirSign * speed, 4, dt);
            if (self.worldX > homeX + 3.5) dirSign = -1;
            if (self.worldX < homeX - 3.5) dirSign = 1;
            if (d < 7 && chargeCooldown <= 0) { state = "wind"; stateTimer = 0.5; }
        } else if (state == "wind") {
            self.vx = 0;
            self.flipX = ex < self.worldX;
            if (stateTimer <= 0) { state = "charge"; stateTimer = 0.85; dirSign = ex > self.worldX ? 1 : -1; audio.play("sfx_dash.wav", 0.5); }
        } else if (state == "charge") {
            self.vx = dirSign * speed * 4.2;
            self.flipX = dirSign < 0;
            if (stateTimer <= 0) { state = "patrol"; chargeCooldown = 1.6; }
        }
        if (self.worldY < -12) self.destroy();
    } else if (k == "wraith") {
        self.vx = damp(self.vx, Math.sin(time.time * 0.9 + bobPhase) * speed, 2, dt);
        self.vy = damp(self.vy, Math.sin(time.time * 1.7 + bobPhase) * 1.5 + (d < 6 ? (ey - self.worldY) * 0.4 : 0), 2, dt);
        shootTimer -= dt;
        if (d < 9 && shootTimer <= 0) {
            shootTimer = 3.2;
            var bolt = scene.spawn("EnemyBolt", self.worldX, self.worldY);
            if (bolt) {
                var ang = Math.atan2(ey - self.worldY, ex - self.worldX);
                bolt.setVelocity(Math.cos(ang) * 6.5, Math.sin(ang) * 6.5);
                bolt.rotation = ang * 180 / Math.PI;
            }
            audio.play("sfx_dash.wav", 0.35);
        }
        if (self.worldY < -12) self.destroy();
    }

    if (typeof self.animState !== "undefined") self.animState = state;
}

function damage(amount) {
    if (dead) return;
    var t = time.time;
    if (t - lastHit < 0.06) return;
    lastHit = t;
    hp -= (amount || 1);
    flash = 1;
    audio.play("sfx_hit.wav", 0.5);
    if (hp <= 0) die();
}

function knock(dir) {
    if (dead) return;
    self.vx = dir * 6;
    if (enemyKind() != "bat" && enemyKind() != "wraith") self.vy = 5;
    state = "chase";
    stateTimer = 1.2;
}

function die() {
    dead = true;
    var st = Q.loadSave();
    st.kills = (st.kills || 0) + 1;
    Q.writeSave(st);
    var player = scene.find("Player");
    if (player) { player.send("addGold", gold); }
    Q.floatText(self.worldX, self.worldY + 1, "+" + gold + "g", "#FFD86F");
    Q.fxBurst(self.worldX, self.worldY, "#FF9A4D", 22);
    audio.play("sfx_enemy_die.wav", 0.7);
    // rare heart drop
    if (random() < 0.12) {
        var h = scene.spawn("HeartPickup", self.worldX, self.worldY + 0.5);
        if (h) h.setActive(true);
    }
    self.destroy();
}

function onCollision(other) {
    if (other.tag == "Player") { other.send("hurt", 1); }
}

function onTrigger(other) {
    if (other.tag == "Player") other.send("hurt", 1);
}
