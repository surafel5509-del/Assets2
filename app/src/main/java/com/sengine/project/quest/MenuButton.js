// ============================================================================
//  SHADOW QUEST — MenuButton.js
//  Thin click forwarder used by every menu button. Buttons without a label
//  (level cards) report their own object name, so one controller can route
//  all title-screen input.
// ============================================================================
function onClick(label) {
    var what = (label && ("" + label).length) ? ("" + label) : self.name;
    var c = scene.find("UIController");
    if (c) c.send("onClick", what);
    else audio.play("sfx_click.wav", 0.6);
}

