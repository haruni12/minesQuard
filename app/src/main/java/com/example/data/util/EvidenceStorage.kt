package com.example.data.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object EvidenceStorage {
    private const val EVIDENCE_DIR = "evidence"

    fun authority(context: Context): String = "${context.packageName}.fileprovider"

    fun evidenceDir(context: Context): File {
        val dir = File(context.filesDir, EVIDENCE_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Copies a picked gallery URI into app-private storage so the photo remains
     * readable permanently across app restarts and offline underground shifts.
     */
    suspend fun copyUriToPrivateStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val ext = when (context.contentResolver.getType(sourceUri)) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                val destFile = File(evidenceDir(context), "ev_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                destFile.absolutePath
            }.getOrNull()
        }

    /**
     * Creates a destination file and FileProvider URI for direct camera capture.
     */
    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val file = File(evidenceDir(context), "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return file to uri
    }

    /**
     * Returns a Coil-friendly model (File for local paths, String/Uri otherwise).
     */
    fun toImageModel(pathOrUri: String?): Any? {
        if (pathOrUri.isNullOrBlank()) return null
        return if (pathOrUri.startsWith("/")) {
            val file = File(pathOrUri)
            if (file.exists()) file else null
        } else {
            pathOrUri
        }
    }

    fun deleteIfPrivateFile(pathOrUri: String?, context: Context) {
        if (pathOrUri.isNullOrBlank() || !pathOrUri.startsWith("/")) return
        runCatching {
            val file = File(pathOrUri)
            val base = evidenceDir(context).canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(base)) {
                file.delete()
            }
        }
    }
}
