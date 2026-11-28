// ============================================================================
//  SHADOW QUEST — LevelBuilder.js
//  Builds a complete world at load time from a compact ASCII map. Five
//  hand-authored maps (one per world) share one legend so every set piece,
//  enemy, pickup, shrine and boss is placed with arcade precision.
//
//  Map key
//   # solid ground  - platform   ^ spikes    S spawn    B boss
//   C coin  G gem   H heart      E energy    X chest    K checkpoint
//   U ability shrine  A crate    T torch     P pillar   F exit portal
//   q slime  b bat  k skeleton   c scorpion  m mummy    y yeti    w wraith
// ============================================================================
var Q = require("Quest.js");

var world = 1;
var ROWS = 18;
var COLS = 236;
var FLOOR = 13;   // top row index of the base ground (y=0 in world space)

var LEGENDS = {
    1: { tile: "#FF4E7D3A", enemies: { q: "EnemySlime", b: "EnemyBat" }, boss: "treant" },
    2: { tile: "#FF3D4557", enemies: { q: "EnemyBat", k: "EnemySkeleton" }, boss: "golem" },
    3: { tile: "#FFD9C27A", enemies: { c: "EnemyScorpion", m: "EnemyMummy" }, boss: "wyrm" },
    4: { tile: "#FF7FD6E8", enemies: { y: "EnemyYeti", k: "EnemySkeleton" }, boss: "sentinel" },
    5: { tile: "#FF3D2B4E", enemies: { k: "EnemySkeleton", w: "EnemyWraith" }, boss: "king" }
};

// deterministic PRNG so every play-through of a world is identical
function Rng(seed) {
    this.s = seed % 2147483647;
    if (this.s <= 0) this.s += 2147483646;
}
Rng.prototype.next = function () { this.s = (this.s * 16807) % 2147483647; return (this.s - 1) / 2147483646; };
Rng.prototype.int = function (a, b) { return a + Math.floor(this.next() * (b - a + 1)); };
Rng.prototype.chance = function (p) { return this.next() < p; };

// ---------------------------------------------------------------- map authoring
function makeGrid() {
    var g = [];
    for (var y = 0; y < ROWS; y++) { var row = ""; for (var x = 0; x < COLS; x++) row += "."; g.push(row); }
    return g;
}
function put(g, x, y, ch) {
    if (x < 0 || x >= COLS || y < 0 || y >= ROWS) return;
    g[y] = g[y].substring(0, x) + ch + g[y].substring(x + 1);
}
function get(g, x, y) { if (x < 0 || x >= COLS || y < 0 || y >= ROWS) return "."; return g[y].charAt(x); }
function fill(g, x0, x1, y0, y1, ch) { for (var y = y0; y <= y1; y++) for (var x = x0; x <= x1; x++) put(g, x, y, ch); }
/** Ground block with its top surface at row `top`, filled to the bottom. */
function ground(g, x0, x1, top) { fill(g, x0, x1, top, ROWS - 1, '#'); }
function ledge(g, x0, x1, y) { fill(g, x0, x1, y, y, '-'); }

function buildForest(g) {
    ground(g, 0, 20, 13);
    put(g, 3, 12, 'S'); put(g, 6, 12, 'T');
    put(g, 9, 12, 'q');
    put(g, 11, 11, 'C'); put(g, 12, 11, 'C'); put(g, 13, 11, 'C');
    put(g, 15, 12, 'A'); put(g, 18, 12, 'K');
    // tiered canopy platforms
    ground(g, 21, 34, 13);
    ledge(g, 22, 25, 10); ledge(g, 27, 30, 8); ledge(g, 26, 28, 11);
    put(g, 23, 9, 'C'); put(g, 24, 9, 'C'); put(g, 28, 7, 'G');
    put(g, 26, 12, 'q'); put(g, 31, 12, 'q');
    put(g, 22, 12, 'T'); put(g, 33, 12, 'T');
    // slime nest with bats above
    ground(g, 35, 46, 14);
    ledge(g, 36, 39, 11);
    put(g, 37, 13, 'q'); put(g, 42, 10, 'b'); put(g, 44, 12, 'q');
    put(g, 39, 10, 'E'); put(g, 43, 13, 'C');
    // the shrine of Spirit Wings
    ground(g, 47, 59, 12);
    put(g, 49, 11, 'K'); put(g, 52, 11, 'X');
    ledge(g, 54, 57, 9); put(g, 55, 8, 'U');
    put(g, 58, 11, 'q');
    // spike chasm (needs the double jump you just earned)
    ground(g, 61, 64, 13);
    fill(g, 65, 74, 17, 17, '^');
    ledge(g, 67, 69, 10); ledge(g, 71, 73, 8);
    put(g, 68, 9, 'C'); put(g, 72, 7, 'C');
    ground(g, 75, 90, 12);
    put(g, 77, 11, 'K'); put(g, 80, 11, 'q'); put(g, 81, 11, 'q');
    put(g, 84, 11, 'b'); put(g, 86, 11, 'A'); put(g, 88, 11, 'X');
    ledge(g, 83, 86, 9); put(g, 84, 8, 'C');
    // deeper forest run + optional treasure
    ground(g, 91, 104, 13);
    ledge(g, 92, 95, 10); ledge(g, 97, 100, 8);
    put(g, 93, 9, 'H'); put(g, 98, 7, 'G');
    put(g, 96, 12, 'q'); put(g, 101, 12, 'b'); put(g, 103, 12, 'T');
    // ANCIENT ARENA — Elder Treant
    ground(g, 105, 156, 13);
    for (var x = 107; x <= 154; x += 6) put(g, x, 12, 'T');
    for (var c = 108; c <= 154; c += 5) put(g, c, 11, 'C');
    put(g, 130, 11, 'B');
    put(g, 110, 12, 'H'); put(g, 152, 12, 'E');
    // exit
    ground(g, 157, 175, 13);
    put(g, 170, 12, 'F');
    fill(g, 176, COLS - 1, 13, ROWS - 1, '#');
}

function buildCave(g) {
    ground(g, 0, 22, 12);
    put(g, 3, 11, 'S'); put(g, 7, 11, 'T'); put(g, 10, 11, 'k');
    put(g, 12, 10, 'C'); put(g, 13, 10, 'C');
    put(g, 16, 11, 'A'); put(g, 19, 11, 'K');
    // descent shaft
    ground(g, 23, 26, 12);
    fill(g, 27, 30, 0, ROWS - 1, '.');
    ground(g, 27, 30, 16);
    ground(g, 31, 44, 15);
    ledge(g, 32, 35, 12); ledge(g, 37, 40, 9);
    put(g, 33, 11, 'C'); put(g, 38, 8, 'G');
    put(g, 36, 14, 'k'); put(g, 42, 14, 'q'); put(g, 43, 14, 'K');
    // crystal gallery
    ground(g, 45, 58, 14);
    put(g, 47, 13, 'b'); put(g, 50, 13, 'k'); put(g, 54, 13, 'b');
    ledge(g, 48, 51, 10); put(g, 49, 9, 'E');
    ledge(g, 53, 56, 11); put(g, 54, 10, 'C');
    // shrine of Shadow Step
    ground(g, 59, 70, 11);
    put(g, 61, 10, 'U'); put(g, 64, 10, 'T'); put(g, 67, 10, 'b');
    ledge(g, 62, 65, 8);
    // long drop with staggered ledges
    fill(g, 71, 80, 0, ROWS - 1, '.');
    ledge(g, 71, 73, 12); ledge(g, 75, 77, 9); ledge(g, 78, 80, 6);
    put(g, 79, 5, 'C');
    ground(g, 81, 96, 15);
    put(g, 82, 14, 'K'); put(g, 85, 14, 'k'); put(g, 88, 14, 'b'); put(g, 91, 14, 'q');
    put(g, 94, 14, 'X');
    ledge(g, 84, 87, 12); put(g, 85, 11, 'H');
    // spike gauntlet
    fill(g, 97, 106, 17, 17, '^');
    ground(g, 97, 100, 12); ground(g, 103, 106, 12);
    ledge(g, 101, 102, 10); put(g, 101, 9, 'C');
    ground(g, 107, 118, 14);
    put(g, 109, 13, 'T'); put(g, 112, 13, 'G'); put(g, 115, 13, 'k');
    ledge(g, 111, 114, 11); put(g, 112, 10, 'C');
    // ARENA — Gloom Golem
    ground(g, 119, 170, 15);
    for (var x = 121; x <= 168; x += 5) put(g, x, 14, 'T');
    put(g, 145, 14, 'B');
    put(g, 124, 14, 'H'); put(g, 166, 14, 'E');
    ground(g, 171, 190, 14);
    put(g, 185, 13, 'F');
    fill(g, 191, COLS - 1, 14, ROWS - 1, '#');
}

function buildDesert(g) {
    ground(g, 0, 22, 13);
    put(g, 3, 12, 'S'); put(g, 6, 12, 'T'); put(g, 9, 12, 'c');
    put(g, 11, 11, 'C'); put(g, 12, 11, 'C');
    put(g, 15, 12, 'A'); put(g, 19, 12, 'K');
    // dune steps
    ground(g, 23, 34, 13);
    ledge(g, 24, 27, 10); ledge(g, 29, 32, 8);
    put(g, 25, 9, 'C'); put(g, 30, 7, 'G');
    put(g, 28, 12, 'c'); put(g, 33, 12, 'c');
    // quicksand spike pit
    fill(g, 35, 42, 17, 17, '^');
    ground(g, 35, 37, 12); ground(g, 41, 42, 12);
    ledge(g, 38, 40, 10); put(g, 39, 9, 'C');
    ground(g, 43, 56, 12);
    put(g, 45, 11, 'K'); put(g, 48, 11, 'm'); put(g, 52, 11, 'm');
    put(g, 55, 11, 'X');
    ledge(g, 46, 49, 9); put(g, 47, 8, 'E');
    // ruined temple
    ground(g, 57, 70, 14);
    ledge(g, 58, 61, 11); ledge(g, 63, 66, 9); ledge(g, 67, 70, 11);
    put(g, 59, 10, 'C'); put(g, 64, 8, 'G'); put(g, 68, 10, 'C');
    put(g, 62, 13, 'U');  // shrine of Soul Burst
    put(g, 65, 13, 'T');
    ground(g, 71, 84, 13);
    put(g, 73, 12, 'c'); put(g, 76, 12, 'm'); put(g, 80, 12, 'c');
    put(g, 83, 12, 'K');
    // sun temple spikes
    fill(g, 85, 92, 17, 17, '^');
    ledge(g, 86, 89, 10); put(g, 87, 9, 'C'); put(g, 88, 9, 'C');
    ground(g, 93, 106, 12);
    put(g, 95, 11, 'm'); put(g, 99, 11, 'c'); put(g, 103, 11, 'G');
    ledge(g, 96, 100, 9); put(g, 98, 8, 'H');
    // ARENA — Dune Wyrm
    ground(g, 107, 158, 13);
    for (var x = 109; x <= 156; x += 7) put(g, x, 12, 'P');
    put(g, 133, 12, 'B');
    put(g, 112, 12, 'H'); put(g, 154, 12, 'E');
    ground(g, 159, 176, 13);
    put(g, 171, 12, 'F');
    fill(g, 177, COLS - 1, 13, ROWS - 1, '#');
}

function buildFrozen(g) {
    ground(g, 0, 22, 14);
    put(g, 3, 13, 'S'); put(g, 7, 13, 'T'); put(g, 10, 13, 'y');
    put(g, 12, 12, 'C'); put(g, 13, 12, 'C');
    put(g, 17, 13, 'A'); put(g, 20, 13, 'K');
    // mountain stairs up
    ground(g, 23, 32, 12);
    ledge(g, 24, 27, 10); ledge(g, 28, 31, 8);
    put(g, 25, 9, 'C'); put(g, 29, 7, 'E');
    put(g, 26, 11, 'y'); put(g, 31, 11, 'k');
    ground(g, 33, 44, 15);
    put(g, 35, 14, 'K'); put(g, 38, 14, 'y'); put(g, 42, 14, 'k');
    ledge(g, 36, 39, 12); put(g, 37, 11, 'C');
    ledge(g, 41, 44, 9); put(g, 42, 8, 'G');
    // frozen shrine
    ground(g, 45, 58, 11);
    put(g, 47, 10, 'U');   // RUNEBLADE
    put(g, 51, 10, 'T'); put(g, 55, 10, 'y');
    ledge(g, 48, 51, 8); put(g, 49, 7, 'C');
    // crevasse
    fill(g, 59, 66, 17, 17, '^');
    ledge(g, 60, 62, 10); ledge(g, 63, 65, 7);
    put(g, 64, 6, 'C');
    ground(g, 67, 82, 12);
    put(g, 69, 11, 'K'); put(g, 73, 11, 'y'); put(g, 77, 11, 'k'); put(g, 81, 11, 'X');
    ledge(g, 74, 78, 9); put(g, 76, 8, 'H');
    ground(g, 83, 96, 14);
    put(g, 85, 13, 'T'); put(g, 89, 13, 'y'); put(g, 92, 13, 'k'); put(g, 95, 13, 'G');
    ledge(g, 86, 90, 11); put(g, 88, 10, 'C');
    // ARENA — Frost Sentinel
    ground(g, 97, 148, 13);
    for (var x = 99; x <= 146; x += 6) put(g, x, 12, 'T');
    for (var c = 100; c <= 146; c += 4) put(g, c, 11, 'C');
    put(g, 122, 12, 'B');
    put(g, 102, 12, 'H'); put(g, 144, 12, 'E');
    ground(g, 149, 168, 13);
    put(g, 163, 12, 'F');
    fill(g, 169, COLS - 1, 13, ROWS - 1, '#');
}

function buildCastle(g) {
    ground(g, 0, 26, 13);
    put(g, 3, 12, 'S'); put(g, 6, 12, 'T'); put(g, 9, 12, 'k'); put(g, 12, 12, 'w');
    put(g, 11, 11, 'C'); put(g, 13, 11, 'C');
    put(g, 17, 12, 'A'); put(g, 21, 12, 'K'); put(g, 24, 12, 'f');
    // great hall
    ground(g, 27, 42, 12);
    ledge(g, 28, 31, 9); ledge(g, 34, 37, 9);
    put(g, 29, 8, 'C'); put(g, 35, 8, 'C'); put(g, 33, 11, 'E');
    put(g, 30, 11, 'w'); put(g, 38, 11, 'k'); put(g, 41, 11, 'f');
    // spike-lined bridge
    fill(g, 43, 52, 17, 17, '^');
    ledge(g, 44, 46, 10); ledge(g, 47, 49, 8); ledge(g, 50, 52, 10);
    put(g, 47, 7, 'G'); put(g, 51, 9, 'C');
    ground(g, 53, 68, 12);
    put(g, 55, 11, 'K'); put(g, 58, 11, 'w'); put(g, 62, 11, 'k'); put(g, 66, 11, 'w');
    ledge(g, 59, 63, 9); put(g, 61, 8, 'X');
    // gauntlet
    ground(g, 69, 86, 14);
    put(g, 71, 13, 'T'); put(g, 74, 13, 'k'); put(g, 78, 13, 'w'); put(g, 82, 13, 'k');
    ledge(g, 72, 76, 11); ledge(g, 79, 83, 11);
    put(g, 74, 10, 'C'); put(g, 80, 10, 'H');
    ground(g, 87, 100, 12);
    put(g, 89, 11, 'w'); put(g, 93, 11, 'k'); put(g, 98, 11, 'G');
    ledge(g, 90, 94, 9); put(g, 92, 8, 'E');
    // THRONE ROOM — The Shadow King
    ground(g, 101, 168, 13);
    for (var p = 103; p <= 166; p += 5) put(g, p, 12, 'P');
    for (var f2 = 104; f2 <= 164; f2 += 4) put(g, f2, 11, 'f');
    put(g, 136, 12, 'B');
    put(g, 107, 12, 'H'); put(g, 161, 12, 'E');
    for (var c2 = 109; c2 <= 158; c2 += 3) put(g, c2, 11, 'C');
    ground(g, 169, 190, 13);
    put(g, 184, 12, 'F');
    fill(g, 191, COLS - 1, 13, ROWS - 1, '#');
}

var BUILDERS = { 1: buildForest, 2: buildCave, 3: buildDesert, 4: buildFrozen, 5: buildCastle };

// world Y for a map row (row 17 is world y = -5, row 0 is +13)
function wy(row) { return 13 - row; }

// ---------------------------------------------------------------- build
function start() {
    world = (typeof self.world !== "undefined" && self.world) ? self.world : 1;
    var legend = LEGENDS[world] || LEGENDS[1];
    var g = makeGrid();
    (BUILDERS[world] || buildForest)(g);
    decorate(g);
    instantiate(g, legend);
    self.destroy();
}

/** Scatter coins through the air along the ground line for flow. */
function decorate(g) {
    var r = new Rng(world * 7919 + 13);
    for (var x = 6; x < COLS - 8; x += 3) {
        var top = -1;
        for (var y = 0; y < ROWS; y++) { var c = get(g, x, y); if (c == '#' || c == '-') { top = y; break; } }
        if (top < 0) continue;
        if (get(g, x, top - 2) != "." || get(g, x, top - 1) != ".") continue;
        if (r.chance(0.34)) put(g, x, top - 2, 'C');
        if (r.chance(0.05)) put(g, x, top - 3, 'C');
        // torches and pillars break up flat stretches
        if (r.chance(0.03)) put(g, x, top - 1, 'T');
        if (r.chance(0.012)) put(g, x, top - 1, 'A');
    }
}

function tileColumnRows(map, col) {
    var rows = [];
    for (var y = 0; y < ROWS; y++) rows.push(get(map, col, y));
    return rows;
}

function instantiate(g, legend) {
    // ---- decorative tileset: surface tiles on the top solid row of each column,
    // packed-earth tiles below, nothing in the air
    var lines = [];
    var surfaceRow = [];
    for (var cx0 = 0; cx0 < COLS; cx0++) {
        var top0 = -1;
        for (var cy0 = 0; cy0 < ROWS; cy0++) { if (get(g, cx0, cy0) == '#') { top0 = cy0; break; } }
        surfaceRow.push(top0);
    }
    for (var y = 0; y < ROWS; y++) {
        var ids = [];
        for (var x = 0; x < COLS; x++) {
            var c = get(g, x, y);
            if (c != '#') { ids.push(-1); continue; }
            if (y == surfaceRow[x]) ids.push(1 + ((x * 7 + y * 3) % 4));          // grass cap
            else ids.push(5 + ((x * 5 + y * 7) % 12));                          // packed earth
        }
        lines.push(ids.join(","));
    }
    var groundGo = scene.find("Ground");
    if (groundGo) {
        groundGo.send("configure", {
            tileset: legend.tile, columns: 4, rows: 4, tileSize: 1,
            map: lines.join(";"), collide: false, palette: "#FF4E7D3A,#FF6B9A4A,#FF2E5B28,#FF8A5A32"
        });
        groundGo.setPosition(0, wy(ROWS));
        groundGo.setActive(true);
    }

    // ---- solid colliders: merge horizontal runs per row
    for (var ry = 0; ry < ROWS; ry++) {
        var cx = 0;
        while (cx < COLS) {
            if (get(g, cx, ry) == '#') {
                var run = 1;
                while (cx + run < COLS && get(g, cx + run, ry) == '#') run++;
                var s = scene.spawn("Solid", cx + run * 0.5, wy(ry));
                if (s) { s.scaleSet(run, 1); s.collider(true); s.setActive(true); }
                cx += run;
                continue;
            }
            cx++;
        }
    }

    // ---- entities
    var bossPlaced = false;
    for (var y2 = 0; y2 < ROWS; y2++) {
        for (var x2 = 0; x2 < COLS; x2++) {
            var ch = get(g, x2, y2);
            if (ch == '#' || ch == '.' || ch == '-') continue;
            var wx = x2 + 0.5;
            var wY = wy(y2) + 0.5;
            var go = null;
            switch (ch) {
                case 'S':
                    var player = scene.find("Player");
                    if (player) player.setWorldPosition(wx, wY + 0.6);
                    break;
                case 'C': go = scene.spawn("CoinPickup", wx, wY); break;
                case 'G': go = scene.spawn("GemPickup", wx, wY); break;
                case 'H': go = scene.spawn("HeartPickup", wx, wY); break;
                case 'E': go = scene.spawn("EnergyPickup", wx, wY); break;
                case 'X': go = scene.spawn("Chest", wx, wY); break;
                case 'K': go = scene.spawn("Checkpoint", wx, wY); break;
                case 'U': go = scene.spawn("AbilityShrine", wx, wY); break;
                case 'A': go = scene.spawn("Crate", wx, wY); break;
                case 'T': go = scene.spawn("Torch", wx, wY + 0.35); break;
                case 'P': go = scene.spawn("Pillar01", wx, wY + 1.2); break;
                case 'f': go = scene.spawn("Flag", wx, wY + 0.6); break;
                case 'F': go = scene.spawn("ExitPortal", wx, wY + 0.4); break;
                case 'B':
                    if (!bossPlaced) {
                        bossPlaced = true;
                        var bname = { treant: "BossTreant", golem: "BossGolem", wyrm: "BossWyrm", sentinel: "BossSentinel", king: "BossKing" }[legend.boss];
                        go = scene.spawn(bname, wx, wY + 1.5);
                    }
                    break;
                default:
                    var en = legend.enemies[ch];
                    if (en) go = scene.spawn(en, wx, wY + 0.4);
            }
            if (go) go.setActive(true);
        }
    }

    // ---- decorations on platforms
    for (var x4 = 0; x4 < COLS; x4 += 11) {
        var top4 = -1;
        for (var y4 = 0; y4 < ROWS; y4++) { var cc = get(g, x4, y4); if (cc == '#' || cc == '-') { top4 = y4; break; } }
        if (top4 > 2) {
            var deco = scene.spawn("Pillar01", x4 + 0.5, wy(top4) + 1.0);
            if (deco) deco.setActive(true);
        }
    }

    // HUD + director already present
    if (self) self.destroy();
}
