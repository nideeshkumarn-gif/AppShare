package com.appshare

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

enum class ShareTarget { WhatsApp, Bluetooth, Other }

object Sharer {

    private val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    private const val BLUETOOTH_PACKAGE = "com.android.bluetooth"

    /** Returns null on success, or a message to show the user. */
    fun share(context: Context, uris: List<Uri>, target: ShareTarget): String? {
        if (uris.isEmpty()) return "Nothing to share"
        val allApk = uris.all { it.lastPathSegment.orEmpty().endsWith(".apk") }
        val intent = (if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }).apply {
            type = if (allApk) "application/vnd.android.package-archive" else "application/octet-stream"
            clipData = ClipData.newRawUri(null, uris.first()).also { clip ->
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return when (target) {
            ShareTarget.WhatsApp -> {
                val pkg = whatsAppPackages.firstOrNull { isInstalled(context, it) }
                    ?: return "WhatsApp isn't installed on this phone"
                start(context, intent.setPackage(pkg))
            }
            ShareTarget.Bluetooth -> {
                intent.setPackage(BLUETOOTH_PACKAGE)
                if (intent.resolveActivity(context.packageManager) != null) {
                    start(context, intent)
                } else {
                    // Some phones use a different Bluetooth app; let the user pick it.
                    intent.setPackage(null)
                    start(context, Intent.createChooser(intent, "Send via Bluetooth"))
                }
            }
            ShareTarget.Other -> start(context, Intent.createChooser(intent, "Share apps"))
        }
    }

    private fun start(context: Context, intent: Intent): String? = try {
        if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        null
    } catch (e: Exception) {
        "Couldn't open the share screen: ${e.message}"
    }

    @Suppress("DEPRECATION")
    private fun isInstalled(context: Context, pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
