package com.zeroxapp.mynotes.data.storage

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(
    private val context: Context,
    private val fileStorageManager: FileStorageManager
) {

    suspend fun createBackup(outputStream: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
                val foldersToBackup = listOf(
                    fileStorageManager.getNotesDir(),
                    fileStorageManager.getDrawingsDir(),
                    fileStorageManager.getVoiceDir(),
                    fileStorageManager.getImagesDir(),
                    fileStorageManager.getPdfDir()
                )

                for (folder in foldersToBackup) {
                    if (!folder.exists()) continue
                    val files = folder.listFiles() ?: continue
                    for (file in files) {
                        if (file.isDirectory) continue
                        val relativePath = folder.name + "/" + file.name
                        val zipEntry = ZipEntry(relativePath)
                        zos.putNextEntry(zipEntry)
                        
                        FileInputStream(file).use { fis ->
                            fis.copyTo(zos)
                        }
                        zos.closeEntry()
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun restoreBackup(inputStream: InputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val relativePath = entry.name
                    // relativePath is e.g. "Notes/Meeting.json" or "Images/image_123.jpg"
                    val parts = relativePath.split("/")
                    if (parts.size == 2) {
                        val folderName = parts[0]
                        val fileName = parts[1]
                        
                        // Map to target directory
                        val targetDir = when (folderName) {
                            "Notes" -> fileStorageManager.getNotesDir()
                            "Drawings" -> fileStorageManager.getDrawingsDir()
                            "Voice" -> fileStorageManager.getVoiceDir()
                            "Images" -> fileStorageManager.getImagesDir()
                            "PDF" -> fileStorageManager.getPdfDir()
                            else -> null
                        }

                        if (targetDir != null) {
                            targetDir.mkdirs()
                            val targetFile = File(targetDir, fileName)
                            
                            // Write file content
                            FileOutputStream(targetFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
