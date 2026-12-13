package com.appshare

/** One installed app, with everything we need to list and export it. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val sourceDir: String,
    val splitSourceDirs: List<String>,
    val sizeBytes: Long,
    val isSystem: Boolean,
) {
    /** True when the app was installed from an App Bundle and needs all its split APKs. */
    val isSplit: Boolean get() = splitSourceDirs.isNotEmpty()
}
