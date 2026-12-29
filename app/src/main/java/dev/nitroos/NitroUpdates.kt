package dev.nitroos

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.provider.Settings
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/** One Android edition entry from the NITRO direct-update manifest. */
data class NitroUpdateInfo(
    val edition: String,
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val notes: String
)

data class NitroUpdateCheck(
    val update: NitroUpdateInfo?,
    val latestVersionName: String,
    val latestVersionCode: Int
)

/**
 * Direct APK update channel. NITRO is not distributed through app stores yet, so the app
 * checks a small HTTPS manifest published with the source, downloads the exact signed APK
 * for its own edition, verifies its SHA-256 and hands it to Android's package installer.
 *
 * This updates NITRO only. It never changes Android itself and does not install the device
 * maker's OS security patches.
 */
object NitroUpdates {
    const val MANIFEST_URL = "https://raw.githubusercontent.com/Augustine-Dabanka/Nitro-OS/main/update/manifest.json"
    const val RELEASES_PAGE = "https://github.com/Augustine-Dabanka/Nitro-OS/releases"
    const val CHANNEL_LABEL = "Direct APK channel · GitHub"

    private const val MAX_MANIFEST_BYTES = 192 * 1024
    private const val MAX_APK_BYTES = 80L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 25_000
    private const val USER_AGENT = "NITRO-Android-Updater"

    fun updatesDir(context: Context): File = File(context.cacheDir, "updates").apply { mkdirs() }

    fun isHexSha256(value: String): Boolean =
        value.length == 64 && value.all { it in "0123456789abcdefABCDEF" }

    /** Parses the manifest and returns this edition's entry (if present). */
    fun parseManifest(json: String, edition: String): NitroUpdateCheck {
        val root = JSONObject(json)
        val android = root.optJSONObject("android")
            ?: throw IllegalArgumentException("The update manifest has no Android section.")
        val entry = android.optJSONObject(edition)
            ?: throw IllegalArgumentException("The update manifest has no entry for the '$edition' edition.")
        val versionCode = entry.optInt("versionCode", 0)
        val versionName = entry.optString("versionName").trim()
        val apkUrl = entry.optString("apkUrl").trim()
        val sha256 = entry.optString("sha256").trim().lowercase(Locale.US)
        val sizeBytes = entry.optLong("sizeBytes", 0L)
        val notes = entry.optString("notes").trim()
        require(versionCode > 0) { "The update manifest has an invalid versionCode." }
        require(versionName.isNotEmpty()) { "The update manifest has an invalid versionName." }
        require(apkUrl.startsWith("https://")) { "Update downloads must use HTTPS." }
        require(isHexSha256(sha256)) { "The update manifest has an invalid SHA-256 hash." }
        return NitroUpdateCheck(
            update = NitroUpdateInfo(edition, versionCode, versionName, apkUrl, sha256, sizeBytes.coerceAtLeast(0L), notes),
            latestVersionName = versionName,
            latestVersionCode = versionCode
        )
    }

    fun checkForUpdate(
        edition: String,
        currentVersionCode: Int,
        manifestUrl: String = MANIFEST_URL,
        fetch: (String) -> String = ::fetchText
    ): NitroUpdateCheck {
        val check = parseManifest(fetch(manifestUrl), edition)
        val info = check.update
        return check.copy(update = if (info != null && info.versionCode > currentVersionCode) info else null)
    }

    fun fetchText(urlString: String): String {
        val url = URL(urlString)
        require(url.protocol == "https") { "Update checks must use HTTPS." }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Update server answered HTTP $code.")
            }
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > MAX_MANIFEST_BYTES) {
                        throw IllegalStateException("The update manifest is unexpectedly large.")
                    }
                }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun safeFileName(info: NitroUpdateInfo): String {
        val safeEdition = info.edition.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifEmpty { "edition" }
        return "NITRO-$safeEdition-${info.versionCode}.apk"
    }

    /**
     * Streams [info].apkUrl into a temporary file under [targetDir], computes SHA-256 as it
     * writes and only renames the file into place when the digest matches [info].sha256.
     */
    fun downloadAndVerify(
        info: NitroUpdateInfo,
        targetDir: File,
        onProgress: (Int) -> Unit = {}
    ): File {
        require(info.apkUrl.startsWith("https://")) { "Update downloads must use HTTPS." }
        require(isHexSha256(info.sha256)) { "Refusing a download without a valid SHA-256 hash." }
        targetDir.mkdirs()
        val finalFile = File(targetDir, safeFileName(info))
        val partFile = File(targetDir, safeFileName(info) + ".part")
        val url = URL(info.apkUrl)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.android.package-archive,application/octet-stream")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Update download failed with HTTP $code.")
            }
            val expectedBytes = connection.contentLengthLong.takeIf { it > 0L }
            if (expectedBytes != null && expectedBytes > MAX_APK_BYTES) {
                throw IllegalStateException("The update file is larger than expected.")
            }
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_APK_BYTES) throw IllegalStateException("The update file is larger than expected.")
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        val percent = if (expectedBytes != null) ((total * 100L) / expectedBytes).toInt().coerceIn(0, 99) else 50
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                    output.fd.sync()
                }
            }
            if (expectedBytes != null && total != expectedBytes) {
                throw IllegalStateException("The update download was incomplete. Please try again.")
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(info.sha256, ignoreCase = true)) {
                throw IllegalStateException("The downloaded APK did not match its SHA-256 hash. It was discarded.")
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            onProgress(100)
            return finalFile
        } catch (error: Throwable) {
            partFile.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyDownloaded(file: File, info: NitroUpdateInfo): Boolean =
        file.isFile && isHexSha256(info.sha256) && sha256(file).equals(info.sha256, ignoreCase = true)

    fun canInstallUpdates(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context): Result<Unit> = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) {
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            context.startActivity(intent)
        }
    }

    /** Hands a verified APK to Android's own package installer via NITRO's read-only provider. */
    fun install(context: Context, file: File): Result<Unit> {
        if (!file.isFile) return Result.failure(IllegalStateException("Download the update before installing it."))
        if (!canInstallUpdates(context)) {
            openInstallPermissionSettings(context)
            return Result.failure(IllegalStateException("Allow NITRO to install unknown apps, then tap Install update again."))
        }
        return runCatching {
            val uri = Uri.Builder()
                .scheme("content")
                .authority(context.packageName + ".updates")
                .appendPath(file.name)
                .build()
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /** Clears stale downloads so the update cache never grows without bound. */
    fun pruneDownloads(context: Context, keep: File?) {
        val dir = File(context.cacheDir, "updates")
        val files = dir.listFiles() ?: return
        files.forEach { file ->
            if (file.absolutePath != keep?.absolutePath) runCatching { file.delete() }
        }
    }
}

/**
 * Tiny read-only ContentProvider that exposes one verified update APK to the system package
 * installer. Exported=false, so only NITRO (or an app granted a URI permission) can read it.
 */
class NitroUpdateProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    private fun resolve(uri: Uri): File? {
        val ctx = context ?: return null
        val name = uri.lastPathSegment ?: return null
        if (!name.matches(Regex("[A-Za-z0-9._-]+\\.apk"))) return null
        val dir = File(ctx.cacheDir, "updates").canonicalFile
        val file = File(dir, name).canonicalFile
        return if (file.parentFile == dir && file.isFile) file else null
    }

    override fun getType(uri: Uri): String = "application/vnd.android.package-archive"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = resolve(uri) ?: throw FileNotFoundException("No verified update file for this URI.")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val file = resolve(uri) ?: return null
        val columns = projection?.toList()?.toTypedArray()
            ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(columns)
        val values = columns.map { column ->
            when (column) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }.toTypedArray()
        cursor.addRow(values)
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
