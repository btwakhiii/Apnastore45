package com.example.viewer3d

import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class Triangle3D(
    val v0: Vec3,
    val v1: Vec3,
    val v2: Vec3,
    val normal: Vec3,
    val color: Color,
    val shininess: Float = 0.25f
)

data class Mesh3D(
    val name: String,
    val triangles: List<Triangle3D>,
    val isFromGlb: Boolean = false,
    val vertexCount: Int = 0
)

sealed interface ModelLoadState {
    data object Idle : ModelLoadState
    data object Loading : ModelLoadState
    data class ReadyGlb(val mesh: Mesh3D, val sourceLabel: String) : ModelLoadState
    data class Fallback(val mesh: Mesh3D, val note: String? = null) : ModelLoadState
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF0C831F)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = when (clean.length) {
            3 -> {
                val r = clean[0]
                val g = clean[1]
                val b = clean[2]
                "FF$r$r$g$g$b$b".toLong(16)
            }
            6 -> "FF$clean".toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(value)
    } catch (_: Exception) {
        fallback
    }
}

fun normalizeMesh(
    name: String,
    triangles: List<Triangle3D>,
    isFromGlb: Boolean,
    vertexCount: Int
): Mesh3D {
    if (triangles.isEmpty()) return Mesh3D(name, emptyList(), isFromGlb, 0)
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY
    for (t in triangles) {
        val pts = arrayOf(t.v0, t.v1, t.v2)
        for (p in pts) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.z < minZ) minZ = p.z
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
            if (p.z > maxZ) maxZ = p.z
        }
    }
    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f
    val cz = (minZ + maxZ) * 0.5f
    val maxDim = maxOf(maxX - minX, maxY - minY, maxZ - minZ).coerceAtLeast(1e-4f)
    val scale = 1.6f / maxDim
    val centered = triangles.map { t ->
        Triangle3D(
            v0 = Vec3((t.v0.x - cx) * scale, (t.v0.y - cy) * scale, (t.v0.z - cz) * scale),
            v1 = Vec3((t.v1.x - cx) * scale, (t.v1.y - cy) * scale, (t.v1.z - cz) * scale),
            v2 = Vec3((t.v2.x - cx) * scale, (t.v2.y - cy) * scale, (t.v2.z - cz) * scale),
            normal = t.normal.normalized(),
            color = t.color,
            shininess = t.shininess
        )
    }
    return Mesh3D(name = name, triangles = centered, isFromGlb = isFromGlb, vertexCount = vertexCount)
}
