package com.example.downloadorganizer.security

import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed class VirusTotalResult {
    data class Clean(
        val harmless: Int,
        val undetected: Int,
        val total: Int,
        val sha256: String
    ) : VirusTotalResult()

    data class Flagged(
        val malicious: Int,
        val suspicious: Int,
        val total: Int,
        val sha256: String
    ) : VirusTotalResult()

    data class UploadedForScan(
        val analysisId: String,
        val sha256: String
    ) : VirusTotalResult()

    data class NotFound(
        val sha256: String,
        val fileTooLargeToUpload: Boolean
    ) : VirusTotalResult()

    data class Error(val message: String) : VirusTotalResult()
}

object VirusTotalClient {

    private const val BASE_URL = "https://www.virustotal.com/api/v3"
    private const val MAX_DIRECT_UPLOAD_BYTES = 32L * 1024L * 1024L // 32 MB VT direct upload limit

    /**
     * Checks a file against VirusTotal by SHA-256 hash first.
     * If not found and [uploadIfMissing] is true (and file <= 32 MB), uploads it for scanning.
     */
    fun scanFile(
        file: File,
        apiKey: String,
        uploadIfMissing: Boolean = true
    ): VirusTotalResult {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return VirusTotalResult.Error("Please add your VirusTotal API key first.")
        }
        if (!file.exists() || !file.isFile) {
            return VirusTotalResult.Error("File not found.")
        }

        return try {
            val sha256 = computeSha256(file)
            when (val lookup = lookupHash(sha256, trimmedKey)) {
                is VirusTotalResult.NotFound -> {
                    if (uploadIfMissing && file.length() <= MAX_DIRECT_UPLOAD_BYTES) {
                        uploadFile(file, sha256, trimmedKey)
                    } else {
                        VirusTotalResult.NotFound(
                            sha256 = sha256,
                            fileTooLargeToUpload = file.length() > MAX_DIRECT_UPLOAD_BYTES
                        )
                    }
                }
                else -> lookup
            }
        } catch (e: Exception) {
            VirusTotalResult.Error(e.message ?: "VirusTotal request failed.")
        }
    }

    private fun lookupHash(sha256: String, apiKey: String): VirusTotalResult {
        val url = URL("$BASE_URL/files/$sha256")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("x-apikey", apiKey)
            connectTimeout = 15_000
            readTimeout = 20_000
        }

        return try {
            val code = conn.responseCode
            when (code) {
                200 -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    parseReport(body, sha256)
                }
                404 -> VirusTotalResult.NotFound(sha256, fileTooLargeToUpload = false)
                401 -> VirusTotalResult.Error("Invalid VirusTotal API key.")
                429 -> VirusTotalResult.Error("VirusTotal rate limit reached. Try again later.")
                else -> VirusTotalResult.Error("VirusTotal returned HTTP $code.")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadFile(file: File, sha256: String, apiKey: String): VirusTotalResult {
        val boundary = "----DownloadOrganizerBoundary${System.currentTimeMillis()}"
        val url = URL("$BASE_URL/files")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("x-apikey", apiKey)
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            connectTimeout = 20_000
            readTimeout = 60_000
        }

        return try {
            DataOutputStream(BufferedOutputStream(conn.outputStream)).use { out ->
                out.writeBytes("--$boundary\r\n")
                out.writeBytes(
                    "Content-Disposition: form-data; name=\"file\"; filename=\"${file.name}\"\r\n"
                )
                out.writeBytes("Content-Type: application/zip\r\n\r\n")

                FileInputStream(file).use { input ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                    }
                }

                out.writeBytes("\r\n--$boundary--\r\n")
                out.flush()
            }

            val code = conn.responseCode
            if (code in 200..202) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val analysisId = JSONObject(body)
                    .optJSONObject("data")
                    ?.optString("id")
                    .orEmpty()
                VirusTotalResult.UploadedForScan(analysisId = analysisId, sha256 = sha256)
            } else if (code == 401) {
                VirusTotalResult.Error("Invalid VirusTotal API key.")
            } else if (code == 429) {
                VirusTotalResult.Error("VirusTotal rate limit reached. Try again later.")
            } else {
                VirusTotalResult.Error("Upload failed with HTTP $code.")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseReport(jsonBody: String, sha256: String): VirusTotalResult {
        val stats = JSONObject(jsonBody)
            .optJSONObject("data")
            ?.optJSONObject("attributes")
            ?.optJSONObject("last_analysis_stats")
            ?: return VirusTotalResult.Error("Unexpected VirusTotal response format.")

        val malicious = stats.optInt("malicious", 0)
        val suspicious = stats.optInt("suspicious", 0)
        val harmless = stats.optInt("harmless", 0)
        val undetected = stats.optInt("undetected", 0)
        val total = malicious + suspicious + harmless + undetected

        return if (malicious > 0 || suspicious > 0) {
            VirusTotalResult.Flagged(
                malicious = malicious,
                suspicious = suspicious,
                total = total,
                sha256 = sha256
            )
        } else {
            VirusTotalResult.Clean(
                harmless = harmless,
                undetected = undetected,
                total = total,
                sha256 = sha256
            )
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
