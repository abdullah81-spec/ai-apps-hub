package com.example

import com.example.cad.data.CadTemplates
import com.example.cad.engine.CadExporter
import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadMeshBuilder
import com.example.cad.engine.CadPart
import com.example.cad.engine.CadPlane
import com.example.cad.engine.SectionAxis
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.SweepPathType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CadEngineUnitTest {

    @Test
    fun allTemplatesGenerateValidMeshesAndMassProperties() {
        for (template in CadTemplates.allTemplates) {
            val mesh = CadMeshBuilder.buildPartMesh(template)
            assertTrue("Expected triangles for ${template.name}", mesh.triangles.isNotEmpty())
            assertTrue("Expected feature edges for ${template.name}", mesh.edges.isNotEmpty())
            assertTrue("Expected positive volume for ${template.name}", mesh.massProperties.volumeCm3 > 0f)
            assertTrue("Expected positive mass for ${template.name}", mesh.massProperties.massGrams > 0f)
        }
    }

    @Test
    fun sectionSlicingClipsGeometryCleanly() {
        val part = CadTemplates.mountingFlange()
        val fullMesh = CadMeshBuilder.buildPartMesh(part)
        val slicedMesh = CadMeshBuilder.buildPartMesh(part, SectionAxis.X, 0f)
        assertTrue("Sliced mesh should remain non-empty", slicedMesh.triangles.isNotEmpty())
        assertTrue(
            "All sliced vertices must respect X <= 0.01",
            slicedMesh.triangles.all { it.v0.x <= 0.01f && it.v1.x <= 0.01f && it.v2.x <= 0.01f }
        )
        assertTrue(fullMesh.triangles.size != slicedMesh.triangles.size)
    }

    @Test
    fun advancedSolidWorksFeaturesSweepLoftShellMirrorRibWork() {
        val part = CadPart(
            name = "TestSolidWorksPart",
            features = listOf(
                CadFeature(
                    id = "f1",
                    name = "Base",
                    type = CadFeatureType.EXTRUDE_BOSS,
                    profile = SketchProfileType.RECTANGLE,
                    width = 40f,
                    height = 40f,
                    depth = 16f
                ),
                CadFeature(
                    id = "f2",
                    name = "Shell",
                    type = CadFeatureType.SHELL,
                    wallThickness = 3f
                ),
                CadFeature(
                    id = "f3",
                    name = "Loft",
                    type = CadFeatureType.LOFTED_BOSS,
                    offsetY = 16f,
                    width = 30f,
                    height = 30f,
                    depth = 20f,
                    loftTopProfile = SketchProfileType.CIRCLE,
                    loftTopScale = 0.6f
                ),
                CadFeature(
                    id = "f4",
                    name = "Sweep",
                    type = CadFeatureType.SWEPT_BOSS,
                    sweepPathType = SweepPathType.HELIX_SPRING,
                    width = 24f,
                    depth = 28f,
                    sides = 3
                ),
                CadFeature(
                    id = "f5",
                    name = "Rib",
                    type = CadFeatureType.RIB,
                    width = 18f,
                    height = 18f,
                    depth = 5f
                ),
                CadFeature(
                    id = "f6",
                    name = "Mirror",
                    type = CadFeatureType.MIRROR_FEATURE,
                    mirrorPlane = CadPlane.RIGHT,
                    offsetX = 30f
                )
            )
        )

        val full = CadMeshBuilder.buildPartMesh(part)
        val rolledBack = CadMeshBuilder.buildPartMesh(part, rollbackCount = 1)
        val mirrored = CadMeshBuilder.buildPartMesh(part, rollbackCount = 6)
        assertTrue("Full SolidWorks part should have rich geometry", full.triangles.size > rolledBack.triangles.size * 2)
        assertEquals(full.triangles.size, mirrored.triangles.size)
    }

    @Test
    fun assemblyExplodedViewAndExportersProduceValidOutputs() {
        val asm = CadTemplates.defaultAssembly().copy(explodeFactor = 0.8f)
        val (asmMesh, explodeTrails) = CadMeshBuilder.buildAssemblyMesh(asm)
        assertTrue("Assembly mesh must have triangles", asmMesh.triangles.isNotEmpty())
        assertTrue("Exploded assembly must generate explode trail lines", explodeTrails.isNotEmpty())
        assertTrue("Assembly mass must be positive", asmMesh.massProperties.massGrams > 0f)

        val mesh = CadMeshBuilder.buildPartMesh(CadTemplates.spurGear())
        val stl = CadExporter.buildAsciiStl("SpurGear", mesh)
        val obj = CadExporter.buildWavefrontObj("SpurGear", mesh)
        val dxf = CadExporter.buildDxf2D("SpurGear", mesh)
        assertTrue(stl.startsWith("solid SpurGear"))
        assertTrue(stl.contains("facet normal"))
        assertTrue(stl.trimEnd().endsWith("endsolid SpurGear"))
        assertTrue(obj.contains("o SpurGear"))
        assertTrue(obj.contains("f 1 2 3"))
        assertTrue(dxf.contains("FRONT_VIEW") && dxf.contains("TOP_VIEW") && dxf.trimEnd().endsWith("EOF"))
    }

    @Test
    fun technicalDraftingPresetsAndCornerFilletWork() {
        assertTrue(CadTemplates.draftingTechniquePresets.size >= 4)
        for (preset in CadTemplates.draftingTechniquePresets) {
            val mesh = CadMeshBuilder.buildPartMesh(preset.part)
            assertTrue("Preset ${preset.id} must produce triangles", mesh.triangles.isNotEmpty())
            assertTrue("Preset ${preset.id} must produce edges", mesh.edges.isNotEmpty())
            assertTrue("Preset ${preset.id} must have positive volume", mesh.massProperties.volumeCm3 > 0f)
        }

        val sharpFeature = CadFeature(
            id = "sharp_rect",
            name = "Sharp",
            type = CadFeatureType.EXTRUDE_BOSS,
            profile = SketchProfileType.RECTANGLE,
            width = 60f,
            height = 40f,
            depth = 10f,
            cornerFillet2D = 0f
        )
        val filletedFeature = sharpFeature.copy(cornerFillet2D = 6f)

        val sharpMesh = CadMeshBuilder.buildPartMesh(CadPart(name = "Sharp", features = listOf(sharpFeature)))
        val filletedMesh = CadMeshBuilder.buildPartMesh(CadPart(name = "Filleted", features = listOf(filletedFeature)))
        assertTrue(
            "2D corner fillet should add arc segments and produce finer geometry",
            filletedMesh.triangles.size > sharpMesh.triangles.size
        )
        assertTrue(
            "Filleted rectangle should have slightly less volume than sharp rectangle",
            filletedMesh.massProperties.volumeCm3 < sharpMesh.massProperties.volumeCm3
        )
    }
}
