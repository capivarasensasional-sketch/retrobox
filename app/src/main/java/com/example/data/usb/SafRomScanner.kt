package com.example.data.usb

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import com.example.data.local.RomEntity
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.GameRom
import com.example.domain.model.UsbScanSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class SafRomScanner(private val context: Context) {

    data class ScanProgress(
        val scannedFiles: Int,
        val foundRoms: Int,
        val currentFolder: String
    )

    data class ScanResult(
        val folderName: String,
        val roms: List<RomEntity>,
        val summary: UsbScanSummary
    )

    private data class PendingRom(
        val documentId: String,
        val parentDocumentId: String,
        val documentUri: Uri,
        val fileName: String,
        val baseNameLower: String,
        val extension: String,
        val sizeBytes: Long,
        val console: ConsoleSystem,
        val relativeFolder: String
    )

    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp")
    private val ignoredExtensions = setOf("txt", "nfo", "xml", "dat", "srm", "sav", "state", "ini", "pdf", "md5", "sha1", "sub", "sbi")
    private val coverFolderHints = setOf("covers", "cover", "boxart", "images", "media", "art", "capas")
    private val nonRomTopFolders = setOf("saves", "save", "config", "configs", "bios")

    fun takePersistableReadPermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    fun isTreeAccessible(treeUriString: String): Pair<Boolean, String?> {
        if (treeUriString.isBlank()) return false to null
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return false to null
        val resolver = context.contentResolver

        val hasPersisted = resolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
        }
        if (!hasPersisted) {
            return false to null
        }

        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            resolver.query(
                rootDocUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0) ?: "ROMS"
                    true to name
                } else {
                    false to null
                }
            } ?: (false to null)
        }.getOrElse { false to null }
    }

    suspend fun openRomParcelFileDescriptor(documentUriString: String): Result<ParcelFileDescriptor> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(documentUriString)
                context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalStateException("Pendrive desconectado ou arquivo indisponível via SAF.")
            }
        }

    suspend fun verifyDirectRomRead(documentUriString: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(documentUriString)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val fdSize = pfd.statSize
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val header = ByteArray(16)
                    val bytesRead = stream.read(header)
                    if (bytesRead <= 0 && fdSize <= 0L) {
                        throw IllegalStateException("Arquivo vazio ou ilegível no pendrive.")
                    }
                    bytesRead.coerceAtLeast(0)
                } ?: throw IllegalStateException("Não foi possível abrir fluxo de leitura SAF.")
            } ?: throw IllegalStateException("Pendrive desconectado ou arquivo indisponível.")
        }
    }

    /**
     * Prepara ROM em cache temporário SOMENTE quando o núcleo exige `need_fullpath == true`
     * (ex: imagens de CD multi-arquivo `.cue` + `.bin` ou `.chd`/`.iso`).
     * Preserva arquivos `.bin` referenciados no `.cue` dentro da mesma pasta no pendrive.
     */
    suspend fun stageRomWithCompanionsToTempCache(
        treeUriString: String?,
        rom: GameRom,
        tempDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            clearTempRomCache(tempDir)
            tempDir.mkdirs()

            val resolver = context.contentResolver
            val romUri = Uri.parse(rom.documentUri)
            val mainTarget = File(tempDir, rom.fileName)
            copyUriToFile(resolver, romUri, mainTarget)

            // Se for .cue, busca arquivos .bin/.img/.iso referenciados na mesma pasta SAF
            if (rom.extension.equals("cue", ignoreCase = true) && !treeUriString.isNullOrBlank()) {
                val cueText = mainTarget.readText(Charsets.UTF_8)
                val referencedFiles = Regex("FILE\\s+\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                    .findAll(cueText)
                    .map { it.groupValues[1].trim() }
                    .toList()

                if (referencedFiles.isNotEmpty()) {
                    val treeUri = Uri.parse(treeUriString)
                    val docId = DocumentsContract.getDocumentId(romUri)
                    val parentDocId = findParentDocumentId(docId)
                    if (parentDocId != null) {
                        val siblings = listChildDocuments(resolver, treeUri, parentDocId)
                        for (refName in referencedFiles) {
                            val match = siblings.find { it.first.equals(refName, ignoreCase = true) }
                            if (match != null) {
                                val siblingUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, match.second)
                                copyUriToFile(resolver, siblingUri, File(tempDir, refName))
                            }
                        }
                    }
                }
            }
            mainTarget
        }
    }

    fun clearTempRomCache(tempDir: File) {
        runCatching {
            if (tempDir.exists()) {
                tempDir.deleteRecursively()
            }
        }
    }

    /**
     * Sincroniza arquivos BIOS opcionais da pasta CONFIG/ ou BIOS/ do pendrive para systemDir interno.
     */
    suspend fun syncBiosIfPresent(treeUriString: String?, systemDir: File) = withContext(Dispatchers.IO) {
        if (treeUriString.isNullOrBlank()) return@withContext
        runCatching {
            val treeUri = Uri.parse(treeUriString)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val resolver = context.contentResolver
            val topChildren = listChildDocuments(resolver, treeUri, rootDocId)
            val configFolders = topChildren.filter { (name, _) ->
                name.equals("config", ignoreCase = true) || name.equals("bios", ignoreCase = true)
            }
            for ((_, cfgId) in configFolders) {
                val inner = listChildDocuments(resolver, treeUri, cfgId)
                for ((fileName, docId) in inner) {
                    val lower = fileName.lowercase()
                    if (lower.endsWith(".bin") || lower.endsWith(".rom") || lower.endsWith(".pce")) {
                        val outFile = File(systemDir, fileName)
                        if (!outFile.exists()) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            copyUriToFile(resolver, docUri, outFile)
                        }
                    } else if (lower == "bios") {
                        val biosDocs = listChildDocuments(resolver, treeUri, docId)
                        for ((biosName, biosId) in biosDocs) {
                            val outFile = File(systemDir, biosName)
                            if (!outFile.exists()) {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, biosId)
                                copyUriToFile(resolver, docUri, outFile)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Salva bytes (SRAM ou Save State) na pasta RETROBOX/SAVES/ do pendrive via SAF quando disponível,
     * mantendo espelho local em fallback.
     */
    suspend fun writeSaveBytes(
        treeUriString: String?,
        saveFileName: String,
        bytes: ByteArray,
        localFallbackDir: File
    ): Boolean = withContext(Dispatchers.IO) {
        localFallbackDir.mkdirs()
        runCatching { File(localFallbackDir, saveFileName).writeBytes(bytes) }

        if (treeUriString.isNullOrBlank()) return@withContext true
        runCatching {
            val treeUri = Uri.parse(treeUriString)
            val resolver = context.contentResolver
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val savesDirId = findOrCreateSubdir(resolver, treeUri, rootDocId, "SAVES") ?: return@runCatching false
            val existing = listChildDocuments(resolver, treeUri, savesDirId)
                .find { it.first.equals(saveFileName, ignoreCase = true) }

            val targetUri = if (existing != null) {
                DocumentsContract.buildDocumentUriUsingTree(treeUri, existing.second)
            } else {
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, savesDirId)
                DocumentsContract.createDocument(resolver, parentUri, "application/octet-stream", saveFileName)
            } ?: return@runCatching false

            resolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun readSaveBytes(
        treeUriString: String?,
        saveFileName: String,
        localFallbackDir: File
    ): ByteArray? = withContext(Dispatchers.IO) {
        if (!treeUriString.isNullOrBlank()) {
            val usbBytes = runCatching {
                val treeUri = Uri.parse(treeUriString)
                val resolver = context.contentResolver
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val savesDir = listChildDocuments(resolver, treeUri, rootDocId)
                    .find { it.first.equals("SAVES", ignoreCase = true) } ?: return@runCatching null
                val target = listChildDocuments(resolver, treeUri, savesDir.second)
                    .find { it.first.equals(saveFileName, ignoreCase = true) } ?: return@runCatching null
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, target.second)
                resolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (usbBytes != null) return@withContext usbBytes
        }

        val localFile = File(localFallbackDir, saveFileName)
        if (localFile.exists()) runCatching { localFile.readBytes() }.getOrNull() else null
    }

    suspend fun scanTree(
        treeUriString: String,
        onProgress: (ScanProgress) -> Unit = {}
    ): Result<ScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val startTime = System.currentTimeMillis()
            val treeUri = Uri.parse(treeUriString)
            val resolver = context.contentResolver
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

            val rootName = queryDisplayName(resolver, rootUri)
                ?: throw IllegalStateException("Pendrive desconectado ou pasta ROMS inacessível.")

            val pendingRoms = mutableListOf<PendingRom>()
            val coverMapByConsoleAndName = mutableMapOf<String, String>()
            val coverMapByBaseName = mutableMapOf<String, String>()
            var scannedFiles = 0
            var skippedFiles = 0

            fun walkDirectory(docId: String, folderStack: List<String>, depth: Int) {
                if (depth > 5) return
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                )

                val subDirs = mutableListOf<Pair<String, String>>()

                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                    while (cursor.moveToNext()) {
                        val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val displayName = if (nameIdx >= 0) cursor.getString(nameIdx) else continue
                        val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L

                        if (displayName.startsWith(".") || displayName.startsWith("._")) {
                            continue
                        }

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth == 0 && displayName.lowercase() in nonRomTopFolders) {
                                continue
                            }
                            subDirs.add(childId to displayName)
                        } else {
                            scannedFiles++
                            val dotIdx = displayName.lastIndexOf('.')
                            val ext = if (dotIdx > 0 && dotIdx < displayName.length - 1) {
                                displayName.substring(dotIdx + 1).lowercase()
                            } else {
                                ""
                            }
                            val baseName = if (dotIdx > 0) displayName.substring(0, dotIdx) else displayName
                            val normalizedBase = normalizeLookupKey(baseName)
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                            if (ext in imageExtensions) {
                                val consoleHint = ConsoleSystem.detectSystem(folderStack, "sfc")
                                if (consoleHint != null) {
                                    coverMapByConsoleAndName["${consoleHint.id}:$normalizedBase"] = docUri.toString()
                                }
                                coverMapByBaseName.putIfAbsent(normalizedBase, docUri.toString())
                            } else if (ext.isNotEmpty() && ext !in ignoredExtensions) {
                                val isInsideCoverDir = folderStack.any { it.lowercase() in coverFolderHints }
                                if (isInsideCoverDir) {
                                    skippedFiles++
                                } else {
                                    val detected = ConsoleSystem.detectSystem(folderStack, ext)
                                    if (detected != null) {
                                        val relFolder = if (folderStack.isEmpty()) rootName else folderStack.joinToString("/")
                                        pendingRoms.add(
                                            PendingRom(
                                                documentId = childId,
                                                parentDocumentId = docId,
                                                documentUri = docUri,
                                                fileName = displayName,
                                                baseNameLower = normalizedBase,
                                                extension = ext,
                                                sizeBytes = size,
                                                console = detected,
                                                relativeFolder = relFolder
                                            )
                                        )
                                    } else {
                                        skippedFiles++
                                    }
                                }
                            } else {
                                skippedFiles++
                            }

                            if (scannedFiles % 12 == 0) {
                                onProgress(
                                    ScanProgress(
                                        scannedFiles = scannedFiles,
                                        foundRoms = pendingRoms.size,
                                        currentFolder = folderStack.lastOrNull() ?: rootName
                                    )
                                )
                            }
                        }
                    }
                } ?: throw IllegalStateException("Falha ao listar pasta no pendrive USB.")

                for ((subId, subName) in subDirs) {
                    walkDirectory(subId, folderStack + subName, depth + 1)
                }
            }

            walkDirectory(rootDocId, emptyList(), 0)

            // Evita exibir arquivos .bin avulsos como jogos separados quando já existe um .cue de mesmo nome na mesma pasta
            val cueStemsInSameParent = pendingRoms
                .filter { it.extension == "cue" }
                .map { "${it.parentDocumentId}:${it.baseNameLower}" }
                .toSet()

            val filteredRoms = pendingRoms.filterNot { item ->
                item.extension == "bin" &&
                    item.console in setOf(ConsoleSystem.PLAYSTATION_1, ConsoleSystem.SEGA_SATURN, ConsoleSystem.PC_ENGINE) &&
                    "${item.parentDocumentId}:${item.baseNameLower}" in cueStemsInSameParent
            }

            var coversMatched = 0
            val now = System.currentTimeMillis()
            val entities = filteredRoms.map { item ->
                val cover = coverMapByConsoleAndName["${item.console.id}:${item.baseNameLower}"]
                    ?: coverMapByBaseName[item.baseNameLower]
                if (cover != null) coversMatched++

                RomEntity(
                    id = stableId(item.documentUri.toString()),
                    title = cleanRomTitle(item.fileName),
                    fileName = item.fileName,
                    consoleId = item.console.id,
                    documentUri = item.documentUri.toString(),
                    coverUri = cover,
                    sizeBytes = item.sizeBytes,
                    extension = item.extension,
                    relativeFolder = item.relativeFolder,
                    lastVerifiedAt = now
                )
            }

            val perConsoleCounts = entities.groupingBy { it.consoleId }.eachCount()
            val duration = System.currentTimeMillis() - startTime

            ScanResult(
                folderName = rootName,
                roms = entities,
                summary = UsbScanSummary(
                    totalRomsFound = entities.size,
                    coversMatched = coversMatched,
                    skippedFiles = skippedFiles,
                    durationMs = duration,
                    perConsoleCounts = perConsoleCounts
                )
            )
        }
    }

    private fun copyUriToFile(resolver: ContentResolver, sourceUri: Uri, targetFile: File) {
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    output.write(buf, 0, r)
                }
                output.flush()
            }
        } ?: throw IllegalStateException("Não foi possível ler ${targetFile.name} do pendrive USB.")
    }

    private fun listChildDocuments(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocId: String
    ): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_DOCUMENT_ID
            ),
            null,
            null,
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val id = c.getString(1) ?: continue
                result.add(name to id)
            }
        }
        return result
    }

    private fun findOrCreateSubdir(
        resolver: ContentResolver,
        treeUri: Uri,
        rootDocId: String,
        folderName: String
    ): String? {
        val existing = listChildDocuments(resolver, treeUri, rootDocId)
            .find { it.first.equals(folderName, ignoreCase = true) }
        if (existing != null) return existing.second

        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val created = runCatching {
            DocumentsContract.createDocument(
                resolver,
                rootDocUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                folderName
            )
        }.getOrNull() ?: return null
        return runCatching { DocumentsContract.getDocumentId(created) }.getOrNull()
    }

    private fun findParentDocumentId(docId: String): String? {
        val slash = docId.lastIndexOf('/')
        return if (slash > 0) docId.substring(0, slash) else null
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return runCatching {
            resolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private fun normalizeLookupKey(name: String): String {
        return name.lowercase()
            .replace(Regex("\\([^)]*\\)|\\[[^]]*\\]"), "")
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
    }

    private fun cleanRomTitle(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        val noExt = if (dot > 0) fileName.substring(0, dot) else fileName
        return noExt
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { fileName }
    }

    private fun stableId(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
