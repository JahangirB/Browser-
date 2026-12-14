package com.waypoint.nav.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.core.graphics.PathParser
import androidx.core.graphics.drawable.IconCompat
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step
import com.waypoint.nav.ui.IconPaths

/**
 * Car icons drawn from the same stroke artwork as the phone screens.
 *
 * Row, action and message icons carry [CarColor.DEFAULT] so the host recolours them for
 * its current day or night look. Maneuver arrows are left untinted: the host draws them
 * on its own navigation card, which keeps one colour scheme.
 */
object CarIcons {
    private const val SIZE = 96
    private val cache = HashMap<String, CarIcon>()

    fun icon(path: String, mirror: Boolean = false, rotate: Float = 0f, stroke: Float = 2.4f): CarIcon =
        build(path, mirror, rotate, stroke, CarColor.DEFAULT)

    private fun arrow(path: String, mirror: Boolean = false, rotate: Float = 0f, stroke: Float = 2.4f): CarIcon =
        build(path, mirror, rotate, stroke, null)

    private fun build(path: String, mirror: Boolean, rotate: Float, stroke: Float, tint: CarColor?): CarIcon =
        cache.getOrPut("$path|$mirror|$rotate|$stroke|${tint != null}") {
            CarIcon.Builder(IconCompat.createWithBitmap(draw(path, Color.WHITE, mirror, rotate, stroke)))
                .apply { tint?.let { setTint(it) } }
                .build()
        }

    fun maneuver(step: Step): CarIcon {
        val m = step.modifier.orEmpty()
        val right = m.endsWith("right")
        val left = m.endsWith("left")
        return when {
            step.kind == ManeuverKind.ARRIVE -> arrow(IconPaths.FLAG, stroke = 2.6f)
            step.kind == ManeuverKind.ROUNDABOUT || step.kind == ManeuverKind.ROUNDABOUT_EXIT -> arrow(IconPaths.ROUNDABOUT)
            step.kind == ManeuverKind.MERGE || step.kind == ManeuverKind.ON_RAMP -> arrow(IconPaths.MERGE, mirror = left)
            m == "uturn" -> arrow(IconPaths.UTURN, mirror = right, stroke = 2.6f)
            m.startsWith("slight") -> arrow(IconPaths.STRAIGHT, rotate = if (right) 35f else -35f, stroke = 2.6f)
            right || left -> arrow(IconPaths.TURN_RIGHT, mirror = left, stroke = 2.6f)
            else -> arrow(IconPaths.STRAIGHT, stroke = 2.6f)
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
