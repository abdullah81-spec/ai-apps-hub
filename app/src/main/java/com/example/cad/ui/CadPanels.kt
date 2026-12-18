package com.example.cad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cad.data.CadTemplates
import com.example.cad.engine.CadExportFormat
import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadPart
import com.example.cad.engine.CadPlane
import com.example.cad.engine.HoleWizardType
import com.example.cad.engine.MassProperties
import com.example.cad.engine.MeasurePointPair
import com.example.cad.engine.SectionAxis
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.SurfaceAnalysisMode
import com.example.cad.engine.SweepPathType
import com.example.ui.theme.CadAmberSecondary
import com.example.ui.theme.CadBorderSubtle
import com.example.ui.theme.CadCyanPrimary
import com.example.ui.theme.CadEmeraldTertiary
import com.example.ui.theme.CadErrorRed
import com.example.ui.theme.CadSurfaceBase
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.CadSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

/**
 * SolidWorks FeatureManager Design Tree Panel with Rollback Bar, Reordering & Duplicate.
 */
@Composable
fun FeatureManagerPanel(
    part: CadPart,
    selectedFeatureId: String?,
    rollbackCount: Int?,
    onSelectFeature: (String?) -> Unit,
    onEditFeature: (String) -> Unit,
    onToggleSuppress: (String) -> Unit,
    onMoveFeature: (String, Int) -> Unit,
    onDuplicateFeature: (String) -> Unit,
    onDeleteFeature: (String) -> Unit,
    onSetRollback: (Int?) -> Unit,
    onSketchOnPlane: (CadPlane) -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val activeLimit = rollbackCount ?: part.features.size

    Surface(
        color = CadSurfaceBase.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxHeight()
            .border(1.dp, CadBorderSubtle)
            .testTag("feature_manager_panel")
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Tree Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadSurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = null,
                        tint = CadCyanPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "شجرة التصميم (FeatureManager)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = part.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = CadAmberSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_feature_tree_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close_panel)
                        )
                    }
                }
            }

            HorizontalDivider(color = CadBorderSubtle)

            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Material Node
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CadSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(part.material.baseColor)
                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "المادة: ${part.material.labelAr} (${part.material.specCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Reference Planes
                item {
                    Text(
                        text = "مستويات المرجع (انقر للرسم عليها)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                items(CadPlane.entries) { plane ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSketchOnPlane(plane) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("tree_plane_${plane.code.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = CadCyanPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = plane.labelAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "رسم +",
                            style = MaterialTheme.typography.labelSmall,
                            color = CadCyanPrimary
                        )
                    }
                }

                // Rollback Bar Control (Classic SolidWorks Blue Rollback Bar)
                if (part.features.isNotEmpty()) {
                    item {
                        HorizontalDivider(color = CadBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CadSurfaceElevated)
                                .border(1.dp, CadCyanPrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "شريط التراجع (Rollback Bar)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CadCyanPrimary
                                )
                                Text(
                                    text = "$activeLimit / ${part.features.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CadAmberSecondary,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }
                            Slider(
                                value = activeLimit.toFloat(),
                                onValueChange = { onSetRollback(it.roundToInt()) },
                                valueRange = 0f..part.features.size.toFloat(),
                                steps = (part.features.size - 1).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = CadCyanPrimary,
                                    activeTrackColor = CadCyanPrimary
                                ),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("feature_rollback_slider")
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "العمليات البارامترية (${part.features.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (part.features.isEmpty()) {
                    item {
                        Text(
                            text = "لا توجد عمليات بعد. ابدأ بإنشاء رسم 2D أو إضافة عملية من الشريط السفلي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                itemsIndexed(part.features, key = { _, f -> f.id }) { index, feature ->
                    val isRolledBack = index >= activeLimit
                    val isSelected = feature.id == selectedFeatureId
                    val borderColor = when {
                        isSelected -> CadCyanPrimary
                        isRolledBack -> CadCyanPrimary.copy(alpha = 0.25f)
                        else -> CadBorderSubtle
                    }
                    val bgColor = if (isSelected) CadSurfaceHigh else CadSurfaceElevated
                    val muted = feature.suppressed || isRolledBack

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable { onSelectFeature(if (isSelected) null else feature.id) }
                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
                            .testTag("feature_node_${feature.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = featureIcon(feature.type),
                                contentDescription = null,
                                tint = when {
                                    muted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isSelected -> CadAmberSecondary
                                    else -> CadCyanPrimary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = feature.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (muted) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = featureSummary(feature),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = JetBrainsMonoFamily,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { onEditFeature(feature.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.cd_edit_feature),
                                    tint = CadCyanPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (isSelected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onMoveFeature(feature.id, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = stringResource(R.string.cd_move_feature_up),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveFeature(feature.id, 1) },
                                    enabled = index < part.features.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = stringResource(R.string.cd_move_feature_down),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { onDuplicateFeature(feature.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_duplicate_feature),
                                        tint = CadCyanPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { onToggleSuppress(feature.id) }) {
                                    Icon(
                                        imageVector = if (feature.suppressed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_suppress),
                                        tint = if (feature.suppressed) CadAmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteFeature(feature.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_feature),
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
}

/**
 * Live PropertyManager inspector for editing any parametric SolidWorks feature in real time.
 */
@Composable
fun FeaturePropertyEditorCard(
    feature: CadFeature,
    onUpdate: (CadFeature) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurfaceBase.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CadCyanPrimary.copy(alpha = 0.6f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .testTag("property_manager_editor")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = featureIcon(feature.type),
                        contentDescription = null,
                        tint = CadAmberSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "خصائص العملية (PropertyManager)",
                            style = MaterialTheme.typography.titleSmall,
                            color = CadCyanPrimary
                        )
                        Text(
                            text = feature.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_property_editor")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close_panel)
                    )
                }
            }

            when (feature.type) {
                CadFeatureType.FILLET_CHAMFER -> {
                    CompactSliderParam(
                        label = "حجم الشطف / التنعيم (Chamfer)",
                        value = feature.bevel,
                        valueRange = 0f..6f,
                        unit = "mm",
                        onValueChange = { onUpdate(feature.copy(bevel = it)) }
                    )
                }

                CadFeatureType.SHELL -> {
                    CompactSliderParam(
                        label = "سماكة الجدار القشري (Wall Thickness)",
                        value = feature.wallThickness,
                        valueRange = 1f..10f,
                        unit = "mm",
                        onValueChange = { onUpdate(feature.copy(wallThickness = it)) }
                    )
                }

                CadFeatureType.MIRROR_FEATURE -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CadPlane.entries) { pl ->
                            FilterChip(
                                selected = feature.mirrorPlane == pl,
                                onClick = { onUpdate(feature.copy(mirrorPlane = pl)) },
                                label = { Text("مرآة: ${pl.code}") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CompactSliderParam(
                            label = "إزاحة محور المرآة X",
                            value = feature.offsetX,
                            valueRange = -50f..50f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(offsetX = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        CompactSliderParam(
                            label = "إزاحة محور المرآة Z",
                            value = feature.offsetZ,
                            valueRange = -50f..50f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(offsetZ = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                CadFeatureType.SWEPT_BOSS -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SweepPathType.entries) { pathType ->
                            FilterChip(
                                selected = feature.sweepPathType == pathType,
                                onClick = { onUpdate(feature.copy(sweepPathType = pathType)) },
                                label = { Text(pathType.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CompactSliderParam(
                            label = "نصف قطر المسار / الأنبوب",
                            value = feature.width,
                            valueRange = 12f..80f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(width = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        CompactSliderParam(
                            label = "طول المسار",
                            value = feature.depth,
                            valueRange = 16f..90f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(depth = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (feature.sweepPathType == SweepPathType.HELIX_SPRING) {
                        CompactSliderParam(
                            label = "عدد اللفات",
                            value = feature.sides.toFloat(),
                            valueRange = 2f..6f,
                            unit = "",
                            onValueChange = { onUpdate(feature.copy(sides = it.roundToInt())) }
                        )
                    }
                }

                CadFeatureType.LOFTED_BOSS -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SketchProfileType.entries.filter { it != SketchProfileType.CUSTOM_POLYLINE }) { prof ->
                            FilterChip(
                                selected = feature.loftTopProfile == prof,
                                onClick = { onUpdate(feature.copy(loftTopProfile = prof)) },
                                label = { Text("قمة: ${prof.labelAr}") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CompactSliderParam(
                            label = "عرض القاعدة",
                            value = feature.width,
                            valueRange = 14f..90f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(width = it, height = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        CompactSliderParam(
                            label = "ارتفاع الوصل",
                            value = feature.depth,
                            valueRange = 10f..75f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(depth = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CompactSliderParam(
                        label = "نسبة حجم المقطع العلوي",
                        value = feature.loftTopScale,
                        valueRange = 0.25f..1.5f,
                        unit = "x",
                        onValueChange = { onUpdate(feature.copy(loftTopScale = it)) }
                    )
                }

                else -> {
                    if (feature.type == CadFeatureType.EXTRUDE_BOSS || feature.type == CadFeatureType.EXTRUDE_CUT) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CadPlane.entries) { pl ->
                                FilterChip(
                                    selected = feature.plane == pl,
                                    onClick = { onUpdate(feature.copy(plane = pl)) },
                                    label = { Text(pl.code, fontFamily = JetBrainsMonoFamily) }
                                )
                            }
                            items(SketchProfileType.entries.filter { it != SketchProfileType.CUSTOM_POLYLINE }) { prof ->
                                FilterChip(
                                    selected = feature.profile == prof,
                                    onClick = { onUpdate(feature.copy(profile = prof)) },
                                    label = { Text(prof.labelAr) }
                                )
                            }
                        }
                    }

                    if (feature.type == CadFeatureType.HOLE_PATTERN) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HoleWizardType.entries) { hType ->
                                FilterChip(
                                    selected = feature.holeWizardType == hType,
                                    onClick = { onUpdate(feature.copy(holeWizardType = hType)) },
                                    label = { Text(hType.labelAr) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CompactSliderParam(
                            label = if (feature.profile == SketchProfileType.CIRCLE || feature.type == CadFeatureType.HOLE_PATTERN) {
                                "القطر Ø"
                            } else {
                                "العرض W"
                            },
                            value = feature.width,
                            valueRange = 4f..110f,
                            unit = "mm",
                            onValueChange = {
                                val syncH = feature.profile == SketchProfileType.CIRCLE ||
                                    feature.profile == SketchProfileType.POLYGON ||
                                    feature.profile == SketchProfileType.SPUR_GEAR ||
                                    feature.type == CadFeatureType.HOLE_PATTERN
                                onUpdate(feature.copy(width = it, height = if (syncH) it else feature.height))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (feature.type == CadFeatureType.REVOLVE_BOSS || feature.type == CadFeatureType.REVOLVE_CUT) {
                            CompactSliderParam(
                                label = "زاوية التدوير",
                                value = feature.sweepAngle,
                                valueRange = 45f..360f,
                                unit = "°",
                                onValueChange = { onUpdate(feature.copy(sweepAngle = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            CompactSliderParam(
                                label = if (feature.type == CadFeatureType.RIB) "سماكة العصب" else "العمق / البثق D",
                                value = feature.depth,
                                valueRange = 2f..80f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(depth = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (feature.profile == SketchProfileType.RECTANGLE ||
                            feature.profile == SketchProfileType.SLOT ||
                            feature.profile == SketchProfileType.L_BRACKET ||
                            feature.type == CadFeatureType.REVOLVE_BOSS ||
                            feature.type == CadFeatureType.REVOLVE_CUT ||
                            feature.type == CadFeatureType.RIB
                        ) {
                            CompactSliderParam(
                                label = "الارتفاع H",
                                value = feature.height,
                                valueRange = 6f..110f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(height = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (feature.profile == SketchProfileType.POLYGON || feature.profile == SketchProfileType.SPUR_GEAR) {
                            CompactSliderParam(
                                label = if (feature.profile == SketchProfileType.SPUR_GEAR) "عدد الأسنان" else "الأضلاع",
                                value = feature.sides.toFloat(),
                                valueRange = if (feature.profile == SketchProfileType.SPUR_GEAR) 6f..24f else 3f..12f,
                                unit = "",
                                onValueChange = { onUpdate(feature.copy(sides = it.roundToInt())) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            CompactSliderParam(
                                label = "زاوية السحب (Draft)",
                                value = feature.draftAngle,
                                valueRange = -18f..18f,
                                unit = "°",
                                onValueChange = { onUpdate(feature.copy(draftAngle = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (feature.type == CadFeatureType.EXTRUDE_BOSS) {
                            CompactSliderParam(
                                label = "التجويف الداخلي",
                                value = feature.innerDiameter,
                                valueRange = 0f..(feature.width * 0.72f).coerceAtLeast(1f),
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(innerDiameter = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (feature.type == CadFeatureType.HOLE_PATTERN) {
                            CompactSliderParam(
                                label = "عدد الثقوب",
                                value = feature.patternCount.toFloat(),
                                valueRange = 1f..12f,
                                unit = "",
                                onValueChange = { onUpdate(feature.copy(patternCount = it.roundToInt())) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            CompactSliderParam(
                                label = "شطف الحواف",
                                value = feature.bevel,
                                valueRange = 0f..5f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(bevel = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (feature.type == CadFeatureType.HOLE_PATTERN) {
                            CompactSliderParam(
                                label = "نصف قطر التوزيع",
                                value = feature.patternRadius,
                                valueRange = 0f..50f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(patternRadius = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            CompactSliderParam(
                                label = "إزاحة Y (ارتفاع)",
                                value = feature.offsetY,
                                valueRange = -40f..70f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(offsetY = it)) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        CompactSliderParam(
                            label = "إزاحة X",
                            value = feature.offsetX,
                            valueRange = -45f..45f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(offsetX = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (feature.type == CadFeatureType.EXTRUDE_BOSS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactSliderParam(
                                label = "شطف الحواف (Chamfer)",
                                value = feature.bevel,
                                valueRange = 0f..5f,
                                unit = "mm",
                                onValueChange = { onUpdate(feature.copy(bevel = it)) },
                                modifier = Modifier.weight(1f)
                            )
                            CompactSliderParam(
                                label = "تكرار النمط",
                                value = feature.patternCount.toFloat(),
                                valueRange = 1f..8f,
                                unit = "",
                                onValueChange = { onUpdate(feature.copy(patternCount = it.roundToInt())) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if ((feature.type == CadFeatureType.EXTRUDE_BOSS || feature.type == CadFeatureType.EXTRUDE_CUT) &&
                        feature.profile != SketchProfileType.CIRCLE &&
                        feature.profile != SketchProfileType.SPUR_GEAR
                    ) {
                        CompactSliderParam(
                            label = "تنعيم زوايا الرسم 2D (Corner Fillet)",
                            value = feature.cornerFillet2D,
                            valueRange = 0f..14f,
                            unit = "mm",
                            onValueChange = { onUpdate(feature.copy(cornerFillet2D = it)) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Evaluate Tab: Real-time Mass Properties, COM, Smart Measure, Surface Analysis, Material & Section Slicer.
 */
@Composable
fun EvaluatePanelContent(
    massProps: MassProperties,
    material: CadMaterial,
    sectionAxis: SectionAxis,
    sectionPosition: Float,
    analysisMode: SurfaceAnalysisMode,
    showMeasureOverlay: Boolean,
    showCenterOfMass: Boolean,
    isMeasureToolActive: Boolean,
    measurePoints: MeasurePointPair,
    onSelectMaterial: (CadMaterial) -> Unit,
    onSetSectionAxis: (SectionAxis) -> Unit,
    onSetSectionPos: (Float) -> Unit,
    onSetAnalysisMode: (SurfaceAnalysisMode) -> Unit,
    onToggleMeasure: () -> Unit,
    onToggleCenterOfMass: () -> Unit,
    onToggleMeasureTool: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Engineering Readout Metrics Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                title = "الكتلة",
                value = if (massProps.massGrams >= 1000f) {
                    String.format(Locale.US, "%.2f kg", massProps.massGrams / 1000f)
                } else {
                    String.format(Locale.US, "%.1f g", massProps.massGrams)
                },
                accent = CadAmberSecondary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                title = "الحجم",
                value = String.format(Locale.US, "%.1f cm³", massProps.volumeCm3),
                accent = CadCyanPrimary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                title = "المساحة السطحية",
                value = String.format(Locale.US, "%.1f cm²", massProps.surfaceAreaCm2),
                accent = CadEmeraldTertiary,
                modifier = Modifier.weight(1f)
            )
        }

        // Measure Tool + COM + Bounding Box Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CadSurfaceElevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = measurePoints.distanceMm?.let {
                        String.format(Locale.US, "القياس: %.2f mm", it)
                    } ?: String.format(
                        Locale.US,
                        "%.1f × %.1f × %.1f mm",
                        massProps.boundingBox.sizeX,
                        massProps.boundingBox.sizeY,
                        massProps.boundingBox.sizeZ
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (measurePoints.distanceMm != null) CadEmeraldTertiary else MaterialTheme.colorScheme.onSurface,
                    fontFamily = JetBrainsMonoFamily
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "COM: (%.1f, %.1f, %.1f)",
                        massProps.centerOfMass.x, massProps.centerOfMass.y, massProps.centerOfMass.z
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = JetBrainsMonoFamily
                )
            }
            IconButton(
                onClick = onToggleMeasureTool,
                modifier = Modifier.testTag("toggle_point_measure_tool")
            ) {
                Icon(
                    imageVector = Icons.Default.Straighten,
                    contentDescription = stringResource(R.string.cd_measure_tool),
                    tint = if (isMeasureToolActive) CadEmeraldTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleCenterOfMass,
                modifier = Modifier.testTag("toggle_com_gizmo")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = stringResource(R.string.cd_center_of_mass),
                    tint = if (showCenterOfMass) Color(0xFFF472B6) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = showMeasureOverlay,
                onCheckedChange = { onToggleMeasure() },
                modifier = Modifier.testTag("toggle_measure_overlay")
            )
        }

        // Surface Analysis Modes (Draft Angle, Zebra Stripes, Curvature)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SurfaceAnalysisMode.entries) { mode ->
                FilterChip(
                    selected = analysisMode == mode,
                    onClick = { onSetAnalysisMode(mode) },
                    label = { Text(mode.labelAr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadEmeraldTertiary.copy(alpha = 0.22f),
                        selectedLabelColor = CadEmeraldTertiary
                    ),
                    modifier = Modifier.testTag("analysis_${mode.name.lowercase()}")
                )
            }
        }

        // Engineering Material Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CadMaterial.entries) { mat ->
                FilterChip(
                    selected = material == mat,
                    onClick = { onSelectMaterial(mat) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(mat.baseColor)
                        )
                    },
                    label = { Text("${mat.labelAr} (${mat.densityGPerCm3})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadCyanPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = CadCyanPrimary
                    ),
                    modifier = Modifier.testTag("material_${mat.name.lowercase()}")
                )
            }
        }

        // Interactive Section Plane Slicer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionAxis.entries.forEach { axis ->
                FilterChip(
                    selected = sectionAxis == axis,
                    onClick = { onSetSectionAxis(axis) },
                    label = { Text(if (axis == SectionAxis.NONE) "بدون قص" else axis.name, fontFamily = JetBrainsMonoFamily) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadAmberSecondary.copy(alpha = 0.25f),
                        selectedLabelColor = CadAmberSecondary
                    ),
                    modifier = Modifier.testTag("section_axis_${axis.name.lowercase()}")
                )
            }
            if (sectionAxis != SectionAxis.NONE) {
                Slider(
                    value = sectionPosition.coerceIn(-45f, 55f),
                    onValueChange = onSetSectionPos,
                    valueRange = -45f..55f,
                    colors = SliderDefaults.colors(thumbColor = CadAmberSecondary, activeTrackColor = CadAmberSecondary),
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                )
            }
        }
    }
}

/**
 * Parts Library & Templates Tab + STL / OBJ / DXF / JSON Export.
 */
@Composable
fun PartsLibraryPanelContent(
    activePart: CadPart,
    savedParts: List<CadPart>,
    onLoadPart: (CadPart) -> Unit,
    onCreateFromTemplate: (CadPart) -> Unit,
    onDeletePart: (Long) -> Unit,
    onExport: (CadExportFormat) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Export STL / OBJ / DXF / JSON bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Button(
                    onClick = { onExport(CadExportFormat.STL) },
                    colors = ButtonDefaults.buttonColors(containerColor = CadCyanPrimary),
                    modifier = Modifier.testTag("export_stl_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("STL", fontWeight = FontWeight.Bold)
                }
            }
            item {
                OutlinedButton(
                    onClick = { onExport(CadExportFormat.OBJ) },
                    modifier = Modifier.testTag("export_obj_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("OBJ")
                }
            }
            item {
                OutlinedButton(
                    onClick = { onExport(CadExportFormat.DXF) },
                    modifier = Modifier.testTag("export_dxf_button")
                ) {
                    Icon(Icons.Default.Architecture, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("DXF 2D")
                }
            }
            item {
                OutlinedButton(
                    onClick = { onExport(CadExportFormat.SLDPRT_JSON) },
                    modifier = Modifier.testTag("export_json_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SLDPRT")
                }
            }
        }

        Text(
            text = "قوالب SolidWorks جاهزة (إنشاء قطعة جديدة)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CadTemplates.allTemplates) { template ->
                Surface(
                    color = CadSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, CadBorderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onCreateFromTemplate(template) }
                        .testTag("template_${template.name.hashCode()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = CadCyanPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = template.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${template.features.size} عمليات • ${template.material.specCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }
                }
            }
        }

        if (savedParts.isNotEmpty()) {
            Text(
                text = "المشاريع المحفوظة محلياً (${savedParts.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedParts, key = { it.id }) { part ->
                    val isCurrent = part.id == activePart.id
                    Surface(
                        color = if (isCurrent) CadSurfaceHigh else CadSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (isCurrent) CadAmberSecondary else CadBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onLoadPart(part) }
                            .testTag("saved_part_${part.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = if (isCurrent) CadAmberSecondary else CadCyanPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = part.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${part.features.size} عمليات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (savedParts.size > 1) {
                                IconButton(onClick = { onDeletePart(part.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف المشروع",
                                        tint = CadErrorRed.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CadSurfaceElevated)
            .border(1.dp, CadBorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontFamily = JetBrainsMonoFamily,
            maxLines = 1
        )
    }
}

private fun featureIcon(type: CadFeatureType): ImageVector = when (type) {
    CadFeatureType.EXTRUDE_BOSS -> Icons.Default.AddBox
    CadFeatureType.EXTRUDE_CUT -> Icons.Default.ContentCut
    CadFeatureType.REVOLVE_BOSS, CadFeatureType.REVOLVE_CUT -> Icons.Default.Loop
    CadFeatureType.SWEPT_BOSS -> Icons.Default.Timeline
    CadFeatureType.LOFTED_BOSS -> Icons.Default.MergeType
    CadFeatureType.SHELL -> Icons.Default.RoundedCorner
    CadFeatureType.MIRROR_FEATURE -> Icons.Default.Flip
    CadFeatureType.RIB -> Icons.Default.Architecture
    CadFeatureType.HOLE_PATTERN -> Icons.Default.GridView
    CadFeatureType.FILLET_CHAMFER -> Icons.Default.AutoFixHigh
}

private fun featureSummary(f: CadFeature): String = when (f.type) {
    CadFeatureType.FILLET_CHAMFER -> String.format(Locale.US, "Chamfer %.1f mm", f.bevel)
    CadFeatureType.SHELL -> String.format(Locale.US, "Wall %.1f mm", f.wallThickness)
    CadFeatureType.MIRROR_FEATURE -> "Mirror ${f.mirrorPlane.code}"
    CadFeatureType.SWEPT_BOSS -> "${f.sweepPathType.name} D${f.depth.roundToInt()}"
    CadFeatureType.LOFTED_BOSS -> "${f.profile.name} → ${f.loftTopProfile.name}"
    CadFeatureType.REVOLVE_BOSS, CadFeatureType.REVOLVE_CUT ->
        String.format(Locale.US, "Ø%.0f × H%.0f • %.0f°", f.width, f.height, f.sweepAngle)
    CadFeatureType.HOLE_PATTERN ->
        String.format(Locale.US, "%dx Ø%.1f %s", f.patternCount, f.width, f.holeWizardType.name)
    else -> String.format(Locale.US, "%s %.0f×%.0f D%.0f", f.plane.code, f.width, f.height, f.depth)
}
