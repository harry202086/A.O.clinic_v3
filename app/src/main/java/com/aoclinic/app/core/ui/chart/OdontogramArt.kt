package com.aoclinic.app.core.ui.chart

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import org.json.JSONObject

data class ToothArt(
    val u: Int,
    val type: String,
    val outlinePath: Path,
    val shadowPath: Path,
    val detailPaths: List<Path>,
    val bounds: Rect,
    val slotCenter: Offset
)

object OdontogramArt {
    const val CANVAS_W = 430f
    const val CANVAS_H = 322f
    const val MIDLINE_X = 215f

    private var cachedMap: Map<Int, ToothArt>? = null

    fun getTeeth(context: Context): Map<Int, ToothArt> {
        cachedMap?.let { return it }
        return synchronized(this) {
            cachedMap?.let { return it }
            val jsonString = context.assets.open("odontogram_teeth.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)
            val teethArray = root.getJSONArray("teeth")
            val map = mutableMapOf<Int, ToothArt>()
            for (i in 0 until teethArray.length()) {
                val obj = teethArray.getJSONObject(i)
                val u = obj.getInt("u")
                val type = obj.getString("type")
                val oPath = PathParser().parsePathString(obj.getString("o")).toPath()
                val sPath = PathParser().parsePathString(obj.getString("s")).toPath()
                val lArray = obj.getJSONArray("l")
                val lPaths = List(lArray.length()) { idx ->
                    PathParser().parsePathString(lArray.getString(idx)).toPath()
                }
                val bounds = oPath.getBounds()
                val center = bounds.center
                map[u] = ToothArt(
                    u = u,
                    type = type,
                    outlinePath = oPath,
                    shadowPath = sPath,
                    detailPaths = lPaths,
                    bounds = bounds,
                    slotCenter = center
                )
            }
            cachedMap = map
            map
        }
    }
}
