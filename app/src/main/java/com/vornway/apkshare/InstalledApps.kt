package com.vornway.apkshare

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.text.Collator

data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val apkPath: String,
    val sizeBytes: Long,
    val isSplit: Boolean,
    val isSystem: Boolean,
)

fun loadInstalledApps(packageManager: PackageManager): List<InstalledApp> {
    val collator = Collator.getInstance()
    return installedPackages(packageManager)
        .mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            val apk = File(app.sourceDir)
            if (!apk.canRead()) return@mapNotNull null
            InstalledApp(
                packageName = info.packageName,
                label = app.loadLabel(packageManager).toString(),
                versionName = info.versionName.orEmpty(),
                versionCode = info.longVersionCode,
                apkPath = apk.path,
                sizeBytes = apk.length(),
                isSplit = !app.splitSourceDirs.isNullOrEmpty(),
                isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                    app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0,
            )
        }
        .sortedWith { a, b -> collator.compare(a.label, b.label) }
}

private fun installedPackages(packageManager: PackageManager) =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getInstalledPackages(0)
    }
