package com.an0obis.magicduel.ui

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * The tutorial's hand: a white glove in a mage's sleeve, one finger out, tapping the same spot over and
 * over. Drawn in code, so it is sharp at any size.
 */
internal class PointingHand {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = INK
    }

    // Drawn pointing straight up, [LENGTH] long, the fingertip at (0, 0).
    private val glove = Path().apply {
        addRoundRect(-11f, 0f, 11f, 84f, 11f, 11f, Path.Direction.CW) // the pointing finger
        join(finger(9f, 40f, 30f))
        join(finger(28f, 45f, 48f))
        join(finger(46f, 53f, 63f))
        join(Path().apply { addRoundRect(-11f, 62f, 63f, 116f, 20f, 20f, Path.Direction.CW) })
        join(Path().apply {
            addRoundRect(-12f, 52f, 9f, 100f, 10f, 10f, Path.Direction.CW)
            transform(Matrix().apply { setRotate(-34f, 0f, 98f) })
        }) // the thumb
    }
    private val sleeve = Path().apply {
        moveTo(-4f, 116f)
        lineTo(56f, 116f)
        lineTo(66f, LENGTH)
        lineTo(-14f, LENGTH)
        close()
    }
    private val trim = RectF(-9f, 108f, 61f, 121f)

    private fun finger(l: Float, t: Float, r: Float) =
        Path().apply { addRoundRect(l, t, r, 92f, (r - l) / 2f, (r - l) / 2f, Path.Direction.CW) }

    private fun Path.join(other: Path) {
        op(other, Path.Op.UNION)
    }

    /**
     * Taps at ([x], [y]), the hand [size] long and coming from the lower right ([side] 1) or the lower
     * left (-1); [t] is how long it has been showing, [show] how visible it is (0..1).
     */
    fun draw(c: Canvas, x: Float, y: Float, size: Float, side: Float, t: Float, show: Float) {
        val k = size / LENGTH
        val p = (t % PERIOD) / PERIOD
        // Comes down on the spell, rests on it for a moment and lifts off again.
        val near = smooth01(p / PRESS_AT) * (1f - smooth01((p - RELEASE_AT) / (1f - RELEASE_AT)))
        val wave = (p - PRESS_AT) / (1f - PRESS_AT)
        if (wave > 0f) {
            line.color = withAlpha(0xFFFFFFFF.toInt(), (230 * show * (1f - wave)).toInt())
            line.strokeWidth = 6f * k
            c.drawCircle(x, y, (10f + 42f * wave) * k, line)
        }
        c.save()
        c.translate(x, y)
        c.scale(k * side, k)
        c.rotate(-TILT)
        c.translate(0f, LIFT * (1f - near))
        val alpha = (255 * show).toInt()
        line.color = withAlpha(INK, alpha)
        line.strokeWidth = 7f
        // The whole outline first, so no line runs where the parts meet.
        c.drawPath(sleeve, line)
        c.drawPath(glove, line)
        fill.color = withAlpha(SLEEVE, alpha)
        c.drawPath(sleeve, fill)
        fill.color = withAlpha(GLOVE, alpha)
        c.drawPath(glove, fill)
        // Between the folded fingers.
        line.strokeWidth = 3.5f
        c.drawLine(10f, 56f, 10f, 78f, line)
        c.drawLine(29f, 60f, 29f, 78f, line)
        c.drawLine(47f, 66f, 47f, 80f, line)
        c.drawRoundRect(trim, 6f, 6f, line)
        fill.color = withAlpha(GOLD, alpha)
        c.drawRoundRect(trim, 6f, 6f, fill)
        c.restore()
    }

    private companion object {
        const val LENGTH = 142f

        /** One tap, in seconds, and the parts of it at which the finger touches and leaves the spell. */
        const val PERIOD = 1.25f
        const val PRESS_AT = 0.3f
        const val RELEASE_AT = 0.55f

        /** How far the finger lifts between taps, and how far the hand leans to the side (degrees). */
        const val LIFT = 26f
        const val TILT = 28f

        val INK = 0xFF231A3A.toInt()
        val GLOVE = 0xFFFFF6E6.toInt()
        val SLEEVE = 0xFF6B46C1.toInt()
    }
}
