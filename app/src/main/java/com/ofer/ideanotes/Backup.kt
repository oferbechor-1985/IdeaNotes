package com.ofer.ideanotes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * גיבוי ההערות לתיקייה שהמשתמש בחר (Storage Access Framework), בגרסת ההפצה בלבד.
 * מעתיק לתיקייה כל קובץ הערה / הקלטה שעוד לא נמצא שם, ומחליף את expenses.csv.
 * הרשאה לתיקייה אחת בלבד, שהמשתמש נתן בעצמו; האפליקציה לא ניגשת לשום דבר אחר.
 */
object Backup {
    private const val PREFS = "backup"
    private const val KEY = "tree"
    private val lock = Any()

    private fun tree(c: Context): Uri? =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.let { Uri.parse(it) }

    fun enabled(c: Context) = BuildConfig.SHARE && tree(c) != null

    fun setFolder(c: Context, uri: Uri): Boolean {
        return try {
            c.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, uri.toString()).apply()
            sync(c)
            true
        } catch (e: Exception) { false }
    }

    fun disable(c: Context) {
        val t = tree(c)
        if (t != null) try {
            c.contentResolver.releasePersistableUriPermission(t, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (e: Exception) { }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    /** ברקע. כל כשל נבלע; ננסה שוב בפעם הבאה. */
    fun sync(context: Context) {
        if (!BuildConfig.SHARE) return
        val c = context.applicationContext
        val t = tree(c) ?: return
        Thread {
            synchronized(lock) { try { run(c, t) } catch (e: Exception) { } }
        }.start()
    }

    private fun run(c: Context, tree: Uri) {
        val cr = c.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)
        // שמות הקבצים שכבר בתיקייה
        val existing = HashMap<String, Uri>()
        val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
        cr.query(kids, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)?.use {
            while (it.moveToNext()) existing[it.getString(0)] = DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(1))
        }
        val files = Store.dir(c).listFiles()?.filter { it.isFile } ?: return
        for (f in files) {
            val isCsv = f.name == "expenses.csv"
            val old = existing[f.name]
            if (old != null && !isCsv) continue
            if (old != null) DocumentsContract.deleteDocument(cr, old)
            val mime = when {
                f.name.endsWith(".txt") -> "text/plain"
                f.name.endsWith(".csv") -> "text/csv"
                f.name.endsWith(".m4a") -> "audio/mp4"
                else -> "application/octet-stream"
            }
            val dst = DocumentsContract.createDocument(cr, parent, mime, f.name) ?: continue
            cr.openOutputStream(dst)?.use { out -> f.inputStream().use { it.copyTo(out) } }
        }
    }
}
