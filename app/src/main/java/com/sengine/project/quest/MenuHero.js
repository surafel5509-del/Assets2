// ============================================================================
//  SHADOW QUEST — MenuHero.js
//  Idle hero on the title screen: breathes, flips to face the buttons and
//  idly swings the blade so the menu feels alive before you press PLAY.
// ============================================================================
var t = 0;
var baseX = 0;
var baseY = 0;
var cycle = 0;

function start() {
    baseX = self.x;
    baseY = self.y;
    self.play("hero_idle.anim");
    self.flipX = true;
}

function update(dt) {
    t += dt;
    cycle += dt;
    self.y = baseY + Math.sin(t * 1.8) * 0.08;
    if (cycle > 5.5) {
        cycle = 0;
        self.play("hero_slash.anim");
        audio.play("sfx_sword.wav", 0.25);
        after(0.55, function () { if (self) self.play("hero_idle.anim"); });
    }
}

function onStop() {}
