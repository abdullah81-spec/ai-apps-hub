package com.example.cad.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.cad.data.CadJsonCodec
import java.io.File
import java.util.Locale

enum class CadExportFormat(val ext: String, val label: String, val mimeType: String) {
    STL("stl", "STL (طباعة 3D / SolidWorks)", "model/stl"),
    OBJ("obj", "OBJ (ملف مجسم ثلاثي الأبعاد)", "text/plain"),
    DXF("dxf", "DXF (مخطط هندسي 2D AutoCAD)", "application/dxf"),
    SLDPRT_JSON("sldprt.json", "ملف SolidCAD بارامتري (.JSON)", "application/json")
}

object CadExporter {

    fun exportAndCreateShareIntent(
        context: Context,
        partName: String,
        mesh: CadMesh,
        format: CadExportFormat,
        features: List<CadFeature> = emptyList()
    ): Intent {
        val safeName = partName
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifEmpty { "SolidCAD_Part" }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "${safeName}.${format.ext}")

        val content = when (format) {
            CadExportFormat.STL -> buildAsciiStl(safeName, mesh)
            CadExportFormat.OBJ -> buildWavefrontObj(safeName, mesh)
            CadExportFormat.DXF -> buildDxf2D(safeName, mesh)
            CadExportFormat.SLDPRT_JSON -> CadJsonCodec.encodeFeatures(features)
        }
        file.writeText(content)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeName.${format.ext}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "تصدير $safeName.${format.ext}")
    }

    fun buildAsciiStl(solidName: String, mesh: CadMesh): String {
        val sb = StringBuilder(mesh.triangles.size * 180 + 64)
        sb.append("solid ").append(solidName).append('\n')
        for (tri in mesh.triangles) {
            sb.append(
                String.format(
                    Locale.US,
                    "  facet normal %.5f %.5f %.5f\n",
                    tri.normal.x, tri.normal.y, tri.normal.z
                )
            )
            sb.append("    outer loop\n")
            sb.append(String.format(Locale.US, "      vertex %.5f %.5f %.5f\n", tri.v0.x, tri.v0.y, tri.v0.z))
            sb.append(String.format(Locale.US, "      vertex %.5f %.5f %.5f\n", tri.v1.x, tri.v1.y, tri.v1.z))
            sb.append(String.format(Locale.US, "      vertex %.5f %.5f %.5f\n", tri.v2.x, tri.v2.y, tri.v2.z))
            sb.append("    endloop\n")
            sb.append("  endfacet\n")
        }
        sb.append("endsolid ").append(solidName).append('\n')
        return sb.toString()
    }

    fun buildWavefrontObj(solidName: String, mesh: CadMesh): String {
        val sb = StringBuilder(mesh.triangles.size * 90 + 128)
        sb.append("# Exported by SolidCAD for Android\n")
        sb.append("o ").append(solidName).append('\n')
        var idx = 1
        for (tri in mesh.triangles) {
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", tri.v0.x, tri.v0.y, tri.v0.z))
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", tri.v1.x, tri.v1.y, tri.v1.z))
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", tri.v2.x, tri.v2.y, tri.v2.z))
            sb.append("f ").append(idx).append(' ').append(idx + 1).append(' ').append(idx + 2).append('\n')
            idx += 3
        }
        return sb.toString()
    }

    /**
     * Generates a valid ASCII DXF 2D orthographic Top+Front projection for AutoCAD / SolidWorks.
     */
    fun buildDxf2D(solidName: String, mesh: CadMesh): String {
        val sb = StringBuilder(mesh.edges.size * 96 + 256)
        sb.append("0\nSECTION\n2\nHEADER\n9\n\$INSUNITS\n70\n4\n0\nENDSEC\n")
        sb.append("0\nSECTION\n2\nENTITIES\n")
        // Front view (XY)
        for (edge in mesh.edges) {
            sb.append("0\nLINE\n8\nFRONT_VIEW\n")
            sb.append(String.format(Locale.US, "10\n%.4f\n20\n%.4f\n30\n0.0\n", edge.a.x, edge.a.y))
            sb.append(String.format(Locale.US, "11\n%.4f\n21\n%.4f\n31\n0.0\n", edge.b.x, edge.b.y))
        }
        // Top view offset below Front view
        val offsetY = -(mesh.massProperties.boundingBox.sizeY + 40f)
        for (edge in mesh.edges) {
            sb.append("0\nLINE\n8\nTOP_VIEW\n")
            sb.append(String.format(Locale.US, "10\n%.4f\n20\n%.4f\n30\n0.0\n", edge.a.x, edge.a.z + offsetY))
            sb.append(String.format(Locale.US, "11\n%.4f\n21\n%.4f\n31\n0.0\n", edge.b.x, edge.b.z + offsetY))
        }
        sb.append("0\nENDSEC\n0\nEOF\n")
        return sb.toString()
    }
}
