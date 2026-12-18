package com.example.viewer3d

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object FallbackGeometry {
    val presetLabels = listOf(
        "mango" to "Mango",
        "tomato" to "Tomato / Fruit",
        "avocado" to "Avocado",
        "apple" to "Apple",
        "bottle" to "Milk Bottle",
        "can" to "Drink Can",
        "cup" to "Coffee Cup",
        "pouch" to "Snack Pouch",
        "box" to "Carton Box",
        "jar" to "Glass Jar",
        "loaf" to "Bread Loaf",
        "egg_tray" to "Egg Tray",
        "pump" to "Pump Bottle",
        "basket" to "Delivery Basket"
    )

    fun build(type: String, primaryHex: String, secondaryHex: String): Mesh3D {
        val primary = parseHexColor(primaryHex, Color(0xFF0C831F))
        val secondary = parseHexColor(secondaryHex, Color(0xFFF8CB46))
        val tris = mutableListOf<Triangle3D>()

        when (type.lowercase()) {
            "mango" -> {
                addEllipsoid(tris, Vec3(0f, -0.05f, 0f), 0.56f, 0.72f, 0.48f, primary, 14, 10, taper = 0.22f, shininess = 0.45f)
                addCylinder(tris, Vec3(0.05f, 0.65f, 0f), 0.045f, 0.03f, 0.24f, Color(0xFF5D4037), 8, shininess = 0.1f)
                addBox(tris, Vec3(0.24f, 0.64f, 0.02f), 0.34f, 0.04f, 0.16f, secondary, shininess = 0.2f)
            }
            "tomato" -> {
                addEllipsoid(tris, Vec3(0f, -0.08f, 0f), 0.66f, 0.54f, 0.66f, primary, 14, 10, shininess = 0.55f)
                addCylinder(tris, Vec3(0f, 0.47f, 0f), 0.06f, 0.04f, 0.22f, secondary, 8, shininess = 0.15f)
                for (i in 0 until 5) {
                    val a = i * (2f * PI.toFloat() / 5f)
                    addBox(tris, Vec3(cos(a) * 0.2f, 0.42f, sin(a) * 0.2f), 0.24f, 0.04f, 0.1f, secondary, shininess = 0.2f)
                }
            }
            "apple" -> {
                addEllipsoid(tris, Vec3(0f, -0.05f, 0f), 0.60f, 0.56f, 0.60f, primary, 14, 10, taper = -0.14f, shininess = 0.6f)
                addCylinder(tris, Vec3(0f, 0.53f, 0f), 0.04f, 0.03f, 0.26f, Color(0xFF6D4C41), 8)
                addBox(tris, Vec3(0.2f, 0.56f, 0f), 0.28f, 0.03f, 0.14f, secondary)
            }
            "avocado" -> {
                addEllipsoid(tris, Vec3(0f, -0.05f, 0f), 0.50f, 0.72f, 0.44f, Color(0xFF2D5016), 14, 10, taper = 0.28f, shininess = 0.3f)
                addEllipsoid(tris, Vec3(0f, -0.05f, 0.08f), 0.40f, 0.58f, 0.34f, primary, 12, 8, taper = 0.25f, shininess = 0.35f)
                addEllipsoid(tris, Vec3(0f, -0.18f, 0.26f), 0.22f, 0.24f, 0.22f, secondary, 10, 8, shininess = 0.55f)
            }
            "bottle" -> {
                addCylinder(tris, Vec3(0f, -0.22f, 0f), 0.40f, 0.40f, 0.92f, primary, 14, shininess = 0.55f)
                addCylinder(tris, Vec3(0f, 0.38f, 0f), 0.40f, 0.20f, 0.28f, primary, 14, shininess = 0.55f)
                addCylinder(tris, Vec3(0f, 0.62f, 0f), 0.20f, 0.20f, 0.22f, primary, 14, shininess = 0.55f)
                addCylinder(tris, Vec3(0f, 0.78f, 0f), 0.23f, 0.23f, 0.14f, secondary, 14, shininess = 0.45f)
                addCylinder(tris, Vec3(0f, -0.18f, 0f), 0.415f, 0.415f, 0.36f, secondary, 14, shininess = 0.25f)
            }
            "can" -> {
                addCylinder(tris, Vec3(0f, 0f, 0f), 0.40f, 0.40f, 1.12f, primary, 16, shininess = 0.7f)
                addCylinder(tris, Vec3(0f, 0.59f, 0f), 0.38f, 0.34f, 0.08f, Color(0xFFD5DBE3), 16, shininess = 0.85f)
                addCylinder(tris, Vec3(0f, -0.59f, 0f), 0.34f, 0.38f, 0.08f, Color(0xFFD5DBE3), 16, shininess = 0.85f)
                addCylinder(tris, Vec3(0f, 0.08f, 0f), 0.412f, 0.412f, 0.26f, secondary, 16, shininess = 0.5f)
            }
            "cup" -> {
                addCylinder(tris, Vec3(0f, -0.08f, 0f), 0.36f, 0.46f, 0.96f, primary, 14, shininess = 0.3f)
                addCylinder(tris, Vec3(0f, -0.04f, 0f), 0.415f, 0.445f, 0.34f, secondary, 14, shininess = 0.15f)
                addCylinder(tris, Vec3(0f, 0.45f, 0f), 0.49f, 0.46f, 0.12f, Color(0xFFFAFAFA), 14, shininess = 0.45f)
                addCylinder(tris, Vec3(0f, 0.53f, 0f), 0.38f, 0.36f, 0.06f, Color(0xFFECEFF1), 14, shininess = 0.45f)
            }
            "pouch" -> {
                addBox(tris, Vec3(0f, 0f, 0f), 0.96f, 1.18f, 0.30f, primary, shininess = 0.45f)
                addBox(tris, Vec3(0f, 0.64f, 0f), 1.00f, 0.14f, 0.08f, secondary, shininess = 0.35f)
                addBox(tris, Vec3(0f, -0.64f, 0f), 1.00f, 0.12f, 0.08f, secondary, shininess = 0.35f)
                addBox(tris, Vec3(0f, 0.05f, 0.16f), 0.68f, 0.44f, 0.05f, secondary, shininess = 0.25f)
            }
            "jar" -> {
                addCylinder(tris, Vec3(0f, -0.10f, 0f), 0.48f, 0.48f, 0.88f, primary, 14, shininess = 0.65f)
                addCylinder(tris, Vec3(0f, 0.39f, 0f), 0.46f, 0.38f, 0.14f, primary, 14, shininess = 0.65f)
                addCylinder(tris, Vec3(0f, 0.54f, 0f), 0.42f, 0.42f, 0.20f, secondary, 14, shininess = 0.45f)
                addCylinder(tris, Vec3(0f, -0.10f, 0f), 0.495f, 0.495f, 0.38f, Color(0xFFFFFDF7), 14, shininess = 0.15f)
            }
            "loaf" -> {
                addBox(tris, Vec3(0f, -0.12f, 0f), 1.18f, 0.58f, 0.68f, primary, shininess = 0.12f)
                addEllipsoid(tris, Vec3(0f, 0.20f, 0f), 0.60f, 0.24f, 0.36f, secondary, 12, 8, shininess = 0.18f)
            }
            "egg_tray" -> {
                addBox(tris, Vec3(0f, -0.18f, 0f), 1.24f, 0.24f, 0.86f, secondary, shininess = 0.1f)
                val xs = floatArrayOf(-0.38f, 0f, 0.38f)
                val zs = floatArrayOf(-0.22f, 0.22f)
                for (x in xs) {
                    for (z in zs) {
                        addEllipsoid(tris, Vec3(x, 0.08f, z), 0.16f, 0.22f, 0.16f, primary, 10, 6, taper = 0.15f, shininess = 0.35f)
                    }
                }
            }
            "pump" -> {
                addCylinder(tris, Vec3(0f, -0.18f, 0f), 0.42f, 0.40f, 0.96f, primary, 14, shininess = 0.5f)
                addCylinder(tris, Vec3(0f, 0.38f, 0f), 0.16f, 0.14f, 0.22f, Color(0xFF263238), 10, shininess = 0.4f)
                addCylinder(tris, Vec3(0f, 0.58f, 0f), 0.07f, 0.07f, 0.26f, Color(0xFF263238), 10, shininess = 0.4f)
                addBox(tris, Vec3(0.18f, 0.72f, 0f), 0.44f, 0.08f, 0.12f, Color(0xFF263238), shininess = 0.45f)
                addCylinder(tris, Vec3(0f, -0.16f, 0f), 0.43f, 0.425f, 0.40f, secondary, 14, shininess = 0.2f)
            }
            "basket" -> {
                addBox(tris, Vec3(0f, -0.22f, 0f), 1.16f, 0.58f, 0.78f, primary, shininess = 0.25f)
                addBox(tris, Vec3(0f, 0.10f, 0f), 1.28f, 0.12f, 0.88f, primary, shininess = 0.3f)
                addBox(tris, Vec3(-0.32f, 0.44f, 0f), 0.10f, 0.56f, 0.10f, secondary, shininess = 0.4f)
                addBox(tris, Vec3(0.32f, 0.44f, 0f), 0.10f, 0.56f, 0.10f, secondary, shininess = 0.4f)
                addBox(tris, Vec3(0f, 0.70f, 0f), 0.74f, 0.10f, 0.12f, secondary, shininess = 0.4f)
                addEllipsoid(tris, Vec3(-0.22f, 0.24f, 0.06f), 0.22f, 0.22f, 0.22f, Color(0xFFE53935), 10, 6, shininess = 0.5f)
                addEllipsoid(tris, Vec3(0.20f, 0.26f, -0.04f), 0.20f, 0.26f, 0.18f, Color(0xFFFFB300), 10, 6, shininess = 0.4f)
                addCylinder(tris, Vec3(0f, 0.28f, -0.18f), 0.16f, 0.14f, 0.38f, Color(0xFFFFFFFF), 10, shininess = 0.4f)
            }
            else -> { // carton "box"
                addBox(tris, Vec3(0f, 0f, 0f), 0.82f, 1.18f, 0.62f, primary, shininess = 0.25f)
                addBox(tris, Vec3(0f, 0.64f, 0f), 0.84f, 0.12f, 0.64f, secondary, shininess = 0.25f)
                addBox(tris, Vec3(0f, 0.04f, 0.32f), 0.62f, 0.46f, 0.04f, secondary, shininess = 0.2f)
            }
        }

        return normalizeMesh(type, tris, isFromGlb = false, vertexCount = tris.size * 3)
    }

    private fun addQuad(
        out: MutableList<Triangle3D>,
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        color: Color,
        shininess: Float
    ) {
        val n1 = (b - a).cross(c - a).normalized()
        val n2 = (c - a).cross(d - a).normalized()
        out.add(Triangle3D(a, b, c, n1, color, shininess))
        out.add(Triangle3D(a, c, d, n2, color, shininess))
    }

    private fun addBox(
        out: MutableList<Triangle3D>,
        center: Vec3, w: Float, h: Float, d: Float,
        color: Color, shininess: Float = 0.25f
    ) {
        val hx = w * 0.5f; val hy = h * 0.5f; val hz = d * 0.5f
        val p000 = Vec3(center.x - hx, center.y - hy, center.z - hz)
        val p100 = Vec3(center.x + hx, center.y - hy, center.z - hz)
        val p110 = Vec3(center.x + hx, center.y + hy, center.z - hz)
        val p010 = Vec3(center.x - hx, center.y + hy, center.z - hz)
        val p001 = Vec3(center.x - hx, center.y - hy, center.z + hz)
        val p101 = Vec3(center.x + hx, center.y - hy, center.z + hz)
        val p111 = Vec3(center.x + hx, center.y + hy, center.z + hz)
        val p011 = Vec3(center.x - hx, center.y + hy, center.z + hz)
        addQuad(out, p001, p101, p111, p011, color, shininess) // front
        addQuad(out, p100, p000, p010, p110, color, shininess) // back
        addQuad(out, p000, p001, p011, p010, color, shininess) // left
        addQuad(out, p101, p100, p110, p111, color, shininess) // right
        addQuad(out, p011, p111, p110, p010, color, shininess) // top
        addQuad(out, p000, p100, p101, p001, color, shininess) // bottom
    }

    private fun addCylinder(
        out: MutableList<Triangle3D>,
        center: Vec3, rBottom: Float, rTop: Float, height: Float,
        color: Color, segments: Int, shininess: Float = 0.35f
    ) {
        val hy = height * 0.5f
        val topCenter = Vec3(center.x, center.y + hy, center.z)
        val botCenter = Vec3(center.x, center.y - hy, center.z)
        for (i in 0 until segments) {
            val a0 = i * (2f * PI.toFloat() / segments)
            val a1 = (i + 1) * (2f * PI.toFloat() / segments)
            val b0 = Vec3(center.x + cos(a0) * rBottom, center.y - hy, center.z + sin(a0) * rBottom)
            val b1 = Vec3(center.x + cos(a1) * rBottom, center.y - hy, center.z + sin(a1) * rBottom)
            val t0 = Vec3(center.x + cos(a0) * rTop, center.y + hy, center.z + sin(a0) * rTop)
            val t1 = Vec3(center.x + cos(a1) * rTop, center.y + hy, center.z + sin(a1) * rTop)
            addQuad(out, b0, b1, t1, t0, color, shininess)
            out.add(Triangle3D(topCenter, t0, t1, Vec3(0f, 1f, 0f), color, shininess))
            out.add(Triangle3D(botCenter, b1, b0, Vec3(0f, -1f, 0f), color, shininess))
        }
    }

    private fun addEllipsoid(
        out: MutableList<Triangle3D>,
        center: Vec3, rx: Float, ry: Float, rz: Float,
        color: Color, slices: Int, stacks: Int,
        taper: Float = 0f, shininess: Float = 0.35f
    ) {
        for (j in 0 until stacks) {
            val v0 = (-0.5f + j.toFloat() / stacks) * PI.toFloat()
            val v1 = (-0.5f + (j + 1).toFloat() / stacks) * PI.toFloat()
            val y0 = sin(v0); val y1 = sin(v1)
            val scale0 = (1f + taper * y0).coerceAtLeast(0.45f)
            val scale1 = (1f + taper * y1).coerceAtLeast(0.45f)
            for (i in 0 until slices) {
                val u0 = i * (2f * PI.toFloat() / slices)
                val u1 = (i + 1) * (2f * PI.toFloat() / slices)
                val p00 = Vec3(center.x + cos(v0) * cos(u0) * rx * scale0, center.y + y0 * ry, center.z + cos(v0) * sin(u0) * rz * scale0)
                val p10 = Vec3(center.x + cos(v0) * cos(u1) * rx * scale0, center.y + y0 * ry, center.z + cos(v0) * sin(u1) * rz * scale0)
                val p11 = Vec3(center.x + cos(v1) * cos(u1) * rx * scale1, center.y + y1 * ry, center.z + cos(v1) * sin(u1) * rz * scale1)
                val p01 = Vec3(center.x + cos(v1) * cos(u0) * rx * scale1, center.y + y1 * ry, center.z + cos(v1) * sin(u0) * rz * scale1)
                addQuad(out, p00, p10, p11, p01, color, shininess)
            }
        }
    }
}
