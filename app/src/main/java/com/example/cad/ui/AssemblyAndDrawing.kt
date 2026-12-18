package com.example.cad.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cad.data.CadTemplates
import com.example.cad.engine.AssemblyComponent
import com.example.cad.engine.CadAssembly
import com.example.cad.engine.CadCameraMath
import com.example.cad.engine.CadExportFormat
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadMesh
import com.example.cad.engine.CadPart
import com.example.cad.engine.CameraState
import com.example.cad.engine.DrawingScale
import com.example.cad.engine.MateType
import com.example.cad.engine.ProjectionStandard
import com.example.cad.engine.StandardView
import com.example.cad.engine.Vec3
import com.example.ui.theme.CadAmberSecondary
import com.example.ui.theme.CadBgDeep
import com.example.ui.theme.CadBorderSubtle
import com.example.ui.theme.CadCyanPrimary
import com.example.ui.theme.CadEmeraldTertiary
import com.example.ui.theme.CadErrorRed
import com.example.ui.theme.CadSurfaceBase
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.CadSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * SolidWorks Assembly Mode (.SLDASM) Bottom Ribbon Controls
 */
@Composable
fun AssemblyRibbonContent(
    assembly: CadAssembly,
    activePart: CadPart,
    selectedInstanceId: String?,
    totalMassGrams: Float,
    onSelectComponent: (String?) -> Unit,
    onInsertPart: (CadPart) -> Unit,
    onSetExplodeFactor: (Float) -> Unit,
    onToggleSuppressComponent: (String) -> Unit,
    onDeleteComponent: (String) -> Unit,
    onResetAssembly: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Exploded View & BOM Summary Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CadSurfaceElevated)
                .border(1.dp, CadBorderSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.OpenWith, contentDescription = null, tint = CadAmberSecondary, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.width(105.dp)) {
                Text(
                    text = "عرض مفكك ${(assembly.explodeFactor * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = CadAmberSecondary
                )
                Text(
                    text = "${assembly.components.count { !it.suppressed }} قطع • ${String.format(Locale.US, "%.0f g", totalMassGrams)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = JetBrainsMonoFamily
                )
            }
            Slider(
                value = assembly.explodeFactor,
                onValueChange = onSetExplodeFactor,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = CadAmberSecondary, activeTrackColor = CadAmberSecondary),
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .testTag("assembly_explode_slider")
            )
            IconButton(onClick = onResetAssembly, modifier = Modifier.testTag("assembly_reset_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة ضبط التجميع", tint = CadCyanPrimary, modifier = Modifier.size(18.dp))
            }
        }

        // Insert Component Bar (Active Part + Hardware Library)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val insertOptions = listOf(
                activePart to "إدراج القطعة الحالية",
                CadTemplates.hexBoltHardware() to "+ برغي M8",
                CadTemplates.ballBearingHardware() to "+ رولمان بلي 608",
                CadTemplates.spurGear() to "+ ترس مسنن",
                CadTemplates.mountingFlange() to "+ شفة تثبيت"
            )
            items(insertOptions) { (partToAdd, label) ->
                Surface(
                    color = CadSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, CadCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable { onInsertPart(partToAdd) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CadCyanPrimary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Assembly Components & Mates Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(assembly.components, key = { it.instanceId }) { comp ->
                val selected = comp.instanceId == selectedInstanceId
                Surface(
                    color = if (selected) CadSurfaceHigh else CadSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (selected) CadAmberSecondary else CadBorderSubtle,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectComponent(if (selected) null else comp.instanceId) }
                        .testTag("asm_comp_${comp.instanceId}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = if (comp.suppressed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else CadCyanPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = comp.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${comp.mateType.name} • (${comp.offsetX.roundToInt()}, ${comp.offsetY.roundToInt()}, ${comp.offsetZ.roundToInt()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                        IconButton(onClick = { onToggleSuppressComponent(comp.instanceId) }) {
                            Icon(
                                imageVector = if (comp.suppressed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "إخفاء/إظهار",
                                tint = if (comp.suppressed) CadAmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (assembly.components.size > 1) {
                            IconButton(onClick = { onDeleteComponent(comp.instanceId) }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "حذف من التجميع",
                                    tint = CadErrorRed.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating Mate & Position PropertyManager Card for Assembly Component
 */
@Composable
fun AssemblyComponentEditorCard(
    component: AssemblyComponent,
    onUpdate: (AssemblyComponent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurfaceBase.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CadAmberSecondary.copy(alpha = 0.65f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "قيود التجميع والموضع (Mates & Position)",
                        style = MaterialTheme.typography.titleSmall,
                        color = CadAmberSecondary
                    )
                    Text(
                        text = component.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MateType.entries) { mate ->
                    FilterChip(
                        selected = component.mateType == mate,
                        onClick = { onUpdate(component.copy(mateType = mate)) },
                        label = { Text(mate.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CadAmberSecondary.copy(alpha = 0.22f),
                            selectedLabelColor = CadAmberSecondary
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactSliderParam(
                    label = "موضع X",
                    value = component.offsetX,
                    valueRange = -80f..80f,
                    unit = "mm",
                    onValueChange = { onUpdate(component.copy(offsetX = it)) },
                    modifier = Modifier.weight(1f)
                )
                CompactSliderParam(
                    label = "موضع Y",
                    value = component.offsetY,
                    valueRange = -60f..110f,
                    unit = "mm",
                    onValueChange = { onUpdate(component.copy(offsetY = it)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactSliderParam(
                    label = "موضع Z",
                    value = component.offsetZ,
                    valueRange = -80f..80f,
                    unit = "mm",
                    onValueChange = { onUpdate(component.copy(offsetZ = it)) },
                    modifier = Modifier.weight(1f)
                )
                CompactSliderParam(
                    label = "مسافة التفكيك",
                    value = component.explodeDistance,
                    valueRange = 0f..90f,
                    unit = "mm",
                    onValueChange = { onUpdate(component.copy(explodeDistance = it)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * SolidWorks 2D Engineering Drawing & Technical Drafting Studio (.SLDDRW)
 * Supports ISO-A / ISO-E projection standards, 45° Section Hatching, Hidden Dashed Lines,
 * GD&T Feature Control Frames, Scale Control, and Curated Technical Drafting Models.
 */
@Composable
fun EngineeringDrawingSheet(
    partName: String,
    material: CadMaterial,
    mesh: CadMesh,
    onLoadDraftingPreset: (CadTemplates.TechnicalDraftingPreset) -> Unit,
    onExportDxf: () -> Unit,
    onBackToPart: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sheetScale by remember { mutableFloatStateOf(1f) }
    var sheetPanX by remember { mutableFloatStateOf(0f) }
    var sheetPanY by remember { mutableFloatStateOf(0f) }
    var classicPaperMode by remember { mutableStateOf(true) }
    var projectionStandard by remember { mutableStateOf(ProjectionStandard.THIRD_ANGLE) }
    var drawingScale by remember { mutableStateOf(DrawingScale.ONE_TO_ONE) }
    var showSectionHatch by remember { mutableStateOf(true) }
    var showHiddenLines by remember { mutableStateOf(true) }
    var showGdtTolerances by remember { mutableStateOf(true) }
    var activeTechniqueTip by remember { mutableStateOf<String?>(null) }

    val linePaint = remember(classicPaperMode) {
        Paint().apply {
            isAntiAlias = true
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = if (classicPaperMode) Color(0xFF0F172A).toArgb() else Color(0xFFE2E8F0).toArgb()
        }
    }
    val subPaint = remember(classicPaperMode) {
        Paint().apply {
            isAntiAlias = true
            textSize = 20f
            typeface = Typeface.MONOSPACE
            color = if (classicPaperMode) Color(0xFF1E40AF).toArgb() else Color(0xFF38BDF8).toArgb()
        }
    }
    val gdtPaint = remember(classicPaperMode) {
        Paint().apply {
            isAntiAlias = true
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = if (classicPaperMode) Color(0xFF047857).toArgb() else Color(0xFF22C55E).toArgb()
        }
    }

    val bgColor = if (classicPaperMode) Color(0xFFF8FAFC) else Color(0xFF09121F)
    val inkColor = if (classicPaperMode) Color(0xFF0F172A) else Color(0xFFE2E8F0)
    val dimColor = if (classicPaperMode) Color(0xFF1D4ED8) else CadAmberSecondary
    val centerColor = if (classicPaperMode) Color(0xFFDC2626) else CadCyanPrimary
    val hatchColor = if (classicPaperMode) Color(0xFF64748B) else Color(0xFF38BDF8)
    val gdtColor = if (classicPaperMode) Color(0xFF047857) else CadEmeraldTertiary
    val frameColor = if (classicPaperMode) Color(0xFF334155) else Color(0xFF38BDF8)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CadBgDeep)
            .testTag("engineering_drawing_sheet")
    ) {
        // Drawing Header Bar
        Surface(color = CadSurfaceBase, tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "استوديو تكنيك الرسم الهندسي (.SLDDRW)",
                            style = MaterialTheme.typography.titleSmall,
                            color = CadCyanPrimary
                        )
                        Text(
                            text = "$partName • ${projectionStandard.code} • Scale ${drawingScale.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { classicPaperMode = !classicPaperMode }) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = "تبديل لون اللوحة",
                            tint = if (classicPaperMode) CadAmberSecondary else CadCyanPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = onExportDxf,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("drawing_export_dxf")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("DXF")
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = onBackToPart,
                        colors = ButtonDefaults.buttonColors(containerColor = CadCyanPrimary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("عودة 3D", fontWeight = FontWeight.Bold)
                    }
                }

                // Technical Drafting Technique Controls Ribbon
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CadSurfaceElevated)
                ) {
                    item {
                        FilterChip(
                            selected = projectionStandard == ProjectionStandard.THIRD_ANGLE,
                            onClick = {
                                projectionStandard = if (projectionStandard == ProjectionStandard.THIRD_ANGLE) {
                                    ProjectionStandard.FIRST_ANGLE
                                } else {
                                    ProjectionStandard.THIRD_ANGLE
                                }
                            },
                            label = { Text("نظام ${projectionStandard.code}") },
                            modifier = Modifier.testTag("drawing_toggle_projection_std")
                        )
                    }
                    item {
                        FilterChip(
                            selected = showSectionHatch,
                            onClick = { showSectionHatch = !showSectionHatch },
                            label = { Text("تهشير 45°") },
                            modifier = Modifier.testTag("drawing_toggle_hatch")
                        )
                    }
                    item {
                        FilterChip(
                            selected = showHiddenLines,
                            onClick = { showHiddenLines = !showHiddenLines },
                            label = { Text("خطوط مخفية") },
                            modifier = Modifier.testTag("drawing_toggle_hidden")
                        )
                    }
                    item {
                        FilterChip(
                            selected = showGdtTolerances,
                            onClick = { showGdtTolerances = !showGdtTolerances },
                            label = { Text("تفاوتات GD&T") },
                            modifier = Modifier.testTag("drawing_toggle_gdt")
                        )
                    }
                    items(DrawingScale.entries) { sc ->
                        FilterChip(
                            selected = drawingScale == sc,
                            onClick = { drawingScale = sc },
                            label = { Text(sc.label, fontFamily = JetBrainsMonoFamily) }
                        )
                    }
                }
            }
        }

        // Blueprint Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(bgColor)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        sheetScale = (sheetScale * zoom).coerceIn(0.65f, 3.2f)
                        sheetPanX = (sheetPanX + pan.x).coerceIn(-600f, 600f)
                        sheetPanY = (sheetPanY + pan.y).coerceIn(-600f, 600f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 20f || h <= 20f) return@Canvas

                val margin = 24f
                drawRect(
                    color = frameColor,
                    topLeft = Offset(margin, margin),
                    size = androidx.compose.ui.geometry.Size(w - 2 * margin, h - 2 * margin),
                    style = Stroke(width = 3f)
                )
                drawRect(
                    color = frameColor.copy(alpha = 0.45f),
                    topLeft = Offset(margin + 8f, margin + 8f),
                    size = androidx.compose.ui.geometry.Size(w - 2 * (margin + 8f), h - 2 * (margin + 8f)),
                    style = Stroke(width = 1.2f)
                )

                val box = mesh.massProperties.boundingBox
                val maxExtent = max(max(box.sizeX, box.sizeY), max(box.sizeZ, 30f))
                val viewBoxSize = minOf(w, h) * 0.32f * sheetScale * drawingScale.factor
                val orthoDist = maxExtent * 1.45f

                // Arrange orthographic views per Third Angle (ISO-A) or First Angle (ISO-E)
                val isFirstAngle = projectionStandard == ProjectionStandard.FIRST_ANGLE
                val frontCenter = if (isFirstAngle) {
                    Offset(w * 0.70f + sheetPanX, h * 0.28f + sheetPanY)
                } else {
                    Offset(w * 0.30f + sheetPanX, h * 0.62f + sheetPanY)
                }
                val topCenter = if (isFirstAngle) {
                    Offset(w * 0.70f + sheetPanX, h * 0.63f + sheetPanY)
                } else {
                    Offset(w * 0.30f + sheetPanX, h * 0.27f + sheetPanY)
                }
                val rightCenter = if (isFirstAngle) {
                    Offset(w * 0.28f + sheetPanX, h * 0.28f + sheetPanY)
                } else {
                    Offset(w * 0.71f + sheetPanX, h * 0.62f + sheetPanY)
                }
                val isoCenter = if (isFirstAngle) {
                    Offset(w * 0.28f + sheetPanX, h * 0.62f + sheetPanY)
                } else {
                    Offset(w * 0.71f + sheetPanX, h * 0.27f + sheetPanY)
                }

                val centerOffset = box.center
                val dashCenter = PathEffect.dashPathEffect(floatArrayOf(18f, 6f, 4f, 6f))
                val dashHidden = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))

                // 1. FRONT / SECTION VIEW
                drawOrthoView(
                    mesh = mesh,
                    partCenter = centerOffset,
                    view = StandardView.FRONT,
                    center = frontCenter,
                    viewSize = viewBoxSize,
                    camDist = orthoDist,
                    inkColor = inkColor,
                    centerColor = centerColor,
                    dashCenter = dashCenter,
                    dashHidden = if (showHiddenLines) dashHidden else null,
                    label = if (showSectionHatch) "SECTION A-A (FRONT)" else "FRONT VIEW",
                    subPaint = subPaint
                )

                // 45° Technical Section Cross-Hatching overlay on Front View
                val scaleF = (viewBoxSize * 0.85f) / orthoDist.coerceAtLeast(20f)
                val fw = box.sizeX * scaleF * 0.5f
                val fh = box.sizeY * scaleF * 0.5f
                if (showSectionHatch && fw > 8f && fh > 8f) {
                    drawSectionHatchZone(
                        left = frontCenter.x - fw * 0.88f,
                        top = frontCenter.y - fh * 0.82f,
                        right = frontCenter.x - fw * 0.22f,
                        bottom = frontCenter.y + fh * 0.82f,
                        hatchColor = hatchColor.copy(alpha = 0.42f),
                        spacing = 10f
                    )
                    drawSectionHatchZone(
                        left = frontCenter.x + fw * 0.22f,
                        top = frontCenter.y - fh * 0.82f,
                        right = frontCenter.x + fw * 0.88f,
                        bottom = frontCenter.y + fh * 0.82f,
                        hatchColor = hatchColor.copy(alpha = 0.42f),
                        spacing = 10f
                    )
                    // Cutting plane line A-A across Top View
                    drawLine(
                        color = centerColor,
                        start = Offset(topCenter.x - fw - 14f, topCenter.y),
                        end = Offset(topCenter.x + fw + 14f, topCenter.y),
                        strokeWidth = 2.2f,
                        pathEffect = dashCenter
                    )
                    drawContext.canvas.nativeCanvas.drawText("A", topCenter.x - fw - 28f, topCenter.y - 6f, subPaint)
                    drawContext.canvas.nativeCanvas.drawText("A", topCenter.x + fw + 16f, topCenter.y - 6f, subPaint)
                }

                // Overall Front Dimensions (+ Tolerance if GD&T enabled)
                val tolSuffix = if (showGdtTolerances) " ±0.05" else ""
                drawBlueprintDim(
                    Offset(frontCenter.x - fw, frontCenter.y - fh - 22f),
                    Offset(frontCenter.x + fw, frontCenter.y - fh - 22f),
                    String.format(Locale.US, "%.1f%s", box.sizeX, tolSuffix),
                    dimColor, subPaint
                )
                drawBlueprintDim(
                    Offset(frontCenter.x - fw - 22f, frontCenter.y - fh),
                    Offset(frontCenter.x - fw - 22f, frontCenter.y + fh),
                    String.format(Locale.US, "%.1f", box.sizeY),
                    dimColor, subPaint
                )

                // GD&T Feature Control Frame & Surface Finish Ra 1.6
                if (showGdtTolerances) {
                    val gdtX = frontCenter.x + fw + 14f
                    val gdtY = frontCenter.y - fh * 0.4f
                    drawRect(
                        color = gdtColor,
                        topLeft = Offset(gdtX, gdtY),
                        size = androidx.compose.ui.geometry.Size(148f, 30f),
                        style = Stroke(width = 1.8f)
                    )
                    drawLine(gdtColor, Offset(gdtX + 34f, gdtY), Offset(gdtX + 34f, gdtY + 30f), 1.5f)
                    drawLine(gdtColor, Offset(gdtX + 112f, gdtY), Offset(gdtX + 112f, gdtY + 30f), 1.5f)
                    drawContext.canvas.nativeCanvas.apply {
                        drawText("⌖", gdtX + 8f, gdtY + 21f, gdtPaint)
                        drawText("Ø0.05", gdtX + 40f, gdtY + 21f, gdtPaint)
                        drawText("A", gdtX + 124f, gdtY + 21f, gdtPaint)
                        drawText("√ Ra 1.6", gdtX, gdtY + 52f, gdtPaint)
                    }
                }

                // 2. RIGHT VIEW
                drawOrthoView(
                    mesh = mesh,
                    partCenter = centerOffset,
                    view = StandardView.RIGHT,
                    center = rightCenter,
                    viewSize = viewBoxSize,
                    camDist = orthoDist,
                    inkColor = inkColor,
                    centerColor = centerColor,
                    dashCenter = dashCenter,
                    dashHidden = if (showHiddenLines) dashHidden else null,
                    label = if (isFirstAngle) "LEFT/SIDE VIEW" else "RIGHT VIEW",
                    subPaint = subPaint
                )

                // 3. TOP VIEW
                drawOrthoView(
                    mesh = mesh,
                    partCenter = centerOffset,
                    view = StandardView.TOP,
                    center = topCenter,
                    viewSize = viewBoxSize,
                    camDist = orthoDist,
                    inkColor = inkColor,
                    centerColor = centerColor,
                    dashCenter = dashCenter,
                    dashHidden = if (showHiddenLines) dashHidden else null,
                    label = "TOP VIEW",
                    subPaint = subPaint
                )
                val td = box.sizeZ * scaleF * 0.5f
                drawBlueprintDim(
                    Offset(topCenter.x + fw + 20f, topCenter.y - td),
                    Offset(topCenter.x + fw + 20f, topCenter.y + td),
                    String.format(Locale.US, "%.1f", box.sizeZ),
                    dimColor, subPaint
                )

                // 4. ISOMETRIC VIEW
                drawOrthoView(
                    mesh = mesh,
                    partCenter = centerOffset,
                    view = StandardView.ISOMETRIC,
                    center = isoCenter,
                    viewSize = viewBoxSize * 0.88f,
                    camDist = orthoDist,
                    inkColor = dimColor,
                    centerColor = centerColor,
                    dashCenter = null,
                    dashHidden = null,
                    label = "ISOMETRIC 3D",
                    subPaint = subPaint
                )

                // ISO Title Block (bottom-right) with Projection Symbol
                val tbW = minOf(w * 0.58f, 460f)
                val tbH = 128f
                val tbX = w - margin - 8f - tbW
                val tbY = h - margin - 8f - tbH
                drawRect(
                    color = if (classicPaperMode) Color(0xFFE2E8F0) else Color(0xFF121C2D),
                    topLeft = Offset(tbX, tbY),
                    size = androidx.compose.ui.geometry.Size(tbW, tbH)
                )
                drawRect(
                    color = frameColor,
                    topLeft = Offset(tbX, tbY),
                    size = androidx.compose.ui.geometry.Size(tbW, tbH),
                    style = Stroke(width = 2.2f)
                )
                drawLine(frameColor, Offset(tbX, tbY + 42f), Offset(tbX + tbW, tbY + 42f), 1.6f)
                drawLine(frameColor, Offset(tbX, tbY + 85f), Offset(tbX + tbW, tbY + 85f), 1.6f)
                drawLine(frameColor, Offset(tbX + tbW * 0.56f, tbY + 42f), Offset(tbX + tbW * 0.56f, tbY + tbH), 1.6f)

                // Authentic First-Angle vs Third-Angle Projection Icon inside Title Block
                drawProjectionSymbol(
                    cx = tbX + tbW - 56f,
                    cy = tbY + 21f,
                    isFirstAngle = isFirstAngle,
                    color = dimColor
                )

                drawContext.canvas.nativeCanvas.apply {
                    drawText("PART: $partName", tbX + 12f, tbY + 28f, linePaint)
                    drawText("MAT: ${material.specCode}", tbX + 12f, tbY + 70f, subPaint)
                    drawText(
                        String.format(Locale.US, "MASS: %.1f g", mesh.massProperties.massGrams),
                        tbX + tbW * 0.58f, tbY + 70f, subPaint
                    )
                    drawText("SCALE ${drawingScale.label} • ${projectionStandard.code}", tbX + 12f, tbY + 112f, subPaint)
                    drawText(
                        String.format(Locale.US, "VOL: %.1f cm3", mesh.massProperties.volumeCm3),
                        tbX + tbW * 0.58f, tbY + 112f, subPaint
                    )
                }
            }

            // Optional Drafting Technique Tip Banner
            activeTechniqueTip?.let { tip ->
                Surface(
                    color = CadSurfaceBase.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp)
                        .border(1.dp, CadAmberSecondary, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { activeTechniqueTip = null }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Bottom Bar: Curated "نماذج تكنيك رسم" (Technical Drafting Models)
        Surface(color = CadSurfaceBase, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = "نماذج تكنيك رسم هندسي جاهزة (انقر للتطبيق على اللوحة):",
                    style = MaterialTheme.typography.labelMedium,
                    color = CadAmberSecondary
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CadTemplates.draftingTechniquePresets, key = { it.id }) { preset ->
                        Surface(
                            color = CadSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .border(1.dp, CadCyanPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable {
                                    showSectionHatch = preset.showSectionHatch
                                    showHiddenLines = preset.showHiddenLines
                                    showGdtTolerances = preset.showGdtTolerances
                                    activeTechniqueTip = "${preset.titleAr}: ${preset.tipAr}"
                                    onLoadDraftingPreset(preset)
                                }
                                .testTag("drafting_preset_${preset.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = preset.techniqueTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CadAmberSecondary,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Text(
                                    text = preset.titleAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawOrthoView(
    mesh: CadMesh,
    partCenter: Vec3,
    view: StandardView,
    center: Offset,
    viewSize: Float,
    camDist: Float,
    inkColor: Color,
    centerColor: Color,
    dashCenter: PathEffect?,
    dashHidden: PathEffect?,
    label: String,
    subPaint: Paint
) {
    val cam = CameraState(
        yaw = view.yaw,
        pitch = view.pitch,
        distance = camDist,
        isOrthographic = true
    )

    if (dashCenter != null) {
        val crossLen = viewSize * 0.45f
        drawLine(centerColor.copy(alpha = 0.55f), Offset(center.x - crossLen, center.y), Offset(center.x + crossLen, center.y), 1.2f, pathEffect = dashCenter)
        drawLine(centerColor.copy(alpha = 0.55f), Offset(center.x, center.y - crossLen), Offset(center.x, center.y + crossLen), 1.2f, pathEffect = dashCenter)
    }

    for (edge in mesh.edges) {
        if (edge.isCutEdge && dashHidden == null) continue
        val pa = CadCameraMath.project(edge.a - partCenter, cam, viewSize, viewSize)
        val pb = CadCameraMath.project(edge.b - partCenter, cam, viewSize, viewSize)
        val sx1 = center.x + (pa.sx - viewSize * 0.5f)
        val sy1 = center.y + (pa.sy - viewSize * 0.5f)
        val sx2 = center.x + (pb.sx - viewSize * 0.5f)
        val sy2 = center.y + (pb.sy - viewSize * 0.5f)
        drawLine(
            color = if (edge.isCutEdge) inkColor.copy(alpha = 0.65f) else inkColor,
            start = Offset(sx1, sy1),
            end = Offset(sx2, sy2),
            strokeWidth = if (edge.isCutEdge) 1.4f else 2.0f,
            pathEffect = if (edge.isCutEdge) dashHidden else null
        )
    }

    drawContext.canvas.nativeCanvas.drawText(label, center.x - 62f, center.y + viewSize * 0.52f + 22f, subPaint)
}

private fun DrawScope.drawSectionHatchZone(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    hatchColor: Color,
    spacing: Float
) {
    val w = right - left
    val h = bottom - top
    if (w <= 2f || h <= 2f) return
    var d = -h
    while (d <= w) {
        val x1 = (left + d).coerceIn(left, right)
        val y1 = if (d < 0f) bottom + d else bottom
        val x2 = (left + d + h).coerceIn(left, right)
        val y2 = if (d + h > w) bottom - (w - d) else top
        drawLine(hatchColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.4f)
        d += spacing
    }
}

private fun DrawScope.drawProjectionSymbol(
    cx: Float,
    cy: Float,
    isFirstAngle: Boolean,
    color: Color
) {
    // Draw standard circle + truncated cone symbol for ISO-A vs ISO-E
    val circleX = if (isFirstAngle) cx + 22f else cx - 22f
    val coneX = if (isFirstAngle) cx - 10f else cx + 10f
    drawCircle(color, radius = 9f, center = Offset(circleX, cy), style = Stroke(1.6f))
    drawCircle(color, radius = 4.5f, center = Offset(circleX, cy), style = Stroke(1.4f))
    val leftR = if (isFirstAngle) 9f else 5f
    val rightR = if (isFirstAngle) 5f else 9f
    drawLine(color, Offset(coneX - 10f, cy - leftR), Offset(coneX + 10f, cy - rightR), 1.6f)
    drawLine(color, Offset(coneX - 10f, cy + leftR), Offset(coneX + 10f, cy + rightR), 1.6f)
    drawLine(color, Offset(coneX - 10f, cy - leftR), Offset(coneX - 10f, cy + leftR), 1.6f)
    drawLine(color, Offset(coneX + 10f, cy - rightR), Offset(coneX + 10f, cy + rightR), 1.6f)
}

private fun DrawScope.drawBlueprintDim(
    a: Offset,
    b: Offset,
    label: String,
    color: Color,
    paint: Paint
) {
    drawLine(color, a, b, 1.8f)
    drawCircle(color, 3.5f, a)
    drawCircle(color, 3.5f, b)
    val mx = (a.x + b.x) * 0.5f
    val my = (a.y + b.y) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(label, mx - 20f, my - 6f, paint)
}
