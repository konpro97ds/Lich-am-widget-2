package com.custom.liquidwidget

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.io.FileOutputStream

/**
 * Quản lý phông chữ / thư pháp tự chọn do người dùng nạp từ máy:
 * - Hỗ trợ chọn 1 file (.ttf / .otf) hoặc chọn 1 thư mục qua Storage Access Framework (không cần quyền bộ nhớ).
 * - Tự động quét lại thư mục đã cấp quyền khi mở/quay lại app để cập nhật danh sách phông chữ mới.
 */
object CustomFontStore {
    const val CUSTOM_FONT_FILENAME = "custom_font.ttf"
    const val PREF_FOLDER_URI = "font_folder_uri"
    const val PREF_FOLDER_NAME = "font_folder_name"
    const val PREF_FONT_NAME = "custom_font_name"
    const val PREF_FOLDER_ENTRIES = "font_folder_entries"

    private const val ENTRY_SEP = "\t"
    private const val MAX_SCAN_DEPTH = 2
    private const val MAX_SCAN_COUNT = 80

    data class FontFileEntry(
        val displayName: String,
        val uriString: String
    )

    fun customFontFile(context: Context): File = File(context.filesDir, CUSTOM_FONT_FILENAME)

    fun hasCustomFont(context: Context): Boolean {
        val f = customFontFile(context)
        return f.exists() && f.length() > 100L
    }

    fun isFontFileName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val lower = name.trim().lowercase()
        return lower.endsWith(".ttf") || lower.endsWith(".otf")
    }

    fun getFolderUri(prefs: SharedPreferences): Uri? {
        val raw = prefs.getString(PREF_FOLDER_URI, null)?.trim().orEmpty()
        return if (raw.isEmpty()) null else try { Uri.parse(raw) } catch (_: Exception) { null }
    }

    fun getFolderDisplayName(context: Context, treeUri: Uri): String {
        val docId = try { DocumentsContract.getTreeDocumentId(treeUri) } catch (_: Exception) { null }
        if (!docId.isNullOrBlank()) {
            val tail = docId.substringAfterLast(':').substringAfterLast('/').trim()
            if (tail.isNotEmpty()) return tail
        }
        return treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Thư mục đã chọn" }
            ?: "Thư mục đã chọn"
    }

    fun saveFolderUri(context: Context, prefs: SharedPreferences, treeUri: Uri): String {
        val name = getFolderDisplayName(context, treeUri)
        prefs.edit()
            .putString(PREF_FOLDER_URI, treeUri.toString())
            .putString(PREF_FOLDER_NAME, name)
            .apply()
        return name
    }

    fun saveCachedEntries(prefs: SharedPreferences, entries: List<FontFileEntry>) {
        val encoded = entries.joinToString("\n") { "${it.displayName.replace('\n', ' ').replace('\t', ' ')}$ENTRY_SEP${it.uriString}" }
        prefs.edit().putString(PREF_FOLDER_ENTRIES, encoded).apply()
    }

    fun loadCachedEntries(prefs: SharedPreferences): List<FontFileEntry> {
        val raw = prefs.getString(PREF_FOLDER_ENTRIES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf(ENTRY_SEP)
                if (idx <= 0 || idx >= line.lastIndex) null
                else FontFileEntry(line.substring(0, idx), line.substring(idx + 1))
            }
            .filter { isFontFileName(it.displayName) }
            .toList()
    }

    /**
     * Quét tất cả file .ttf / .otf trong thư mục SAF đã chọn (hỗ trợ tối đa 2 cấp thư mục con).
     * Trả về danh sách rỗng nếu quyền bị thu hồi hoặc thư mục không hợp lệ.
     */
    fun scanFontFolder(context: Context, treeUri: Uri): List<FontFileEntry> {
        val results = ArrayList<FontFileEntry>()
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return emptyList()
        }
        scanDirectoryRecursive(context, treeUri, rootDocId, 0, results)
        return results.sortedBy { it.displayName.lowercase() }
    }

    private fun scanDirectoryRecursive(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        out: MutableList<FontFileEntry>
    ) {
        if (depth > MAX_SCAN_DEPTH || out.size >= MAX_SCAN_COUNT) return
        val childrenUri = try {
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        } catch (_: Exception) {
            return
        }
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext() && out.size < MAX_SCAN_COUNT) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (docId.isNullOrBlank()) continue
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < MAX_SCAN_DEPTH) {
                            scanDirectoryRecursive(context, treeUri, docId, depth + 1, out)
                        }
                    } else if (isFontFileName(name)) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(FontFileEntry(name!!.trim(), fileUri.toString()))
                    }
                }
            }
        } catch (_: SecurityException) {
            // Quyền truy cập thư mục đã bị thu hồi
        } catch (_: Exception) {
            // Bỏ qua lỗi đọc thư mục con không hợp lệ
        }
    }

    /**
     * Sao chép & xác thực file phông chữ (.ttf / .otf) từ URI vào bộ nhớ riêng của app.
     * Dùng file tạm rồi đổi tên để không làm hỏng phông chữ đang dùng nếu file mới bị lỗi.
     */
    fun importFontFromUri(context: Context, uri: Uri, preferredName: String? = null): Pair<File, String> {
        val tmpFile = File(context.filesDir, "custom_font.tmp")
        val outFile = customFontFile(context)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Không mở được file phông chữ")
        input.use { src ->
            FileOutputStream(tmpFile).use { dst ->
                src.copyTo(dst)
            }
        }
        if (tmpFile.length() <= 100L) {
            tmpFile.delete()
            throw IllegalArgumentException("File phông chữ rỗng hoặc không hợp lệ")
        }
        // Xác thực file có thể nạp thành Typeface thật trước khi ghi đè
        val verified = try {
            Typeface.createFromFile(tmpFile)
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        }
        if (verified == null) {
            tmpFile.delete()
            throw IllegalArgumentException("Không thể đọc định dạng phông chữ")
        }
        if (outFile.exists()) outFile.delete()
        if (!tmpFile.renameTo(outFile)) {
            tmpFile.copyTo(outFile, overwrite = true)
            tmpFile.delete()
        }
        var displayName = preferredName?.takeIf { it.isNotBlank() } ?: CUSTOM_FONT_FILENAME
        if (preferredName.isNullOrBlank()) {
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val resolved = c.getString(idx)
                            if (!resolved.isNullOrBlank()) displayName = resolved
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return outFile to displayName
    }

    /**
     * Đồng bộ danh sách phông chữ từ thư mục đã lưu.
     * Nếu người dùng chưa từng nạp file riêng (chưa có custom_font.ttf) và thư mục có phông chữ,
     * tự động nạp phông chữ đầu tiên để dùng ngay.
     */
    fun syncAutoFromFolder(
        context: Context,
        prefs: SharedPreferences,
        autoApplyFirstIfMissing: Boolean = true
    ): Pair<List<FontFileEntry>, FontFileEntry?> {
        val treeUri = getFolderUri(prefs) ?: return emptyList<FontFileEntry>() to null
        val entries = scanFontFolder(context, treeUri)
        saveCachedEntries(prefs, entries)
        var autoApplied: FontFileEntry? = null
        if (autoApplyFirstIfMissing && entries.isNotEmpty() && !hasCustomFont(context)) {
            val first = entries.first()
            try {
                val (_, name) = importFontFromUri(context, Uri.parse(first.uriString), first.displayName)
                prefs.edit()
                    .putString("font_type", "CUSTOM")
                    .putString(PREF_FONT_NAME, name)
                    .apply()
                autoApplied = first
            } catch (_: Exception) {}
        }
        return entries to autoApplied
    }
}
