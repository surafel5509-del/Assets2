package com.sengine.project

/**
 * Runtime JavaScript for SHADOW QUEST.
 *
 * The scripts are authored as plain `.js` files next to this class (folder
 * `quest/`) so they stay editable and diffable, and generated into
 * [ShadowQuestScriptData] by `tools/gen_quest_scripts.py` so the APK and the
 * headless tests can install them without classpath resource lookups.
 */
object ShadowQuestScripts {

    val files: List<String> = ShadowQuestScriptData.all.map { it.first }

    /** Installs every script asset into the project. Returns what was written. */
    fun install(p: Project): List<String> {
        val out = ArrayList<String>()
        for ((name, src) in ShadowQuestScriptData.all) {
            p.writeAsset(name, src)
            out.add(name)
        }
        return out
    }
}
