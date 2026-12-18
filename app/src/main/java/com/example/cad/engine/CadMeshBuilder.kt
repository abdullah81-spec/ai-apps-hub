package com.example.cad.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object CadMeshBuilder {

    fun buildPartMesh(
        part: CadPart,
        sectionAxis: SectionAxis = SectionAxis.NONE,
        sectionPosition: Float = 0f,
        rollbackCount: Int? = null
    ): CadMesh {
        val featuresInScope = if (rollbackCount != null) {
            part.features.take(rollbackCount.coerceIn(0, part.features.size))
        } else {
            part.features
        }
        val activeFeatures = featuresInScope.filter { !it.suppressed }

        val globalBevelBoost = activeFeatures
            .filter { it.type == CadFeatureType.FILLET_CHAMFER }
            .sumOf { it.bevel.toDouble() }
            .toFloat()

        val allTriangles = mutableListOf<MeshTriangle>()
        val allEdges = mutableListOf<MeshEdge>()
        var subtractiveVolumeMm3 = 0.0

        for (feature in activeFeatures) {
            when (feature.type) {
                CadFeatureType.EXTRUDE_BOSS -> {
                    val effectiveBevel = (feature.bevel + globalBevelBoost)
                        .coerceAtMost(min(feature.width, feature.height) * 0.18f)
                        .coerceAtMost(feature.depth * 0.35f)
                    buildPatternedExtrusion(
                        feature = feature.copy(bevel = effectiveBevel),
                        isCut = false,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                }

                CadFeatureType.EXTRUDE_CUT -> {
                    buildPatternedExtrusion(
                        feature = feature.copy(bevel = 0.4f),
                        isCut = true,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                    val radius = (feature.width * 0.5f).coerceAtLeast(1f)
                    val cutArea = when (feature.profile) {
                        SketchProfileType.CIRCLE -> PI * radius * radius
                        else -> feature.width.toDouble() * feature.height.toDouble()
                    }
                    subtractiveVolumeMm3 += cutArea * feature.depth * feature.patternCount.coerceAtLeast(1)
                }

                CadFeatureType.HOLE_PATTERN -> {
                    val holeCount = feature.patternCount.coerceIn(1, 24)
                    val holeDiam = feature.width.coerceIn(2f, 40f)
                    val boltRadius = feature.patternRadius.coerceAtLeast(0f)
                    val holeDepth = feature.depth.coerceAtLeast(2f)
                    for (i in 0 until holeCount) {
                        val angle = (2.0 * PI * i / holeCount).toFloat()
                        val hx = if (holeCount > 1 && boltRadius > 0.1f) cos(angle) * boltRadius else 0f
                        val hz = if (holeCount > 1 && boltRadius > 0.1f) sin(angle) * boltRadius else 0f
                        val instance = feature.copy(
                            profile = SketchProfileType.CIRCLE,
                            width = holeDiam,
                            height = holeDiam,
                            depth = holeDepth,
                            bevel = (holeDiam * 0.12f).coerceAtMost(1.4f),
                            offsetX = feature.offsetX + hx,
                            offsetZ = feature.offsetZ + hz,
                            patternCount = 1
                        )
                        buildExtrusionInstance(
                            feature = instance,
                            isCut = true,
                            outTriangles = allTriangles,
                            outEdges = allEdges
                        )
                        // Hole Wizard stepped top feature (Counterbore or Countersink)
                        when (feature.holeWizardType) {
                            HoleWizardType.COUNTERBORE -> {
                                val cbDiam = (holeDiam * 1.65f).coerceAtMost(48f)
                                val cbDepth = (holeDepth * 0.35f).coerceIn(1.5f, 6f)
                                val cbFeature = instance.copy(
                                    width = cbDiam,
                                    height = cbDiam,
                                    depth = cbDepth,
                                    offsetY = feature.offsetY + holeDepth - cbDepth + 0.15f,
                                    bevel = 0.25f
                                )
                                buildExtrusionInstance(cbFeature, isCut = true, outTriangles = allTriangles, outEdges = allEdges)
                            }
                            HoleWizardType.COUNTERSINK -> {
                                val csDiam = (holeDiam * 1.8f).coerceAtMost(50f)
                                val csDepth = (holeDepth * 0.3f).coerceIn(1.5f, 5f)
                                val csFeature = instance.copy(
                                    width = csDiam,
                                    height = csDiam,
                                    depth = csDepth,
                                    offsetY = feature.offsetY + holeDepth - csDepth + 0.15f,
                                    draftAngle = 22f,
                                    bevel = 0.2f
                                )
                                buildExtrusionInstance(csFeature, isCut = true, outTriangles = allTriangles, outEdges = allEdges)
                            }
                            HoleWizardType.SIMPLE -> Unit
                        }
                        val r = holeDiam * 0.5
                        subtractiveVolumeMm3 += PI * r * r * holeDepth
                    }
                }

                CadFeatureType.REVOLVE_BOSS -> {
                    buildRevolveSolid(
                        feature = feature,
                        isCut = false,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                }

                CadFeatureType.REVOLVE_CUT -> {
                    buildRevolveSolid(
                        feature = feature,
                        isCut = true,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                    val r = (feature.width * 0.5f).coerceAtLeast(2f)
                    subtractiveVolumeMm3 += PI * r * r * feature.height * 0.35
                }

                CadFeatureType.SWEPT_BOSS -> {
                    buildSweptSolid(
                        feature = feature,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                }

                CadFeatureType.LOFTED_BOSS -> {
                    buildLoftedSolid(
                        feature = feature,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                }

                CadFeatureType.SHELL -> {
                    val shellDrop = buildShellCavity(
                        feature = feature,
                        existingTriangles = allTriangles,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                    subtractiveVolumeMm3 += shellDrop
                }

                CadFeatureType.MIRROR_FEATURE -> {
                    buildMirrorCopy(
                        feature = feature,
                        allTriangles = allTriangles,
                        allEdges = allEdges
                    )
                }

                CadFeatureType.RIB -> {
                    buildStructuralRib(
                        feature = feature,
                        outTriangles = allTriangles,
                        outEdges = allEdges
                    )
                }

                CadFeatureType.FILLET_CHAMFER -> {
                    // Applied globally as bevel boost to extruded bodies above
                }
            }
        }

        val massProps = computeMassProperties(
            triangles = allTriangles,
            material = part.material,
            subtractiveVolumeMm3 = subtractiveVolumeMm3
        )

        val finalTriangles: List<MeshTriangle>
        val finalEdges: List<MeshEdge>
        if (sectionAxis != SectionAxis.NONE) {
            finalTriangles = clipTriangles(allTriangles, sectionAxis, sectionPosition)
            finalEdges = clipEdges(allEdges, sectionAxis, sectionPosition)
        } else {
            finalTriangles = allTriangles
            finalEdges = allEdges
        }

        return CadMesh(
            triangles = finalTriangles,
            edges = finalEdges,
            massProperties = massProps
        )
    }

    fun buildAssemblyMesh(
        assembly: CadAssembly,
        sectionAxis: SectionAxis = SectionAxis.NONE,
        sectionPosition: Float = 0f
    ): Pair<CadMesh, List<MeshEdge>> {
        val allTriangles = mutableListOf<MeshTriangle>()
        val allEdges = mutableListOf<MeshEdge>()
        val explodeTrailEdges = mutableListOf<MeshEdge>()
        var totalMassGrams = 0f
        var totalVolumeCm3 = 0f
        var totalAreaCm2 = 0f
        var weightedCom = Vec3(0f, 0f, 0f)

        val factor = assembly.explodeFactor.coerceIn(0f, 1f)

        for (comp in assembly.components) {
            if (comp.suppressed) continue
            val partMesh = buildPartMesh(comp.part)
            val baseOffset = Vec3(comp.offsetX, comp.offsetY, comp.offsetZ)
            val explodeVec = Vec3(comp.explodeDirX, comp.explodeDirY, comp.explodeDirZ) *
                (comp.explodeDistance * factor)
            val totalOffset = baseOffset + explodeVec

            for (tri in partMesh.triangles) {
                allTriangles.add(
                    tri.copy(
                        v0 = tri.v0 + totalOffset,
                        v1 = tri.v1 + totalOffset,
                        v2 = tri.v2 + totalOffset,
                        featureId = comp.instanceId
                    )
                )
            }
            for (edge in partMesh.edges) {
                allEdges.add(
                    edge.copy(
                        a = edge.a + totalOffset,
                        b = edge.b + totalOffset,
                        featureId = comp.instanceId
                    )
                )
            }

            if (factor > 0.03f && explodeVec.length() > 1f) {
                val comStart = partMesh.massProperties.centerOfMass + baseOffset
                val comEnd = comStart + explodeVec
                explodeTrailEdges.add(MeshEdge(comStart, comEnd, comp.instanceId, isCutEdge = true))
            }

            val m = partMesh.massProperties
            totalMassGrams += m.massGrams
            totalVolumeCm3 += m.volumeCm3
            totalAreaCm2 += m.surfaceAreaCm2
            weightedCom += (m.centerOfMass + totalOffset) * m.massGrams
        }

        val finalTriangles = if (sectionAxis != SectionAxis.NONE) {
            clipTriangles(allTriangles, sectionAxis, sectionPosition)
        } else {
            allTriangles
        }
        val finalEdges = if (sectionAxis != SectionAxis.NONE) {
            clipEdges(allEdges, sectionAxis, sectionPosition)
        } else {
            allEdges
        }

        val baseProps = computeMassProperties(finalTriangles, CadMaterial.STEEL, 0.0)
        val combinedCom = if (totalMassGrams > 1e-3f) weightedCom * (1f / totalMassGrams) else baseProps.centerOfMass
        val combinedMesh = CadMesh(
            triangles = finalTriangles,
            edges = finalEdges,
            massProperties = baseProps.copy(
                volumeCm3 = totalVolumeCm3,
                surfaceAreaCm2 = totalAreaCm2,
                massGrams = totalMassGrams,
                centerOfMass = combinedCom
            )
        )
        return combinedMesh to explodeTrailEdges
    }

    private fun buildPatternedExtrusion(
        feature: CadFeature,
        isCut: Boolean,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ) {
        val count = feature.patternCount.coerceIn(1, 24)
        if (count <= 1) {
            buildExtrusionInstance(feature, isCut, outTriangles, outEdges)
            return
        }
        if (feature.isCircularPattern) {
            val radius = feature.patternRadius.coerceAtLeast(0f)
            for (i in 0 until count) {
                val angle = (2.0 * PI * i / count).toFloat()
                val dx = cos(angle) * radius
                val dz = sin(angle) * radius
                buildExtrusionInstance(
                    feature = feature.copy(
                        offsetX = feature.offsetX + dx,
                        offsetZ = feature.offsetZ + dz
                    ),
                    isCut = isCut,
                    outTriangles = outTriangles,
                    outEdges = outEdges,
                    localYawRad = -angle
                )
            }
        } else {
            val startOffset = -((count - 1) * feature.patternSpacing) * 0.5f
            for (i in 0 until count) {
                val shift = startOffset + i * feature.patternSpacing
                buildExtrusionInstance(
                    feature = feature.copy(offsetX = feature.offsetX + shift),
                    isCut = isCut,
                    outTriangles = outTriangles,
                    outEdges = outEdges
                )
            }
        }
    }

    private fun buildExtrusionInstance(
        feature: CadFeature,
        isCut: Boolean,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>,
        localYawRad: Float = 0f
    ) {
        val outer2D = generateProfile2D(feature)
        if (outer2D.size < 3) return

        val depth = feature.depth.coerceAtLeast(0.5f)
        val bevel = feature.bevel.coerceIn(0f, min(depth * 0.35f, min(feature.width, feature.height) * 0.22f))
        val draftTan = tan(Math.toRadians(feature.draftAngle.coerceIn(-35f, 35f).toDouble())).toFloat()

        val maxInnerRadius = computeMaxInnerRadius(outer2D) * 0.88f
        val boreRadius = if (!isCut && feature.innerDiameter > 0.5f) {
            (feature.innerDiameter * 0.5f).coerceAtMost(maxInnerRadius)
        } else {
            0f
        }

        val slices = mutableListOf<Pair<Float, Float>>()
        val avgRadius = max(computeAvgRadius(outer2D), 2f)
        if (bevel > 0.15f) {
            val insetScale = ((avgRadius - bevel) / avgRadius).coerceIn(0.65f, 0.99f)
            slices.add(0f to insetScale)
            slices.add(bevel to 1f)
            val topScale = (1f - (depth * draftTan) / avgRadius).coerceIn(0.35f, 1.55f)
            slices.add((depth - bevel) to topScale)
            slices.add(depth to (topScale * insetScale))
        } else {
            val topScale = (1f - (depth * draftTan) / avgRadius).coerceIn(0.35f, 1.55f)
            slices.add(0f to 1f)
            slices.add(depth to topScale)
        }

        val rings3D = slices.map { (h, scale) ->
            outer2D.map { pt ->
                val sx = pt.x * scale
                val sy = pt.y * scale
                val rotated = if (abs(localYawRad) > 1e-4f) {
                    val c = cos(localYawRad)
                    val s = sin(localYawRad)
                    Vec2(sx * c - sy * s, sx * s + sy * c)
                } else {
                    Vec2(sx, sy)
                }
                mapPlaneToWorld(rotated.x, rotated.y, h, feature)
            }
        }

        val n = outer2D.size
        for (rIdx in 0 until rings3D.size - 1) {
            val bottomRing = rings3D[rIdx]
            val topRing = rings3D[rIdx + 1]
            for (i in 0 until n) {
                val next = (i + 1) % n
                addQuad(bottomRing[i], bottomRing[next], topRing[next], topRing[i], feature.id, isCut, outTriangles)
            }
        }

        val creaseThreshold = 0.86f
        for (rIdx in rings3D.indices) {
            val ring = rings3D[rIdx]
            for (i in 0 until n) {
                val next = (i + 1) % n
                outEdges.add(MeshEdge(ring[i], ring[next], feature.id, isCut))
            }
        }
        val mainBot = if (rings3D.size >= 4) rings3D[1] else rings3D.first()
        val mainTop = if (rings3D.size >= 4) rings3D[rings3D.size - 2] else rings3D.last()
        for (i in 0 until n) {
            val prev = (i - 1 + n) % n
            val next = (i + 1) % n
            val e1 = (outer2D[i] - outer2D[prev])
            val e2 = (outer2D[next] - outer2D[i])
            val l1 = e1.length().coerceAtLeast(1e-4f)
            val l2 = e2.length().coerceAtLeast(1e-4f)
            val dot = (e1.x * e2.x + e1.y * e2.y) / (l1 * l2)
            if (dot < creaseThreshold) {
                outEdges.add(MeshEdge(mainBot[i], mainTop[i], feature.id, isCut))
            }
        }

        val bottomCapRing = rings3D.first()
        val topCapRing = rings3D.last()

        if (boreRadius > 0.5f) {
            val innerBot = mutableListOf<Vec3>()
            val innerTop = mutableListOf<Vec3>()
            for (i in 0 until n) {
                val p = outer2D[i]
                val ang = kotlin.math.atan2(p.y.toDouble(), p.x.toDouble()).toFloat()
                val ix = cos(ang) * boreRadius
                val iy = sin(ang) * boreRadius
                val rot = if (abs(localYawRad) > 1e-4f) {
                    val c = cos(localYawRad)
                    val s = sin(localYawRad)
                    Vec2(ix * c - iy * s, ix * s + iy * c)
                } else {
                    Vec2(ix, iy)
                }
                innerBot.add(mapPlaneToWorld(rot.x, rot.y, 0f, feature))
                innerTop.add(mapPlaneToWorld(rot.x, rot.y, depth, feature))
            }

            for (i in 0 until n) {
                val next = (i + 1) % n
                addQuad(innerBot[next], innerBot[i], innerTop[i], innerTop[next], feature.id, true, outTriangles)
                addQuad(topCapRing[i], topCapRing[next], innerTop[next], innerTop[i], feature.id, false, outTriangles)
                addQuad(innerBot[i], innerBot[next], bottomCapRing[next], bottomCapRing[i], feature.id, false, outTriangles)
                outEdges.add(MeshEdge(innerTop[i], innerTop[next], feature.id, true))
                outEdges.add(MeshEdge(innerBot[i], innerBot[next], feature.id, true))
            }
        } else {
            triangulatePolygonCap(outer2D, topCapRing, false, feature.id, isCut, outTriangles)
            triangulatePolygonCap(outer2D, bottomCapRing, true, feature.id, isCut, outTriangles)
        }
    }

    private fun buildRevolveSolid(
        feature: CadFeature,
        isCut: Boolean,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ) {
        val rawProfile = if (feature.customPoints.size >= 3) {
            feature.customPoints
        } else {
            val rOuter = (feature.width * 0.5f).coerceAtLeast(6f)
            val rMid = rOuter * 0.62f
            val rInner = (feature.innerDiameter * 0.5f).coerceIn(0f, rMid * 0.8f)
            val h = feature.height.coerceAtLeast(10f)
            if (isCut) {
                listOf(
                    Vec2(rMid, h * 0.25f),
                    Vec2(rOuter, h * 0.25f),
                    Vec2(rOuter, h * 0.75f),
                    Vec2(rMid, h * 0.75f)
                )
            } else {
                listOf(
                    Vec2(rInner, 0f),
                    Vec2(rOuter, 0f),
                    Vec2(rOuter, h * 0.22f),
                    Vec2(rMid, h * 0.28f),
                    Vec2(rMid, h * 0.72f),
                    Vec2(rOuter * 0.82f, h * 0.78f),
                    Vec2(rOuter * 0.82f, h),
                    Vec2(rInner, h)
                )
            }
        }

        val sweepDeg = feature.sweepAngle.coerceIn(30f, 360f)
        val isFullCircle = sweepDeg >= 359.5f
        val segments = ((sweepDeg / 360f) * 32f).roundToInt().coerceIn(8, 36)
        val sweepRad = Math.toRadians(sweepDeg.toDouble()).toFloat()

        val rings = ArrayList<List<Vec3>>(segments + 1)
        val stepCount = if (isFullCircle) segments else segments + 1
        for (s in 0 until stepCount) {
            val theta = (s.toFloat() / segments.toFloat()) * sweepRad
            val c = cos(theta)
            val sn = sin(theta)
            val ring = rawProfile.map { pt ->
                val r = pt.x.coerceAtLeast(0.05f)
                Vec3(r * c + feature.offsetX, pt.y + feature.offsetY, r * sn + feature.offsetZ)
            }
            rings.add(ring)
        }

        val pCount = rawProfile.size
        for (s in 0 until segments) {
            val curr = rings[s]
            val next = rings[(s + 1) % rings.size]
            for (p in 0 until pCount - 1) {
                addQuad(curr[p], next[p], next[p + 1], curr[p + 1], feature.id, isCut, outTriangles)
            }
            addQuad(curr[pCount - 1], next[pCount - 1], next[0], curr[0], feature.id, isCut, outTriangles)
        }

        for (p in 0 until pCount) {
            val prev = (p - 1 + pCount) % pCount
            val next = (p + 1) % pCount
            val v1 = rawProfile[p] - rawProfile[prev]
            val v2 = rawProfile[next] - rawProfile[p]
            val l1 = v1.length().coerceAtLeast(1e-4f)
            val l2 = v2.length().coerceAtLeast(1e-4f)
            val dot = (v1.x * v2.x + v1.y * v2.y) / (l1 * l2)
            if (dot < 0.90f && rawProfile[p].x > 0.3f) {
                for (s in 0 until segments) {
                    val cRing = rings[s]
                    val nRing = rings[(s + 1) % rings.size]
                    outEdges.add(MeshEdge(cRing[p], nRing[p], feature.id, isCut))
                }
            }
        }

        if (!isFullCircle && rings.size >= 2) {
            val startCap = rings.first()
            val endCap = rings.last()
            val cStart = startCap.fold(Vec3(0f, 0f, 0f)) { acc, v -> acc + v } * (1f / pCount)
            val cEnd = endCap.fold(Vec3(0f, 0f, 0f)) { acc, v -> acc + v } * (1f / pCount)
            for (p in 0 until pCount) {
                val np = (p + 1) % pCount
                addTriangle(cStart, startCap[np], startCap[p], feature.id, true, outTriangles)
                addTriangle(cEnd, endCap[p], endCap[np], feature.id, true, outTriangles)
                outEdges.add(MeshEdge(startCap[p], startCap[np], feature.id, true))
                outEdges.add(MeshEdge(endCap[p], endCap[np], feature.id, true))
            }
        }
    }

    /**
     * SolidWorks Swept Boss/Base: sweeps a cross-section profile along a 3D spine path
     * using parallel-transport / Frenet frames.
     */
    private fun buildSweptSolid(
        feature: CadFeature,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ) {
        val tubeRadius = (feature.width * 0.16f).coerceIn(2f, 14f)
        val crossSegs = 14
        val circle2D = (0 until crossSegs).map { i ->
            val a = (2.0 * PI * i / crossSegs).toFloat()
            Vec2(cos(a) * tubeRadius, sin(a) * tubeRadius)
        }

        val pathSteps = 32
        val spanH = feature.depth.coerceIn(14f, 90f)
        val spanR = (feature.width * 0.45f).coerceIn(8f, 50f)

        val spine = (0..pathSteps).map { idx ->
            val t = idx.toFloat() / pathSteps.toFloat()
            val basePt = when (feature.sweepPathType) {
                SweepPathType.HELIX_SPRING -> {
                    val turns = feature.sides.coerceIn(2, 6).toFloat()
                    val theta = (t * turns * 2.0 * PI).toFloat()
                    Vec3(cos(theta) * spanR, t * spanH, sin(theta) * spanR)
                }
                SweepPathType.CURVED_PIPE -> {
                    val x = (t - 0.5f) * spanR * 1.6f
                    val y = t * spanH
                    val z = sin(t * PI.toFloat()) * spanR * 0.7f
                    Vec3(x, y, z)
                }
                SweepPathType.L_ELBOW -> {
                    if (t < 0.45f) {
                        val lt = t / 0.45f
                        Vec3(0f, lt * spanH * 0.6f, 0f)
                    } else if (t < 0.65f) {
                        val bt = (t - 0.45f) / 0.2f
                        val ang = (bt * PI * 0.5).toFloat()
                        val bendR = spanR * 0.5f
                        Vec3(bendR * (1f - cos(ang)), spanH * 0.6f + bendR * sin(ang), 0f)
                    } else {
                        val rt = (t - 0.65f) / 0.35f
                        val bendR = spanR * 0.5f
                        Vec3(bendR + rt * spanR * 0.9f, spanH * 0.6f + bendR, 0f)
                    }
                }
            }
            basePt + Vec3(feature.offsetX, feature.offsetY, feature.offsetZ)
        }

        val rings3D = ArrayList<List<Vec3>>(spine.size)
        for (i in spine.indices) {
            val tangent = when {
                i == 0 -> (spine[1] - spine[0]).normalized()
                i == spine.lastIndex -> (spine[i] - spine[i - 1]).normalized()
                else -> (spine[i + 1] - spine[i - 1]).normalized()
            }
            val refUp = if (abs(tangent.y) > 0.92f) Vec3(1f, 0f, 0f) else Vec3(0f, 1f, 0f)
            val normal = tangent.cross(refUp).normalized()
            val binormal = tangent.cross(normal).normalized()

            val ring = circle2D.map { pt ->
                spine[i] + normal * pt.x + binormal * pt.y
            }
            rings3D.add(ring)
        }

        for (s in 0 until rings3D.size - 1) {
            val r0 = rings3D[s]
            val r1 = rings3D[s + 1]
            for (i in 0 until crossSegs) {
                val next = (i + 1) % crossSegs
                addQuad(r0[i], r0[next], r1[next], r1[i], feature.id, false, outTriangles)
            }
            if (s % 4 == 0) {
                for (i in 0 until crossSegs) {
                    val next = (i + 1) % crossSegs
                    outEdges.add(MeshEdge(r0[i], r0[next], feature.id, false))
                }
            }
        }
        // Start & end caps + rim edges
        val firstRing = rings3D.first()
        val lastRing = rings3D.last()
        for (i in 0 until crossSegs) {
            val next = (i + 1) % crossSegs
            outEdges.add(MeshEdge(firstRing[i], firstRing[next], feature.id, false))
            outEdges.add(MeshEdge(lastRing[i], lastRing[next], feature.id, false))
        }
        triangulatePolygonCap(circle2D, firstRing, true, feature.id, false, outTriangles)
        triangulatePolygonCap(circle2D, lastRing, false, feature.id, false, outTriangles)
    }

    /**
     * SolidWorks Lofted Boss/Base: blends smoothly across N intermediate slices
     * between a base profile and a top profile of potentially different shape/scale.
     */
    private fun buildLoftedSolid(
        feature: CadFeature,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ) {
        val sampleCount = 32
        val basePts = resampleProfile(generateProfile2D(feature), sampleCount)
        val topFeature = feature.copy(
            profile = feature.loftTopProfile,
            width = feature.width * feature.loftTopScale.coerceIn(0.25f, 1.6f),
            height = feature.height * feature.loftTopScale.coerceIn(0.25f, 1.6f)
        )
        val topPts = resampleProfile(generateProfile2D(topFeature), sampleCount)

        val height = feature.depth.coerceAtLeast(6f)
        val steps = 8
        val rings3D = (0..steps).map { s ->
            val t = s.toFloat() / steps.toFloat()
            val smoothT = t * t * (3f - 2f * t)
            val h = t * height
            (0 until sampleCount).map { i ->
                val p = basePts[i].x * (1f - smoothT) + topPts[i].x * smoothT
                val q = basePts[i].y * (1f - smoothT) + topPts[i].y * smoothT
                mapPlaneToWorld(p, q, h, feature)
            }
        }

        for (s in 0 until steps) {
            val b = rings3D[s]
            val t = rings3D[s + 1]
            for (i in 0 until sampleCount) {
                val next = (i + 1) % sampleCount
                addQuad(b[i], b[next], t[next], t[i], feature.id, false, outTriangles)
            }
        }

        val botRing = rings3D.first()
        val topRing = rings3D.last()
        for (i in 0 until sampleCount) {
            val next = (i + 1) % sampleCount
            outEdges.add(MeshEdge(botRing[i], botRing[next], feature.id, false))
            outEdges.add(MeshEdge(topRing[i], topRing[next], feature.id, false))
            if (i % 4 == 0) {
                outEdges.add(MeshEdge(botRing[i], topRing[i], feature.id, false))
            }
        }

        triangulatePolygonCap(basePts, botRing, true, feature.id, false, outTriangles)
        triangulatePolygonCap(topPts, topRing, false, feature.id, false, outTriangles)
    }

    /**
     * SolidWorks Shell: creates a hollow thin-walled cavity inside the current solid.
     */
    private fun buildShellCavity(
        feature: CadFeature,
        existingTriangles: List<MeshTriangle>,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ): Double {
        if (existingTriangles.isEmpty()) return 0.0
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (t in existingTriangles) {
            for (v in arrayOf(t.v0, t.v1, t.v2)) {
                if (v.x < minX) minX = v.x; if (v.x > maxX) maxX = v.x
                if (v.y < minY) minY = v.y; if (v.y > maxY) maxY = v.y
                if (v.z < minZ) minZ = v.z; if (v.z > maxZ) maxZ = v.z
            }
        }
        val tWall = feature.wallThickness.coerceIn(1f, 10f)
        val innerW = ((maxX - minX) - 2f * tWall).coerceAtLeast(4f)
        val innerH = ((maxZ - minZ) - 2f * tWall).coerceAtLeast(4f)
        val innerD = ((maxY - minY) - tWall).coerceAtLeast(4f)
        val centerX = (minX + maxX) * 0.5f
        val centerZ = (minZ + maxZ) * 0.5f

        val cavity = CadFeature(
            id = feature.id,
            name = feature.name,
            type = CadFeatureType.EXTRUDE_CUT,
            plane = CadPlane.TOP,
            profile = SketchProfileType.RECTANGLE,
            offsetX = centerX,
            offsetY = minY + tWall,
            offsetZ = centerZ,
            width = innerW,
            height = innerH,
            depth = innerD + 0.4f,
            bevel = 0.5f
        )
        buildExtrusionInstance(cavity, isCut = true, outTriangles = outTriangles, outEdges = outEdges)
        return innerW.toDouble() * innerH.toDouble() * innerD.toDouble()
    }

    /**
     * SolidWorks Mirror Feature: mirrors all solid geometry across the selected reference plane.
     */
    private fun buildMirrorCopy(
        feature: CadFeature,
        allTriangles: MutableList<MeshTriangle>,
        allEdges: MutableList<MeshEdge>
    ) {
        val snapshotTris = allTriangles.toList()
        val snapshotEdges = allEdges.toList()
        fun mirrorVec(v: Vec3): Vec3 = when (feature.mirrorPlane) {
            CadPlane.RIGHT -> Vec3(-v.x + feature.offsetX * 2f, v.y, v.z)
            CadPlane.FRONT -> Vec3(v.x, v.y, -v.z + feature.offsetZ * 2f)
            CadPlane.TOP -> Vec3(v.x, -v.y + feature.offsetY * 2f, v.z)
        }
        for (tri in snapshotTris) {
            val mv0 = mirrorVec(tri.v0)
            val mv1 = mirrorVec(tri.v1)
            val mv2 = mirrorVec(tri.v2)
            // Swap v1 & v2 to keep outward winding after reflection!
            val n = (mv2 - mv0).cross(mv1 - mv0).normalized()
            allTriangles.add(
                MeshTriangle(
                    v0 = mv0,
                    v1 = mv2,
                    v2 = mv1,
                    normal = n,
                    featureId = feature.id,
                    isCutSurface = tri.isCutSurface
                )
            )
        }
        for (edge in snapshotEdges) {
            allEdges.add(
                MeshEdge(
                    a = mirrorVec(edge.a),
                    b = mirrorVec(edge.b),
                    featureId = feature.id,
                    isCutEdge = edge.isCutEdge
                )
            )
        }
    }

    /**
     * SolidWorks Structural Rib (Gusset): triangular reinforcement rib.
     */
    private fun buildStructuralRib(
        feature: CadFeature,
        outTriangles: MutableList<MeshTriangle>,
        outEdges: MutableList<MeshEdge>
    ) {
        val length = feature.width.coerceIn(6f, 90f)
        val height = feature.height.coerceIn(6f, 80f)
        val thickness = feature.depth.coerceIn(2f, 20f)
        val halfT = thickness * 0.5f

        val p0 = Vec2(0f, 0f)
        val p1 = Vec2(length, 0f)
        val p2 = Vec2(0f, height)

        val frontRing = listOf(p0, p1, p2).map {
            Vec3(it.x + feature.offsetX, it.y + feature.offsetY, halfT + feature.offsetZ)
        }
        val backRing = listOf(p0, p1, p2).map {
            Vec3(it.x + feature.offsetX, it.y + feature.offsetY, -halfT + feature.offsetZ)
        }

        // Front & back triangular faces
        addTriangle(frontRing[0], frontRing[1], frontRing[2], feature.id, false, outTriangles)
        addTriangle(backRing[0], backRing[2], backRing[1], feature.id, false, outTriangles)

        // Side faces
        for (i in 0 until 3) {
            val next = (i + 1) % 3
            addQuad(backRing[i], backRing[next], frontRing[next], frontRing[i], feature.id, false, outTriangles)
            outEdges.add(MeshEdge(frontRing[i], frontRing[next], feature.id, false))
            outEdges.add(MeshEdge(backRing[i], backRing[next], feature.id, false))
            outEdges.add(MeshEdge(frontRing[i], backRing[i], feature.id, false))
        }
    }

    private fun resampleProfile(pts: List<Vec2>, targetCount: Int): List<Vec2> {
        if (pts.isEmpty()) return emptyList()
        if (pts.size == targetCount) return pts
        val result = ArrayList<Vec2>(targetCount)
        for (i in 0 until targetCount) {
            val pos = (i.toFloat() / targetCount.toFloat()) * pts.size
            val idx0 = pos.toInt() % pts.size
            val idx1 = (idx0 + 1) % pts.size
            val frac = pos - pos.toInt()
            val a = pts[idx0]
            val b = pts[idx1]
            result.add(Vec2(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac))
        }
        return result
    }

    fun generateProfile2D(feature: CadFeature): List<Vec2> {
        val w = feature.width.coerceAtLeast(2f)
        val h = feature.height.coerceAtLeast(2f)
        val raw = when (feature.profile) {
            SketchProfileType.RECTANGLE -> {
                val hw = w * 0.5f
                val hh = h * 0.5f
                listOf(Vec2(-hw, -hh), Vec2(hw, -hh), Vec2(hw, hh), Vec2(-hw, hh))
            }

            SketchProfileType.CIRCLE -> {
                val segs = 32
                val r = w * 0.5f
                (0 until segs).map { i ->
                    val a = (2.0 * PI * i / segs).toFloat()
                    Vec2(cos(a) * r, sin(a) * r)
                }
            }

            SketchProfileType.POLYGON -> {
                val sides = feature.sides.coerceIn(3, 16)
                val r = w * 0.5f
                (0 until sides).map { i ->
                    val a = (2.0 * PI * i / sides + PI / sides).toFloat()
                    Vec2(cos(a) * r, sin(a) * r)
                }
            }

            SketchProfileType.SLOT -> {
                val r = (min(w, h) * 0.5f).coerceAtLeast(1.5f)
                val straightHalf = ((max(w, h) - 2f * r) * 0.5f).coerceAtLeast(1f)
                val pts = mutableListOf<Vec2>()
                val arcSegs = 8
                for (i in 0..arcSegs) {
                    val a = (-PI / 2.0 + PI * i / arcSegs).toFloat()
                    pts.add(Vec2(straightHalf + cos(a) * r, sin(a) * r))
                }
                for (i in 0..arcSegs) {
                    val a = (PI / 2.0 + PI * i / arcSegs).toFloat()
                    pts.add(Vec2(-straightHalf + cos(a) * r, sin(a) * r))
                }
                pts
            }

            SketchProfileType.SPUR_GEAR -> {
                val teeth = feature.sides.coerceIn(6, 24)
                val pitchR = w * 0.5f
                val addendum = (pitchR * 0.14f).coerceIn(1.2f, 6f)
                val dedendum = addendum * 1.15f
                val outerR = pitchR + addendum
                val rootR = (pitchR - dedendum).coerceAtLeast(4f)
                val pts = mutableListOf<Vec2>()
                val step = (2.0 * PI / teeth).toFloat()
                for (i in 0 until teeth) {
                    val baseA = i * step
                    pts.add(Vec2(cos(baseA) * rootR, sin(baseA) * rootR))
                    pts.add(Vec2(cos(baseA + step * 0.18f) * outerR, sin(baseA + step * 0.18f) * outerR))
                    pts.add(Vec2(cos(baseA + step * 0.44f) * outerR, sin(baseA + step * 0.44f) * outerR))
                    pts.add(Vec2(cos(baseA + step * 0.62f) * rootR, sin(baseA + step * 0.62f) * rootR))
                }
                pts
            }

            SketchProfileType.L_BRACKET -> {
                val hw = w * 0.5f
                val hh = h * 0.5f
                val thickness = (min(w, h) * 0.28f).coerceAtLeast(4f)
                listOf(
                    Vec2(-hw, -hh),
                    Vec2(hw, -hh),
                    Vec2(hw, -hh + thickness),
                    Vec2(-hw + thickness, -hh + thickness),
                    Vec2(-hw + thickness, hh),
                    Vec2(-hw, hh)
                )
            }

            SketchProfileType.CUSTOM_POLYLINE -> {
                if (feature.customPoints.size >= 3) {
                    ensureCounterClockwise(feature.customPoints)
                } else {
                    val hw = w * 0.5f
                    val hh = h * 0.5f
                    listOf(Vec2(-hw, -hh), Vec2(hw, -hh), Vec2(hw, hh), Vec2(-hw, hh))
                }
            }
        }
        return if (feature.cornerFillet2D > 0.25f &&
            feature.profile != SketchProfileType.CIRCLE &&
            feature.profile != SketchProfileType.SPUR_GEAR &&
            raw.size in 3..16
        ) {
            applyCornerFillet2D(raw, feature.cornerFillet2D)
        } else {
            raw
        }
    }

    private fun applyCornerFillet2D(pts: List<Vec2>, radius: Float): List<Vec2> {
        val out = ArrayList<Vec2>(pts.size * 4)
        val n = pts.size
        for (i in 0 until n) {
            val prev = pts[(i - 1 + n) % n]
            val curr = pts[i]
            val next = pts[(i + 1) % n]
            val d1 = prev - curr
            val d2 = next - curr
            val len1 = d1.length().coerceAtLeast(1e-3f)
            val len2 = d2.length().coerceAtLeast(1e-3f)
            val maxTrim = min(len1, len2) * 0.38f
            val trim = radius.coerceAtMost(maxTrim)
            if (trim < 0.2f) {
                out.add(curr)
                continue
            }
            val pStart = curr + d1 * (trim / len1)
            val pEnd = curr + d2 * (trim / len2)
            val mid = Vec2(
                0.25f * pStart.x + 0.5f * curr.x + 0.25f * pEnd.x,
                0.25f * pStart.y + 0.5f * curr.y + 0.25f * pEnd.y
            )
            out.add(pStart)
            out.add(mid)
            out.add(pEnd)
        }
        return out
    }

    private fun ensureCounterClockwise(pts: List<Vec2>): List<Vec2> {
        var signedArea2 = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            signedArea2 += (a.x * b.y - b.x * a.y)
        }
        return if (signedArea2 < 0f) pts.reversed() else pts
    }

    private fun mapPlaneToWorld(u: Float, v: Float, extrudeH: Float, feature: CadFeature): Vec3 {
        return when (feature.plane) {
            CadPlane.TOP -> Vec3(u + feature.offsetX, extrudeH + feature.offsetY, -v + feature.offsetZ)
            CadPlane.FRONT -> Vec3(u + feature.offsetX, v + feature.offsetY, extrudeH + feature.offsetZ)
            CadPlane.RIGHT -> Vec3(extrudeH + feature.offsetX, v + feature.offsetY, -u + feature.offsetZ)
        }
    }

    private fun computeMaxInnerRadius(pts: List<Vec2>): Float {
        var minDist = Float.MAX_VALUE
        for (p in pts) {
            val d = p.length()
            if (d < minDist) minDist = d
        }
        return if (minDist == Float.MAX_VALUE) 0f else minDist
    }

    private fun computeAvgRadius(pts: List<Vec2>): Float {
        if (pts.isEmpty()) return 10f
        return pts.sumOf { it.length().toDouble() }.toFloat() / pts.size
    }

    private fun triangulatePolygonCap(
        points2D: List<Vec2>,
        ring3D: List<Vec3>,
        flipWinding: Boolean,
        featureId: String,
        isCut: Boolean,
        outTriangles: MutableList<MeshTriangle>
    ) {
        val indices = points2D.indices.toMutableList()
        var guard = 0
        val maxIter = indices.size * indices.size + 10
        while (indices.size > 3 && guard < maxIter) {
            guard++
            var earFound = false
            for (i in indices.indices) {
                val prevIdx = indices[(i - 1 + indices.size) % indices.size]
                val currIdx = indices[i]
                val nextIdx = indices[(i + 1) % indices.size]

                val a = points2D[prevIdx]
                val b = points2D[currIdx]
                val c = points2D[nextIdx]

                if (cross2D(a, b, c) <= 1e-4f) continue

                var containsOther = false
                for (otherIdx in indices) {
                    if (otherIdx == prevIdx || otherIdx == currIdx || otherIdx == nextIdx) continue
                    if (pointInTriangle2D(points2D[otherIdx], a, b, c)) {
                        containsOther = true
                        break
                    }
                }
                if (!containsOther) {
                    emitCapTri(ring3D[prevIdx], ring3D[currIdx], ring3D[nextIdx], flipWinding, featureId, isCut, outTriangles)
                    indices.removeAt(i)
                    earFound = true
                    break
                }
            }
            if (!earFound) break
        }
        if (indices.size == 3) {
            emitCapTri(ring3D[indices[0]], ring3D[indices[1]], ring3D[indices[2]], flipWinding, featureId, isCut, outTriangles)
        } else if (indices.size > 3) {
            for (i in 1 until indices.size - 1) {
                emitCapTri(ring3D[indices[0]], ring3D[indices[i]], ring3D[indices[i + 1]], flipWinding, featureId, isCut, outTriangles)
            }
        }
    }

    private fun emitCapTri(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        flipWinding: Boolean,
        featureId: String,
        isCut: Boolean,
        out: MutableList<MeshTriangle>
    ) {
        if (flipWinding) addTriangle(a, c, b, featureId, isCut, out)
        else addTriangle(a, b, c, featureId, isCut, out)
    }

    private fun cross2D(a: Vec2, b: Vec2, c: Vec2): Float =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    private fun pointInTriangle2D(p: Vec2, a: Vec2, b: Vec2, c: Vec2): Boolean {
        val c1 = cross2D(a, b, p)
        val c2 = cross2D(b, c, p)
        val c3 = cross2D(c, a, p)
        return c1 >= -1e-4f && c2 >= -1e-4f && c3 >= -1e-4f
    }

    private fun addQuad(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        v3: Vec3,
        featureId: String,
        isCut: Boolean,
        out: MutableList<MeshTriangle>
    ) {
        addTriangle(v0, v1, v2, featureId, isCut, out)
        addTriangle(v0, v2, v3, featureId, isCut, out)
    }

    private fun addTriangle(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        featureId: String,
        isCut: Boolean,
        out: MutableList<MeshTriangle>
    ) {
        val n = (v1 - v0).cross(v2 - v0)
        if (n.length() > 1e-6f) {
            out.add(MeshTriangle(v0, v1, v2, n.normalized(), featureId, isCut))
        }
    }

    private fun axisCoord(v: Vec3, axis: SectionAxis): Float = when (axis) {
        SectionAxis.X -> v.x
        SectionAxis.Y -> v.y
        SectionAxis.Z -> v.z
        SectionAxis.NONE -> 0f
    }

    private fun clipTriangles(
        triangles: List<MeshTriangle>,
        axis: SectionAxis,
        limit: Float
    ): List<MeshTriangle> {
        val out = ArrayList<MeshTriangle>(triangles.size)
        for (tri in triangles) {
            val pts = listOf(tri.v0, tri.v1, tri.v2)
            val inside = pts.filter { axisCoord(it, axis) <= limit }
            val outside = pts.filter { axisCoord(it, axis) > limit }
            when (inside.size) {
                3 -> out.add(tri)
                0 -> Unit
                1 -> {
                    val a = inside[0]; val b = outside[0]; val c = outside[1]
                    val ab = intersectPlane(a, b, axis, limit)
                    val ac = intersectPlane(a, c, axis, limit)
                    val candN = (ab - a).cross(ac - a)
                    if (candN.dot(tri.normal) >= 0f) out.add(tri.copy(v0 = a, v1 = ab, v2 = ac))
                    else out.add(tri.copy(v0 = a, v1 = ac, v2 = ab))
                }
                2 -> {
                    val a = inside[0]; val b = inside[1]; val c = outside[0]
                    val ac = intersectPlane(a, c, axis, limit)
                    val bc = intersectPlane(b, c, axis, limit)
                    val candN1 = (b - a).cross(bc - a)
                    if (candN1.dot(tri.normal) >= 0f) {
                        out.add(tri.copy(v0 = a, v1 = b, v2 = bc))
                        out.add(tri.copy(v0 = a, v1 = bc, v2 = ac))
                    } else {
                        out.add(tri.copy(v0 = a, v1 = bc, v2 = b))
                        out.add(tri.copy(v0 = a, v1 = ac, v2 = bc))
                    }
                }
            }
        }
        return out
    }

    private fun clipEdges(
        edges: List<MeshEdge>,
        axis: SectionAxis,
        limit: Float
    ): List<MeshEdge> {
        val out = ArrayList<MeshEdge>(edges.size)
        for (e in edges) {
            val da = axisCoord(e.a, axis) - limit
            val db = axisCoord(e.b, axis) - limit
            when {
                da <= 0f && db <= 0f -> out.add(e)
                da > 0f && db > 0f -> Unit
                da <= 0f && db > 0f -> out.add(e.copy(b = intersectPlane(e.a, e.b, axis, limit)))
                else -> out.add(e.copy(a = intersectPlane(e.b, e.a, axis, limit)))
            }
        }
        return out
    }

    private fun intersectPlane(p1: Vec3, p2: Vec3, axis: SectionAxis, limit: Float): Vec3 {
        val c1 = axisCoord(p1, axis)
        val c2 = axisCoord(p2, axis)
        val denom = (c2 - c1)
        val t = if (abs(denom) > 1e-6f) ((limit - c1) / denom).coerceIn(0f, 1f) else 0.5f
        return p1.lerp(p2, t)
    }

    private fun computeMassProperties(
        triangles: List<MeshTriangle>,
        material: CadMaterial,
        subtractiveVolumeMm3: Double
    ): MassProperties {
        if (triangles.isEmpty()) {
            val emptyBox = BoundingBox3D(0f, 0f, 0f, 0f, 0f, 0f)
            return MassProperties(0f, 0f, 0f, 0, emptyBox, Vec3(0f, 0f, 0f))
        }

        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE

        var signedVolMm3 = 0.0
        var areaMm2 = 0.0
        var comX = 0.0; var comY = 0.0; var comZ = 0.0
        var totalWeight = 0.0

        for (t in triangles) {
            val verts = arrayOf(t.v0, t.v1, t.v2)
            for (v in verts) {
                if (v.x < minX) minX = v.x; if (v.x > maxX) maxX = v.x
                if (v.y < minY) minY = v.y; if (v.y > maxY) maxY = v.y
                if (v.z < minZ) minZ = v.z; if (v.z > maxZ) maxZ = v.z
            }
            val cross = (t.v1 - t.v0).cross(t.v2 - t.v0)
            val triArea = cross.length() * 0.5
            areaMm2 += triArea

            if (!t.isCutSurface) {
                val tetVol = t.v0.dot(t.v1.cross(t.v2)) / 6.0
                signedVolMm3 += tetVol
                val centroid = (t.v0 + t.v1 + t.v2) * (1f / 3f)
                comX += centroid.x * triArea
                comY += centroid.y * triArea
                comZ += centroid.z * triArea
                totalWeight += triArea
            }
        }

        val netVolMm3 = (abs(signedVolMm3) - subtractiveVolumeMm3).coerceAtLeast(0.0)
        val volumeCm3 = (netVolMm3 / 1000.0).toFloat()
        val surfaceAreaCm2 = (areaMm2 / 100.0).toFloat()
        val massGrams = volumeCm3 * material.densityGPerCm3

        val box = BoundingBox3D(minX, maxX, minY, maxY, minZ, maxZ)
        val com = if (totalWeight > 1e-4) {
            Vec3((comX / totalWeight).toFloat(), (comY / totalWeight).toFloat(), (comZ / totalWeight).toFloat())
        } else {
            box.center
        }

        return MassProperties(
            volumeCm3 = volumeCm3,
            surfaceAreaCm2 = surfaceAreaCm2,
            massGrams = massGrams,
            triangleCount = triangles.size,
            boundingBox = box,
            centerOfMass = com
        )
    }
}
