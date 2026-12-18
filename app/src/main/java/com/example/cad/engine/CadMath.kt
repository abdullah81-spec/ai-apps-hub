package com.example.cad.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun length(): Float = sqrt(x * x + y * y)
}

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun lerp(target: Vec3, t: Float): Vec3 = Vec3(
        x + (target.x - x) * t,
        y + (target.y - y) * t,
        z + (target.z - z) * t
    )
}

enum class StandardView(val labelAr: String, val shortCode: String, val yaw: Float, val pitch: Float) {
    ISOMETRIC("أيزومتري", "ISO", 0.72f, 0.56f),
    FRONT("أمامي", "F", 0f, 0f),
    TOP("علوي", "T", 0f, (PI / 2.0 - 0.001).toFloat()),
    RIGHT("أيمن", "R", (-PI / 2.0).toFloat(), 0f),
    BACK("خلفي", "B", PI.toFloat(), 0f),
    LEFT("أيسر", "L", (PI / 2.0).toFloat(), 0f),
    BOTTOM("سفلي", "D", 0f, (-PI / 2.0 + 0.001).toFloat())
}

data class CameraState(
    val yaw: Float = StandardView.ISOMETRIC.yaw,
    val pitch: Float = StandardView.ISOMETRIC.pitch,
    val distance: Float = 175f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val isOrthographic: Boolean = false
)

data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val camZ: Float,
    val visible: Boolean
)

object CadCameraMath {

    /**
     * Transforms a world-space 3D point into camera-space coordinates
     * where +X is right, +Y is up, and +Z points toward the viewer.
     */
    fun worldToCamera(p: Vec3, cam: CameraState): Vec3 {
        val cosY = cos(cam.yaw)
        val sinY = sin(cam.yaw)
        val x1 = p.x * cosY + p.z * sinY
        val z1 = -p.x * sinY + p.z * cosY

        val cosP = cos(cam.pitch)
        val sinP = sin(cam.pitch)
        val y2 = p.y * cosP - z1 * sinP
        val z2 = p.y * sinP + z1 * cosP

        return Vec3(x1, y2, z2 - cam.distance)
    }

    /**
     * Rotates a direction vector (like a surface normal) into camera space without translation.
     */
    fun rotateDirectionToCamera(d: Vec3, cam: CameraState): Vec3 {
        val cosY = cos(cam.yaw)
        val sinY = sin(cam.yaw)
        val x1 = d.x * cosY + d.z * sinY
        val z1 = -d.x * sinY + d.z * cosY

        val cosP = cos(cam.pitch)
        val sinP = sin(cam.pitch)
        val y2 = d.y * cosP - z1 * sinP
        val z2 = d.y * sinP + z1 * cosP

        return Vec3(x1, y2, z2)
    }

    fun project(
        p: Vec3,
        cam: CameraState,
        viewportWidth: Float,
        viewportHeight: Float
    ): ProjectedPoint {
        val c = worldToCamera(p, cam)
        val minDim = minOf(viewportWidth, viewportHeight).coerceAtLeast(1f)
        val cx = viewportWidth * 0.5f + cam.panX
        val cy = viewportHeight * 0.5f + cam.panY

        if (cam.isOrthographic) {
            val scale = (minDim * 0.85f) / cam.distance.coerceAtLeast(20f)
            return ProjectedPoint(
                sx = cx + c.x * scale,
                sy = cy - c.y * scale,
                camZ = c.z,
                visible = true
            )
        } else {
            val depth = -c.z
            if (depth <= 1f) {
                return ProjectedPoint(cx, cy, c.z, visible = false)
            }
            val focal = minDim * 1.18f
            val scale = focal / depth
            return ProjectedPoint(
                sx = cx + c.x * scale,
                sy = cy - c.y * scale,
                camZ = c.z,
                visible = true
            )
        }
    }
}
