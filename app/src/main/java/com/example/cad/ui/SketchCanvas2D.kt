package com.example.cad.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadMeshBuilder
import com.example.cad.engine.CadPlane
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.Vec2
import com.example.ui.theme.AxisGreen
import com.example.ui.theme.AxisRed
import com.example.ui.theme.CadAmberSecondary
import com.example.ui.theme.CadBgDeep
import com.example.ui.theme.CadBorderSubtle
import com.example.ui.theme.CadCyanPrimary
import com.example.ui.theme.CadEmeraldTertiary
import com.example.ui.theme.CadSurfaceBase
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SketchWorkbench2D(
    initialPlane: CadPlane,
    onCancel: () -> Unit,
    onCommitFeature: (CadFeature) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPlane by remember { mutableStateOf(initialPlane) }
    var profileType by remember { mutableStateOf(SketchProfileType.RECTANGLE) }
    var widthMm by remember { mutableFloatStateOf(48f) }
    var heightMm by remember { mutableFloatStateOf(36f) }
    var depthMm by remember { mutableFloatStateOf(16f) }
    var innerDiamMm by remember { mutableFloatStateOf(0f) }
    var cornerFilletMm by remember { mutableFloatStateOf(0f) }
    var sides by remember { mutableIntStateOf(6) }
    var snapToGrid by remember { mutableStateOf(true) }
    var showConstructionLines by remember { mutableStateOf(true) }
    var showConstraints by remember { mutableStateOf(true) }
    var showSmartDimDialog by remember { mutableStateOf(false) }

    val customPts = remember {
        mutableStateListOf(
            Vec2(-24f, -18f),
            Vec2(24f, -18f),
            Vec2(24f, 6f),
            Vec2(4f, 22f),
            Vec2(-24f, 18f)
        )
    }

    val previewFeature = remember(profileType, widthMm, heightMm, sides, cornerFilletMm, customPts.toList()) {
        CadFeature(
            id = "sketch_preview",
            name = "Sketch",
            type = CadFeatureType.EXTRUDE_BOSS,
            plane = selectedPlane,
            profile = profileType,
            width = widthMm,
            height = heightMm,
            depth = depthMm,
            innerDiameter = innerDiamMm,
            sides = sides,
            cornerFillet2D = cornerFilletMm,
            customPoints = customPts.toList()
        )
    }

    val profilePoints = remember(previewFeature) {
        CadMeshBuilder.generateProfile2D(previewFeature)
    }

    val dimTextPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color(0xFFFDE68A).toArgb()
        }
    }
    val dimBgPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = Color(0xDD0B0F15).toArgb()
        }
    }
    val constraintPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color(0xFF22C55E).toArgb()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CadBgDeep)
            .testTag("sketch_workbench_2d")
    ) {
        // Sketch Header Bar
        Surface(
            color = CadSurfaceBase,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("sketch_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إلغاء الرسم",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = "رسم هندسي 2D (Smart Sketch)",
                            style = MaterialTheme.typography.titleSmall,
                            color = CadCyanPrimary
                        )
                        Text(
                            text = if (profileType == SketchProfileType.CUSTOM_POLYLINE) {
                                "انقر لإضافة نقاط • التزام بالشبكة: ${if (snapToGrid) "مفعل" else "حر"}"
                            } else {
                                "اسحب على الشبكة أو اضغط Smart Dim للإدخال الرقمي"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { showSmartDimDialog = true },
                    modifier = Modifier.testTag("sketch_smart_dimension_button")
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = "إدخال الأبعاد الذكية", tint = CadAmberSecondary)
                }
                IconButton(
                    onClick = { snapToGrid = !snapToGrid },
                    modifier = Modifier.testTag("sketch_snap_toggle")
                ) {
                    Icon(
                        Icons.Default.GridOn,
                        contentDescription = "تفعيل الالتقاط بالشبكة",
                        tint = if (snapToGrid) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (profileType == SketchProfileType.CUSTOM_POLYLINE) {
                    IconButton(
                        onClick = { if (customPts.isNotEmpty()) customPts.removeAt(customPts.lastIndex) },
                        modifier = Modifier.testTag("sketch_undo_point")
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "تراجع نقطة", tint = CadAmberSecondary)
                    }
                    IconButton(
                        onClick = { customPts.clear() },
                        modifier = Modifier.testTag("sketch_clear_points")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "مسح النقاط", tint = AxisRed)
                    }
                }
            }
        }

        // Plane, Sketch Tools & Constraint Toggles
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(CadSurfaceElevated)
        ) {
            items(CadPlane.entries) { plane ->
                FilterChip(
                    selected = selectedPlane == plane,
                    onClick = { selectedPlane = plane },
                    label = { Text(plane.code, fontFamily = JetBrainsMonoFamily) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadAmberSecondary.copy(alpha = 0.22f),
                        selectedLabelColor = CadAmberSecondary
                    ),
                    modifier = Modifier.testTag("sketch_plane_${plane.code.lowercase()}")
                )
            }
            items(SketchProfileType.entries) { pType ->
                FilterChip(
                    selected = profileType == pType,
                    onClick = {
                        profileType = pType
                        if (pType == SketchProfileType.SPUR_GEAR && sides < 8) sides = 14
                        if (pType == SketchProfileType.POLYGON && sides > 10) sides = 6
                    },
                    label = { Text(pType.labelAr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadCyanPrimary.copy(alpha = 0.24f),
                        selectedLabelColor = CadCyanPrimary
                    ),
                    modifier = Modifier.testTag("sketch_profile_${pType.name.lowercase()}")
                )
            }
            item {
                FilterChip(
                    selected = showConstructionLines,
                    onClick = { showConstructionLines = !showConstructionLines },
                    label = { Text("خطوط إنشاء") }
                )
            }
            item {
                FilterChip(
                    selected = showConstraints,
                    onClick = { showConstraints = !showConstraints },
                    label = { Text("القيود (H/V)") }
                )
            }
            if (profileType == SketchProfileType.CUSTOM_POLYLINE && customPts.size >= 2) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val mirrored = customPts.reversed().map { Vec2(-it.x, it.y) }
                            customPts.addAll(mirrored)
                        },
                        label = { Text("مرآة تناظر X") },
                        modifier = Modifier.testTag("sketch_mirror_polyline")
                    )
                }
            }
        }

        // Interactive Blueprint 2D Drawing Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF0A1424))
                .border(1.dp, CadBorderSubtle)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sketch_canvas_2d")
                    .pointerInput(profileType, snapToGrid) {
                        if (profileType == SketchProfileType.CUSTOM_POLYLINE) {
                            detectTapGestures { offset ->
                                val scale = minOf(size.width, size.height) / 130f
                                val mmX = ((offset.x - size.width * 0.5f) / scale)
                                val mmY = -((offset.y - size.height * 0.5f) / scale)
                                val step = if (snapToGrid) 4f else 0.5f
                                val snappedX = (mmX / step).roundToInt() * step
                                val snappedY = (mmY / step).roundToInt() * step
                                customPts.add(Vec2(snappedX.coerceIn(-55f, 55f), snappedY.coerceIn(-55f, 55f)))
                            }
                        } else {
                            detectDragGestures { change, _ ->
                                val scale = minOf(size.width, size.height) / 130f
                                val mmX = abs((change.position.x - size.width * 0.5f) / scale)
                                val mmY = abs((change.position.y - size.height * 0.5f) / scale)
                                val step = if (snapToGrid) 2f else 0.5f
                                val newW = ((mmX * 2f) / step).roundToInt() * step
                                val newH = ((mmY * 2f) / step).roundToInt() * step
                                widthMm = newW.coerceIn(10f, 100f)
                                if (profileType == SketchProfileType.CIRCLE ||
                                    profileType == SketchProfileType.POLYGON ||
                                    profileType == SketchProfileType.SPUR_GEAR
                                ) {
                                    heightMm = widthMm
                                } else {
                                    heightMm = newH.coerceIn(10f, 100f)
                                }
                                change.consume()
                            }
                        }
                    }
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val scale = minOf(size.width, size.height) / 130f

                // Millimeter blueprint grid
                val gridMax = 70
                for (g in -gridMax..gridMax step 5) {
                    val isMajor = g % 20 == 0
                    val col = if (isMajor) Color(0x4038BDF8) else Color(0x1C38BDF8)
                    val sw = if (isMajor) 1.5f else 0.8f
                    val gx = cx + g * scale
                    val gy = cy - g * scale
                    drawLine(col, Offset(gx, 0f), Offset(gx, size.height), sw)
                    drawLine(col, Offset(0f, gy), Offset(size.width, gy), sw)
                }

                // Origin Axes (Red U, Green V)
                drawLine(AxisRed.copy(alpha = 0.7f), Offset(0f, cy), Offset(size.width, cy), 2f)
                drawLine(AxisGreen.copy(alpha = 0.7f), Offset(cx, 0f), Offset(cx, size.height), 2f)
                drawCircle(CadAmberSecondary, radius = 6f, center = Offset(cx, cy))

                // SolidWorks Construction Centerlines (For Construction)
                if (showConstructionLines) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 6f, 4f, 6f))
                    val hw = (widthMm * 0.5f + 10f) * scale
                    val hh = (heightMm * 0.5f + 10f) * scale
                    drawLine(CadAmberSecondary.copy(alpha = 0.55f), Offset(cx - hw, cy), Offset(cx + hw, cy), 1.6f, pathEffect = dash)
                    drawLine(CadAmberSecondary.copy(alpha = 0.55f), Offset(cx, cy - hh), Offset(cx, cy + hh), 1.6f, pathEffect = dash)
                }

                // Draw Sketch Profile Contour
                if (profilePoints.size >= 2) {
                    val path = Path().apply {
                        val first = profilePoints.first()
                        moveTo(cx + first.x * scale, cy - first.y * scale)
                        for (i in 1 until profilePoints.size) {
                            val pt = profilePoints[i]
                            lineTo(cx + pt.x * scale, cy - pt.y * scale)
                        }
                        close()
                    }
                    drawPath(path, color = CadCyanPrimary.copy(alpha = 0.22f), style = Fill)
                    drawPath(path, color = CadCyanPrimary, style = Stroke(width = 3.2f))

                    if (profilePoints.size <= 16) {
                        for (pt in profilePoints) {
                            val pos = Offset(cx + pt.x * scale, cy - pt.y * scale)
                            drawCircle(Color.White, radius = 5.5f, center = pos)
                            drawCircle(CadCyanPrimary, radius = 5.5f, center = pos, style = Stroke(2f))
                        }
                    }

                    // SolidWorks Geometric Constraint Badges (H / V / ◎)
                    if (showConstraints) {
                        if (profileType == SketchProfileType.RECTANGLE || profileType == SketchProfileType.L_BRACKET) {
                            val pTop = Offset(cx, cy - (heightMm * 0.5f) * scale - 10f)
                            val pLeft = Offset(cx - (widthMm * 0.5f) * scale - 18f, cy)
                            drawContext.canvas.nativeCanvas.drawText("H", pTop.x - 6f, pTop.y, constraintPaint)
                            drawContext.canvas.nativeCanvas.drawText("V", pLeft.x - 6f, pLeft.y + 6f, constraintPaint)
                        } else if (profileType == SketchProfileType.CIRCLE) {
                            drawContext.canvas.nativeCanvas.drawText("◎", cx + 10f, cy - 10f, constraintPaint)
                        }
                    }
                }

                // Inner Bore Circle Preview
                if (innerDiamMm > 1f) {
                    val boreR = (innerDiamMm * 0.5f) * scale
                    drawCircle(color = Color(0xFF0A1424), radius = boreR, center = Offset(cx, cy), style = Fill)
                    drawCircle(
                        color = CadAmberSecondary,
                        radius = boreR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                    )
                }

                // Smart Dimension Callouts
                val halfW = (widthMm * 0.5f) * scale
                val halfH = (heightMm * 0.5f) * scale
                val dimY = cy - halfH - 28f
                drawLine(CadAmberSecondary, Offset(cx - halfW, dimY), Offset(cx + halfW, dimY), 2f)
                drawCircle(CadAmberSecondary, 4f, Offset(cx - halfW, dimY))
                drawCircle(CadAmberSecondary, 4f, Offset(cx + halfW, dimY))

                val wLabel = if (profileType == SketchProfileType.CIRCLE ||
                    profileType == SketchProfileType.SPUR_GEAR ||
                    profileType == SketchProfileType.POLYGON
                ) {
                    String.format(Locale.US, "Ø %.1f mm", widthMm)
                } else {
                    String.format(Locale.US, "W: %.1f mm", widthMm)
                }
                val tw = dimTextPaint.measureText(wLabel)
                drawContext.canvas.nativeCanvas.apply {
                    drawRoundRect(
                        cx - tw * 0.5f - 10f, dimY - 30f, cx + tw * 0.5f + 10f, dimY - 2f,
                        8f, 8f, dimBgPaint
                    )
                    drawText(wLabel, cx - tw * 0.5f, dimY - 8f, dimTextPaint)
                }

                if (profileType == SketchProfileType.RECTANGLE ||
                    profileType == SketchProfileType.SLOT ||
                    profileType == SketchProfileType.L_BRACKET
                ) {
                    val dimX = cx + halfW + 26f
                    drawLine(CadAmberSecondary, Offset(dimX, cy - halfH), Offset(dimX, cy + halfH), 2f)
                    drawCircle(CadAmberSecondary, 4f, Offset(dimX, cy - halfH))
                    drawCircle(CadAmberSecondary, 4f, Offset(dimX, cy + halfH))
                    val hLabel = String.format(Locale.US, "H: %.1f mm", heightMm)
                    val htw = dimTextPaint.measureText(hLabel)
                    drawContext.canvas.nativeCanvas.apply {
                        drawRoundRect(dimX + 8f, cy - 16f, dimX + htw + 26f, cy + 16f, 8f, 8f, dimBgPaint)
                        drawText(hLabel, dimX + 16f, cy + 8f, dimTextPaint)
                    }
                }
            }

            // Bottom-Start "Fully Defined" SolidWorks Sketch Status Badge
            Surface(
                color = CadSurfaceBase.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .border(1.dp, CadEmeraldTertiary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = if (profileType == SketchProfileType.CUSTOM_POLYLINE) {
                        val lastSegText = if (customPts.size >= 2) {
                            val p1 = customPts[customPts.size - 2]
                            val p2 = customPts.last()
                            val dx = p2.x - p1.x
                            val dy = p2.y - p1.y
                            val segLen = kotlin.math.sqrt(dx * dx + dy * dy)
                            val deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble()))
                            String.format(Locale.US, "L=%.1fmm θ=%.0f° • %d pts", segLen, deg, customPts.size)
                        } else {
                            "Under Defined (${customPts.size} pts)"
                        }
                        lastSegText
                    } else {
                        "Fully Defined (MMGS)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CadEmeraldTertiary,
                    fontFamily = JetBrainsMonoFamily,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Precision Parameter & Commit Controls
        Surface(
            color = CadSurfaceBase,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactSliderParam(
                        label = if (profileType == SketchProfileType.CIRCLE) "القطر Ø" else "العرض W",
                        value = widthMm,
                        valueRange = 10f..100f,
                        unit = "mm",
                        onValueChange = {
                            widthMm = it
                            if (profileType == SketchProfileType.CIRCLE ||
                                profileType == SketchProfileType.POLYGON ||
                                profileType == SketchProfileType.SPUR_GEAR
                            ) {
                                heightMm = it
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CompactSliderParam(
                        label = "عمق البثق D",
                        value = depthMm,
                        valueRange = 2f..70f,
                        unit = "mm",
                        onValueChange = { depthMm = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (profileType == SketchProfileType.POLYGON || profileType == SketchProfileType.SPUR_GEAR) {
                        CompactSliderParam(
                            label = if (profileType == SketchProfileType.SPUR_GEAR) "عدد الأسنان" else "عدد الأضلاع",
                            value = sides.toFloat(),
                            valueRange = if (profileType == SketchProfileType.SPUR_GEAR) 8f..24f else 3f..12f,
                            unit = "",
                            onValueChange = { sides = it.roundToInt() },
                            modifier = Modifier.weight(1f)
                        )
                    } else if (profileType != SketchProfileType.CIRCLE && profileType != SketchProfileType.CUSTOM_POLYLINE) {
                        CompactSliderParam(
                            label = "الارتفاع H",
                            value = heightMm,
                            valueRange = 10f..100f,
                            unit = "mm",
                            onValueChange = { heightMm = it },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    CompactSliderParam(
                        label = "تجويف داخلي",
                        value = innerDiamMm,
                        valueRange = 0f..(widthMm * 0.72f).coerceAtLeast(1f),
                        unit = "mm",
                        onValueChange = { innerDiamMm = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (profileType != SketchProfileType.CIRCLE && profileType != SketchProfileType.SPUR_GEAR) {
                    CompactSliderParam(
                        label = "تنعيم الزوايا (2D Sketch Fillet R)",
                        value = cornerFilletMm,
                        valueRange = 0f..14f,
                        unit = "mm",
                        onValueChange = { cornerFilletMm = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Commit 2D Sketch -> 3D Solid Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val id = "feat_${System.currentTimeMillis()}"
                            onCommitFeature(
                                CadFeature(
                                    id = id,
                                    name = "Boss-Extrude (${profileType.labelAr})",
                                    type = CadFeatureType.EXTRUDE_BOSS,
                                    plane = selectedPlane,
                                    profile = profileType,
                                    width = widthMm,
                                    height = heightMm,
                                    depth = depthMm,
                                    innerDiameter = innerDiamMm,
                                    bevel = 1.2f,
                                    sides = sides,
                                    cornerFillet2D = cornerFilletMm,
                                    customPoints = customPts.toList()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CadCyanPrimary),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("sketch_commit_extrude")
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بثق مجسم", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val id = "cut_${System.currentTimeMillis()}"
                            onCommitFeature(
                                CadFeature(
                                    id = id,
                                    name = "Cut-Extrude (${profileType.labelAr})",
                                    type = CadFeatureType.EXTRUDE_CUT,
                                    plane = selectedPlane,
                                    profile = profileType,
                                    width = widthMm,
                                    height = heightMm,
                                    depth = depthMm,
                                    sides = sides,
                                    cornerFillet2D = cornerFilletMm,
                                    customPoints = customPts.toList()
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sketch_commit_cut")
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("قص بالبثق")
                    }

                    OutlinedButton(
                        onClick = {
                            val id = "rev_${System.currentTimeMillis()}"
                            onCommitFeature(
                                CadFeature(
                                    id = id,
                                    name = "Revolve-Boss (تدوير 360°)",
                                    type = CadFeatureType.REVOLVE_BOSS,
                                    plane = selectedPlane,
                                    profile = SketchProfileType.CUSTOM_POLYLINE,
                                    width = widthMm,
                                    height = depthMm.coerceAtLeast(20f),
                                    innerDiameter = innerDiamMm,
                                    sweepAngle = 360f
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sketch_commit_revolve")
                    ) {
                        Icon(Icons.Default.Loop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تدوير")
                    }
                }
            }
        }
    }

    if (showSmartDimDialog) {
        SmartDimensionDialog(
            widthMm = widthMm,
            heightMm = heightMm,
            depthMm = depthMm,
            innerMm = innerDiamMm,
            onDismiss = { showSmartDimDialog = false },
            onApply = { w, h, d, inner ->
                widthMm = w.coerceIn(6f, 110f)
                heightMm = if (profileType == SketchProfileType.CIRCLE ||
                    profileType == SketchProfileType.POLYGON ||
                    profileType == SketchProfileType.SPUR_GEAR
                ) widthMm else h.coerceIn(6f, 110f)
                depthMm = d.coerceIn(2f, 80f)
                innerDiamMm = inner.coerceIn(0f, widthMm * 0.72f)
                showSmartDimDialog = false
            }
        )
    }
}

@Composable
private fun SmartDimensionDialog(
    widthMm: Float,
    heightMm: Float,
    depthMm: Float,
    innerMm: Float,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Float, Float) -> Unit
) {
    var wText by remember { mutableStateOf(String.format(Locale.US, "%.1f", widthMm)) }
    var hText by remember { mutableStateOf(String.format(Locale.US, "%.1f", heightMm)) }
    var dText by remember { mutableStateOf(String.format(Locale.US, "%.1f", depthMm)) }
    var iText by remember { mutableStateOf(String.format(Locale.US, "%.1f", innerMm)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الأبعاد الذكية (Smart Dimension - mm)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wText,
                    onValueChange = { wText = it },
                    label = { Text("العرض / القطر Ø (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hText,
                    onValueChange = { hText = it },
                    label = { Text("الارتفاع H (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = dText,
                    onValueChange = { dText = it },
                    label = { Text("عمق البثق D (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = iText,
                    onValueChange = { iText = it },
                    label = { Text("قطر التجويف الداخلي (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onApply(
                    wText.toFloatOrNull() ?: widthMm,
                    hText.toFloatOrNull() ?: heightMm,
                    dText.toFloatOrNull() ?: depthMm,
                    iText.toFloatOrNull() ?: innerMm
                )
            }) {
                Text("تطبيق", color = CadCyanPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun CompactSliderParam(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (unit.isEmpty()) "${value.roundToInt()}" else String.format(Locale.US, "%.1f %s", value, unit),
                style = MaterialTheme.typography.labelSmall,
                color = CadAmberSecondary,
                fontFamily = JetBrainsMonoFamily
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = CadCyanPrimary,
                activeTrackColor = CadCyanPrimary,
                inactiveTrackColor = CadBorderSubtle
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}
