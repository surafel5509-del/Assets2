package com.sengine.project

import com.sengine.engine.core.AssetKind
import java.io.File

/**
 * Imports a **source zip** of loose assets — images, sounds, scripts, fonts,
 * data files, prefabs, tilemaps, sprite sheets — straight into the project's
 * assets folder. Accepts every archive format [ArchiveImporters] can read
 * (zip/rar/esr) with zip-slip protection, flattens folder structure, skips
 * junk (`__MACOSX`, dotfiles) and unknown extensions, and never overwrites
 * existing assets (names are made unique instead).
 */
object AssetZipImporter {

    data class Result(val imported: List<String>, val skipped: Int)

    fun importBytes(project: Project, bytes: ByteArray, archiveName: String): Result {
        val tmp = File(project.dir, ".zipimport")
        tmp.deleteRecursively()
        tmp.mkdirs()
        try {
            val files = ArchiveImporters.extractBytes(bytes, tmp, archiveName)
            val imported = ArrayList<String>()
            var skipped = 0
            for (f in files) {
                if (!f.isFile) continue
                val rel = f.relativeTo(tmp).invariantSeparatorsPath
                if (rel.startsWith("__MACOSX/") || f.name.startsWith(".")) { skipped++; continue }
                if (AssetKind.of(f.name) == null) { skipped++; continue }
                // Flatten "folder/sub/file.png" -> "folder_sub_file.png"
                val base = Project.safeName(rel.replace('/', '_'))
                if (base.isBlank()) { skipped++; continue }
                val n = project.uniqueAssetName(base)
                f.copyTo(project.assetFile(n), overwrite = true)
                imported += n
            }
            return Result(imported, skipped)
        } finally {
            tmp.deleteRecursively()
        }
    }
}
