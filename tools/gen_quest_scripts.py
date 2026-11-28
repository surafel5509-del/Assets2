#!/usr/bin/env python3
"""Embeds app/src/main/java/com/sengine/project/quest/*.js into Kotlin.

JavaScript scripts ship as plain .js files (editable, diffable), but the APK and
the headless unit tests must be able to read them without relying on classpath
java-resource packaging. This generator writes
`ShadowQuestScriptData.kt`, one Kotlin `const val` per file, which
ShadowQuestScripts installs into every new project.

Run after editing any quest/*.js:   python3 tools/gen_quest_scripts.py
The build does not run it automatically, so the generated file is committed.
"""
import base64
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/com/sengine/project/quest")
OUT = os.path.join(ROOT, "app/src/main/java/com/sengine/project/ShadowQuestScriptData.kt")

ORDER = [
    "Quest.js", "Player.js", "Enemy.js", "Boss.js", "GameManager.js", "FX.js",
    "Pickup.js", "Props.js", "UIController.js", "HUD.js", "Screen.js",
    "Weather.js", "Mote.js", "Camera.js", "LevelBuilder.js", "MenuHero.js",
    "MenuButton.js", "PauseController.js", "PauseButton.js",
]


def kotlin_chunks(text: str, width: int = 110) -> str:
    """Base64 keeps the generated Kotlin free of any escaping pitfalls."""
    b64 = base64.b64encode(text.encode("utf-8")).decode("ascii")
    chunks = [b64[i:i + width] for i in range(0, len(b64), width)]
    return "\n".join('        "%s" +' % c for c in chunks[:-1]) + '\n        "%s"' % chunks[-1]


def const_name(filename: str) -> str:
    return "JS_" + re.sub(r"[^A-Za-z0-9]", "_", filename).upper()


def main() -> None:
    parts = []
    entries = []
    for name in ORDER:
        path = os.path.join(SRC, name)
        with open(path, encoding="utf-8") as fh:
            src = fh.read()
        parts.append(f'    val {const_name(name)}: String = decode(\n{kotlin_chunks(src)}\n    )\n')
        entries.append(f'        "{name}" to {const_name(name)},')
    body = "\n".join(parts)
    table = "\n".join(entries)
    out = f'''package com.sengine.project

/**
 * GENERATED FILE — do not edit by hand.
 * Source: app/src/main/java/com/sengine/project/quest (all .js files)
 * Regenerate: python3 tools/gen_quest_scripts.py
 *
 * Embeds the SHADOW QUEST JavaScript runtime so projects can install it on any
 * platform (APK or headless JVM test) without classpath resource lookups.
 */
object ShadowQuestScriptData {{
{body}
    private fun decode(b64: String): String =
        String(java.util.Base64.getDecoder().decode(b64), Charsets.UTF_8)

    /** Ordered script assets, ready for Project.writeAsset. */
    val all: List<Pair<String, String>> = listOf(
{table}
    )
}}
'''
    with open(OUT, "w", encoding="utf-8") as fh:
        fh.write(out)
    print(f"wrote {OUT} ({len(out)} bytes, {len(ORDER)} scripts)")


if __name__ == "__main__":
    main()
