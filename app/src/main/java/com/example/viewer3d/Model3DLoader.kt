package com.example.viewer3d

import android.content.Context
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object Model3DLoader {
    private const val MAX_MODEL_BYTES = 12 * 1024 * 1024 // 12 MB safety cap
    private val glbMemoryCache = LruCache<String, Mesh3D>(24)
    private val fallbackMemoryCache = LruCache<String, Mesh3D>(64)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun getFallbackMesh(type: String, primaryHex: String, secondaryHex: String): Mesh3D {
        val key = "$type|$primaryHex|$secondaryHex"
        fallbackMemoryCache.get(key)?.let { return it }
        val built = FallbackGeometry.build(type, primaryHex, secondaryHex)
        fallbackMemoryCache.put(key, built)
        return built
    }

    fun isAllowedRemoteModelUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = Uri.parse(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadLazyModel(
        context: Context,
        modelUrl: String,
        localFileName: String,
        fallbackType: String,
        primaryHex: String,
        secondaryHex: String
    ): ModelLoadState = withContext(Dispatchers.IO) {
        val fallbackMesh = getFallbackMesh(fallbackType, primaryHex, secondaryHex)
        val defaultColor = parseHexColor(primaryHex)

        // 1. Check owner-picked local file in internal storage (models/)
        if (localFileName.isNotBlank()) {
            val safeName = File(localFileName).name
            val localFile = File(File(context.filesDir, "models"), safeName)
            if (localFile.exists() && localFile.length() in 20..MAX_MODEL_BYTES) {
                val cacheKey = "local:${localFile.absolutePath}:${localFile.lastModified()}"
                glbMemoryCache.get(cacheKey)?.let {
                    return@withContext ModelLoadState.ReadyGlb(it, safeName)
                }
                val parsed = GlbParser.parse(localFile.readBytes(), defaultColor, safeName)
                if (parsed != null) {
                    glbMemoryCache.put(cacheKey, parsed)
                    return@withContext ModelLoadState.ReadyGlb(parsed, safeName)
                }
            }
        }

        // 2. Check remote HTTPS .glb / .gltf URL with disk + memory caching
        val trimmedUrl = modelUrl.trim()
        if (trimmedUrl.isNotEmpty() && isAllowedRemoteModelUrl(trimmedUrl)) {
            val cacheKey = "url:$trimmedUrl|$primaryHex"
            glbMemoryCache.get(cacheKey)?.let {
                return@withContext ModelLoadState.ReadyGlb(it, Uri.parse(trimmedUrl).lastPathSegment ?: "model.glb")
            }

            val cacheDir = File(context.cacheDir, "glb_cache").apply { mkdirs() }
            val diskFile = File(cacheDir, sha256(trimmedUrl) + ".glb")
            val bytes: ByteArray? = if (diskFile.exists() && diskFile.length() in 20..MAX_MODEL_BYTES) {
                diskFile.readBytes()
            } else {
                downloadBytes(trimmedUrl)?.also { downloaded ->
                    if (GlbParser.isValidGlbOrGltfHeader(downloaded)) {
                        runCatching { diskFile.writeBytes(downloaded) }
                    }
                }
            }
            if (bytes != null) {
                val label = Uri.parse(trimmedUrl).lastPathSegment?.take(24) ?: "remote.glb"
                val parsed = GlbParser.parse(bytes, defaultColor, label)
                if (parsed != null) {
                    glbMemoryCache.put(cacheKey, parsed)
                    return@withContext ModelLoadState.ReadyGlb(parsed, label)
                }
                return@withContext ModelLoadState.Fallback(fallbackMesh, "Unsupported mesh format; showing 3D preview geometry")
            }
            return@withContext ModelLoadState.Fallback(fallbackMesh, "Unable to fetch .glb model; showing 3D fallback")
        }

        ModelLoadState.Fallback(fallbackMesh)
    }

    /**
     * Copies a user-picked .glb / .gltf file from Android SAF Uri into private app storage
     * and validates its header + parses mesh stats for the /admin editor.
     */
    suspend fun importLocalModel(
        context: Context,
        uri: Uri,
        displayName: String
    ): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected 3D file"))
            val bytes = stream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_MODEL_BYTES) {
                        return@withContext Result.failure(IllegalArgumentException("3D file exceeds 12 MB limit"))
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            if (!GlbParser.isValidGlbOrGltfHeader(bytes)) {
                return@withContext Result.failure(IllegalArgumentException("File is not a valid glTF 2.0 (.glb/.gltf) model"))
            }
            val parsed = GlbParser.parse(bytes, Color(0xFF0C831F), displayName)
                ?: return@withContext Result.failure(IllegalArgumentException("Could not read mesh triangles from 3D file"))
            val cleanBase = displayName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").take(64)
            val finalName = if (cleanBase.endsWith(".glb", true) || cleanBase.endsWith(".gltf", true)) {
                cleanBase
            } else {
                "$cleanBase.glb"
            }
            val dir = File(context.filesDir, "models").apply { mkdirs() }
            File(dir, finalName).writeBytes(bytes)
            glbMemoryCache.evictAll()
            Result.success(finalName to parsed.triangles.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun downloadBytes(url: String): ByteArray? {
        return try {
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                val len = body.contentLength()
                if (len > MAX_MODEL_BYTES) return null
                val bytes = body.bytes()
                if (bytes.size > MAX_MODEL_BYTES) null else bytes
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
