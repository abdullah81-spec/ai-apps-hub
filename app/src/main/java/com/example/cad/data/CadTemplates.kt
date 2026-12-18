package com.example.cad.data

import com.example.cad.engine.AssemblyComponent
import com.example.cad.engine.CadAssembly
import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadPart
import com.example.cad.engine.CadPlane
import com.example.cad.engine.HoleWizardType
import com.example.cad.engine.MateType
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.SweepPathType
import com.example.cad.engine.Vec2

object CadTemplates {

    fun mountingFlange(): CadPart = CadPart(
        name = "شفة تثبيت صناعية",
        description = "شفة محورية بـ 6 ثقوب براغي غاطسة وتجويف مركزي",
        material = CadMaterial.STEEL,
        features = listOf(
            CadFeature(
                id = "flange_base",
                name = "Boss-Extrude1 (القرص الأساسي)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                width = 76f,
                height = 76f,
                depth = 12f,
                innerDiameter = 26f,
                bevel = 1.6f
            ),
            CadFeature(
                id = "flange_hub",
                name = "Boss-Extrude2 (المحور البارز)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                offsetY = 11.5f,
                width = 44f,
                height = 44f,
                depth = 24f,
                innerDiameter = 26f,
                bevel = 1.4f,
                draftAngle = 3f
            ),
            CadFeature(
                id = "flange_collar",
                name = "Boss-Extrude3 (الطوق العلوي)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.POLYGON,
                sides = 6,
                offsetY = 34.5f,
                width = 38f,
                height = 38f,
                depth = 8f,
                innerDiameter = 26f,
                bevel = 1.0f
            ),
            CadFeature(
                id = "flange_bolts",
                name = "Hole-Wizard1 (6 ثقوب غاطسة)",
                type = CadFeatureType.HOLE_PATTERN,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                holeWizardType = HoleWizardType.COUNTERBORE,
                offsetY = -0.3f,
                width = 8.0f,
                height = 8.0f,
                depth = 12.6f,
                patternCount = 6,
                patternRadius = 29f,
                isCircularPattern = true
            )
        )
    )

    fun spurGear(): CadPart = CadPart(
        name = "ترس نقل حركة مسنن",
        description = "ترس بـ 16 سناً مع تجويف عمود وثقوب تخفيف",
        material = CadMaterial.BRASS,
        features = listOf(
            CadFeature(
                id = "gear_body",
                name = "Gear-Extrude1 (جسم الترس)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.SPUR_GEAR,
                sides = 16,
                width = 70f,
                height = 70f,
                depth = 14f,
                innerDiameter = 18f,
                bevel = 1.1f
            ),
            CadFeature(
                id = "gear_hub",
                name = "Boss-Extrude2 (محور الارتكاز)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                offsetY = 13.5f,
                width = 30f,
                height = 30f,
                depth = 10f,
                innerDiameter = 18f,
                bevel = 1.2f
            ),
            CadFeature(
                id = "gear_holes",
                name = "Hole-Pattern1 (ثقوب التخفيف)",
                type = CadFeatureType.HOLE_PATTERN,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                offsetY = -0.3f,
                width = 9f,
                height = 9f,
                depth = 14.6f,
                patternCount = 5,
                patternRadius = 22f,
                isCircularPattern = true
            )
        )
    )

    fun steppedShaft(): CadPart = CadPart(
        name = "عمود دوّار متدرج",
        description = "بكرة وعمود ميكانيكي منتج بعملية التدوير Revolve",
        material = CadMaterial.TITANIUM,
        features = listOf(
            CadFeature(
                id = "shaft_revolve",
                name = "Revolve-Boss1 (التدوير الأساسي)",
                type = CadFeatureType.REVOLVE_BOSS,
                plane = CadPlane.FRONT,
                profile = SketchProfileType.CUSTOM_POLYLINE,
                width = 56f,
                height = 54f,
                sweepAngle = 360f,
                customPoints = listOf(
                    Vec2(8f, 0f),
                    Vec2(28f, 0f),
                    Vec2(28f, 10f),
                    Vec2(17f, 14f),
                    Vec2(17f, 28f),
                    Vec2(25f, 32f),
                    Vec2(25f, 40f),
                    Vec2(14f, 44f),
                    Vec2(14f, 54f),
                    Vec2(8f, 54f)
                )
            ),
            CadFeature(
                id = "shaft_nut",
                name = "Boss-Extrude2 (صامولة سداسية)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.POLYGON,
                sides = 6,
                offsetY = 53.5f,
                width = 24f,
                height = 24f,
                depth = 9f,
                innerDiameter = 14f,
                bevel = 1.2f
            )
        )
    )

    fun loftedNozzle(): CadPart = CadPart(
        name = "فوهة انتقال هوائية (Loft)",
        description = "قطعة انتقالية من قاعدة مربعة إلى فوهة دائرية مع علبة قشرية",
        material = CadMaterial.ANODIZED_BLUE,
        features = listOf(
            CadFeature(
                id = "nozzle_base",
                name = "Boss-Extrude1 (قاعدة التثبيت)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.RECTANGLE,
                width = 58f,
                height = 58f,
                depth = 8f,
                bevel = 1.4f
            ),
            CadFeature(
                id = "nozzle_loft",
                name = "Loft-Boss1 (وصل مربع إلى دائرة)",
                type = CadFeatureType.LOFTED_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.RECTANGLE,
                loftTopProfile = SketchProfileType.CIRCLE,
                loftTopScale = 0.56f,
                offsetY = 7.5f,
                width = 48f,
                height = 48f,
                depth = 34f
            ),
            CadFeature(
                id = "nozzle_bolts",
                name = "Hole-Wizard1 (ثقوب الزوايا)",
                type = CadFeatureType.HOLE_PATTERN,
                plane = CadPlane.TOP,
                holeWizardType = HoleWizardType.COUNTERSINK,
                offsetY = -0.3f,
                width = 6.5f,
                height = 6.5f,
                depth = 8.6f,
                patternCount = 4,
                patternRadius = 28f
            )
        )
    )

    fun helicalSpring(): CadPart = CadPart(
        name = "نابض حلزوني صناعي (Sweep)",
        description = "نابض ضغط ميكانيكي منتج بالسحب على مسار حلزوني",
        material = CadMaterial.COPPER,
        features = listOf(
            CadFeature(
                id = "spring_sweep",
                name = "Swept-Boss1 (مسار حلزوني)",
                type = CadFeatureType.SWEPT_BOSS,
                sweepPathType = SweepPathType.HELIX_SPRING,
                width = 42f,
                depth = 52f,
                sides = 4
            )
        )
    )

    fun lBracketMount(): CadPart = CadPart(
        name = "حامل محرك زاوية L",
        description = "دعامة هيكلية مع عصب تقوية وثقوب تثبيت",
        material = CadMaterial.ALUMINUM,
        features = listOf(
            CadFeature(
                id = "bracket_body",
                name = "Boss-Extrude1 (جسم الحامل L)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.FRONT,
                profile = SketchProfileType.L_BRACKET,
                offsetZ = -22f,
                width = 58f,
                height = 52f,
                depth = 44f,
                bevel = 1.6f
            ),
            CadFeature(
                id = "bracket_rib",
                name = "Rib1 (عصب تقوية)",
                type = CadFeatureType.RIB,
                offsetX = -13f,
                offsetY = -12f,
                offsetZ = 0f,
                width = 28f,
                height = 28f,
                depth = 6f
            ),
            CadFeature(
                id = "bracket_slots",
                name = "Cut-Extrude1 (فتحة التثبيت)",
                type = CadFeatureType.EXTRUDE_CUT,
                plane = CadPlane.TOP,
                profile = SketchProfileType.SLOT,
                offsetX = 12f,
                offsetY = -26.5f,
                offsetZ = 14f,
                width = 16f,
                height = 7f,
                depth = 16f,
                patternCount = 1
            )
        )
    )

    fun blankPart(): CadPart = CadPart(
        name = "قطعة هندسية جديدة",
        description = "لوح أساسي جاهز للرسم والتعديل",
        material = CadMaterial.ALUMINUM,
        features = listOf(
            CadFeature(
                id = "base_plate",
                name = "Boss-Extrude1 (القاعدة)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.RECTANGLE,
                width = 60f,
                height = 44f,
                depth = 14f,
                bevel = 1.5f
            )
        )
    )

    fun hexBoltHardware(): CadPart = CadPart(
        name = "برغي سداسي M8",
        description = "عنصر تثبيت قياسي ISO 4017",
        material = CadMaterial.STEEL,
        features = listOf(
            CadFeature(
                id = "bolt_head",
                name = "Hex-Head",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.POLYGON,
                sides = 6,
                width = 14f,
                height = 14f,
                depth = 6f,
                bevel = 0.8f
            ),
            CadFeature(
                id = "bolt_shank",
                name = "Shaft",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                offsetY = -14f,
                width = 8f,
                height = 8f,
                depth = 14.5f,
                bevel = 0.5f
            )
        )
    )

    fun ballBearingHardware(): CadPart = CadPart(
        name = "رولمان بلي 608",
        description = "محمل كروي صناعي",
        material = CadMaterial.TITANIUM,
        features = listOf(
            CadFeature(
                id = "bearing_ring",
                name = "Outer-Race",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.CIRCLE,
                width = 30f,
                height = 30f,
                depth = 9f,
                innerDiameter = 16f,
                bevel = 0.8f
            )
        )
    )

    fun defaultAssembly(): CadAssembly = CadAssembly(
        name = "مجموعة ناقل الحركة (Gearbox Sub-Assembly)",
        explodeFactor = 0f,
        components = listOf(
            AssemblyComponent(
                instanceId = "asm_flange",
                name = "شفة التثبيت السفلية",
                part = mountingFlange(),
                offsetX = 0f,
                offsetY = 0f,
                offsetZ = 0f,
                explodeDirY = -1f,
                explodeDistance = 24f,
                mateType = MateType.FIXED,
                isFixed = true
            ),
            AssemblyComponent(
                instanceId = "asm_bearing",
                name = "محمل كروي 608",
                part = ballBearingHardware(),
                offsetX = 0f,
                offsetY = 43f,
                offsetZ = 0f,
                explodeDirY = 1f,
                explodeDistance = 22f,
                mateType = MateType.CONCENTRIC
            ),
            AssemblyComponent(
                instanceId = "asm_gear",
                name = "ترس نقل الحركة الرئيسي",
                part = spurGear(),
                offsetX = 0f,
                offsetY = 52.5f,
                offsetZ = 0f,
                explodeDirY = 1f,
                explodeDistance = 48f,
                mateType = MateType.CONCENTRIC
            ),
            AssemblyComponent(
                instanceId = "asm_bolt_1",
                name = "برغي تثبيت M8 #1",
                part = hexBoltHardware(),
                offsetX = 29f,
                offsetY = 12f,
                offsetZ = 0f,
                explodeDirX = 0.4f,
                explodeDirY = 1f,
                explodeDistance = 36f,
                mateType = MateType.CONCENTRIC
            ),
            AssemblyComponent(
                instanceId = "asm_bolt_2",
                name = "برغي تثبيت M8 #2",
                part = hexBoltHardware(),
                offsetX = -29f,
                offsetY = 12f,
                offsetZ = 0f,
                explodeDirX = -0.4f,
                explodeDirY = 1f,
                explodeDistance = 36f,
                mateType = MateType.CONCENTRIC
            )
        )
    )

    data class TechnicalDraftingPreset(
        val id: String,
        val titleAr: String,
        val techniqueTag: String,
        val tipAr: String,
        val showSectionHatch: Boolean,
        val showHiddenLines: Boolean,
        val showGdtTolerances: Boolean,
        val part: CadPart
    )

    fun bearingHousingDraftingModel(): CadPart = CadPart(
        name = "بيت محمل (نموذج قطع وتهشير)",
        description = "نموذج تكنيك رسم: قطاع نصفي مهشّر 45° مع ثقوب تثبيت ومحاور تناظر",
        material = CadMaterial.STEEL,
        features = listOf(
            CadFeature(
                id = "bh_base",
                name = "Base-Plate (القاعدة)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.TOP,
                profile = SketchProfileType.RECTANGLE,
                width = 82f,
                height = 50f,
                depth = 12f,
                cornerFillet2D = 5f,
                bevel = 1.2f
            ),
            CadFeature(
                id = "bh_cylinder",
                name = "Housing-Cylinder (جسم المحمل)",
                type = CadFeatureType.EXTRUDE_BOSS,
                plane = CadPlane.FRONT,
                profile = SketchProfileType.CIRCLE,
                offsetY = 30f,
                offsetZ = -20f,
                width = 44f,
                height = 44f,
                depth = 40f,
                innerDiameter = 22f,
                bevel = 1.2f
            ),
            CadFeature(
                id = "bh_rib_r",
                name = "Rib-Right (عصب يمين)",
                type = CadFeatureType.RIB,
                offsetX = 18f,
                offsetY = 11.5f,
                width = 20f,
                height = 24f,
                depth = 7f
            ),
            CadFeature(
                id = "bh_holes",
                name = "Mount-Holes (ثقوب التثبيت)",
                type = CadFeatureType.HOLE_PATTERN,
                plane = CadPlane.TOP,
                holeWizardType = HoleWizardType.COUNTERBORE,
                offsetY = -0.3f,
                width = 8f,
                height = 8f,
                depth = 12.6f,
                patternCount = 2,
                patternRadius = 31f
            )
        )
    )

    val draftingTechniquePresets: List<TechnicalDraftingPreset> = listOf(
        TechnicalDraftingPreset(
            id = "draft_section_hatch",
            titleAr = "تكنيك القطاع والتهشير 45°",
            techniqueTag = "HALF-SECTION",
            tipAr = "يعرض التجاويف الداخلية عبر خطوط التهشير المائلة بزاوية 45° وإظهار خطوط المركز.",
            showSectionHatch = true,
            showHiddenLines = true,
            showGdtTolerances = true,
            part = bearingHousingDraftingModel()
        ),
        TechnicalDraftingPreset(
            id = "draft_gdt_shaft",
            titleAr = "تكنيك التفاوتات والأقطار",
            techniqueTag = "GD&T ±0.02",
            tipAr = "يركز على أبعاد الأعمدة المتدرجة ورموز التوازي والتركيز والخشونة السطحية Ra.",
            showSectionHatch = false,
            showHiddenLines = true,
            showGdtTolerances = true,
            part = steppedShaft()
        ),
        TechnicalDraftingPreset(
            id = "draft_pcd_flange",
            titleAr = "تكنيك دوائر الثقوب (PCD)",
            techniqueTag = "BOLT CIRCLE",
            tipAr = "يبرز دائرة خطوة البراغي المرجعية وأبعاد الثقوب الغاطسة القياسية.",
            showSectionHatch = true,
            showHiddenLines = true,
            showGdtTolerances = true,
            part = mountingFlange()
        ),
        TechnicalDraftingPreset(
            id = "draft_ortho_bracket",
            titleAr = "تكنيك المساقط الثلاثة والأعصاب",
            techniqueTag = "3-VIEW ORTHO",
            tipAr = "يوضح إسقاط الأسطح المائلة وأعصاب التقوية في المساقط الأمامي والعلوي والأيمن.",
            showSectionHatch = false,
            showHiddenLines = true,
            showGdtTolerances = false,
            part = lBracketMount()
        )
    )

    val allTemplates: List<CadPart> = listOf(
        mountingFlange(),
        bearingHousingDraftingModel(),
        spurGear(),
        steppedShaft(),
        loftedNozzle(),
        helicalSpring(),
        lBracketMount(),
        blankPart()
    )
}
