package com.example.viewer3d

import android.util.Base64
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/**
 * Lightweight pure-Kotlin glTF 2.0 (.gltf) & binary GLB (.glb) parser.
 * Extracts real mesh geometry (POSITION, indices) and PBR baseColorFactor
 * without heavy native JNI dependencies, keeping scrolling and APK size lean.
 */
object GlbParser {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942 // "BIN\0"
    private const val MAX_RENDERED_TRIANGLES = 2400

    fun isValidGlbOrGltfHeader(bytes: ByteArray): Boolean {
        if (bytes.size >= 12) {
            val buf = ByteBuffer.wrap(bytes, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
            if (buf.int == GLB_MAGIC && buf.int == 2) return true
        }
        return try {
            val prefix = bytes.decodeToString(0, min(bytes.size, 4096)).trimStart()
            prefix.startsWith("{") && prefix.contains("\"asset\"")
        } catch (_: Exception) {
            false
        }
    }

    fun parse(bytes: ByteArray, defaultColor: Color, name: String): Mesh3D? {
        return try {
            if (bytes.size >= 20) {
                val header = ByteBuffer.wrap(bytes, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
                val magic = header.int
                val version = header.int
                if (magic == GLB_MAGIC && version == 2) {
                    return parseGlb(bytes, defaultColor, name)
                }
            }
            parseGltfJson(bytes.decodeToString(), null, defaultColor, name)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGlb(bytes: ByteArray, defaultColor: Color, name: String): Mesh3D? {
        var offset = 12
        var jsonString: String? = null
        var binChunk: ByteArray? = null
        while (offset + 8 <= bytes.size) {
            val chunkHeader = ByteBuffer.wrap(bytes, offset, 8).order(ByteOrder.LITTLE_ENDIAN)
            val chunkLength = chunkHeader.int
            val chunkType = chunkHeader.int
            offset += 8
            if (chunkLength < 0 || offset + chunkLength > bytes.size) break
            when (chunkType) {
                CHUNK_JSON -> jsonString = bytes.copyOfRange(offset, offset + chunkLength).decodeToString()
                CHUNK_BIN -> binChunk = bytes.copyOfRange(offset, offset + chunkLength)
            }
            offset += chunkLength
        }
        val json = jsonString ?: return null
        return parseGltfJson(json, binChunk, defaultColor, name)
    }

    private fun parseGltfJson(
        jsonString: String,
        externalBin: ByteArray?,
        defaultColor: Color,
        name: String
    ): Mesh3D? {
        val root = JSONObject(jsonString)
        val buffers = decodeBuffers(root.optJSONArray("buffers"), externalBin)
        val bufferViews = root.optJSONArray("bufferViews") ?: return null
        val accessors = root.optJSONArray("accessors") ?: return null
        val materials = root.optJSONArray("materials")
        val meshes = root.optJSONArray("meshes") ?: return null

        val triangles = mutableListOf<Triangle3D>()
        var totalVertices = 0

        for (m in 0 until meshes.length()) {
            val meshObj = meshes.getJSONObject(m)
            val primitives = meshObj.optJSONArray("primitives") ?: continue
            for (p in 0 until primitives.length()) {
                if (triangles.size >= MAX_RENDERED_TRIANGLES) break
                val prim = primitives.getJSONObject(p)
                val attrs = prim.optJSONObject("attributes") ?: continue
                val posIdx = attrs.optInt("POSITION", -1)
                if (posIdx < 0) continue

                val positions = readVec3Accessor(posIdx, accessors, bufferViews, buffers)
                if (positions.isEmpty()) continue
                totalVertices += positions.size

                val matColor = readMaterialColor(prim.optInt("material", -1), materials, defaultColor)
                val indicesIdx = prim.optInt("indices", -1)
                val indices = if (indicesIdx >= 0) {
                    readIndicesAccessor(indicesIdx, accessors, bufferViews, buffers)
                } else {
                    IntArray(positions.size) { it }
                }

                val triCount = indices.size / 3
                val step = maxOf(1, triCount / (MAX_RENDERED_TRIANGLES - triangles.size).coerceAtLeast(1))
                var i = 0
                while (i + 2 < indices.size && triangles.size < MAX_RENDERED_TRIANGLES) {
                    val i0 = indices[i]
                    val i1 = indices[i + 1]
                    val i2 = indices[i + 2]
                    if (i0 in positions.indices && i1 in positions.indices && i2 in positions.indices) {
                        val v0 = positions[i0]
                        val v1 = positions[i1]
                        val v2 = positions[i2]
                        val normal = (v1 - v0).cross(v2 - v0).normalized()
                        triangles.add(Triangle3D(v0, v1, v2, normal, matColor, shininess = 0.35f))
                    }
                    i += 3 * step
                }
            }
        }
        if (triangles.isEmpty()) return null
        return normalizeMesh(name, triangles, isFromGlb = true, vertexCount = totalVertices)
    }

    private fun decodeBuffers(buffersJson: JSONArray?, binChunk: ByteArray?): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        if (buffersJson == null) {
            if (binChunk != null) result.add(binChunk)
            return result
        }
        for (i in 0 until buffersJson.length()) {
            val bufObj = buffersJson.getJSONObject(i)
            val uri = bufObj.optString("uri", "")
            when {
                uri.isEmpty() && binChunk != null -> result.add(binChunk)
                uri.startsWith("data:") && uri.contains(",") -> {
                    val b64 = uri.substringAfter(",")
                    result.add(Base64.decode(b64, Base64.DEFAULT))
                }
                else -> result.add(ByteArray(0))
            }
        }
        return result
    }

    private fun readMaterialColor(
        materialIdx: Int,
        materials: JSONArray?,
        fallback: Color
    ): Color {
        if (materialIdx < 0 || materials == null || materialIdx >= materials.length()) return fallback
        val mat = materials.getJSONObject(materialIdx)
        val pbr = mat.optJSONObject("pbrMetallicRoughness") ?: return fallback
        val factor = pbr.optJSONArray("baseColorFactor") ?: return fallback
        if (factor.length() < 3) return fallback
        return Color(
            red = factor.optDouble(0, 1.0).toFloat().coerceIn(0f, 1f),
            green = factor.optDouble(1, 1.0).toFloat().coerceIn(0f, 1f),
            blue = factor.optDouble(2, 1.0).toFloat().coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    private fun readVec3Accessor(
        accessorIdx: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        buffers: List<ByteArray>
    ): List<Vec3> {
        if (accessorIdx !in 0 until accessors.length()) return emptyList()
        val acc = accessors.getJSONObject(accessorIdx)
        if (acc.optInt("componentType") != 5126) return emptyList() // FLOAT
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return emptyList()
        val bv = bufferViews.getJSONObject(bvIdx)
        val bufferIdx = bv.optInt("buffer", 0)
        if (bufferIdx !in buffers.indices) return emptyList()
        val bytes = buffers[bufferIdx]
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val stride = bv.optInt("byteStride", 12).let { if (it <= 0) 12 else it }
        val count = acc.optInt("count", 0)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val out = ArrayList<Vec3>(count.coerceAtMost(8000))
        for (i in 0 until count) {
            val pos = baseOffset + i * stride
            if (pos + 12 > bytes.size) break
            out.add(Vec3(bb.getFloat(pos), bb.getFloat(pos + 4), bb.getFloat(pos + 8)))
        }
        return out
    }

    private fun readIndicesAccessor(
        accessorIdx: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        buffers: List<ByteArray>
    ): IntArray {
        if (accessorIdx !in 0 until accessors.length()) return IntArray(0)
        val acc = accessors.getJSONObject(accessorIdx)
        val componentType = acc.optInt("componentType")
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return IntArray(0)
        val bv = bufferViews.getJSONObject(bvIdx)
        val bufferIdx = bv.optInt("buffer", 0)
        if (bufferIdx !in buffers.indices) return IntArray(0)
        val bytes = buffers[bufferIdx]
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val count = acc.optInt("count", 0)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count)
        for (i in 0 until count) {
            out[i] = when (componentType) {
                5121 -> if (baseOffset + i < bytes.size) bytes[baseOffset + i].toInt() and 0xFF else 0
                5123 -> if (baseOffset + i * 2 + 2 <= bytes.size) bb.getShort(baseOffset + i * 2).toInt() and 0xFFFF else 0
                5125 -> if (baseOffset + i * 4 + 4 <= bytes.size) bb.getInt(baseOffset + i * 4) else 0
                else -> 0
            }
        }
        return out
    }
}
