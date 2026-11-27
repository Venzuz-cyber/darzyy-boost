package app.darzyy.boost

import android.content.Context
import android.graphics.*
import android.graphics.drawable.*
import android.view.View
import android.widget.TextView

val INK = 0xFF111111.toInt(); val BLU = 0xFF2F7BFF.toInt(); val YEL = 0xFFFFD23F.toInt()
val RED = 0xFFFF4B52.toInt(); val MNT = 0xFF35D6A0.toInt(); val CARD = 0xFF1E3A9C.toInt()

fun Context.dpi(v: Int) = (v * resources.displayMetrics.density).toInt()

/** Gaya kartun: garis hitam tebal + bayangan keras. */
fun Context.toon(fill: Int, r: Int = 16, off: Int = 3): Drawable {
    val sh = GradientDrawable().apply { setColor(INK); cornerRadius = dpi(r).toFloat() }
    val m = GradientDrawable().apply { setColor(fill); cornerRadius = dpi(r).toFloat(); setStroke(dpi(2), INK) }
    return LayerDrawable(arrayOf<Drawable>(sh, m)).apply { setLayerInset(0, dpi(off), dpi(off), 0, 0); setLayerInset(1, 0, 0, dpi(off), dpi(off)) }
}

fun Context.toonOval(fill: Int, off: Int = 3): Drawable {
    val sh = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(INK) }
    val m = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(fill); setStroke(dpi(2), INK) }
    return LayerDrawable(arrayOf<Drawable>(sh, m)).apply { setLayerInset(0, dpi(off), dpi(off), 0, 0); setLayerInset(1, 0, 0, dpi(off), dpi(off)) }
}

fun Context.tx(t: String, sz: Float = 14f, color: Int = Color.WHITE, heavy: Boolean = false) = TextView(this).apply {
    text = t; textSize = sz; setTextColor(color)
    if (heavy) { typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); setShadowLayer(1f, dpi(2).toFloat(), dpi(2).toFloat(), INK) }
}

/** Indikator lingkaran ala kartun (CPU / RAM). */
class Ring(c: Context) : View(c) {
    var pct = 0; var label = ""; var col = RED
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-black", Typeface.NORMAL) }
    fun set(v: Int) { pct = v.coerceIn(0, 100); invalidate() }
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val s = Math.min(w, height.toFloat()); val sw = s * .13f
        val r = RectF(sw, sw, s - sw, s - sw); r.offset((w - s) / 2, 0f)
        p.strokeWidth = sw + 6f; p.color = INK; cv.drawArc(r, 0f, 360f, false, p)
        p.strokeWidth = sw; p.color = 0xFF1B2F7A.toInt(); cv.drawArc(r, 0f, 360f, false, p)
        p.color = col; cv.drawArc(r, -90f, 360f * pct / 100f, false, p)
        t.color = Color.WHITE; t.setShadowLayer(1f, 3f, 3f, INK)
        t.textSize = s * .26f; cv.drawText("$pct%", w / 2, s / 2 + s * .05f, t)
        t.textSize = s * .13f; cv.drawText(label, w / 2, s / 2 + s * .27f, t)
    }
}
