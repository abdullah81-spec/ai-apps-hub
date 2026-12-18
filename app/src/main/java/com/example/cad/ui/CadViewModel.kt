package com.example.cad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.cad.data.CadRepository
import com.example.cad.data.CadTemplates
import com.example.cad.engine.AssemblyComponent
import com.example.cad.engine.CadAssembly
import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadMesh
import com.example.cad.engine.CadMeshBuilder
import com.example.cad.engine.CadPart
import com.example.cad.engine.CadPlane
import com.example.cad.engine.CadWorkspaceMode
import com.example.cad.engine.CameraState
import com.example.cad.engine.DisplayStyle
import com.example.cad.engine.HoleWizardType
import com.example.cad.engine.MateType
import com.example.cad.engine.MeasurePointPair
import com.example.cad.engine.MeshEdge
import com.example.cad.engine.SectionAxis
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.StandardView
import com.example.cad.engine.SurfaceAnalysisMode
import com.example.cad.engine.SweepPathType
import com.example.cad.engine.Vec3
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI

enum class RibbonTab(val labelAr: String) {
    FEATURES("العمليات"),
    SKETCH("الرسم 2D"),
    EVALUATE("التقييم"),
    PARTS("المشاريع")
}

enum class QuickFeatureAction(val labelAr: String) {
    EXTRUDE_BOX("بثق مربع"),
    EXTRUDE_CYLINDER("بثق أسطوانة"),
    REVOLVE_SHAFT("تدوير محور"),
    SWEPT_BOSS("سحب مسار"),
    LOFTED_BOSS("وصل مقاطع"),
    SHELL("تفريغ قشري"),
    MIRROR("مرآة هندسية"),
    RIB("عصب تقوية"),
    BOLT_HOLES("معالج الثقوب"),
    SPUR_GEAR("ترس مسنن"),
    CHAMFER_FILLET("شطف حواف"),
    EXTRUDE_CUT("قص بالبثق"),
    REVOLVE_CUT("قص بالتدوير")
}

data class CadUiState(
    val workspaceMode: CadWorkspaceMode = CadWorkspaceMode.PART,
    val activePart: CadPart = CadTemplates.mountingFlange(),
    val savedParts: List<CadPart> = emptyList(),
    val mesh: CadMesh = CadMeshBuilder.buildPartMesh(CadTemplates.mountingFlange()),
    val assembly: CadAssembly = CadTemplates.defaultAssembly(),
    val assemblyExplodeEdges: List<MeshEdge> = emptyList(),
    val selectedAssemblyComponentId: String? = null,
    val camera: CameraState = CameraState(),
    val displayStyle: DisplayStyle = DisplayStyle.SHADED_WITH_EDGES,
    val analysisMode: SurfaceAnalysisMode = SurfaceAnalysisMode.NONE,
    val selectedFeatureId: String? = null,
    val editingFeatureId: String? = null,
    val rollbackCount: Int? = null,
    val activeRibbonTab: RibbonTab = RibbonTab.FEATURES,
    val isSketchMode: Boolean = false,
    val sketchPlane: CadPlane = CadPlane.TOP,
    val showFeatureTree: Boolean = false,
    val showGrid: Boolean = true,
    val showPlanes: Boolean = false,
    val showMeasureOverlay: Boolean = false,
    val showCenterOfMass: Boolean = false,
    val isMeasureToolActive: Boolean = false,
    val measurePoints: MeasurePointPair = MeasurePointPair(),
    val isClassicLightViewport: Boolean = false,
    val sectionAxis: SectionAxis = SectionAxis.NONE,
    val sectionPosition: Float = 0f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusBanner: String? = null
)

class CadViewModel(
    private val repository: CadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CadUiState())
    val uiState: StateFlow<CadUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<CadPart>()
    private val redoStack = ArrayDeque<CadPart>()

    init {
        viewModelScope.launch {
            val seeded = repository.seedDefaultsIfEmpty()
            if (seeded.isNotEmpty()) {
                applyPart(seeded.first(), recordUndo = false)
            }
            repository.allParts.collect { list ->
                _uiState.update { state ->
                    val syncedActive = if (state.activePart.id == 0L && list.isNotEmpty()) {
                        list.first()
                    } else {
                        state.activePart
                    }
                    val rebuilt = if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) {
                        state.mesh
                    } else if (syncedActive != state.activePart) {
                        CadMeshBuilder.buildPartMesh(syncedActive, state.sectionAxis, state.sectionPosition, state.rollbackCount)
                    } else {
                        state.mesh
                    }
                    state.copy(savedParts = list, activePart = syncedActive, mesh = rebuilt)
                }
            }
        }
    }

    fun setWorkspaceMode(mode: CadWorkspaceMode) {
        _uiState.update { state ->
            when (mode) {
                CadWorkspaceMode.PART -> {
                    val rebuilt = CadMeshBuilder.buildPartMesh(
                        state.activePart, state.sectionAxis, state.sectionPosition, state.rollbackCount
                    )
                    state.copy(
                        workspaceMode = mode,
                        mesh = rebuilt,
                        assemblyExplodeEdges = emptyList(),
                        statusBanner = "وضع تصميم القطعة (.SLDPRT)"
                    )
                }
                CadWorkspaceMode.ASSEMBLY -> {
                    val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(
                        state.assembly, state.sectionAxis, state.sectionPosition
                    )
                    state.copy(
                        workspaceMode = mode,
                        mesh = asmMesh,
                        assemblyExplodeEdges = explodeEdges,
                        editingFeatureId = null,
                        statusBanner = "وضع التجميع الهندسي (.SLDASM)"
                    )
                }
                CadWorkspaceMode.DRAWING -> {
                    val rebuilt = CadMeshBuilder.buildPartMesh(state.activePart)
                    state.copy(
                        workspaceMode = mode,
                        mesh = rebuilt,
                        assemblyExplodeEdges = emptyList(),
                        editingFeatureId = null,
                        statusBanner = "لوحة الرسم الهندسي 2D (.SLDDRW)"
                    )
                }
            }
        }
    }

    fun orbit(deltaYaw: Float, deltaPitch: Float) {
        _uiState.update { state ->
            val maxPitch = (PI / 2.0 - 0.04).toFloat()
            state.copy(
                camera = state.camera.copy(
                    yaw = state.camera.yaw + deltaYaw,
                    pitch = (state.camera.pitch + deltaPitch).coerceIn(-maxPitch, maxPitch)
                )
            )
        }
    }

    fun zoomPan(zoomFactor: Float, panX: Float, panY: Float) {
        _uiState.update { state ->
            val newDist = (state.camera.distance / zoomFactor.coerceIn(0.6f, 1.6f)).coerceIn(55f, 450f)
            state.copy(
                camera = state.camera.copy(
                    distance = newDist,
                    panX = (state.camera.panX + panX).coerceIn(-450f, 450f),
                    panY = (state.camera.panY + panY).coerceIn(-450f, 450f)
                )
            )
        }
    }

    fun setStandardView(view: StandardView) {
        _uiState.update { state ->
            state.copy(
                camera = state.camera.copy(yaw = view.yaw, pitch = view.pitch, panX = 0f, panY = 0f),
                statusBanner = "منظور: ${view.labelAr}"
            )
        }
    }

    fun fitToView() {
        _uiState.update { state ->
            val box = state.mesh.massProperties.boundingBox
            val diag = maxOf(box.sizeX, box.sizeY, box.sizeZ, 40f)
            state.copy(
                camera = state.camera.copy(
                    yaw = StandardView.ISOMETRIC.yaw,
                    pitch = StandardView.ISOMETRIC.pitch,
                    distance = (diag * 2.35f).coerceIn(110f, 360f),
                    panX = 0f,
                    panY = 0f
                )
            )
        }
    }

    fun toggleProjection() {
        _uiState.update { it.copy(camera = it.camera.copy(isOrthographic = !it.camera.isOrthographic)) }
    }

    fun cycleDisplayStyle() {
        val values = DisplayStyle.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.displayStyle) + 1) % values.size]
            state.copy(displayStyle = next, statusBanner = "نمط العرض: ${next.labelAr}")
        }
    }

    fun setAnalysisMode(mode: SurfaceAnalysisMode) {
        _uiState.update { it.copy(analysisMode = mode, statusBanner = "تحليل السطح: ${mode.labelAr}") }
    }

    fun toggleGrid() = _uiState.update { it.copy(showGrid = !it.showGrid) }
    fun togglePlanes() = _uiState.update { it.copy(showPlanes = !it.showPlanes) }
    fun toggleMeasureOverlay() = _uiState.update { it.copy(showMeasureOverlay = !it.showMeasureOverlay) }
    fun toggleCenterOfMass() = _uiState.update { it.copy(showCenterOfMass = !it.showCenterOfMass) }
    fun toggleViewportTheme() = _uiState.update { it.copy(isClassicLightViewport = !it.isClassicLightViewport) }
    fun toggleFeatureTree(open: Boolean? = null) {
        _uiState.update { it.copy(showFeatureTree = open ?: !it.showFeatureTree) }
    }

    fun toggleMeasureTool() {
        _uiState.update { state ->
            val active = !state.isMeasureToolActive
            state.copy(
                isMeasureToolActive = active,
                measurePoints = if (active) MeasurePointPair() else state.measurePoints,
                statusBanner = if (active) "انقر على نقطتين في المجسم لقياس المسافة" else "تم إغلاق أداة القياس"
            )
        }
    }

    fun pickMeasurePoint(pt: Vec3) {
        _uiState.update { state ->
            val current = state.measurePoints
            val nextPair = when {
                current.first == null -> MeasurePointPair(first = pt)
                current.second == null -> current.copy(second = pt)
                else -> MeasurePointPair(first = pt, second = null)
            }
            val distBanner = nextPair.distanceMm?.let {
                String.format(java.util.Locale.US, "المسافة المقاسة: %.2f mm", it)
            } ?: "تم تحديد النقطة الأولى، انقر النقطة الثانية"
            state.copy(measurePoints = nextPair, statusBanner = distBanner)
        }
    }

    fun setRibbonTab(tab: RibbonTab) = _uiState.update { it.copy(activeRibbonTab = tab) }

    fun setSectionAxis(axis: SectionAxis) {
        _uiState.update { state ->
            val box = state.mesh.massProperties.boundingBox
            val defaultPos = when (axis) {
                SectionAxis.X -> box.center.x
                SectionAxis.Y -> box.center.y
                SectionAxis.Z -> box.center.z
                SectionAxis.NONE -> 0f
            }
            val (rebuilt, explode) = rebuildActiveMesh(state, axis, defaultPos, state.rollbackCount)
            state.copy(sectionAxis = axis, sectionPosition = defaultPos, mesh = rebuilt, assemblyExplodeEdges = explode)
        }
    }

    fun setSectionPosition(pos: Float) {
        _uiState.update { state ->
            val (rebuilt, explode) = rebuildActiveMesh(state, state.sectionAxis, pos, state.rollbackCount)
            state.copy(sectionPosition = pos, mesh = rebuilt, assemblyExplodeEdges = explode)
        }
    }

    fun setRollbackCount(count: Int?) {
        _uiState.update { state ->
            val clamped = count?.coerceIn(0, state.activePart.features.size)
            val effective = if (clamped == state.activePart.features.size) null else clamped
            val rebuilt = CadMeshBuilder.buildPartMesh(
                state.activePart, state.sectionAxis, state.sectionPosition, effective
            )
            state.copy(
                rollbackCount = effective,
                mesh = rebuilt,
                statusBanner = if (effective != null) "شريط التراجع عند العملية $effective" else "عرض كامل العمليات"
            )
        }
    }

    fun selectFeature(featureId: String?) = _uiState.update { it.copy(selectedFeatureId = featureId) }
    fun openFeatureEditor(featureId: String?) = _uiState.update { it.copy(editingFeatureId = featureId, selectedFeatureId = featureId) }
    fun enterSketchMode(plane: CadPlane = CadPlane.TOP) = _uiState.update { it.copy(isSketchMode = true, sketchPlane = plane, editingFeatureId = null) }
    fun exitSketchMode() = _uiState.update { it.copy(isSketchMode = false) }

    fun commitSketchFeature(feature: CadFeature) {
        val current = _uiState.value.activePart
        val topY = _uiState.value.mesh.massProperties.boundingBox.maxY.coerceAtLeast(0f)
        val positioned = if (feature.type == CadFeatureType.EXTRUDE_BOSS &&
            feature.plane == CadPlane.TOP &&
            current.features.isNotEmpty()
        ) {
            feature.copy(offsetY = topY - 0.5f)
        } else {
            feature
        }
        addFeature(positioned)
        _uiState.update {
            it.copy(
                isSketchMode = false,
                selectedFeatureId = positioned.id,
                editingFeatureId = positioned.id,
                statusBanner = "تمت إضافة ${positioned.name}"
            )
        }
    }

    fun quickAddFeature(action: QuickFeatureAction) {
        val state = _uiState.value
        val count = state.activePart.features.size + 1
        val topY = state.mesh.massProperties.boundingBox.maxY.coerceAtLeast(0f)
        val stackY = if (state.activePart.features.isEmpty()) 0f else topY - 0.5f
        val id = "feat_${System.currentTimeMillis()}"

        val newFeature = when (action) {
            QuickFeatureAction.EXTRUDE_BOX -> CadFeature(
                id = id, name = "Boss-Extrude$count (مكعب)", type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP, profile = SketchProfileType.RECTANGLE,
                offsetY = stackY, width = 36f, height = 36f, depth = 14f, bevel = 1.4f
            )
            QuickFeatureAction.EXTRUDE_CYLINDER -> CadFeature(
                id = id, name = "Boss-Extrude$count (أسطوانة)", type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP, profile = SketchProfileType.CIRCLE,
                offsetY = stackY, width = 34f, height = 34f, depth = 16f, innerDiameter = 14f, bevel = 1.2f
            )
            QuickFeatureAction.REVOLVE_SHAFT -> CadFeature(
                id = id, name = "Revolve-Boss$count (تدوير)", type = CadFeatureType.REVOLVE_BOSS,
                plane = CadPlane.FRONT, profile = SketchProfileType.CUSTOM_POLYLINE,
                offsetY = stackY, width = 38f, height = 30f, innerDiameter = 12f, sweepAngle = 360f
            )
            QuickFeatureAction.SWEPT_BOSS -> CadFeature(
                id = id, name = "Swept-Boss$count (سحب مسار)", type = CadFeatureType.SWEPT_BOSS,
                sweepPathType = SweepPathType.HELIX_SPRING,
                offsetY = stackY, width = 34f, depth = 38f, sides = 3
            )
            QuickFeatureAction.LOFTED_BOSS -> CadFeature(
                id = id, name = "Loft-Boss$count (وصل مقاطع)", type = CadFeatureType.LOFTED_BOSS,
                profile = SketchProfileType.RECTANGLE, loftTopProfile = SketchProfileType.CIRCLE,
                loftTopScale = 0.55f, offsetY = stackY, width = 36f, height = 36f, depth = 24f
            )
            QuickFeatureAction.SHELL -> CadFeature(
                id = id, name = "Shell$count (تفريغ قشري)", type = CadFeatureType.SHELL,
                wallThickness = 3.0f
            )
            QuickFeatureAction.MIRROR -> CadFeature(
                id = id, name = "Mirror$count (مرآة هندسية)", type = CadFeatureType.MIRROR_FEATURE,
                mirrorPlane = CadPlane.RIGHT, offsetX = 24f
            )
            QuickFeatureAction.RIB -> CadFeature(
                id = id, name = "Rib$count (عصب تقوية)", type = CadFeatureType.RIB,
                width = 24f, height = 24f, depth = 5f
            )
            QuickFeatureAction.BOLT_HOLES -> CadFeature(
                id = id, name = "Hole-Wizard$count (ثقوب)", type = CadFeatureType.HOLE_PATTERN,
                plane = CadPlane.TOP, profile = SketchProfileType.CIRCLE,
                holeWizardType = HoleWizardType.COUNTERBORE,
                offsetY = -0.3f, width = 7f, height = 7f, depth = 16f,
                patternCount = 4, patternRadius = 22f, isCircularPattern = true
            )
            QuickFeatureAction.SPUR_GEAR -> CadFeature(
                id = id, name = "Gear-Boss$count (ترس مسنن)", type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP, profile = SketchProfileType.SPUR_GEAR, sides = 14,
                offsetY = stackY, width = 56f, height = 56f, depth = 12f, innerDiameter = 16f, bevel = 1.0f
            )
            QuickFeatureAction.CHAMFER_FILLET -> CadFeature(
                id = id, name = "Chamfer$count (شطف حواف)", type = CadFeatureType.FILLET_CHAMFER, bevel = 1.8f
            )
            QuickFeatureAction.EXTRUDE_CUT -> CadFeature(
                id = id, name = "Cut-Extrude$count (قص)", type = CadFeatureType.EXTRUDE_CUT,
                plane = CadPlane.TOP, profile = SketchProfileType.SLOT,
                offsetY = -0.3f, width = 22f, height = 10f, depth = 18f
            )
            QuickFeatureAction.REVOLVE_CUT -> CadFeature(
                id = id, name = "Cut-Revolve$count (أخدود دائري)", type = CadFeatureType.REVOLVE_CUT,
                offsetY = 4f, width = 46f, height = 14f, sweepAngle = 360f
            )
        }

        addFeature(newFeature)
        _uiState.update {
            it.copy(
                rollbackCount = null,
                selectedFeatureId = newFeature.id,
                editingFeatureId = newFeature.id,
                statusBanner = "تمت إضافة ${newFeature.name}"
            )
        }
    }

    fun addFeature(feature: CadFeature) {
        val updated = _uiState.value.activePart.copy(features = _uiState.value.activePart.features + feature)
        applyPart(updated, recordUndo = true)
    }

    fun updateFeature(updatedFeature: CadFeature, recordUndo: Boolean = false) {
        val current = _uiState.value.activePart
        val newList = current.features.map { if (it.id == updatedFeature.id) updatedFeature else it }
        applyPart(current.copy(features = newList), recordUndo = recordUndo)
    }

    fun moveFeature(featureId: String, delta: Int) {
        val current = _uiState.value.activePart
        val idx = current.features.indexOfFirst { it.id == featureId }
        val target = idx + delta
        if (idx < 0 || target !in current.features.indices) return
        val mutable = current.features.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        applyPart(current.copy(features = mutable), recordUndo = true)
    }

    fun duplicateFeature(featureId: String) {
        val current = _uiState.value.activePart
        val orig = current.features.firstOrNull { it.id == featureId } ?: return
        val copy = orig.copy(
            id = "feat_${System.currentTimeMillis()}",
            name = "${orig.name} (نسخة)",
            offsetX = orig.offsetX + 12f
        )
        addFeature(copy)
        _uiState.update { it.copy(selectedFeatureId = copy.id, statusBanner = "تم نسخ العملية") }
    }

    fun toggleSuppressFeature(featureId: String) {
        val current = _uiState.value.activePart
        val newList = current.features.map { if (it.id == featureId) it.copy(suppressed = !it.suppressed) else it }
        applyPart(current.copy(features = newList), recordUndo = true)
    }

    fun deleteFeature(featureId: String) {
        val current = _uiState.value.activePart
        val newList = current.features.filterNot { it.id == featureId }
        applyPart(current.copy(features = newList), recordUndo = true)
        _uiState.update {
            it.copy(
                selectedFeatureId = if (it.selectedFeatureId == featureId) null else it.selectedFeatureId,
                editingFeatureId = if (it.editingFeatureId == featureId) null else it.editingFeatureId,
                statusBanner = "تم حذف العملية من شجرة التصميم"
            )
        }
    }

    fun setMaterial(material: CadMaterial) {
        applyPart(_uiState.value.activePart.copy(material = material), recordUndo = true)
        _uiState.update { it.copy(statusBanner = "تم تعيين المادة: ${material.labelAr}") }
    }

    fun renamePart(newName: String) {
        val trimmed = newName.trim().ifEmpty { return }
        applyPart(_uiState.value.activePart.copy(name = trimmed), recordUndo = false)
    }

    // --- Assembly (.SLDASM) Actions ---

    fun selectAssemblyComponent(instanceId: String?) {
        _uiState.update { it.copy(selectedAssemblyComponentId = instanceId) }
    }

    fun setAssemblyExplodeFactor(factor: Float) {
        _uiState.update { state ->
            val updatedAsm = state.assembly.copy(explodeFactor = factor.coerceIn(0f, 1f))
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(updatedAsm, state.sectionAxis, state.sectionPosition)
            state.copy(assembly = updatedAsm, mesh = asmMesh, assemblyExplodeEdges = explodeEdges)
        }
    }

    fun insertPartIntoAssembly(part: CadPart) {
        _uiState.update { state ->
            val idx = state.assembly.components.size + 1
            val comp = AssemblyComponent(
                instanceId = "asm_${System.currentTimeMillis()}",
                name = "${part.name} #$idx",
                part = part,
                offsetX = ((idx % 3) - 1) * 28f,
                offsetY = (idx * 8f).coerceAtMost(60f),
                offsetZ = 0f,
                explodeDirY = 1f,
                explodeDistance = 35f,
                mateType = MateType.COINCIDENT
            )
            val updatedAsm = state.assembly.copy(components = state.assembly.components + comp)
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(updatedAsm, state.sectionAxis, state.sectionPosition)
            state.copy(
                assembly = updatedAsm,
                mesh = asmMesh,
                assemblyExplodeEdges = explodeEdges,
                selectedAssemblyComponentId = comp.instanceId,
                statusBanner = "تم إدراج «${part.name}» في التجميع"
            )
        }
    }

    fun updateAssemblyComponent(updated: AssemblyComponent) {
        _uiState.update { state ->
            val updatedAsm = state.assembly.copy(
                components = state.assembly.components.map { if (it.instanceId == updated.instanceId) updated else it }
            )
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(updatedAsm, state.sectionAxis, state.sectionPosition)
            state.copy(assembly = updatedAsm, mesh = asmMesh, assemblyExplodeEdges = explodeEdges)
        }
    }

    fun toggleSuppressAssemblyComponent(instanceId: String) {
        _uiState.update { state ->
            val updatedAsm = state.assembly.copy(
                components = state.assembly.components.map {
                    if (it.instanceId == instanceId) it.copy(suppressed = !it.suppressed) else it
                }
            )
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(updatedAsm, state.sectionAxis, state.sectionPosition)
            state.copy(assembly = updatedAsm, mesh = asmMesh, assemblyExplodeEdges = explodeEdges)
        }
    }

    fun deleteAssemblyComponent(instanceId: String) {
        _uiState.update { state ->
            val updatedAsm = state.assembly.copy(
                components = state.assembly.components.filterNot { it.instanceId == instanceId }
            )
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(updatedAsm, state.sectionAxis, state.sectionPosition)
            state.copy(
                assembly = updatedAsm,
                mesh = asmMesh,
                assemblyExplodeEdges = explodeEdges,
                selectedAssemblyComponentId = if (state.selectedAssemblyComponentId == instanceId) null else state.selectedAssemblyComponentId
            )
        }
    }

    fun resetAssembly() {
        _uiState.update { state ->
            val fresh = CadTemplates.defaultAssembly()
            val (asmMesh, explodeEdges) = CadMeshBuilder.buildAssemblyMesh(fresh, state.sectionAxis, state.sectionPosition)
            state.copy(
                assembly = fresh,
                mesh = asmMesh,
                assemblyExplodeEdges = explodeEdges,
                selectedAssemblyComponentId = null,
                statusBanner = "تمت استعادة التجميع القياسي"
            )
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(_uiState.value.activePart)
        applyPart(prev, recordUndo = false, clearRedo = false)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.activePart)
        applyPart(next, recordUndo = false, clearRedo = false)
    }

    fun saveCurrentPart() {
        val part = _uiState.value.activePart
        viewModelScope.launch {
            val savedId = repository.savePart(part)
            _uiState.update {
                it.copy(
                    activePart = it.activePart.copy(id = savedId),
                    statusBanner = "تم حفظ «${part.name}» بنجاح"
                )
            }
        }
    }

    fun loadPart(part: CadPart) {
        undoStack.clear()
        redoStack.clear()
        applyPart(part, recordUndo = false)
        _uiState.update {
            it.copy(
                workspaceMode = CadWorkspaceMode.PART,
                selectedFeatureId = null,
                editingFeatureId = null,
                rollbackCount = null,
                sectionAxis = SectionAxis.NONE,
                activeRibbonTab = RibbonTab.FEATURES,
                statusBanner = "تم فتح «${part.name}»"
            )
        }
        fitToView()
    }

    fun loadDraftingPreset(preset: CadTemplates.TechnicalDraftingPreset) {
        undoStack.clear()
        redoStack.clear()
        val rebuilt = CadMeshBuilder.buildPartMesh(preset.part)
        _uiState.update {
            it.copy(
                workspaceMode = CadWorkspaceMode.DRAWING,
                activePart = preset.part,
                mesh = rebuilt,
                assemblyExplodeEdges = emptyList(),
                selectedFeatureId = null,
                editingFeatureId = null,
                rollbackCount = null,
                sectionAxis = SectionAxis.NONE,
                canUndo = false,
                canRedo = false,
                statusBanner = "تم تطبيق: ${preset.titleAr}"
            )
        }
    }

    fun createPartFromTemplate(template: CadPart) {
        val fresh = template.copy(id = 0L, updatedAt = System.currentTimeMillis())
        viewModelScope.launch {
            val newId = repository.savePart(fresh)
            loadPart(fresh.copy(id = newId))
        }
    }

    fun deleteSavedPart(partId: Long) {
        viewModelScope.launch {
            repository.deletePart(partId)
            _uiState.update { it.copy(statusBanner = "تم حذف المشروع") }
        }
    }

    fun clearStatusBanner() = _uiState.update { it.copy(statusBanner = null) }

    private fun applyPart(part: CadPart, recordUndo: Boolean, clearRedo: Boolean = true) {
        if (recordUndo) {
            undoStack.addLast(_uiState.value.activePart)
            if (undoStack.size > 30) undoStack.removeFirst()
            if (clearRedo) redoStack.clear()
        }
        _uiState.update { state ->
            val rebuilt = CadMeshBuilder.buildPartMesh(
                part, state.sectionAxis, state.sectionPosition, state.rollbackCount
            )
            state.copy(
                activePart = part,
                mesh = if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) state.mesh else rebuilt,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun rebuildActiveMesh(
        state: CadUiState,
        axis: SectionAxis,
        pos: Float,
        rollback: Int?
    ): Pair<CadMesh, List<MeshEdge>> {
        return if (state.workspaceMode == CadWorkspaceMode.ASSEMBLY) {
            CadMeshBuilder.buildAssemblyMesh(state.assembly, axis, pos)
        } else {
            CadMeshBuilder.buildPartMesh(state.activePart, axis, pos, rollback) to emptyList()
        }
    }
}

class CadViewModelFactory(
    private val repository: CadRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CadViewModel::class.java)) {
            return CadViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
