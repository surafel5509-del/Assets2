// ============================================================================
//  SHADOW QUEST — PauseButton.js
//  On-screen pause control (touch builds have no ESC key).
// ============================================================================
function onClick(label) {
    var hud = scene.find("HUD");
    if (hud) hud.send("togglePause");
    else {
        var root = scene.find("PauseRoot");
        if (root) root.setActive(!root.active);
    }
}
