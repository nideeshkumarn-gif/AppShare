package com.appshare

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Installs an APK, or an .apks bundle of split APKs, that this phone received.
 * Android shows its own confirmation screen before anything is installed.
 */
object ApkInstaller {

    fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) c.getString(i)?.let { return it }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Returns null when Android's install prompt was started, otherwise an error message. */
    suspend fun install(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        try {
            var written = 0
            if (looksLikeBundle(context, uri)) {
                context.contentResolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(raw.buffered()).use { zip ->
                        while (true) {
                            val entry = zip.nextEntry ?: break
                            if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                                val name = File(entry.name).name
                                session.openWrite(name, 0, -1).use { out ->
                                    zip.copyTo(out)
                                    session.fsync(out)
                                }
                                written++
                            }
                        }
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    session.openWrite("base.apk", 0, -1).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                    written++
                }
            }
            if (written == 0) {
                session.abandon()
                return@withContext "That file doesn't contain an app"
            }
            val callback = Intent(context, InstallResultReceiver::class.java)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(context, sessionId, callback, flags)
            session.commit(pending.intentSender)
            session.close()
            null
        } catch (e: Exception) {
            runCatching { session.abandon() }
            "Install failed: ${e.message}"
        }
    }

    /** .apks / .xapk / .zip files hold several APKs; check the name, then the zip contents. */
    private fun looksLikeBundle(context: Context, uri: Uri): Boolean {
        val name = displayName(context, uri).lowercase()
        if (name.endsWith(".apks") || name.endsWith(".xapk") || name.endsWith(".apkm") || name.endsWith(".zip")) return true
        if (name.endsWith(".apk")) return false
        // Unknown name: a bundle's first zip entry is an .apk, while a plain APK starts with AndroidManifest/META-INF.
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(raw).use { zip -> zip.nextEntry?.name?.endsWith(".apk", ignoreCase = true) == true }
            } ?: false
        }.getOrDefault(false)
    }
}
