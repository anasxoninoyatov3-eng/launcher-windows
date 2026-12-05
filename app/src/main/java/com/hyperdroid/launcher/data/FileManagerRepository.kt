package com.hyperdroid.launcher.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class QuickAccessSection(val label: String) {
    DESKTOP("Desktop"),
    DOWNLOADS("Downloads"),
    DOCUMENTS("Documents"),
    PICTURES("Pictures"),
    MUSIC("Music"),
    INTERNAL_STORAGE("Internal Storage"),
    INSTALLED_APPS("Installed Apps")
}

enum class FileViewMode {
    GRID,
    LIST
}

@Immutable
data class FileEntryItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String,
    val isTextEditable: Boolean
)

@Immutable
data class FileClipboard(
    val sourcePath: String,
    val sourceName: String,
    val isCut: Boolean
)

class FileManagerRepository(private val context: Context) {

    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val readOk = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val writeOk = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            readOk && writeOk
        }
    }

    fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(appIntent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    fun getInternalStorageRoot(): File = Environment.getExternalStorageDirectory()

    fun getQuickAccessDirectory(section: QuickAccessSection): File {
        val root = getInternalStorageRoot()
        return when (section) {
            QuickAccessSection.DESKTOP -> {
                val dir = File(root, "Desktop")
                if (hasStoragePermission() && !dir.exists()) {
                    runCatching { dir.mkdirs() }
                }
                dir
            }
            QuickAccessSection.DOWNLOADS ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            QuickAccessSection.DOCUMENTS ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            QuickAccessSection.PICTURES ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            QuickAccessSection.MUSIC ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            QuickAccessSection.INTERNAL_STORAGE, QuickAccessSection.INSTALLED_APPS -> root
        }
    }

    suspend fun listDirectory(dirPath: String): Result<List<FileEntryItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(dirPath)
                if (!dir.exists() || !dir.isDirectory) {
                    return@runCatching emptyList()
                }
                val children = dir.listFiles() ?: return@runCatching emptyList()
                children
                    .asSequence()
                    .filter { !it.name.startsWith(".") }
                    .map { file ->
                        val ext = if (file.isDirectory) "" else file.extension.lowercase()
                        FileEntryItem(
                            path = file.absolutePath,
                            name = file.name,
                            isDirectory = file.isDirectory,
                            sizeBytes = if (file.isDirectory) 0L else file.length(),
                            lastModified = file.lastModified(),
                            extension = ext,
                            isTextEditable = !file.isDirectory && ext in TEXT_EXTENSIONS
                        )
                    }
                    .sortedWith(
                        compareBy<FileEntryItem> { !it.isDirectory }
                            .thenBy { it.name.lowercase() }
                    )
                    .toList()
            }
        }

    suspend fun createFolder(parentPath: String, folderName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sanitized = folderName.trim()
                require(sanitized.isNotEmpty() && !sanitized.contains('/')) {
                    "Invalid folder name"
                }
                val target = File(parentPath, sanitized)
                if (target.exists()) error("A folder or file with that name already exists")
                check(target.mkdirs()) { "Unable to create folder" }
                target
            }
        }

    suspend fun renameFile(sourcePath: String, newName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sanitized = newName.trim()
                require(sanitized.isNotEmpty() && !sanitized.contains('/')) {
                    "Invalid name"
                }
                val src = File(sourcePath)
                require(src.exists()) { "File no longer exists" }
                val dest = File(src.parentFile, sanitized)
                require(!dest.exists()) { "An item with that name already exists" }
                check(src.renameTo(dest)) { "Rename failed" }
                dest
            }
        }

    suspend fun pasteFile(clipboard: FileClipboard, targetDirPath: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(clipboard.sourcePath)
                require(src.exists()) { "Source item no longer exists" }
                val destDir = File(targetDirPath)
                require(destDir.isDirectory) { "Target is not a directory" }

                if (clipboard.isCut && src.parentFile?.absolutePath == destDir.absolutePath) {
                    return@runCatching src
                }

                val target = resolveUniqueTarget(destDir, src.name)
                if (src.isDirectory) {
                    require(!target.absolutePath.startsWith(src.absolutePath + File.separator)) {
                        "Cannot copy a folder into itself"
                    }
                    check(src.copyRecursively(target, overwrite = false)) { "Copy failed" }
                } else {
                    src.copyTo(target, overwrite = false)
                }

                if (clipboard.isCut) {
                    src.deleteRecursively()
                }
                target
            }
        }

    suspend fun deleteFile(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(path)
            if (target.exists()) {
                check(target.deleteRecursively()) { "Failed to delete ${target.name}" }
            }
        }
    }

    suspend fun readTextFile(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            require(file.exists() && file.isFile) { "File not found" }
            file.readText(Charsets.UTF_8)
        }
    }

    suspend fun writeTextFile(path: String, content: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                file.parentFile?.let { parent ->
                    if (!parent.exists()) parent.mkdirs()
                }
                file.writeText(content, Charsets.UTF_8)
                file
            }
        }

    fun openWithAndroidViewer(path: String): Result<Unit> {
        return runCatching {
            val file = File(path)
            require(file.exists() && file.isFile) { "File does not exist" }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase()
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    private fun resolveUniqueTarget(dir: File, originalName: String): File {
        var candidate = File(dir, originalName)
        if (!candidate.exists()) return candidate
        val base = originalName.substringBeforeLast('.', originalName)
        val ext = if ('.' in originalName) ".${originalName.substringAfterLast('.')}" else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($index)$ext")
            index++
        }
        return candidate
    }

    companion object {
        val TEXT_EXTENSIONS = setOf(
            "txt", "md", "json", "log", "csv", "xml",
            "kt", "java", "py", "js", "ts", "html", "css", "yaml", "yml", "ini", "conf"
        )
    }
}
