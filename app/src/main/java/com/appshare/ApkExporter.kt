package com.appshare

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Copies the APKs of the chosen apps into our cache so they can be shared.
 * A normal app becomes "Name_1.0.apk". An app made of split APKs becomes "Name_1.0.apks",
 * a zip of base.apk plus its splits, which AppShare (or SAI) on the other phone can install.
 */
object ApkExporter {

    suspend fun export(context: Context, apps: List<AppInfo>): List<Uri> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared").apply {
            deleteRecursively()
            mkdirs()
        }
        apps.map { app ->
            val baseName = fileNameFor(app)
            val out = if (app.isSplit) {
                File(dir, "$baseName.apks").also { zipSplits(app, it) }
            } else {
                File(dir, "$baseName.apk").also { File(app.sourceDir).copyTo(it, overwrite = true) }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        }
    }

    private fun zipSplits(app: AppInfo, target: File) {
        ZipOutputStream(target.outputStream().buffered()).use { zip ->
            // APKs are already compressed; storing them avoids wasting time re-compressing.
            zip.setLevel(0)
            val parts = listOf("base.apk" to app.sourceDir) +
                app.splitSourceDirs.map { File(it).name to it }
            for ((name, path) in parts) {
                zip.putNextEntry(ZipEntry(name))
                File(path).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun fileNameFor(app: AppInfo): String {
        val clean = { s: String -> s.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_') }
        val name = clean(app.label).ifEmpty { app.packageName }
        val version = clean(app.versionName)
        return if (version.isEmpty()) name else "${name}_$version"
    }
}
