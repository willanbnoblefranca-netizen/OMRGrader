package com.example.omrgrader.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object Csv {
    /** Small CSV reader: quotes, escaped quotes, CRLF, BOM, comma/semicolon/tab delimiters. */
    fun parse(input: String): List<List<String>> {
        val text = input.removePrefix("\uFEFF")
        val first = text.lineSequence().firstOrNull().orEmpty()
        val commas = first.count { it == ',' }
        val delim = when {
            first.count { it == ';' } > commas -> ';'
            first.count { it == '\t' } > commas -> '\t'
            else -> ','
        }
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val sb = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        quoted = false
                    }
                } else {
                    sb.append(c)
                }
            } else if (c == '"') {
                quoted = true
            } else if (c == delim) {
                row.add(sb.toString().trim())
                sb.clear()
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                row.add(sb.toString().trim())
                sb.clear()
                if (row.any { it.isNotEmpty() }) rows.add(row)
                row = ArrayList()
            } else {
                sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) {
            row.add(sb.toString().trim())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }

    fun escape(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}

fun String.safeName(): String =
    replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifEmpty { "file" }

object Share {
    fun file(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, file.name))
    }

    fun sharedDir(context: Context): File = File(context.cacheDir, "shared").apply { mkdirs() }
}
