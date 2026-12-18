package com.example.cad.data

import com.example.cad.engine.CadFeature
import com.example.cad.engine.CadFeatureType
import com.example.cad.engine.CadPlane
import com.example.cad.engine.HoleWizardType
import com.example.cad.engine.SketchProfileType
import com.example.cad.engine.SweepPathType
import com.example.cad.engine.Vec2
import org.json.JSONArray
import org.json.JSONObject

object CadJsonCodec {

    fun encodeFeatures(features: List<CadFeature>): String {
        val array = JSONArray()
        for (f in features) {
            val obj = JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("type", f.type.name)
                put("plane", f.plane.name)
                put("profile", f.profile.name)
                put("suppressed", f.suppressed)
                put("offsetX", f.offsetX.toDouble())
                put("offsetY", f.offsetY.toDouble())
                put("offsetZ", f.offsetZ.toDouble())
                put("width", f.width.toDouble())
                put("height", f.height.toDouble())
                put("depth", f.depth.toDouble())
                put("innerDiameter", f.innerDiameter.toDouble())
                put("bevel", f.bevel.toDouble())
                put("draftAngle", f.draftAngle.toDouble())
                put("sides", f.sides)
                put("sweepAngle", f.sweepAngle.toDouble())
                put("patternCount", f.patternCount)
                put("patternRadius", f.patternRadius.toDouble())
                put("patternSpacing", f.patternSpacing.toDouble())
                put("isCircularPattern", f.isCircularPattern)
                put("wallThickness", f.wallThickness.toDouble())
                put("loftTopScale", f.loftTopScale.toDouble())
                put("loftTopProfile", f.loftTopProfile.name)
                put("sweepPathType", f.sweepPathType.name)
                put("holeWizardType", f.holeWizardType.name)
                put("mirrorPlane", f.mirrorPlane.name)
                put("cornerFillet2D", f.cornerFillet2D.toDouble())
                val pts = JSONArray()
                for (pt in f.customPoints) {
                    val pObj = JSONObject()
                    pObj.put("x", pt.x.toDouble())
                    pObj.put("y", pt.y.toDouble())
                    pts.put(pObj)
                }
                put("customPoints", pts)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeFeatures(json: String): List<CadFeature> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            val result = ArrayList<CadFeature>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val ptsArray = obj.optJSONArray("customPoints")
                val pts = mutableListOf<Vec2>()
                if (ptsArray != null) {
                    for (j in 0 until ptsArray.length()) {
                        val p = ptsArray.getJSONObject(j)
                        pts.add(Vec2(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat()))
                    }
                }
                result.add(
                    CadFeature(
                        id = obj.optString("id", "feat_$i"),
                        name = obj.optString("name", "عملية ${i + 1}"),
                        type = runCatching { CadFeatureType.valueOf(obj.optString("type")) }
                            .getOrDefault(CadFeatureType.EXTRUDE_BOSS),
                        plane = runCatching { CadPlane.valueOf(obj.optString("plane")) }
                            .getOrDefault(CadPlane.TOP),
                        profile = runCatching { SketchProfileType.valueOf(obj.optString("profile")) }
                            .getOrDefault(SketchProfileType.RECTANGLE),
                        suppressed = obj.optBoolean("suppressed", false),
                        offsetX = obj.optDouble("offsetX", 0.0).toFloat(),
                        offsetY = obj.optDouble("offsetY", 0.0).toFloat(),
                        offsetZ = obj.optDouble("offsetZ", 0.0).toFloat(),
                        width = obj.optDouble("width", 40.0).toFloat(),
                        height = obj.optDouble("height", 40.0).toFloat(),
                        depth = obj.optDouble("depth", 16.0).toFloat(),
                        innerDiameter = obj.optDouble("innerDiameter", 0.0).toFloat(),
                        bevel = obj.optDouble("bevel", 1.5).toFloat(),
                        draftAngle = obj.optDouble("draftAngle", 0.0).toFloat(),
                        sides = obj.optInt("sides", 6),
                        sweepAngle = obj.optDouble("sweepAngle", 360.0).toFloat(),
                        patternCount = obj.optInt("patternCount", 1),
                        patternRadius = obj.optDouble("patternRadius", 22.0).toFloat(),
                        patternSpacing = obj.optDouble("patternSpacing", 18.0).toFloat(),
                        isCircularPattern = obj.optBoolean("isCircularPattern", true),
                        wallThickness = obj.optDouble("wallThickness", 2.5).toFloat(),
                        loftTopScale = obj.optDouble("loftTopScale", 0.55).toFloat(),
                        loftTopProfile = runCatching { SketchProfileType.valueOf(obj.optString("loftTopProfile")) }
                            .getOrDefault(SketchProfileType.CIRCLE),
                        sweepPathType = runCatching { SweepPathType.valueOf(obj.optString("sweepPathType")) }
                            .getOrDefault(SweepPathType.CURVED_PIPE),
                        holeWizardType = runCatching { HoleWizardType.valueOf(obj.optString("holeWizardType")) }
                            .getOrDefault(HoleWizardType.SIMPLE),
                        mirrorPlane = runCatching { CadPlane.valueOf(obj.optString("mirrorPlane")) }
                            .getOrDefault(CadPlane.RIGHT),
                        cornerFillet2D = obj.optDouble("cornerFillet2D", 0.0).toFloat(),
                        customPoints = pts
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }
}
