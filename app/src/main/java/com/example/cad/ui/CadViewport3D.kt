package com.example.cad.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.cad.engine.BoundingBox3D
import com.example.cad.engine.CadCameraMath
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadMesh
import com.example.cad.engine.CameraState
import com.example.cad.engine.DisplayStyle
import com.example.cad.engine.MeasurePointPair
import com.example.cad.engine.MeshEdge
import com.example.cad.engine.SectionAxis
import com.example.cad.engine.SurfaceAnalysisMode
import com.example.cad.engine.Vec3
import com.example.ui.theme.AxisBlue
import com.example.ui.theme.AxisGreen
import com.example.ui.theme.AxisRed
import com.example.ui.theme.CadAmberSecondary
import com.example.ui.theme.CadCyanPrimary
import com.example.ui.theme.CadEmeraldTertiary
import com.example.ui.theme.ViewportClassicBottom
import com.example.ui.theme.ViewportClassicMid
import com.example.ui.theme.ViewportClassicTop
import com.example.ui.theme.ViewportDarkBottom
import com.example.ui.theme.ViewportDarkMid
import com.example.ui.theme.ViewportDarkTop
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private data class RenderTri(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val depth: Float,
    val color: Color
)

@Composable
fun CadViewport3D(
    mesh: CadMesh,
    material: CadMaterial,
    camera: CameraState,
    displayStyle: DisplayStyle,
    analysisMode: SurfaceAnalysisMode,
    selectedFeatureId: String?,
    showGrid: Boolean,
    showPlanes: Boolean,
    showMeasureOverlay: Boolean,
    showCenterOfMass: Boolean,
    isMeasureToolActive: Boolean,
    measurePoints: MeasurePointPair,
    extraExplodeEdges: List<MeshEdge>,
    isClassicLightViewport: Boolean,
    sectionAxis: SectionAxis,
    sectionPosition: Float,
    onOrbit: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    onZoomPan: (zoomFactor: Float, panX: Float, panY: Float) -> Unit,
    onPickMeasurePoint: (Vec3) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMesh by rememberUpdatedState(mesh)
    val currentCamera by rememberUpdatedState(camera)
    val currentMeasureActive by rememberUpdatedState(isMeasureToolActive)

    val bgBrush = remember(isClassicLightViewport) {
        if (isClassicLightViewport) {
            Brush.verticalGradient(listOf(ViewportClassicTop, ViewportClassicMid, ViewportClassicBottom))
        } else {
            Brush.verticalGradient(listOf(ViewportDarkTop, ViewportDarkMid, ViewportDarkBottom))
        }
    }

    val labelPaint = remember(isClassicLightViewport) {
        Paint().apply {
            isAntiAlias = true
            textSize = 28f
            typeface = Typeface.MONOSPACE
            color = if (isClassicLightViewport) Color(0xFF0F172A).toArgb() else Color(0xFFE2E8F0).toArgb()
        }
    }

    val dimTextPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color(0xFFFDE68A).toArgb()
        }
    }

    val dimBgPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = Color(0xCC0F172A).toArgb()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("cad_viewport_3d")
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size == 1) {
                            val change = pressed[0]
                            val delta = change.position - change.previousPosition
                            if (delta.x != 0f || delta.y != 0f) {
                                onOrbit(-delta.x * 0.0085f, delta.y * 0.0085f)
                                change.consume()
                            }
                        } else if (pressed.size >= 2) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoom != 1f || pan != Offset.Zero) {
                                onZoomPan(zoom, pan.x, pan.y)
                                pressed.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    if (!currentMeasureActive) return@detectTapGestures
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    var bestVertex: Vec3? = null
                    var bestDist = 70f
                    for (tri in currentMesh.triangles) {
                        for (v in arrayOf(tri.v0, tri.v1, tri.v2)) {
                            val p = CadCameraMath.project(v, currentCamera, w, h)
                            if (!p.visible) continue
                            val dx = p.sx - tapOffset.x
                            val dy = p.sy - tapOffset.y
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist < bestDist) {
                                bestDist = dist
                                bestVertex = v
                            }
                        }
                    }
                    bestVertex?.let(onPickMeasurePoint)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (showGrid) {
                drawReferenceGrid(camera, w, h, isClassicLightViewport)
            }

            if (showPlanes) {
                drawReferencePlanes(camera, w, h, isClassicLightViewport, labelPaint)
            }

            if (sectionAxis != SectionAxis.NONE) {
                drawSectionPlaneFrame(camera, w, h, sectionAxis, sectionPosition)
            }

            // Solid / Hidden-line / X-Ray rendering
            if (displayStyle != DisplayStyle.WIREFRAME) {
                if (displayStyle == DisplayStyle.HIDDEN_LINES) {
                    drawHiddenLineFill(mesh, camera, w, h, isClassicLightViewport)
                } else {
                    drawSolidTriangles(
                        mesh = mesh,
                        material = material,
                        camera = camera,
                        w = w,
                        h = h,
                        displayStyle = displayStyle,
                        analysisMode = analysisMode,
                        selectedFeatureId = selectedFeatureId
                    )
                }
            }

            // Feature edges
            if (displayStyle != DisplayStyle.SHADED) {
                drawFeatureEdges(
                    mesh = mesh,
                    camera = camera,
                    w = w,
                    h = h,
                    displayStyle = displayStyle,
                    selectedFeatureId = selectedFeatureId,
                    isClassicLightViewport = isClassicLightViewport
                )
            }

            // Assembly Explode Trail Lines
            if (extraExplodeEdges.isNotEmpty()) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                for (e in extraExplodeEdges) {
                    val pa = CadCameraMath.project(e.a, camera, w, h)
                    val pb = CadCameraMath.project(e.b, camera, w, h)
                    if (pa.visible && pb.visible) {
                        drawLine(
                            color = CadAmberSecondary.copy(alpha = 0.85f),
                            start = Offset(pa.sx, pa.sy),
                            end = Offset(pb.sx, pb.sy),
                            strokeWidth = 2.4f,
                            pathEffect = dashEffect
                        )
                    }
                }
            }

            // Bounding Box Dimensions Overlay
            if (showMeasureOverlay && mesh.triangles.isNotEmpty()) {
                drawBoundingDimensions(
                    box = mesh.massProperties.boundingBox,
                    camera = camera,
                    w = w,
                    h = h,
                    textPaint = dimTextPaint,
                    bgPaint = dimBgPaint
                )
            }

            // Point-to-Point Smart Measure Callout
            if (measurePoints.first != null) {
                drawPointToPointMeasure(
                    pair = measurePoints,
                    camera = camera,
                    w = w,
                    h = h,
                    textPaint = dimTextPaint,
                    bgPaint = dimBgPaint
                )
            }

            // SolidWorks Center of Mass (COM) Pink/Black Target Gizmo
            if (showCenterOfMass && mesh.triangles.isNotEmpty()) {
                drawCenterOfMassGizmo(
                    com = mesh.massProperties.centerOfMass,
                    camera = camera,
                    w = w,
                    h = h,
                    textPaint = dimTextPaint,
                    bgPaint = dimBgPaint
                )
            }

            // Live 3D Axis Triad Gizmo
            drawAxisTriadGizmo(camera, w, h, labelPaint)
        }
    }
}

private fun DrawScope.drawReferenceGrid(
    camera: CameraState,
    w: Float,
    h: Float,
    isClassicLight: Boolean
) {
    val gridExtent = 90
    val step = 15
    val minorColor = if (isClassicLight) Color(0x33334155) else Color(0x2664748B)
    val majorColor = if (isClassicLight) Color(0x55334155) else Color(0x4594A3B8)

    for (i in -gridExtent..gridExtent step step) {
        val isAxis = i == 0
        val isMajor = i % 45 == 0
        val a1 = CadCameraMath.project(Vec3(i.toFloat(), 0f, -gridExtent.toFloat()), camera, w, h)
        val b1 = CadCameraMath.project(Vec3(i.toFloat(), 0f, gridExtent.toFloat()), camera, w, h)
        if (a1.visible && b1.visible) {
            drawLine(
                color = when {
                    isAxis -> AxisBlue.copy(alpha = 0.7f)
                    isMajor -> majorColor
                    else -> minorColor
                },
                start = Offset(a1.sx, a1.sy),
                end = Offset(b1.sx, b1.sy),
                strokeWidth = if (isAxis) 2.2f else if (isMajor) 1.4f else 0.9f
            )
        }
        val a2 = CadCameraMath.project(Vec3(-gridExtent.toFloat(), 0f, i.toFloat()), camera, w, h)
        val b2 = CadCameraMath.project(Vec3(gridExtent.toFloat(), 0f, i.toFloat()), camera, w, h)
        if (a2.visible && b2.visible) {
            drawLine(
                color = when {
                    isAxis -> AxisRed.copy(alpha = 0.7f)
                    isMajor -> majorColor
                    else -> minorColor
                },
                start = Offset(a2.sx, a2.sy),
                end = Offset(b2.sx, b2.sy),
                strokeWidth = if (isAxis) 2.2f else if (isMajor) 1.4f else 0.9f
            )
        }
    }

    val y0 = CadCameraMath.project(Vec3(0f, 0f, 0f), camera, w, h)
    val y1 = CadCameraMath.project(Vec3(0f, 45f, 0f), camera, w, h)
    if (y0.visible && y1.visible) {
        drawLine(
            color = AxisGreen.copy(alpha = 0.75f),
            start = Offset(y0.sx, y0.sy),
            end = Offset(y1.sx, y1.sy),
            strokeWidth = 2.2f
        )
    }
}

private fun DrawScope.drawReferencePlanes(
    camera: CameraState,
    w: Float,
    h: Float,
    isClassicLight: Boolean,
    labelPaint: Paint
) {
    val s = 54f
    val alphaFill = if (isClassicLight) 0.08f else 0.09f
    val alphaStroke = 0.48f

    drawPlaneQuad(
        corners = listOf(Vec3(-s, 0f, 0f), Vec3(s, 0f, 0f), Vec3(s, s * 1.15f, 0f), Vec3(-s, s * 1.15f, 0f)),
        fill = CadCyanPrimary.copy(alpha = alphaFill),
        stroke = CadCyanPrimary.copy(alpha = alphaStroke),
        label = "Front",
        camera = camera,
        w = w,
        h = h,
        labelPaint = labelPaint
    )
    drawPlaneQuad(
        corners = listOf(Vec3(0f, 0f, -s), Vec3(0f, 0f, s), Vec3(0f, s * 1.15f, s), Vec3(0f, s * 1.15f, -s)),
        fill = AxisGreen.copy(alpha = alphaFill * 0.85f),
        stroke = AxisGreen.copy(alpha = alphaStroke),
        label = "Right",
        camera = camera,
        w = w,
        h = h,
        labelPaint = labelPaint
    )
    drawPlaneQuad(
        corners = listOf(Vec3(-s, 0f, -s), Vec3(s, 0f, -s), Vec3(s, 0f, s), Vec3(-s, 0f, s)),
        fill = CadAmberSecondary.copy(alpha = alphaFill * 0.7f),
        stroke = CadAmberSecondary.copy(alpha = alphaStroke),
        label = "Top",
        camera = camera,
        w = w,
        h = h,
        labelPaint = labelPaint
    )
}

private fun DrawScope.drawSectionPlaneFrame(
    camera: CameraState,
    w: Float,
    h: Float,
    axis: SectionAxis,
    pos: Float
) {
    val s = 58f
    val corners = when (axis) {
        SectionAxis.X -> listOf(
            Vec3(pos, -15f, -s), Vec3(pos, -15f, s), Vec3(pos, 70f, s), Vec3(pos, 70f, -s)
        )
        SectionAxis.Y -> listOf(
            Vec3(-s, pos, -s), Vec3(s, pos, -s), Vec3(s, pos, s), Vec3(-s, pos, s)
        )
        SectionAxis.Z -> listOf(
            Vec3(-s, -15f, pos), Vec3(s, -15f, pos), Vec3(s, 70f, pos), Vec3(-s, 70f, pos)
        )
        SectionAxis.NONE -> return
    }
    drawPlaneQuad(
        corners = corners,
        fill = CadAmberSecondary.copy(alpha = 0.14f),
        stroke = CadAmberSecondary.copy(alpha = 0.85f),
        label = null,
        camera = camera,
        w = w,
        h = h,
        labelPaint = null
    )
}

private fun DrawScope.drawPlaneQuad(
    corners: List<Vec3>,
    fill: Color,
    stroke: Color,
    label: String?,
    camera: CameraState,
    w: Float,
    h: Float,
    labelPaint: Paint?
) {
    val proj = corners.map { CadCameraMath.project(it, camera, w, h) }
    if (proj.any { !it.visible }) return
    val path = Path().apply {
        moveTo(proj[0].sx, proj[0].sy)
        for (i in 1 until proj.size) lineTo(proj[i].sx, proj[i].sy)
        close()
    }
    drawPath(path = path, color = fill, style = Fill)
    drawPath(path = path, color = stroke, style = Stroke(width = 1.6f))
    if (label != null && labelPaint != null) {
        val oldCol = labelPaint.color
        labelPaint.color = stroke.copy(alpha = 0.9f).toArgb()
        drawContext.canvas.nativeCanvas.drawText(label, proj[2].sx - 30f, proj[2].sy + 24f, labelPaint)
        labelPaint.color = oldCol
    }
}

private fun DrawScope.drawHiddenLineFill(
    mesh: CadMesh,
    camera: CameraState,
    w: Float,
    h: Float,
    isClassicLight: Boolean
) {
    val maskColor = if (isClassicLight) Color(0xFFEAF1F8) else Color(0xFF131B26)
    val renderList = ArrayList<RenderTri>(mesh.triangles.size)
    for (tri in mesh.triangles) {
        val p0 = CadCameraMath.project(tri.v0, camera, w, h)
        val p1 = CadCameraMath.project(tri.v1, camera, w, h)
        val p2 = CadCameraMath.project(tri.v2, camera, w, h)
        if (!p0.visible || !p1.visible || !p2.visible) continue
        val cross2d = (p1.sx - p0.sx) * (p2.sy - p0.sy) - (p1.sy - p0.sy) * (p2.sx - p0.sx)
        if (!tri.isCutSurface && cross2d > 0f) continue
        val avgDepth = (p0.camZ + p1.camZ + p2.camZ) / 3f
        renderList.add(RenderTri(Offset(p0.sx, p0.sy), Offset(p1.sx, p1.sy), Offset(p2.sx, p2.sy), avgDepth, maskColor))
    }
    renderList.sortBy { it.depth }
    val path = Path()
    for (rt in renderList) {
        path.reset()
        path.moveTo(rt.p0.x, rt.p0.y)
        path.lineTo(rt.p1.x, rt.p1.y)
        path.lineTo(rt.p2.x, rt.p2.y)
        path.close()
        drawPath(path = path, color = rt.color, style = Fill)
        drawPath(path = path, color = rt.color, style = Stroke(width = 0.7f))
    }
}

private fun DrawScope.drawSolidTriangles(
    mesh: CadMesh,
    material: CadMaterial,
    camera: CameraState,
    w: Float,
    h: Float,
    displayStyle: DisplayStyle,
    analysisMode: SurfaceAnalysisMode,
    selectedFeatureId: String?
) {
    val keyLight = Vec3(0.45f, 0.72f, 0.53f).normalized()
    val fillLight = Vec3(-0.62f, 0.25f, 0.74f).normalized()
    val rimLight = Vec3(0.0f, -0.55f, 0.83f).normalized()
    val viewDir = Vec3(0f, 0f, 1f)
    val halfVec = (keyLight + viewDir).normalized()

    val isXray = displayStyle == DisplayStyle.XRAY
    val alpha = if (isXray) 0.36f else 1.0f

    val renderList = ArrayList<RenderTri>(mesh.triangles.size)

    for (tri in mesh.triangles) {
        val p0 = CadCameraMath.project(tri.v0, camera, w, h)
        val p1 = CadCameraMath.project(tri.v1, camera, w, h)
        val p2 = CadCameraMath.project(tri.v2, camera, w, h)
        if (!p0.visible || !p1.visible || !p2.visible) continue

        val cross2d = (p1.sx - p0.sx) * (p2.sy - p0.sy) - (p1.sy - p0.sy) * (p2.sx - p0.sx)
        if (!isXray && !tri.isCutSurface && cross2d > 0f) {
            continue
        }

        val camNormalRaw = CadCameraMath.rotateDirectionToCamera(tri.normal, camera).normalized()
        val camNormal = if (camNormalRaw.z < 0f) -camNormalRaw else camNormalRaw

        val keyDiff = max(0f, camNormal.dot(keyLight))
        val fillDiff = max(0f, camNormal.dot(fillLight))
        val rimDiff = max(0f, camNormal.dot(rimLight))
        val spec = max(0f, camNormal.dot(halfVec)).pow(material.shininess) * material.specularStrength

        val intensity = (0.28f + keyDiff * 0.56f + fillDiff * 0.22f + rimDiff * 0.12f).coerceIn(0.18f, 1.12f)

        val base = when {
            tri.featureId == selectedFeatureId -> blendColor(material.baseColor, CadCyanPrimary, 0.38f)
            analysisMode == SurfaceAnalysisMode.DRAFT_ANGLE -> {
                val pullDot = tri.normal.y
                when {
                    pullDot > 0.18f -> CadEmeraldTertiary // Positive draft
                    pullDot < -0.18f -> AxisRed           // Negative draft / undercut
                    else -> CadAmberSecondary             // Requires draft (vertical wall)
                }
            }
            analysisMode == SurfaceAnalysisMode.ZEBRA_STRIPES -> {
                val reflectAngle = camNormal.x * 4.5f + camNormal.y * 3.0f
                val band = sin(reflectAngle * PI.toFloat())
                if (band > 0f) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            }
            analysisMode == SurfaceAnalysisMode.CURVATURE -> {
                val curv = (abs(tri.normal.x) * 0.5f + abs(tri.normal.z) * 0.5f).coerceIn(0f, 1f)
                blendColor(Color(0xFF2563EB), Color(0xFF22C55E), curv)
            }
            tri.isCutSurface -> blendColor(material.baseColor, Color(0xFF1E293B), 0.45f)
            else -> material.baseColor
        }

        val r = if (analysisMode == SurfaceAnalysisMode.ZEBRA_STRIPES) base.red else (base.red * intensity + spec * 0.72f).coerceIn(0f, 1f)
        val g = if (analysisMode == SurfaceAnalysisMode.ZEBRA_STRIPES) base.green else (base.green * intensity + spec * 0.76f).coerceIn(0f, 1f)
        val b = if (analysisMode == SurfaceAnalysisMode.ZEBRA_STRIPES) base.blue else (base.blue * intensity + spec * 0.84f).coerceIn(0f, 1f)

        val avgDepth = (p0.camZ + p1.camZ + p2.camZ) / 3f + if (tri.isCutSurface) 0.18f else 0f
        renderList.add(
            RenderTri(
                p0 = Offset(p0.sx, p0.sy),
                p1 = Offset(p1.sx, p1.sy),
                p2 = Offset(p2.sx, p2.sy),
                depth = avgDepth,
                color = Color(r, g, b, alpha)
            )
        )
    }

    renderList.sortBy { it.depth }

    val path = Path()
    for (rt in renderList) {
        path.reset()
        path.moveTo(rt.p0.x, rt.p0.y)
        path.lineTo(rt.p1.x, rt.p1.y)
        path.lineTo(rt.p2.x, rt.p2.y)
        path.close()
        drawPath(path = path, color = rt.color, style = Fill)
        if (!isXray) {
            drawPath(path = path, color = rt.color, style = Stroke(width = 0.7f))
        }
    }
}

private fun DrawScope.drawFeatureEdges(
    mesh: CadMesh,
    camera: CameraState,
    w: Float,
    h: Float,
    displayStyle: DisplayStyle,
    selectedFeatureId: String?,
    isClassicLightViewport: Boolean
) {
    val defaultEdgeColor = when (displayStyle) {
        DisplayStyle.WIREFRAME -> if (isClassicLightViewport) Color(0xFF0369A1) else CadCyanPrimary
        DisplayStyle.HIDDEN_LINES -> if (isClassicLightViewport) Color(0xFF0F172A) else Color(0xFFE2E8F0)
        DisplayStyle.XRAY -> CadCyanPrimary.copy(alpha = 0.80f)
        else -> Color(0xD80F172A)
    }
    val strokeW = when (displayStyle) {
        DisplayStyle.WIREFRAME -> 2.1f
        DisplayStyle.HIDDEN_LINES -> 1.85f
        DisplayStyle.XRAY -> 1.6f
        else -> 1.75f
    }

    for (edge in mesh.edges) {
        val pa = CadCameraMath.project(edge.a, camera, w, h)
        val pb = CadCameraMath.project(edge.b, camera, w, h)
        if (!pa.visible || !pb.visible) continue
        val isSelected = edge.featureId == selectedFeatureId
        val edgeColor = when {
            isSelected -> CadAmberSecondary
            edge.isCutEdge && displayStyle != DisplayStyle.WIREFRAME -> Color(0xE638BDF8)
            else -> defaultEdgeColor
        }
        drawLine(
            color = edgeColor,
            start = Offset(pa.sx, pa.sy),
            end = Offset(pb.sx, pb.sy),
            strokeWidth = if (isSelected) strokeW + 1.1f else strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBoundingDimensions(
    box: BoundingBox3D,
    camera: CameraState,
    w: Float,
    h: Float,
    textPaint: Paint,
    bgPaint: Paint
) {
    val dimColor = CadAmberSecondary.copy(alpha = 0.9f)
    val pad = 4f
    drawDimensionLine(
        a = Vec3(box.minX, box.minY, box.maxZ + pad),
        b = Vec3(box.maxX, box.minY, box.maxZ + pad),
        label = String.format(Locale.US, "X: %.1f mm", box.sizeX),
        color = dimColor,
        camera = camera, w = w, h = h, textPaint = textPaint, bgPaint = bgPaint
    )
    drawDimensionLine(
        a = Vec3(box.maxX + pad, box.minY, box.maxZ + pad),
        b = Vec3(box.maxX + pad, box.maxY, box.maxZ + pad),
        label = String.format(Locale.US, "Y: %.1f mm", box.sizeY),
        color = dimColor,
        camera = camera, w = w, h = h, textPaint = textPaint, bgPaint = bgPaint
    )
    drawDimensionLine(
        a = Vec3(box.maxX + pad, box.minY, box.minZ),
        b = Vec3(box.maxX + pad, box.minY, box.maxZ),
        label = String.format(Locale.US, "Z: %.1f mm", box.sizeZ),
        color = dimColor,
        camera = camera, w = w, h = h, textPaint = textPaint, bgPaint = bgPaint
    )
}

private fun DrawScope.drawPointToPointMeasure(
    pair: MeasurePointPair,
    camera: CameraState,
    w: Float,
    h: Float,
    textPaint: Paint,
    bgPaint: Paint
) {
    val p1 = pair.first ?: return
    val proj1 = CadCameraMath.project(p1, camera, w, h)
    if (proj1.visible) {
        drawCircle(CadEmeraldTertiary, radius = 9f, center = Offset(proj1.sx, proj1.sy))
        drawCircle(Color.White, radius = 4f, center = Offset(proj1.sx, proj1.sy))
    }
    val p2 = pair.second ?: return
    val proj2 = CadCameraMath.project(p2, camera, w, h)
    if (proj1.visible && proj2.visible) {
        drawLine(
            color = CadEmeraldTertiary,
            start = Offset(proj1.sx, proj1.sy),
            end = Offset(proj2.sx, proj2.sy),
            strokeWidth = 3.5f
        )
        drawCircle(CadEmeraldTertiary, radius = 9f, center = Offset(proj2.sx, proj2.sy))
        drawCircle(Color.White, radius = 4f, center = Offset(proj2.sx, proj2.sy))

        val dist = (p2 - p1).length()
        val label = String.format(Locale.US, "L = %.2f mm", dist)
        val mx = (proj1.sx + proj2.sx) * 0.5f
        val my = (proj1.sy + proj2.sy) * 0.5f
        val tw = textPaint.measureText(label)
        val origColor = textPaint.color
        textPaint.color = CadEmeraldTertiary.toArgb()
        drawContext.canvas.nativeCanvas.apply {
            drawRoundRect(mx - tw * 0.5f - 12f, my - 30f, mx + tw * 0.5f + 12f, my + 8f, 10f, 10f, bgPaint)
            drawText(label, mx - tw * 0.5f, my - 4f, textPaint)
        }
        textPaint.color = origColor
    }
}

private fun DrawScope.drawCenterOfMassGizmo(
    com: Vec3,
    camera: CameraState,
    w: Float,
    h: Float,
    textPaint: Paint,
    bgPaint: Paint
) {
    val p = CadCameraMath.project(com, camera, w, h)
    if (!p.visible) return
    val c = Offset(p.sx, p.sy)
    val r = 13f
    drawCircle(Color(0xFFEC4899), radius = r, center = c)
    drawCircle(Color.Black, radius = r, center = c, style = Stroke(width = 2.4f))
    drawLine(Color.Black, Offset(c.x - r - 4f, c.y), Offset(c.x + r + 4f, c.y), 2.2f)
    drawLine(Color.Black, Offset(c.x, c.y - r - 4f), Offset(c.x, c.y + r + 4f), 2.2f)
    val label = "COM"
    val origColor = textPaint.color
    textPaint.color = Color(0xFFF472B6).toArgb()
    drawContext.canvas.nativeCanvas.apply {
        drawRoundRect(c.x + 16f, c.y - 24f, c.x + 76f, c.y + 4f, 8f, 8f, bgPaint)
        drawText(label, c.x + 22f, c.y - 4f, textPaint)
    }
    textPaint.color = origColor
}

private fun DrawScope.drawDimensionLine(
    a: Vec3,
    b: Vec3,
    label: String,
    color: Color,
    camera: CameraState,
    w: Float,
    h: Float,
    textPaint: Paint,
    bgPaint: Paint
) {
    val pa = CadCameraMath.project(a, camera, w, h)
    val pb = CadCameraMath.project(b, camera, w, h)
    if (!pa.visible || !pb.visible) return

    drawLine(color = color, start = Offset(pa.sx, pa.sy), end = Offset(pb.sx, pb.sy), strokeWidth = 2.4f)
    drawCircle(color = color, radius = 4.5f, center = Offset(pa.sx, pa.sy))
    drawCircle(color = color, radius = 4.5f, center = Offset(pb.sx, pb.sy))

    val mx = (pa.sx + pb.sx) * 0.5f
    val my = (pa.sy + pb.sy) * 0.5f
    val tw = textPaint.measureText(label)
    val padX = 10f
    val padY = 8f
    drawContext.canvas.nativeCanvas.apply {
        drawRoundRect(
            mx - tw * 0.5f - padX,
            my - 22f - padY,
            mx + tw * 0.5f + padX,
            my + padY,
            10f,
            10f,
            bgPaint
        )
        drawText(label, mx - tw * 0.5f, my - 2f, textPaint)
    }
}

private fun DrawScope.drawAxisTriadGizmo(
    camera: CameraState,
    w: Float,
    h: Float,
    labelPaint: Paint
) {
    val origin = Offset(62f, h - 68f)
    val axisLen = 36f

    val axes = listOf(
        Triple(Vec3(1f, 0f, 0f), AxisRed, "X"),
        Triple(Vec3(0f, 1f, 0f), AxisGreen, "Y"),
        Triple(Vec3(0f, 0f, 1f), AxisBlue, "Z")
    ).map { (dir, col, lbl) ->
        val rot = CadCameraMath.rotateDirectionToCamera(dir, camera)
        Triple(rot, col, lbl)
    }.sortedBy { it.first.z }

    drawCircle(color = Color(0x550F172A), radius = 44f, center = origin)
    drawCircle(color = Color(0x4438BDF8), radius = 44f, center = origin, style = Stroke(width = 1.4f))

    for ((rot, col, lbl) in axes) {
        val end = Offset(origin.x + rot.x * axisLen, origin.y - rot.y * axisLen)
        drawLine(color = col, start = origin, end = end, strokeWidth = 3.2f, cap = StrokeCap.Round)
        drawCircle(color = col, radius = 4f, center = end)
        val lblX = origin.x + rot.x * (axisLen + 13f) - 8f
        val lblY = origin.y - rot.y * (axisLen + 13f) + 9f
        val origColor = labelPaint.color
        labelPaint.color = col.toArgb()
        drawContext.canvas.nativeCanvas.drawText(lbl, lblX, lblY, labelPaint)
        labelPaint.color = origColor
    }
    drawCircle(color = Color.White, radius = 3.5f, center = origin)
}

private fun blendColor(a: Color, b: Color, t: Float): Color {
    val inv = 1f - t
    return Color(
        red = a.red * inv + b.red * t,
        green = a.green * inv + b.green * t,
        blue = a.blue * inv + b.blue * t,
        alpha = a.alpha
    )
}
