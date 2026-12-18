package com.example.cad.engine

import androidx.compose.ui.graphics.Color

enum class CadWorkspaceMode(val labelAr: String, val ext: String) {
    PART("تصميم قطعة", ".SLDPRT"),
    ASSEMBLY("تجميع أجزاء", ".SLDASM"),
    DRAWING("مخطط هندسي", ".SLDDRW")
}

enum class CadPlane(val labelAr: String, val code: String) {
    TOP("المستوى العلوي (Top)", "TOP"),
    FRONT("المستوى الأمامي (Front)", "FRONT"),
    RIGHT("المستوى الأيمن (Right)", "RIGHT")
}

enum class DisplayStyle(val labelAr: String) {
    SHADED_WITH_EDGES("مظلل مع الحواف"),
    SHADED("مظلل فقط"),
    HIDDEN_LINES("خطوط مخفية (HLR)"),
    WIREFRAME("إطار سلكي"),
    XRAY("شفاف هندسي")
}

enum class SurfaceAnalysisMode(val labelAr: String) {
    NONE("عادي"),
    DRAFT_ANGLE("تحليل السحب (Draft)"),
    ZEBRA_STRIPES("خطوط زيبرا (Zebra)"),
    CURVATURE("تحليل الانحناء")
}

enum class SectionAxis(val labelAr: String) {
    NONE("بدون مقطع"),
    X("مقطع محور X"),
    Y("مقطع محور Y"),
    Z("مقطع محور Z")
}

enum class ProjectionStandard(val labelAr: String, val code: String) {
    THIRD_ANGLE("إسقاط أمريكي (Third Angle)", "ISO-A"),
    FIRST_ANGLE("إسقاط أوروبي (First Angle)", "ISO-E")
}

enum class DrawingScale(val label: String, val factor: Float) {
    HALF("1:2", 0.65f),
    ONE_TO_ONE("1:1", 1.0f),
    DOUBLE("2:1", 1.45f)
}

enum class HoleWizardType(val labelAr: String) {
    SIMPLE("ثقب بسيط"),
    COUNTERBORE("ثقب غاطس (Counterbore)"),
    COUNTERSINK("ثقب مخروطي (Countersink)")
}

enum class SweepPathType(val labelAr: String) {
    HELIX_SPRING("مسار حلزوني (نابض)"),
    CURVED_PIPE("مسار منحني S"),
    L_ELBOW("كوع بزاوية 90°")
}

enum class CadMaterial(
    val labelAr: String,
    val specCode: String,
    val densityGPerCm3: Float,
    val baseColor: Color,
    val specularStrength: Float,
    val shininess: Float
) {
    STEEL(
        labelAr = "فولاذ مقاوم للصدأ",
        specCode = "AISI 304",
        densityGPerCm3 = 8.00f,
        baseColor = Color(0xFFB4C2D0),
        specularStrength = 0.65f,
        shininess = 28f
    ),
    ALUMINUM(
        labelAr = "ألمنيوم صناعي",
        specCode = "6061-T6",
        densityGPerCm3 = 2.70f,
        baseColor = Color(0xFFC8D6E5),
        specularStrength = 0.55f,
        shininess = 22f
    ),
    TITANIUM(
        labelAr = "تيتانيوم هندسي",
        specCode = "Ti-6Al-4V",
        densityGPerCm3 = 4.43f,
        baseColor = Color(0xFF8E9AA8),
        specularStrength = 0.50f,
        shininess = 20f
    ),
    BRASS(
        labelAr = "نحاس أصفر",
        specCode = "C36000",
        densityGPerCm3 = 8.50f,
        baseColor = Color(0xFFD9AE5F),
        specularStrength = 0.72f,
        shininess = 32f
    ),
    COPPER(
        labelAr = "نحاس أحمر",
        specCode = "C11000",
        densityGPerCm3 = 8.96f,
        baseColor = Color(0xFFD97757),
        specularStrength = 0.70f,
        shininess = 30f
    ),
    ANODIZED_BLUE(
        labelAr = "ألمنيوم مؤكسد أزرق",
        specCode = "7075-Blue",
        densityGPerCm3 = 2.81f,
        baseColor = Color(0xFF4BA3D9),
        specularStrength = 0.58f,
        shininess = 24f
    ),
    ABS_PLASTIC(
        labelAr = "بلاستيك هندسي",
        specCode = "ABS",
        densityGPerCm3 = 1.05f,
        baseColor = Color(0xFFE07A48),
        specularStrength = 0.25f,
        shininess = 10f
    ),
    CARBON_FIBER(
        labelAr = "ألياف كربونية",
        specCode = "CFRP",
        densityGPerCm3 = 1.60f,
        baseColor = Color(0xFF334155),
        specularStrength = 0.42f,
        shininess = 18f
    )
}

enum class SketchProfileType(val labelAr: String) {
    RECTANGLE("مستطيل"),
    CIRCLE("دائرة"),
    POLYGON("مضلع منتظم"),
    SLOT("فتحة طولية"),
    SPUR_GEAR("ترس مسنن"),
    L_BRACKET("زاوية L"),
    CUSTOM_POLYLINE("رسم حر")
}

enum class CadFeatureType(val labelAr: String) {
    EXTRUDE_BOSS("بثق مجسم"),
    EXTRUDE_CUT("قص بالبثق / ثقب"),
    REVOLVE_BOSS("تدوير حول محور"),
    REVOLVE_CUT("قص بالتدوير"),
    SWEPT_BOSS("سحب على مسار (Sweep)"),
    LOFTED_BOSS("وصل مقاطع (Loft)"),
    SHELL("تفريغ قشري (Shell)"),
    MIRROR_FEATURE("مرآة هندسية (Mirror)"),
    RIB("عصب تقوية (Rib)"),
    HOLE_PATTERN("معالج الثقوب (Hole Wizard)"),
    FILLET_CHAMFER("شطف / تنعيم حواف")
}

data class CadFeature(
    val id: String,
    val name: String,
    val type: CadFeatureType,
    val plane: CadPlane = CadPlane.TOP,
    val profile: SketchProfileType = SketchProfileType.RECTANGLE,
    val suppressed: Boolean = false,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val width: Float = 40f,
    val height: Float = 40f,
    val depth: Float = 16f,
    val innerDiameter: Float = 0f,
    val bevel: Float = 1.5f,
    val draftAngle: Float = 0f,
    val sides: Int = 6,
    val sweepAngle: Float = 360f,
    val patternCount: Int = 1,
    val patternRadius: Float = 22f,
    val patternSpacing: Float = 18f,
    val isCircularPattern: Boolean = true,
    val wallThickness: Float = 2.5f,
    val loftTopScale: Float = 0.55f,
    val loftTopProfile: SketchProfileType = SketchProfileType.CIRCLE,
    val sweepPathType: SweepPathType = SweepPathType.CURVED_PIPE,
    val holeWizardType: HoleWizardType = HoleWizardType.SIMPLE,
    val mirrorPlane: CadPlane = CadPlane.RIGHT,
    val cornerFillet2D: Float = 0f,
    val customPoints: List<Vec2> = emptyList()
)

data class CadPart(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val material: CadMaterial = CadMaterial.STEEL,
    val features: List<CadFeature> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MeshTriangle(
    val v0: Vec3,
    val v1: Vec3,
    val v2: Vec3,
    val normal: Vec3,
    val featureId: String,
    val isCutSurface: Boolean = false
)

data class MeshEdge(
    val a: Vec3,
    val b: Vec3,
    val featureId: String,
    val isCutEdge: Boolean = false
)

data class BoundingBox3D(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val sizeX: Float get() = (maxX - minX).coerceAtLeast(0f)
    val sizeY: Float get() = (maxY - minY).coerceAtLeast(0f)
    val sizeZ: Float get() = (maxZ - minZ).coerceAtLeast(0f)
    val center: Vec3 get() = Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
}

data class MassProperties(
    val volumeCm3: Float,
    val surfaceAreaCm2: Float,
    val massGrams: Float,
    val triangleCount: Int,
    val boundingBox: BoundingBox3D,
    val centerOfMass: Vec3
)

data class CadMesh(
    val triangles: List<MeshTriangle>,
    val edges: List<MeshEdge>,
    val massProperties: MassProperties
)

// --- SolidWorks Assembly (.SLDASM) Models ---

enum class MateType(val labelAr: String) {
    CONCENTRIC("متحد المركز (Concentric)"),
    COINCIDENT("متطابق (Coincident)"),
    DISTANCE("مسافة محددة (Distance)"),
    FIXED("مثبت (Fixed)")
}

data class AssemblyComponent(
    val instanceId: String,
    val name: String,
    val part: CadPart,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val explodeDirX: Float = 0f,
    val explodeDirY: Float = 1f,
    val explodeDirZ: Float = 0f,
    val explodeDistance: Float = 38f,
    val mateType: MateType = MateType.COINCIDENT,
    val isFixed: Boolean = false,
    val suppressed: Boolean = false
)

data class CadAssembly(
    val name: String = "تجميع ميكانيكي رئيسي",
    val components: List<AssemblyComponent> = emptyList(),
    val explodeFactor: Float = 0f
)

data class MeasurePointPair(
    val first: Vec3? = null,
    val second: Vec3? = null
) {
    val distanceMm: Float?
        get() = if (first != null && second != null) (second - first).length() else null
}
