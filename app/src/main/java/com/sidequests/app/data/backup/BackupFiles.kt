package com.sidequests.app.data.backup

import android.content.ContentResolver
import android.net.Uri

/** Reads and writes the documents the user picks for backups. Locations are URIs as text. */
interface BackupFiles {
    /** Null when the document cannot be opened. */
    suspend fun read(location: String): String?
    suspend fun write(location: String, text: String): Boolean
}

/** Blocking I/O: call it from a background dispatcher. */
class ContentResolverBackupFiles(private val resolver: ContentResolver) : BackupFiles {
    override suspend fun read(location: String): String? = runCatching {
        resolver.openInputStream(Uri.parse(location))?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()

    override suspend fun write(location: String, text: String): Boolean = runCatching {
        resolver.openOutputStream(Uri.parse(location), "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
    }.getOrDefault(false)
}
