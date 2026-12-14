package com.example.filemanager

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.database.ZacOsDirectories
import com.example.security.CryptoEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

data class ZacFileItem(
    val file: File,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

data class IsoMetadataInfo(
    val volumeId: String,
    val arch: String,
    val osFamily: String,
    val isCompatible: Boolean,
    val compatibilityNote: String
)

object FileManagerEngine {

    fun listDirectory(dir: File): List<ZacFileItem> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        return children.map { f ->
            ZacFileItem(
                file = f,
                name = f.name,
                path = f.absolutePath,
                isDirectory = f.isDirectory,
                sizeBytes = if (f.isDirectory) 0L else f.length(),
                lastModified = f.lastModified(),
                extension = f.extension.lowercase()
            )
        }.sortedWith(compareBy<ZacFileItem> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    suspend fun searchFiles(
        roots: List<File>,
        query: String,
        filterType: String = "ALL",
        searchContent: Boolean = false,
        maxResults: Int = 200
    ): List<ZacFileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ZacFileItem>()
        val q = query.trim().lowercase()
        val queue = ArrayDeque<File>()
        roots.filter { it.exists() }.forEach { queue.add(it) }

        while (queue.isNotEmpty() && results.size < maxResults) {
            coroutineContext.ensureActive()
            val current = queue.removeFirst()
            val files = current.listFiles() ?: continue
            for (f in files) {
                coroutineContext.ensureActive()
                if (f.isDirectory) {
                    queue.add(f)
                }
                val ext = f.extension.lowercase()
                val matchesType = when (filterType) {
                    "IMAGES" -> ext in setOf("png", "jpg", "jpeg", "webp", "gif")
                    "VIDEOS" -> ext in setOf("mp4", "mkv", "webm", "mov")
                    "AUDIO" -> ext in setOf("mp3", "wav", "ogg", "m4a", "flac")
                    "PDF" -> ext == "pdf"
                    "DOCS" -> ext in setOf("txt", "md", "doc", "docx", "csv", "json", "xml")
                    "ZIP" -> ext in setOf("zip", "rar", "tar", "gz")
                    "APK" -> ext == "apk"
                    "ISO" -> ext == "iso"
                    "CODE" -> ext in setOf("kt", "java", "py", "sh", "c", "cpp", "js", "ts", "html")
                    "LARGE" -> !f.isDirectory && f.length() >= 10L * 1024L * 1024L
                    else -> true
                }
                if (!matchesType) continue

                val nameMatch = q.isBlank() ||
                    f.name.lowercase().contains(q) ||
                    f.absolutePath.lowercase().contains(q) ||
                    ext == q.removePrefix(".")

                val contentMatch = if (!nameMatch && searchContent && !f.isDirectory && f.length() < 512_000 && ext in setOf("txt", "md", "sh", "kt", "json", "log", "csv")) {
                    runCatching { f.readText().lowercase().contains(q) }.getOrDefault(false)
                } else false

                if (nameMatch || contentMatch) {
                    results.add(
                        ZacFileItem(
                            file = f,
                            name = f.name,
                            path = f.absolutePath,
                            isDirectory = f.isDirectory,
                            sizeBytes = if (f.isDirectory) 0L else f.length(),
                            lastModified = f.lastModified(),
                            extension = ext
                        )
                    )
                    if (results.size >= maxResults) break
                }
            }
        }
        results
    }

    suspend fun findDuplicateCandidates(root: File): List<List<ZacFileItem>> = withContext(Dispatchers.IO) {
        val all = searchFiles(listOf(root), "", maxResults = 1000).filter { !it.isDirectory && it.sizeBytes > 0L }
        all.groupBy { it.sizeBytes }
            .filter { it.value.size > 1 }
            .flatMap { (_, sameSize) ->
                sameSize.groupBy { runCatching { CryptoEngine.computeDigest(it.file, "SHA-256") }.getOrDefault(it.path) }
                    .values
                    .filter { it.size > 1 }
            }
    }

    suspend fun calculateFolderSize(dir: File): Long = withContext(Dispatchers.IO) {
        if (!dir.exists()) return@withContext 0L
        if (!dir.isDirectory) return@withContext dir.length()
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            coroutineContext.ensureActive()
            val cur = stack.removeLast()
            val list = cur.listFiles() ?: continue
            for (f in list) {
                if (f.isDirectory) stack.add(f) else total += f.length()
            }
        }
        total
    }

    fun copyFileOrDir(source: File, targetDir: File): File {
        targetDir.mkdirs()
        val dest = uniqueTarget(targetDir, source.name)
        if (source.isDirectory) {
            source.copyRecursively(dest, overwrite = false)
        } else {
            source.copyTo(dest, overwrite = false)
        }
        return dest
    }

    fun moveFileOrDir(source: File, targetDir: File): File {
        val copied = copyFileOrDir(source, targetDir)
        source.deleteRecursively()
        return copied
    }

    fun moveToTrash(context: Context, file: File): File {
        val trash = ZacOsDirectories.trashDir(context)
        return moveFileOrDir(file, trash)
    }

    fun restoreFromTrash(context: Context, trashed: File): File {
        val docs = ZacOsDirectories.documentsDir(context)
        return moveFileOrDir(trashed, docs)
    }

    fun renameFile(file: File, newName: String): File {
        val clean = newName.replace("/", "_").trim()
        require(clean.isNotBlank()) { "Invalid filename" }
        val target = File(file.parentFile, clean)
        if (!file.renameTo(target)) throw IllegalStateException("Rename failed")
        return target
    }

    fun createZip(files: List<File>, outputZip: File): File {
        outputZip.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputZip))).use { zos ->
            files.forEach { f -> addFileToZip(f, f.name, zos) }
        }
        return outputZip
    }

    private fun addFileToZip(file: File, entryName: String, zos: ZipOutputStream) {
        if (file.isDirectory) {
            val children = file.listFiles() ?: return
            for (child in children) {
                addFileToZip(child, "$entryName/${child.name}", zos)
            }
        } else {
            zos.putNextEntry(ZipEntry(entryName))
            FileInputStream(file).use { it.copyTo(zos) }
            zos.closeEntry()
        }
    }

    fun extractZip(zipFile: File, targetDir: File): Int {
        targetDir.mkdirs()
        val canonicalTarget = targetDir.canonicalPath + File.separator
        var count = 0
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                // Guard against Zip Slip path traversal
                if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
                    throw SecurityException("Blocked unsafe zip entry path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    count++
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return count
    }

    fun inspectIsoMetadata(file: File): IsoMetadataInfo {
        val lower = file.name.lowercase()
        var volumeId = file.nameWithoutExtension
        var hasIso9660Magic = false
        try {
            if (file.exists() && file.length() >= 32768L + 72L) {
                RandomAccessFile(file, "r").use { raf ->
                    // ISO-9660 Primary Volume Descriptor sits at sector 16 (byte 32768)
                    raf.seek(32768L)
                    val buf = ByteArray(72)
                    raf.readFully(buf)
                    val magic = String(buf, 1, 5, Charsets.US_ASCII)
                    if (magic == "CD001") {
                        hasIso9660Magic = true
                        val rawVol = String(buf, 40, 32, Charsets.US_ASCII).trim()
                        if (rawVol.isNotBlank()) volumeId = rawVol
                    }
                }
            }
        } catch (_: Throwable) {
        }

        val arch = when {
            lower.contains("arm64") || lower.contains("aarch64") -> "arm64"
            lower.contains("amd64") || lower.contains("x86_64") || lower.contains("x64") -> "x86_64"
            lower.contains("i386") || lower.contains("x86") -> "x86"
            else -> "arm64"
        }
        val osFamily = when {
            lower.contains("debian") -> "Debian Linux"
            lower.contains("ubuntu") -> "Ubuntu Linux"
            lower.contains("alpine") -> "Alpine Linux"
            lower.contains("android") -> "Android Guest"
            else -> "Linux / ISO Image"
        }
        val compatible = file.extension.equals("iso", ignoreCase = true) &&
            (hasIso9660Magic || file.length() > 0L) &&
            arch in setOf("arm64", "x86_64", "x86")

        val note = when {
            !hasIso9660Magic && file.length() < 65536L -> "File is not a full ISO-9660 disc image (no CD001 Primary Volume Descriptor)"
            arch == "arm64" -> "Priority 1: Native ARM64 guest image (QEMU aarch64 TCG compatible)"
            arch == "x86_64" -> "Emulated x86_64 guest (software TCG emulation; slower on Mi A2 ARM64)"
            else -> "Guest architecture $arch"
        }
        return IsoMetadataInfo(volumeId, arch, osFamily, compatible, note)
    }

    fun inspectApkInfo(context: Context, apkFile: File): String {
        return try {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_PERMISSIONS)
                ?: return "Invalid or unreadable APK archive"
            val perms = info.requestedPermissions?.joinToString(", ") ?: "None"
            "Package: ${info.packageName}\nVersion: ${info.versionName}\nPermissions: $perms"
        } catch (t: Throwable) {
            "APK read failed: ${t.message}"
        }
    }

    fun inspectMediaMetadata(file: File): String {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: file.name
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            retriever.release()
            buildString {
                append("Title: $title\n")
                append("Duration: ${durMs / 1000}s\n")
                if (w != null && h != null) append("Resolution: ${w}x${h}\n")
                if (bitrate != null) append("Bitrate: ${bitrate.toLongOrNull()?.div(1000) ?: 0} kbps")
            }
        } catch (t: Throwable) {
            "Metadata unavailable: ${t.message}"
        }
    }

    fun renderPdfFirstPage(file: File): Pair<Bitmap?, Int> {
        return try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val count = renderer.pageCount
            val bmp = if (count > 0) {
                val page = renderer.openPage(0)
                val bitmap = Bitmap.createBitmap(page.width.coerceAtMost(1200), page.height.coerceAtMost(1600), Bitmap.Config.ARGB_8888)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmap
            } else null
            renderer.close()
            pfd.close()
            bmp to count
        } catch (_: Throwable) {
            null to 0
        }
    }

    fun shareFile(context: Context, file: File) {
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse {
            val shareDir = File(context.cacheDir, "zacos_share").apply { mkdirs() }
            val cached = File(shareDir, file.name)
            runCatching { file.copyTo(cached, overwrite = true) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cached)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun importSafDocument(context: Context, uri: Uri, targetDir: File): File? {
        val name = uri.lastPathSegment?.substringAfterLast("/")?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?: "imported_${System.currentTimeMillis()}"
        val dest = uniqueTarget(targetDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        } ?: return null
        return dest
    }

    fun getStandardRoots(context: Context): List<Pair<String, File>> {
        val list = mutableListOf(
            "ZacOS Root" to ZacOsDirectories.rootDir(context),
            "Documents" to ZacOsDirectories.documentsDir(context),
            "Captures" to ZacOsDirectories.capturesDir(context),
            "ISO Library" to ZacOsDirectories.isoDir(context),
            "Linux Home" to ZacOsDirectories.linuxHomeDir(context),
            "Trash" to ZacOsDirectories.trashDir(context)
        )
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.let {
            if (it.exists()) list.add("Downloads" to it)
        }
        return list
    }

    private fun uniqueTarget(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = candidate.nameWithoutExtension
        val ext = candidate.extension
        var idx = 1
        while (candidate.exists()) {
            val next = if (ext.isBlank()) "${base}_$idx" else "${base}_$idx.$ext"
            candidate = File(dir, next)
            idx++
        }
        return candidate
    }
}
