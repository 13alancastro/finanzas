package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.data.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Respaldo y restauración de la base de datos contable (SQLite) junto con las
 * fotos de regalo, en un único archivo ZIP que se puede guardar o compartir.
 *
 * Sirve para mover los datos de un teléfono a otro y para migrar de la versión
 * firmada en modo depuración a la versión firmada de producción.
 */
object BackupManager {

    const val DATABASE_NAME = "misaldo_database.db"
    private const val PHOTOS_DIR = "gift_photos"
    private const val MAX_BACKUPS_KEPT = 5

    fun backupDir(context: Context): File =
        File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    /**
     * Copia consistente de la BD (incluye los archivos -wal y -shm del diario
     * SQLite) además de las fotos de regalo.
     */
    suspend fun exportBackup(context: Context, database: AppDatabase): File =
        withContext(Dispatchers.IO) {
            // Volcar el WAL a la base principal para que la copia sea coherente.
            runCatching {
                database.openHelper.writableDatabase
                    .query("PRAGMA wal_checkpoint(FULL)")
                    .use { it.moveToFirst() }
            }

            val dbFile = context.getDatabasePath(DATABASE_NAME)
            require(dbFile.exists()) { "Todavía no hay datos guardados para respaldar" }

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(backupDir(context), "respaldo_cocacola_$stamp.zip")

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
                fun add(file: File, entryName: String) {
                    if (!file.exists() || !file.isFile) return
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }

                add(dbFile, DATABASE_NAME)
                add(File(dbFile.path + "-wal"), "$DATABASE_NAME-wal")
                add(File(dbFile.path + "-shm"), "$DATABASE_NAME-shm")

                zip.putNextEntry(ZipEntry("INFO.txt"))
                zip.write(
                    buildString {
                        appendLine("Respaldo de Coca-cola / MiSaldo")
                        appendLine("Generado: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
                        appendLine("Versión de la app: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    }.toByteArray()
                )
                zip.closeEntry()

                File(context.filesDir, PHOTOS_DIR).listFiles()
                    ?.filter { it.isFile }
                    ?.forEach { add(it, "$PHOTOS_DIR/${it.name}") }
            }

            // Conservar solo los respaldos más recientes para no llenar el teléfono.
            backupDir(context).listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(MAX_BACKUPS_KEPT)
                ?.forEach { it.delete() }

            outFile
        }

    /**
     * Restaura un respaldo creado con [exportBackup]. Cierra la base de datos
     * antes de reemplazarla; la app debe reiniciarse después.
     */
    suspend fun restoreBackup(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val tmpDir = File(context.cacheDir, "restore_tmp").apply {
            deleteRecursively()
            mkdirs()
        }

        val input: InputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("No se pudo leer el archivo seleccionado")

        input.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    val isDbFile = name == DATABASE_NAME ||
                        name == "$DATABASE_NAME-wal" ||
                        name == "$DATABASE_NAME-shm"
                    val isPhoto = name.startsWith("$PHOTOS_DIR/")
                    if (!entry.isDirectory && (isDbFile || isPhoto)) {
                        val target = if (isPhoto) {
                            File(tmpDir, "photo_" + File(name).name)
                        } else {
                            File(tmpDir, name)
                        }
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        val restoredDb = File(tmpDir, DATABASE_NAME)
        require(restoredDb.exists() && restoredDb.length() > 0L) {
            "El archivo no es un respaldo de Coca-cola válido"
        }

        val header = ByteArray(16)
        restoredDb.inputStream().use { it.read(header) }
        require(String(header, Charsets.US_ASCII).startsWith("SQLite format 3")) {
            "El respaldo está dañado (formato no reconocido)"
        }

        // Cerrar Room y reemplazar los archivos en disco.
        AppDatabase.closeAndReset()
        val dbFile = context.getDatabasePath(DATABASE_NAME)
        dbFile.parentFile?.mkdirs()

        listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }
        restoredDb.copyTo(dbFile, overwrite = true)
        File(tmpDir, "$DATABASE_NAME-wal").takeIf { it.exists() }
            ?.copyTo(File(dbFile.path + "-wal"), overwrite = true)
        File(tmpDir, "$DATABASE_NAME-shm").takeIf { it.exists() }
            ?.copyTo(File(dbFile.path + "-shm"), overwrite = true)

        // Restaurar fotos de regalo.
        val photosTarget = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }
        tmpDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("photo_") }
            ?.forEach { photo ->
                photo.copyTo(File(photosTarget, photo.name.removePrefix("photo_")), overwrite = true)
            }

        tmpDir.deleteRecursively()
    }
}
