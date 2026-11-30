package com.kebabclicker.app.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

sealed class ApkVerificationResult {
    data object Valid : ApkVerificationResult()
    data class Invalid(val reason: String) : ApkVerificationResult()
}

/**
 * Downloads a release APK over HTTPS with progress callbacks, then verifies
 * file integrity, package identity, and signing-certificate compatibility.
 */
object ApkDownloader {

    private const val UPDATES_DIR = "updates"
    private const val APK_FILENAME = "KebabClicker-update.apk"
    private const val TMP_FILENAME = "KebabClicker-update.apk.tmp"
    private const val BUFFER_SIZE = 16 * 1024

    suspend fun downloadAndVerify(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit,
    ): DownloadState = withContext(Dispatchers.IO) {
        if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext DownloadState.Failed("Only HTTPS downloads are permitted.")
        }

        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val tmpFile = File(updatesDir, TMP_FILENAME)
        val outFile = File(updatesDir, APK_FILENAME)
        tmpFile.delete()
        outFile.delete()

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = UpdateConfig.CONNECT_TIMEOUT_MS.toInt()
                readTimeout = UpdateConfig.READ_TIMEOUT_MS.toInt()
                setRequestProperty("User-Agent", UpdateConfig.USER_AGENT)
            }

            if (conn.responseCode !in 200..299) {
                return@withContext DownloadState.Failed("HTTP ${conn.responseCode}")
            }

            val totalBytes = conn.contentLengthLong
            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }

            onProgress(100)

            val check = verifyApkFile(context, outFile)
            if (check is ApkVerificationResult.Invalid) {
                outFile.delete()
                return@withContext DownloadState.Failed(check.reason)
            }

            DownloadState.Done(outFile.absolutePath)
        } catch (e: Exception) {
            tmpFile.delete()
            outFile.delete()
            DownloadState.Failed(e.message ?: "Download failed")
        } finally {
            conn?.disconnect()
        }
    }

    /** Verifies ZIP header, package ID, and signing certificate against the installed app. */
    fun verifyApkFile(context: Context, apkFile: File): ApkVerificationResult {
        if (!apkFile.exists() || apkFile.length() < 4) {
            return ApkVerificationResult.Invalid("Downloaded APK file is empty or missing.")
        }
        val header = apkFile.inputStream().use { ins ->
            ByteArray(2).also { if (ins.read(it) < 2) return ApkVerificationResult.Invalid("Corrupt APK header.") }
        }
        if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
            return ApkVerificationResult.Invalid("Downloaded file is not a valid APK archive.")
        }

        val pm = context.packageManager
        val flags = signingFlags()
        @Suppress("DEPRECATION")
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: return ApkVerificationResult.Invalid("Unable to parse APK package info.")

        @Suppress("DEPRECATION")
        val installedInfo = pm.getPackageInfo(context.packageName, flags)

        return verifyPackageCompatibility(
            installedCerts = extractCertDigests(installedInfo),
            archivePackageName = archiveInfo.packageName,
            archiveCerts = extractCertDigests(archiveInfo),
        )
    }

    /** Pure verification helper suitable for JVM unit tests. */
    fun verifyPackageCompatibility(
        installedCerts: List<ByteArray>,
        archivePackageName: String?,
        archiveCerts: List<ByteArray>,
    ): ApkVerificationResult {
        if (archivePackageName != UpdateConfig.APP_ID) {
            return ApkVerificationResult.Invalid(
                "Package ID mismatch: expected ${UpdateConfig.APP_ID}, got ${archivePackageName ?: "null"}."
            )
        }
        if (archiveCerts.isEmpty() || installedCerts.isEmpty()) {
            return ApkVerificationResult.Invalid("Missing APK signing certificate.")
        }
        val matches = archiveCerts.any { archiveCert ->
            installedCerts.any { installedCert -> installedCert.contentEquals(archiveCert) }
        }
        if (!matches) {
            return ApkVerificationResult.Invalid("APK signature does not match the installed app.")
        }
        return ApkVerificationResult.Valid
    }

    @Suppress("DEPRECATION")
    private fun signingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun extractCertDigests(info: PackageInfo): List<ByteArray> {
        val rawSigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptyList()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            info.signatures
        } ?: return emptyList()

        val md = MessageDigest.getInstance("SHA-256")
        return rawSigs.map { sig -> md.digest(sig.toByteArray()) }
    }
}
