package com.appshare

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AppRepository {

    suspend fun loadApps(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        installedPackages(pm).mapNotNull { pkg ->
            val ai = pkg.applicationInfo ?: return@mapNotNull null
            val source = ai.sourceDir ?: return@mapNotNull null
            val splits = ai.splitSourceDirs?.toList().orEmpty()
            AppInfo(
                packageName = pkg.packageName,
                label = ai.loadLabel(pm).toString(),
                versionName = pkg.versionName ?: "",
                sourceDir = source,
                splitSourceDirs = splits,
                sizeBytes = (listOf(source) + splits).sumOf { File(it).length() },
                isSystem = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            )
        }.sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun installedPackages(pm: PackageManager): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getInstalledPackages(0)
        }
}
