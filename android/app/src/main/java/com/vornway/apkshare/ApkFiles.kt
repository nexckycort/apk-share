package com.vornway.apkshare

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

private const val APK_MIME = "application/vnd.android.package-archive"
private const val SHARED_DIR = "shared"
private const val DOWNLOADS_FOLDER = "APK Share"

fun apkFileName(app: InstalledApp): String {
    val name = app.label.replace(Regex("[^\\p{L}\\p{N}._ -]"), "").trim().ifEmpty { app.packageName }
    val version = app.versionName.replace(Regex("[^\\p{L}\\p{N}._-]"), "")
    return if (version.isEmpty()) "$name.apk" else "$name $version.apk"
}

fun shareIntent(context: Context, app: InstalledApp): Intent {
    val dir = File(context.cacheDir, SHARED_DIR)
    dir.deleteRecursively()
    dir.mkdirs()
    val copy = File(dir, apkFileName(app))
    File(app.apkPath).copyTo(copy, overwrite = true)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", copy)
    val send = Intent(Intent.ACTION_SEND)
        .setType(APK_MIME)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(copy.name, uri)
    return Intent.createChooser(send, context.getString(R.string.share_title, app.label))
}

fun saveToDownloads(context: Context, app: InstalledApp) {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, apkFileName(app))
        put(MediaStore.Downloads.MIME_TYPE, APK_MIME)
        put(
            MediaStore.Downloads.RELATIVE_PATH,
            "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOADS_FOLDER",
        )
        put(MediaStore.Downloads.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: error("MediaStore refused the download entry")
    runCatching {
        resolver.openOutputStream(uri)!!.use { output ->
            File(app.apkPath).inputStream().use { input -> input.copyTo(output) }
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
    }.onFailure {
        resolver.delete(uri, null, null)
        throw it
    }
}
