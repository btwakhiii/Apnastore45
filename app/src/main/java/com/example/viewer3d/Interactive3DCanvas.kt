package com.example.viewer3d

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val KeyLight = Vec3(0.45f, 0.72f, 0.65f).normalized()
private val FillLight = Vec3(-0.55f, 0.25f, 0.35f).normalized()
private val ViewDir = Vec3(0f, 0f, 1f)

/**
 * High-performance static shaded 3D thumbnail for Blinkit-dense LazyColumn grids.
 * No continuous animation loop runs in scrolling lists so FPS stays silky smooth.
 */
@Composable
fun Product3DThumbnail(
    fallbackType: String,
    primaryHex: String,
    secondaryHex: String,
    modifier: Modifier = Modifier,
    yawDegrees: Float = -24f,
    pitchDegrees: Float = 16f
) {
    val mesh = remember(fallbackType, primaryHex, secondaryHex) {
        Model3DLoader.getFallbackMesh(fallbackType, primaryHex, secondaryHex)
    }
    Canvas(modifier = modifier) {
        drawContactShadow(Offset(size.width * 0.5f, size.height * 0.80f), size.minDimension * 0.32f, size.minDimension * 0.09f)
        drawMesh3D(
            mesh = mesh,
            yawRad = Math.toRadians(yawDegrees.toDouble()).toFloat(),
            pitchRad = Math.toRadians(pitchDegrees.toDouble()).toFloat(),
            zoom = 1.0f,
            wireframe = false
        )
    }
}

/**
 * Full interactive 3D preview canvas with drag-to-orbit, pinch-to-zoom,
 * optional auto-turntable, wireframe mode, and shaded PBR-lite lighting.
 */
@Composable
fun Interactive3DViewer(
    mesh: Mesh3D,
    modifier: Modifier = Modifier,
    autoRotate: Boolean = true,
    wireframe: Boolean = false,
    externalZoomMultiplier: Float = 1f,
    resetKey: Int = 0
) {
    var userYaw by remember(resetKey) { mutableFloatStateOf(-26f) }
    var userPitch by remember(resetKey) { mutableFloatStateOf(16f) }
    var userZoom by remember(resetKey) { mutableFloatStateOf(1.05f) }

    val infiniteTransition = rememberInfiniteTransition(label = "turntable3d")
    val spinOffset by if (autoRotate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin3d"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Canvas(
        modifier = modifier.pointerInput(resetKey) {
            detectTransformGestures { _, pan, zoom, _ ->
                userYaw += pan.x * 0.55f
                userPitch = (userPitch + pan.y * 0.45f).coerceIn(-68f, 68f)
                userZoom = (userZoom * zoom).coerceIn(0.6f, 2.2f)
            }
        }
    ) {
        val totalYaw = Math.toRadians(((userYaw + if (autoRotate) spinOffset else 0f)).toDouble()).toFloat()
        val totalPitch = Math.toRadians(userPitch.toDouble()).toFloat()
        val finalZoom = (userZoom * externalZoomMultiplier).coerceIn(0.55f, 2.4f)
        drawContactShadow(
            Offset(size.width * 0.5f, size.height * 0.78f),
            size.minDimension * 0.30f * finalZoom.coerceAtMost(1.3f),
            size.minDimension * 0.08f
        )
        drawMesh3D(
            mesh = mesh,
            yawRad = totalYaw,
            pitchRad = totalPitch,
            zoom = finalZoom,
            wireframe = wireframe
        )
    }
}

private fun DrawScope.drawContactShadow(center: Offset, rx: Float, ry: Float) {
    drawOval(
        color = Color(0x1C142033),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = Color(0x12142033),
        topLeft = Offset(center.x - rx * 0.65f, center.y - ry * 0.65f),
        size = androidx.compose.ui.geometry.Size(rx * 1.3f, ry * 1.3f)
    )
}

private class ProjectedTri(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val depth: Float,
    val shadeColor: Color
)

private fun DrawScope.drawMesh3D(
    mesh: Mesh3D,
    yawRad: Float,
    pitchRad: Float,
    zoom: Float,
    wireframe: Boolean
) {
    if (mesh.triangles.isEmpty()) return
    val cosY = cos(yawRad); val sinY = sin(yawRad)
    val cosP = cos(pitchRad); val sinP = sin(pitchRad)
    val cx = size.width * 0.5f
    val cy = size.height * 0.47f
    val scale = size.minDimension * 0.46f * zoom
    val camDist = 3.6f

    fun transform(v: Vec3): Vec3 {
        val x1 = v.x * cosY + v.z * sinY
        val z1 = -v.x * sinY + v.z * cosY
        val y2 = v.y * cosP - z1 * sinP
        val z2 = v.y * sinP + z1 * cosP
        return Vec3(x1, y2, z2)
    }

    val projected = ArrayList<ProjectedTri>(mesh.triangles.size)
    for (tri in mesh.triangles) {
        val v0 = transform(tri.v0)
        val v1 = transform(tri.v1)
        val v2 = transform(tri.v2)
        val n = (v1 - v0).cross(v2 - v0).normalized()

        // Backface cull for solid shading
        if (!wireframe && n.z <= -0.02f) continue

        val d0 = camDist - v0.z
        val d1 = camDist - v1.z
        val d2 = camDist - v2.z
        if (d0 <= 0.1f || d1 <= 0.1f || d2 <= 0.1f) continue

        val p0x = cx + (v0.x / d0) * scale * camDist
        val p0y = cy - (v0.y / d0) * scale * camDist
        val p1x = cx + (v1.x / d1) * scale * camDist
        val p1y = cy - (v1.y / d1) * scale * camDist
        val p2x = cx + (v2.x / d2) * scale * camDist
        val p2y = cy - (v2.y / d2) * scale * camDist

        val diffuse = n.dot(KeyLight).coerceAtLeast(0f) * 0.65f +
            n.dot(FillLight).coerceAtLeast(0f) * 0.22f
        val rim = (1f - n.dot(ViewDir).coerceIn(0f, 1f)).pow(2.2f) * 0.18f
        val halfVec = (KeyLight + ViewDir).normalized()
        val spec = n.dot(halfVec).coerceAtLeast(0f).pow(18f) * tri.shininess * 0.55f
        val ambient = 0.36f
        val intensity = (ambient + diffuse).coerceIn(0.28f, 1.15f)
        val shaded = Color(
            red = (tri.color.red * intensity + spec + rim * 0.9f).coerceIn(0f, 1f),
            green = (tri.color.green * intensity + spec + rim * 0.95f).coerceIn(0f, 1f),
            blue = (tri.color.blue * intensity + spec + rim).coerceIn(0f, 1f),
            alpha = 1f
        )

        projected.add(
            ProjectedTri(
                x0 = p0x, y0 = p0y,
                x1 = p1x, y1 = p1y,
                x2 = p2x, y2 = p2y,
                depth = (v0.z + v1.z + v2.z) * 0.3333f,
                shadeColor = shaded
            )
        )
    }

    projected.sortBy { it.depth }
    val path = Path()
    for (pt in projected) {
        path.reset()
        path.moveTo(pt.x0, pt.y0)
        path.lineTo(pt.x1, pt.y1)
        path.lineTo(pt.x2, pt.y2)
        path.close()
        if (wireframe) {
            drawPath(path, color = Color(0xFF0C831F), style = Stroke(width = 1.4f))
        } else {
            drawPath(path, color = pt.shadeColor)
            // Micro stroke hides sub-pixel seam gaps on adjacent faces
            drawPath(path, color = pt.shadeColor, style = Stroke(width = 0.7f))
        }
    }
}
