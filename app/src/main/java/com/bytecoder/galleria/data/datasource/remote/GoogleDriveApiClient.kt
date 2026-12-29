package com.bytecoder.galleria.data.datasource.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.net.ssl.HttpsURLConnection

sealed class DriveApiException(message: String, val httpCode: Int = 0) : Exception(message) {
    class Unauthorized(message: String = "Authorization expired. Please reconnect Google Drive.") : DriveApiException(message, 401)
    class QuotaExceeded(message: String = "Google Drive storage is full.") : DriveApiException(message, 403)
    class SessionExpired(message: String = "Upload session expired.") : DriveApiException(message, 404)
    class RateLimited(message: String = "Google Drive rate limit reached. Retrying shortly.") : DriveApiException(message, 429)
    class Network(message: String, cause: Throwable? = null) : DriveApiException(message, 0) {
        init {
            cause?.let { initCause(it) }
        }
    }
    class Server(httpCode: Int, message: String) : DriveApiException(message, httpCode)
}

data class DriveUploadResult(
    val fileId: String,
    val name: String,
    val mimeType: String,
)

data class DriveChunkResult(
    val completed: DriveUploadResult? = null,
    val uploadedBytes: Long = 0L,
)

/**
 * Lightweight HTTPS-only Google Drive API v3 client using standard Android TLS validation.
 * Supports folder lookup/creation, resumable chunked uploads, streaming downloads, and deletion.
 * Never disables SSL checks, never uses HTTP, and never logs OAuth tokens.
 */
class GoogleDriveApiClient {

    suspend fun findOrCreateFolder(
        accessToken: String,
        name: String,
        parentId: String? = null,
    ): String = withContext(Dispatchers.IO) {
        val existing = findFolder(accessToken, name, parentId)
        if (existing != null) return@withContext existing
        createFolder(accessToken, name, parentId)
    }

    private fun findFolder(accessToken: String, name: String, parentId: String?): String? {
        val escapedName = name.replace("\\", "\\\\").replace("'", "\\'")
        val parentClause = if (parentId.isNullOrBlank()) "'root' in parents" else "'$parentId' in parents"
        val query = "name = '$escapedName' and mimeType = '$FOLDER_MIME_TYPE' and $parentClause and trashed = false"
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val endpoint = "$DRIVE_API_BASE/files?q=$encodedQuery&fields=files(id,name)&pageSize=1&spaces=drive"
        val conn = openHttps(endpoint, "GET", accessToken)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code, readErrorStream(conn))
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val files = json.optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        } finally {
            conn.disconnect()
        }
    }

    private fun createFolder(accessToken: String, name: String, parentId: String?): String {
        val body = JSONObject().apply {
            put("name", name)
            put("mimeType", FOLDER_MIME_TYPE)
            if (!parentId.isNullOrBlank()) {
                put("parents", org.json.JSONArray().put(parentId))
            }
        }
        val conn = openHttps("$DRIVE_API_BASE/files?fields=id,name", "POST", accessToken).apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code, readErrorStream(conn))
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return json.getString("id")
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Initiates a Google Drive resumable upload session and returns the HTTPS session URI.
     */
    suspend fun initiateResumableUpload(
        accessToken: String,
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        parentFolderId: String,
    ): String = withContext(Dispatchers.IO) {
        val metadata = JSONObject().apply {
            put("name", fileName)
            put("parents", org.json.JSONArray().put(parentFolderId))
        }
        val endpoint = "$DRIVE_UPLOAD_BASE/files?uploadType=resumable&fields=id,name,mimeType"
        val conn = openHttps(endpoint, "POST", accessToken).apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Upload-Content-Type", mimeType)
            if (totalBytes > 0L) {
                setRequestProperty("X-Upload-Content-Length", totalBytes.toString())
            }
        }
        try {
            conn.outputStream.use { it.write(metadata.toString().toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code, readErrorStream(conn))
            }
            val location = conn.getHeaderField("Location")
                ?: throw DriveApiException.Server(code, "Google Drive did not return a resumable upload URL.")
            require(location.startsWith("https://")) { "Refusing non-HTTPS upload session URI." }
            location
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Queries a previously initiated resumable session to determine how many bytes
     * Google Drive has already received.
     */
    suspend fun queryUploadedBytes(
        sessionUri: String,
        totalBytes: Long,
    ): Long = withContext(Dispatchers.IO) {
        require(sessionUri.startsWith("https://")) { "Refusing non-HTTPS upload session URI." }
        val conn = (URL(sessionUri).openConnection() as HttpsURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setFixedLengthStreamingMode(0L)
            setRequestProperty("Content-Range", "bytes */$totalBytes")
        }
        try {
            val code = conn.responseCode
            when (code) {
                308 -> parseRangeEnd(conn.getHeaderField("Range"))
                200, 201 -> totalBytes
                404, 410 -> throw DriveApiException.SessionExpired()
                401 -> throw DriveApiException.Unauthorized()
                429 -> throw DriveApiException.RateLimited()
                else -> throw mapHttpError(code, readErrorStream(conn))
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Uploads a single chunk from [inputStream] starting at [startOffset] up to [chunkSize] bytes.
     * Chunk size should be a multiple of 256 KB unless it is the final chunk.
     */
    suspend fun uploadChunk(
        sessionUri: String,
        buffer: ByteArray,
        bytesRead: Int,
        startOffset: Long,
        totalBytes: Long,
    ): DriveChunkResult = withContext(Dispatchers.IO) {
        require(sessionUri.startsWith("https://")) { "Refusing non-HTTPS upload session URI." }
        val endOffset = startOffset + bytesRead - 1
        val conn = (URL(sessionUri).openConnection() as HttpsURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = UPLOAD_READ_TIMEOUT_MS
            doOutput = true
            setFixedLengthStreamingMode(bytesRead.toLong())
            setRequestProperty("Content-Length", bytesRead.toString())
            setRequestProperty("Content-Range", "bytes $startOffset-$endOffset/$totalBytes")
        }
        try {
            conn.outputStream.use { out ->
                out.write(buffer, 0, bytesRead)
                out.flush()
            }
            val code = conn.responseCode
            when (code) {
                308 -> {
                    val confirmed = parseRangeEnd(conn.getHeaderField("Range"))
                    DriveChunkResult(completed = null, uploadedBytes = maxOf(confirmed, startOffset + bytesRead))
                }
                200, 201 -> {
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val result = DriveUploadResult(
                        fileId = json.getString("id"),
                        name = json.optString("name"),
                        mimeType = json.optString("mimeType"),
                    )
                    DriveChunkResult(completed = result, uploadedBytes = totalBytes)
                }
                404, 410 -> throw DriveApiException.SessionExpired()
                401 -> throw DriveApiException.Unauthorized()
                403 -> throw mapHttpError(code, readErrorStream(conn))
                429 -> throw DriveApiException.RateLimited()
                else -> throw mapHttpError(code, readErrorStream(conn))
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Streams a Drive file directly into [outputStream] over HTTPS with progress updates.
     */
    suspend fun downloadFile(
        accessToken: String,
        driveFileId: String,
        expectedBytes: Long,
        outputStream: OutputStream,
        isCancelled: () -> Boolean = { false },
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ) = withContext(Dispatchers.IO) {
        var endpoint = "$DRIVE_API_BASE/files/$driveFileId?alt=media"
        var sendAuthHeader = true
        var redirectCount = 0
        var conn: HttpsURLConnection? = null
        try {
            while (true) {
                if (isCancelled()) throw kotlinx.coroutines.CancellationException("Restore cancelled.")
                require(endpoint.startsWith("https://")) { "Refusing non-HTTPS download endpoint." }
                conn = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    if (sendAuthHeader) {
                        setRequestProperty("Authorization", "Bearer $accessToken")
                    }
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    conn = null
                    if (location.isNullOrBlank() || !location.startsWith("https://") || redirectCount >= 4) {
                        throw DriveApiException.Server(code, "Google Drive returned an invalid redirect.")
                    }
                    // Never leak Bearer token to external signed CDN hosts (e.g. googleusercontent.com).
                    sendAuthHeader = location.startsWith("https://www.googleapis.com/")
                    endpoint = location
                    redirectCount++
                    continue
                }
                if (code == 404 || code == 410) {
                    throw DriveApiException.SessionExpired("File not found on Google Drive (it may be in Trash or deleted).")
                }
                if (code !in 200..299) {
                    throw mapHttpError(code, readErrorStream(conn))
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: expectedBytes
                var downloaded = 0L
                val buffer = ByteArray(STREAM_BUFFER_BYTES)
                conn.inputStream.use { input: InputStream ->
                    while (true) {
                        if (isCancelled()) throw kotlinx.coroutines.CancellationException("Restore cancelled.")
                        val read = input.read(buffer)
                        if (read <= 0) break
                        outputStream.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                    outputStream.flush()
                }
                if (downloaded == 0L && expectedBytes > 0L) {
                    throw DriveApiException.Network("Downloaded file was empty. Please try restoring again.")
                }
                break
            }
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Moves a single file to Google Drive's Trash bin instead of permanently deleting it.
     * Uses X-HTTP-Method-Override: PATCH for full compatibility with Android HttpsURLConnection.
     */
    suspend fun trashFile(
        accessToken: String,
        driveFileId: String,
    ) = withContext(Dispatchers.IO) {
        val endpoint = "$DRIVE_API_BASE/files/$driveFileId"
        val body = JSONObject().put("trashed", true).toString().toByteArray(StandardCharsets.UTF_8)
        val conn = openHttps(endpoint, "POST", accessToken).apply {
            doOutput = true
            setRequestProperty("X-HTTP-Method-Override", "PATCH")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        try {
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            // Treat 404 as already removed.
            if (code !in 200..299 && code != 404) {
                throw mapHttpError(code, readErrorStream(conn))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openHttps(endpoint: String, method: String, accessToken: String): HttpsURLConnection {
        require(endpoint.startsWith("https://")) { "Refusing non-HTTPS endpoint." }
        return (URL(endpoint).openConnection() as HttpsURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
    }

    private fun parseRangeEnd(rangeHeader: String?): Long {
        if (rangeHeader.isNullOrBlank()) return 0L
        // Format: "bytes=0-1048575"
        val endPart = rangeHeader.substringAfter("-", missingDelimiterValue = "")
        val endInclusive = endPart.trim().toLongOrNull() ?: return 0L
        return endInclusive + 1L
    }

    private fun readErrorStream(conn: HttpsURLConnection): String =
        runCatching {
            conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.getOrDefault("")

    private fun mapHttpError(code: Int, body: String): DriveApiException {
        val detail = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val lower = (detail + " " + body).lowercase()
        return when {
            code == 401 -> DriveApiException.Unauthorized()
            code == 403 && ("storagequotaexceeded" in lower || "quota" in lower) ->
                DriveApiException.QuotaExceeded()
            code == 404 || code == 410 -> DriveApiException.SessionExpired(detail.ifBlank { "File or session not found on Google Drive." })
            code == 429 || (code == 403 && "ratelimit" in lower) -> DriveApiException.RateLimited()
            else -> DriveApiException.Server(code, detail.ifBlank { "Google Drive request failed (HTTP $code)." })
        }
    }

    companion object {
        const val ROOT_BACKUP_FOLDER_NAME = "Galleria Backup"
        const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        // Multiple of 256 KB as required by Google Drive resumable uploads.
        const val UPLOAD_CHUNK_BYTES = 1024 * 1024 // 1 MB
        private const val STREAM_BUFFER_BYTES = 64 * 1024
        private const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3"
        private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
        private const val UPLOAD_READ_TIMEOUT_MS = 120_000
    }
}
