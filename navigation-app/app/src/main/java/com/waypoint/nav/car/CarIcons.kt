package com.waypoint.nav.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.car.app.model.CarIcon
import androidx.core.graphics.PathParser
import androidx.core.graphics.drawable.IconCompat
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step
import com.waypoint.nav.ui.IconPaths

/** Car icons drawn from the same stroke artwork as the phone screens. */
object CarIcons {
    private const val SIZE = 96
    private val cache = HashMap<String, CarIcon>()

    fun icon(path: String, color: Int = Color.WHITE, mirror: Boolean = false, rotate: Float = 0f, stroke: Float = 2.4f): CarIcon =
        cache.getOrPut("$path|$color|$mirror|$rotate|$stroke") {
            CarIcon.Builder(IconCompat.createWithBitmap(draw(path, color, mirror, rotate, stroke))).build()
        }

    fun maneuver(step: Step): CarIcon {
        val m = step.modifier.orEmpty()
        val right = m.endsWith("right")
        val left = m.endsWith("left")
        return when {
            step.kind == ManeuverKind.ARRIVE -> icon(IconPaths.FLAG, stroke = 2.6f)
            step.kind == ManeuverKind.ROUNDABOUT || step.kind == ManeuverKind.ROUNDABOUT_EXIT -> icon(IconPaths.ROUNDABOUT)
            step.kind == ManeuverKind.MERGE || step.kind == ManeuverKind.ON_RAMP -> icon(IconPaths.MERGE, mirror = left)
            m == "uturn" -> icon(IconPaths.UTURN, mirror = right, stroke = 2.6f)
            m.startsWith("slight") -> icon(IconPaths.STRAIGHT, rotate = if (right) 35f else -35f, stroke = 2.6f)
            right || left -> icon(IconPaths.TURN_RIGHT, mirror = left, stroke = 2.6f)
            else -> icon(IconPaths.STRAIGHT, stroke = 2.6f)
        }
    }

    private fun draw(pathData: String, color: Int, mirror: Boolean, rotate: Float, stroke: Float): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val path = PathParser.createPathFromPathData(pathData)
        val k = SIZE / 24f
        val matrix = Matrix().apply {
            if (rotate != 0f) postRotate(rotate, 12f, 12f)
            if (mirror) postScale(-1f, 1f, 12f, 12f)
            postScale(k, k)
        }
        path.transform(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = stroke * k
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        Canvas(bmp).drawPath(path, paint)
        return bmp
    }
}
