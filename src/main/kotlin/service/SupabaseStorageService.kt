
package com.ZeRo.service

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

object SupabaseStorageService {

    private val supabaseUrl: String
        get() = System.getenv("SUPABASE_URL")
            ?: error("SUPABASE_URL is missing")

    private val secretKey: String
        get() = System.getenv("SUPABASE_SERVICE_ROLE_KEY")
            ?: error("SUPABASE_SERVICE_ROLE_KEY is missing")

    private val bucketName = "digital-model-photos"

    // Upload user model image to Supabase Storage
    fun uploadImage(
        userId: Int,
        fileName: String,
        bytes: ByteArray,
        contentType: String
    ): String {

        require(userId > 0) { "Invalid user ID" }
        require(bytes.isNotEmpty()) { "Image is empty" }
        require(bytes.size <= 10 * 1024 * 1024) {
            "Image exceeds the 10 MB limit"
        }

        require(
            contentType == "image/jpeg" ||
                    contentType == "image/png" ||
                    contentType == "image/webp"
        ) {
            "Unsupported image type"
        }

        val safeName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")

        val path = "$userId/${java.util.UUID.randomUUID()}-$safeName"
        val baseUrl = supabaseUrl.trimEnd('/')

        val connection = URI.create(
            "$baseUrl/storage/v1/object/$bucketName/$path"
        ).toURL().openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 30000

            connection.setRequestProperty("apikey", secretKey)
            connection.setRequestProperty(
                "Authorization", "Bearer $secretKey"
            )
            connection.setRequestProperty("Content-Type", contentType)
            connection.setRequestProperty("x-upsert", "false")

            connection.setFixedLengthStreamingMode(bytes.size)

            connection.outputStream.use { output ->
                output.write(bytes)
            }

            val status = connection.responseCode

            if (status !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()

                throw IllegalStateException(
                    "Supabase upload failed ($status): $errorBody"
                )
            }

            // Save storage path in PostgreSQL
            return path

        } finally {
            connection.disconnect()
        }
    }

    // Generate a signed URL for the private image
    fun createSignedUrl(path: String): String {

        require(path.isNotBlank()) { "Image path is empty" }

        val baseUrl = supabaseUrl.trimEnd('/')

        val encodedPath = path.split("/")
            .joinToString("/") { segment ->
                URLEncoder.encode(segment, "UTF-8")
                    .replace("+", "%20")
            }

        val connection = URI.create(
            "$baseUrl/storage/v1/object/sign/$bucketName/$encodedPath"
        ).toURL().openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 30000

            connection.setRequestProperty("apikey", secretKey)
            connection.setRequestProperty(
                "Authorization", "Bearer $secretKey"
            )
            connection.setRequestProperty(
                "Content-Type", "application/json"
            )

            connection.outputStream.use { output ->
                output.write("""{"expiresIn":3600}""".toByteArray())
            }

            val status = connection.responseCode

            if (status !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()

                throw IllegalStateException(
                    "Signed URL creation failed ($status): $errorBody"
                )
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val signedPath = Json.parseToJsonElement(response)
                .jsonObject["signedURL"]
                ?.jsonPrimitive
                ?.content
                ?: error("Signed URL missing from Supabase response")

            return if (signedPath.startsWith("http")) {
                signedPath
            } else {
                "$baseUrl/storage/v1/${signedPath.trimStart('/')}"
            }

        } finally {
            connection.disconnect()
        }
    }
}
