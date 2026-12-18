package com.example.cad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.cad.engine.CadExportFormat
import com.example.cad.engine.CadExporter
import com.example.cad.engine.CadPlane
import com.example.cad.engine.CadWorkspaceMode
import com.example.cad.engine.StandardView
import com.example.ui.theme.CadAmberSecondary
import com.example.ui.theme.CadBgDeep
import com.example.ui.theme.CadBorderSubtle
import com.example.ui.theme.CadCyanPrimary
import com.example.ui.theme.CadEmeraldTertiary
import com.example.ui.theme.CadSurfaceBase
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.CadSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun SolidCadApp(viewModel: CadViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2600L)
            viewModel.clearStatusBanner()
        }
    }

    BackHandler(
        enabled = state.isSketchMode ||
            state.workspaceMode != CadWorkspaceMode.PART ||
            state.editingFeatureId != null ||
            state.selectedAssemblyComponentId != null ||
            state.showFeatureTree
    ) {
        when {
            state.isSketchMode -> viewModel.exitSketchMode()
            state.workspaceMode != CadWorkspaceMode.PART -> viewModel.setWorkspaceMode(CadWorkspaceMode.PART)
            state.editingFeatureId != null -> viewModel.openFeatureEditor(null)
            state.selectedAssemblyComponentId != null -> viewModel.selectAssemblyComponent(null)
            state.showFeatureTree -> viewModel.toggleFeatureTree(false)
        }
    }

    val exportAction: (CadExportFormat) -> Unit = { format ->
        runCatching {
            val intent = CadExporter.exportAndCreateShareIntent(
                context = context,
                partName = if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) state.assembly.name else state.activePart.name,
                mesh = state.mesh,
                format = format,
                features = state.activePart.features
            )
            context.startActivity(intent)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = CadBgDeep,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            when {
                state.isSketchMode -> {
                    SketchWorkbench2D(
                        initialPlane = state.sketchPlane,
                        onCancel = { viewModel.exitSketchMode() },
                        onCommitFeature = { viewModel.commitSketchFeature(it) },
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    )
                }

                state.workspaceMode == CadWorkspaceMode.DRAWING -> {
                    EngineeringDrawingSheet(
                        partName = state.activePart.name,
                        material = state.activePart.material,
                        mesh = state.mesh,
                        onLoadDraftingPreset = { viewModel.loadDraftingPreset(it) },
                        onExportDxf = { exportAction(CadExportFormat.DXF) },
                        onBackToPart = { viewModel.setWorkspaceMode(CadWorkspaceMode.PART) },
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWideScreen = maxWidth >= 760.dp

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Top SolidWorks Workbench Toolbar + Workspace Switcher (.SLDPRT / .SLDASM / .SLDDRW)
                            CadTopCommandBar(
                                partName = if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) state.assembly.name else state.activePart.name,
                                workspaceMode = state.workspaceMode,
                                canUndo = state.canUndo,
                                canRedo = state.canRedo,
                                isFeatureTreeOpen = state.showFeatureTree,
                                isWideScreen = isWideScreen,
                                onSelectWorkspace = { viewModel.setWorkspaceMode(it) },
                                onToggleTree = { viewModel.toggleFeatureTree() },
                                onRenameClick = { showRenameDialog = true },
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onSave = { viewModel.saveCurrentPart() },
                                onExportStl = { exportAction(CadExportFormat.STL) },
                                modifier = Modifier.statusBarsPadding()
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (isWideScreen && state.workspaceMode == CadWorkspaceMode.PART) {
                                    FeatureManagerPanel(
                                        part = state.activePart,
                                        selectedFeatureId = state.selectedFeatureId,
                                        rollbackCount = state.rollbackCount,
                                        onSelectFeature = { viewModel.selectFeature(it) },
                                        onEditFeature = { viewModel.openFeatureEditor(it) },
                                        onToggleSuppress = { viewModel.toggleSuppressFeature(it) },
                                        onMoveFeature = { id, delta -> viewModel.moveFeature(id, delta) },
                                        onDuplicateFeature = { viewModel.duplicateFeature(it) },
                                        onDeleteFeature = { viewModel.deleteFeature(it) },
                                        onSetRollback = { viewModel.setRollbackCount(it) },
                                        onSketchOnPlane = { viewModel.enterSketchMode(it) },
                                        onClose = null,
                                        modifier = Modifier.width(300.dp)
                                    )
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    CadViewport3D(
                                        mesh = state.mesh,
                                        material = state.activePart.material,
                                        camera = state.camera,
                                        displayStyle = state.displayStyle,
                                        analysisMode = state.analysisMode,
                                        selectedFeatureId = if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) {
                                            state.selectedAssemblyComponentId
                                        } else {
                                            state.selectedFeatureId
                                        },
                                        showGrid = state.showGrid,
                                        showPlanes = state.showPlanes,
                                        showMeasureOverlay = state.showMeasureOverlay,
                                        showCenterOfMass = state.showCenterOfMass,
                                        isMeasureToolActive = state.isMeasureToolActive,
                                        measurePoints = state.measurePoints,
                                        extraExplodeEdges = state.assemblyExplodeEdges,
                                        isClassicLightViewport = state.isClassicLightViewport,
                                        sectionAxis = state.sectionAxis,
                                        sectionPosition = state.sectionPosition,
                                        onOrbit = { dy, dp -> viewModel.orbit(dy, dp) },
                                        onZoomPan = { z, px, py -> viewModel.zoomPan(z, px, py) },
                                        onPickMeasurePoint = { viewModel.pickMeasurePoint(it) },
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    ViewportHeadsUpBar(
                                        state = state,
                                        onStandardView = { viewModel.setStandardView(it) },
                                        onFit = { viewModel.fitToView() },
                                        onCycleDisplay = { viewModel.cycleDisplayStyle() },
                                        onToggleGrid = { viewModel.toggleGrid() },
                                        onTogglePlanes = { viewModel.togglePlanes() },
                                        onToggleMeasureTool = { viewModel.toggleMeasureTool() },
                                        onToggleProjection = { viewModel.toggleProjection() },
                                        onToggleTheme = { viewModel.toggleViewportTheme() },
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 8.dp, start = 10.dp, end = 10.dp)
                                    )

                                    // Bottom-End Status Badge
                                    Surface(
                                        color = CadSurfaceBase.copy(alpha = 0.80f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                            .border(1.dp, CadBorderSubtle, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = "${state.displayStyle.labelAr} • ${if (state.camera.isOrthographic) "ORTHO" else "PERSP"} • ${state.mesh.massProperties.triangleCount} مثلث",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }

                                    // Transient Status Banner Pill
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = state.statusBanner != null,
                                        enter = fadeIn() + slideInVertically { -it },
                                        exit = fadeOut() + slideOutVertically { -it },
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 60.dp)
                                    ) {
                                        Surface(
                                            color = CadSurfaceHigh.copy(alpha = 0.94f),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.border(1.dp, CadCyanPrimary, RoundedCornerShape(20.dp))
                                        ) {
                                            Text(
                                                text = state.statusBanner.orEmpty(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CadCyanPrimary,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                            )
                                        }
                                    }

                                    // Collapsible FeatureManager Drawer on Phones
                                    if (!isWideScreen && state.workspaceMode == CadWorkspaceMode.PART) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = state.showFeatureTree,
                                            enter = slideInHorizontally { it } + fadeIn(),
                                            exit = slideOutHorizontally { it } + fadeOut(),
                                            modifier = Modifier.align(Alignment.CenterStart)
                                        ) {
                                            FeatureManagerPanel(
                                                part = state.activePart,
                                                selectedFeatureId = state.selectedFeatureId,
                                                rollbackCount = state.rollbackCount,
                                                onSelectFeature = { viewModel.selectFeature(it) },
                                                onEditFeature = {
                                                    viewModel.toggleFeatureTree(false)
                                                    viewModel.openFeatureEditor(it)
                                                },
                                                onToggleSuppress = { viewModel.toggleSuppressFeature(it) },
                                                onMoveFeature = { id, delta -> viewModel.moveFeature(id, delta) },
                                                onDuplicateFeature = { viewModel.duplicateFeature(it) },
                                                onDeleteFeature = { viewModel.deleteFeature(it) },
                                                onSetRollback = { viewModel.setRollbackCount(it) },
                                                onSketchOnPlane = {
                                                    viewModel.toggleFeatureTree(false)
                                                    viewModel.enterSketchMode(it)
                                                },
                                                onClose = { viewModel.toggleFeatureTree(false) },
                                                modifier = Modifier.widthIn(max = 315.dp)
                                            )
                                        }
                                    }

                                    // Live PropertyManager Overlay (Part Feature or Assembly Mate)
                                    val editingFeature = state.activePart.features.firstOrNull { it.id == state.editingFeatureId }
                                    val selectedAsmComp = state.assembly.components.firstOrNull {
                                        it.instanceId == state.selectedAssemblyComponentId
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = (state.workspaceMode == CadWorkspaceMode.PART && editingFeature != null) ||
                                            (state.workspaceMode == CadWorkspaceMode.ASSEMBLY && selectedAsmComp != null),
                                        enter = slideInVertically { it } + fadeIn(),
                                        exit = slideOutVertically { it } + fadeOut(),
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    ) {
                                        if (state.workspaceMode == CadWorkspaceMode.PART && editingFeature != null) {
                                            FeaturePropertyEditorCard(
                                                feature = editingFeature,
                                                onUpdate = { viewModel.updateFeature(it) },
                                                onClose = { viewModel.openFeatureEditor(null) },
                                                modifier = Modifier.widthIn(max = 600.dp)
                                            )
                                        } else if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY && selectedAsmComp != null) {
                                            AssemblyComponentEditorCard(
                                                component = selectedAsmComp,
                                                onUpdate = { viewModel.updateAssemblyComponent(it) },
                                                onClose = { viewModel.selectAssemblyComponent(null) },
                                                modifier = Modifier.widthIn(max = 600.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom Ribbon (Part CommandManager or Assembly Controls)
                            if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) {
                                Surface(
                                    color = CadSurfaceBase,
                                    tonalElevation = 6.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                ) {
                                    Column {
                                        HorizontalDivider(color = CadBorderSubtle)
                                        AssemblyRibbonContent(
                                            assembly = state.assembly,
                                            activePart = state.activePart,
                                            selectedInstanceId = state.selectedAssemblyComponentId,
                                            totalMassGrams = state.mesh.massProperties.massGrams,
                                            onSelectComponent = { viewModel.selectAssemblyComponent(it) },
                                            onInsertPart = { viewModel.insertPartIntoAssembly(it) },
                                            onSetExplodeFactor = { viewModel.setAssemblyExplodeFactor(it) },
                                            onToggleSuppressComponent = { viewModel.toggleSuppressAssemblyComponent(it) },
                                            onDeleteComponent = { viewModel.deleteAssemblyComponent(it) },
                                            onResetAssembly = { viewModel.resetAssembly() }
                                        )
                                    }
                                }
                            } else {
                                CommandManagerBottomRibbon(
                                    state = state,
                                    onSelectTab = { viewModel.setRibbonTab(it) },
                                    onQuickFeature = { viewModel.quickAddFeature(it) },
                                    onEnterSketch = { viewModel.enterSketchMode(it) },
                                    onSelectMaterial = { viewModel.setMaterial(it) },
                                    onSetSectionAxis = { viewModel.setSectionAxis(it) },
                                    onSetSectionPos = { viewModel.setSectionPosition(it) },
                                    onSetAnalysisMode = { viewModel.setAnalysisMode(it) },
                                    onToggleMeasure = { viewModel.toggleMeasureOverlay() },
                                    onToggleCenterOfMass = { viewModel.toggleCenterOfMass() },
                                    onToggleMeasureTool = { viewModel.toggleMeasureTool() },
                                    onLoadPart = { viewModel.loadPart(it) },
                                    onCreateFromTemplate = { viewModel.createPartFromTemplate(it) },
                                    onDeletePart = { viewModel.deleteSavedPart(it) },
                                    onExport = exportAction,
                                    modifier = Modifier.navigationBarsPadding()
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showRenameDialog) {
            RenamePartDialog(
                currentName = state.activePart.name,
                onDismiss = { showRenameDialog = false },
                onConfirm = { newName ->
                    viewModel.renamePart(newName)
                    viewModel.saveCurrentPart()
                    showRenameDialog = false
                }
            )
        }
    }
}

@Composable
private fun CadTopCommandBar(
    partName: String,
    workspaceMode: CadWorkspaceMode,
    canUndo: Boolean,
    canRedo: Boolean,
    isFeatureTreeOpen: Boolean,
    isWideScreen: Boolean,
    onSelectWorkspace: (CadWorkspaceMode) -> Unit,
    onToggleTree: () -> Unit,
    onRenameClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onExportStl: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurfaceBase,
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isWideScreen && workspaceMode == CadWorkspaceMode.PART) {
                    IconButton(
                        onClick = onToggleTree,
                        modifier = Modifier.testTag("toggle_feature_tree_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = stringResource(R.string.cd_toggle_feature_tree),
                            tint = if (isFeatureTreeOpen) CadAmberSecondary else CadCyanPrimary
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onRenameClick() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SolidCAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = CadCyanPrimary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = workspaceMode.ext,
                            style = MaterialTheme.typography.labelSmall,
                            color = CadAmberSecondary,
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                    Text(
                        text = partName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (workspaceMode == CadWorkspaceMode.PART) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.cd_undo),
                            tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }

                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.cd_redo),
                            tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }

                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("save_part_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = stringResource(R.string.cd_save_part),
                        tint = CadCyanPrimary
                    )
                }

                IconButton(
                    onClick = onExportStl,
                    modifier = Modifier.testTag("quick_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.cd_export_cad),
                        tint = CadAmberSecondary
                    )
                }
            }

            // SolidWorks Document Mode Switcher (.SLDPRT / .SLDASM / .SLDDRW)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadBgDeep)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CadWorkspaceMode.entries.forEach { mode ->
                    val selected = workspaceMode == mode
                    Surface(
                        color = if (selected) CadSurfaceHigh else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                if (selected) CadAmberSecondary else CadBorderSubtle.copy(alpha = 0.45f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectWorkspace(mode) }
                            .testTag("workspace_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = mode.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) CadAmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mode.ext,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = CadBorderSubtle)
        }
    }
}

@Composable
private fun ViewportHeadsUpBar(
    state: CadUiState,
    onStandardView: (StandardView) -> Unit,
    onFit: () -> Unit,
    onCycleDisplay: () -> Unit,
    onToggleGrid: () -> Unit,
    onTogglePlanes: () -> Unit,
    onToggleMeasureTool: () -> Unit,
    onToggleProjection: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurfaceBase.copy(alpha = 0.84f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, CadBorderSubtle, RoundedCornerShape(14.dp))
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                IconButton(onClick = onFit, modifier = Modifier.testTag("hud_fit_view")) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = stringResource(R.string.cd_fit_view),
                        tint = CadCyanPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            items(StandardView.entries) { view ->
                TextButton(
                    onClick = { onStandardView(view) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("hud_view_${view.shortCode.lowercase()}")
                ) {
                    Text(
                        text = view.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            item {
                IconButton(onClick = onCycleDisplay, modifier = Modifier.testTag("hud_display_style")) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = stringResource(R.string.cd_display_style),
                        tint = CadAmberSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            item {
                IconButton(onClick = onToggleMeasureTool, modifier = Modifier.testTag("hud_measure_tool")) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = stringResource(R.string.cd_measure_tool),
                        tint = if (state.isMeasureToolActive) CadEmeraldTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            item {
                IconButton(onClick = onTogglePlanes, modifier = Modifier.testTag("hud_toggle_planes")) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = stringResource(R.string.cd_toggle_planes),
                        tint = if (state.showPlanes) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            item {
                IconButton(onClick = onToggleGrid, modifier = Modifier.testTag("hud_toggle_grid")) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = stringResource(R.string.cd_toggle_grid),
                        tint = if (state.showGrid) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            item {
                IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("hud_toggle_theme")) {
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = "تبديل خلفية المشهد",
                        tint = if (state.isClassicLightViewport) CadAmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            item {
                TextButton(
                    onClick = onToggleProjection,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("hud_toggle_projection")
                ) {
                    Text(
                        text = if (state.camera.isOrthographic) "ORTHO" else "PERSP",
                        style = MaterialTheme.typography.labelSmall,
                        color = CadCyanPrimary,
                        fontFamily = JetBrainsMonoFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandManagerBottomRibbon(
    state: CadUiState,
    onSelectTab: (RibbonTab) -> Unit,
    onQuickFeature: (QuickFeatureAction) -> Unit,
    onEnterSketch: (CadPlane) -> Unit,
    onSelectMaterial: (com.example.cad.engine.CadMaterial) -> Unit,
    onSetSectionAxis: (com.example.cad.engine.SectionAxis) -> Unit,
    onSetSectionPos: (Float) -> Unit,
    onSetAnalysisMode: (com.example.cad.engine.SurfaceAnalysisMode) -> Unit,
    onToggleMeasure: () -> Unit,
    onToggleCenterOfMass: () -> Unit,
    onToggleMeasureTool: () -> Unit,
    onLoadPart: (com.example.cad.engine.CadPart) -> Unit,
    onCreateFromTemplate: (com.example.cad.engine.CadPart) -> Unit,
    onDeletePart: (Long) -> Unit,
    onExport: (CadExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurfaceBase,
        tonalElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = CadBorderSubtle)

            when (state.activeRibbonTab) {
                RibbonTab.FEATURES -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(QuickFeatureAction.entries) { action ->
                            val isCutOrHole = action == QuickFeatureAction.EXTRUDE_CUT ||
                                action == QuickFeatureAction.REVOLVE_CUT ||
                                action == QuickFeatureAction.BOLT_HOLES ||
                                action == QuickFeatureAction.SHELL
                            CadToolButton(
                                label = action.labelAr,
                                icon = quickActionIcon(action),
                                accent = if (isCutOrHole) CadAmberSecondary else CadCyanPrimary,
                                onClick = { onQuickFeature(action) },
                                testTag = "feature_tool_${action.name.lowercase()}"
                            )
                        }
                    }
                }

                RibbonTab.SKETCH -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اختر مستوى مرجعي لبدء الرسم ثنائي الأبعاد (2D Sketch):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadPlane.entries.forEach { plane ->
                                Surface(
                                    color = CadSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, CadCyanPrimary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .clickable { onEnterSketch(plane) }
                                        .testTag("start_sketch_${plane.code.lowercase()}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Draw,
                                            contentDescription = null,
                                            tint = CadCyanPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = plane.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontFamily = JetBrainsMonoFamily
                                        )
                                        Text(
                                            text = when (plane) {
                                                CadPlane.TOP -> "علوي XZ"
                                                CadPlane.FRONT -> "أمامي XY"
                                                CadPlane.RIGHT -> "أيمن YZ"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                RibbonTab.EVALUATE -> {
                    EvaluatePanelContent(
                        massProps = state.mesh.massProperties,
                        material = state.activePart.material,
                        sectionAxis = state.sectionAxis,
                        sectionPosition = state.sectionPosition,
                        analysisMode = state.analysisMode,
                        showMeasureOverlay = state.showMeasureOverlay,
                        showCenterOfMass = state.showCenterOfMass,
                        isMeasureToolActive = state.isMeasureToolActive,
                        measurePoints = state.measurePoints,
                        onSelectMaterial = onSelectMaterial,
                        onSetSectionAxis = onSetSectionAxis,
                        onSetSectionPos = onSetSectionPos,
                        onSetAnalysisMode = onSetAnalysisMode,
                        onToggleMeasure = onToggleMeasure,
                        onToggleCenterOfMass = onToggleCenterOfMass,
                        onToggleMeasureTool = onToggleMeasureTool
                    )
                }

                RibbonTab.PARTS -> {
                    PartsLibraryPanelContent(
                        activePart = state.activePart,
                        savedParts = state.savedParts,
                        onLoadPart = onLoadPart,
                        onCreateFromTemplate = onCreateFromTemplate,
                        onDeletePart = onDeletePart,
                        onExport = onExport
                    )
                }
            }

            HorizontalDivider(color = CadBorderSubtle)

            // SolidWorks CommandManager Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadBgDeep)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RibbonTab.entries.forEach { tab ->
                    val selected = state.activeRibbonTab == tab
                    Surface(
                        color = if (selected) CadSurfaceHigh else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                if (selected) CadCyanPrimary else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectTab(tab) }
                            .testTag("ribbon_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = ribbonTabIcon(tab),
                                contentDescription = null,
                                tint = if (selected) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tab.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) CadCyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CadToolButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = CadSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .border(1.dp, CadBorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(min = 78.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RenamePartDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسمية القطعة الهندسية") },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                label = { Text("اسم القطعة") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_part_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(nameInput) },
                modifier = Modifier.testTag("rename_part_confirm")
            ) {
                Text("حفظ", color = CadCyanPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

private fun ribbonTabIcon(tab: RibbonTab): ImageVector = when (tab) {
    RibbonTab.FEATURES -> Icons.Default.AddBox
    RibbonTab.SKETCH -> Icons.Default.Draw
    RibbonTab.EVALUATE -> Icons.Default.Science
    RibbonTab.PARTS -> Icons.Default.FolderOpen
}

private fun quickActionIcon(action: QuickFeatureAction): ImageVector = when (action) {
    QuickFeatureAction.EXTRUDE_BOX -> Icons.Default.AddBox
    QuickFeatureAction.EXTRUDE_CYLINDER -> Icons.Default.ViewInAr
    QuickFeatureAction.REVOLVE_SHAFT, QuickFeatureAction.REVOLVE_CUT -> Icons.Default.Loop
    QuickFeatureAction.SWEPT_BOSS -> Icons.Default.Timeline
    QuickFeatureAction.LOFTED_BOSS -> Icons.Default.MergeType
    QuickFeatureAction.SHELL -> Icons.Default.RoundedCorner
    QuickFeatureAction.MIRROR -> Icons.Default.Flip
    QuickFeatureAction.RIB -> Icons.Default.Architecture
    QuickFeatureAction.BOLT_HOLES -> Icons.Default.GridView
    QuickFeatureAction.SPUR_GEAR -> Icons.Default.Settings
    QuickFeatureAction.CHAMFER_FILLET -> Icons.Default.AutoFixHigh
    QuickFeatureAction.EXTRUDE_CUT -> Icons.Default.ContentCut
}
