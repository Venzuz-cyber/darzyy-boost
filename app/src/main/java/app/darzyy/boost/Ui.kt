package app.darzyy.boost

import android.content.Context
import android.graphics.*
import android.graphics.drawable.*
import android.view.View
import android.widget.TextView

val BG = 0xFF0F1114.toInt(); val CARD = 0xFF1B1E24.toInt(); val CARD2 = 0xFF23272E.toInt()
val ACC = 0xFFA855F7.toInt(); val ACD = 0xFF3A2766.toInt(); val TXT = 0xFFEDE7FA.toInt(); val MUT = 0xFF8D889B.toInt()
val PINK = 0xFFE040FB.toInt(); val IND = 0xFF6366F1.toInt()

fun Context.dpi(v: Int) = (v * resources.displayMetrics.density).toInt()
fun Context.rr(fill: Int, r: Int = 16, stroke: Int = 0, sw: Int = 0): Drawable =
    GradientDrawable().apply { setColor(fill); cornerRadius = dpi(r).toFloat(); if (sw > 0) setStroke(dpi(sw), stroke) }
fun Context.tx(t: String, sz: Float = 14f, color: Int = TXT, bold: Boolean = false) = TextView(this).apply {
    text = t; textSize = sz; setTextColor(color); typeface = Typeface.create("sans-serif-condensed", if (bold) Typeface.BOLD else Typeface.NORMAL)
}

/** Bentuk dengan sudut terpotong (gaya gamer). */
class Chamfer(private val fill: Int, private val stroke: Int = 0, private val sw: Float = 0f, private val tl: Float, private val tr: Float = tl,
              private val br: Float = tl, private val bl: Float = tl, private val fill2: Int = fill) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c: Canvas) {
        val l = bounds.left + sw / 2; val t = bounds.top + sw / 2; val r = bounds.right - sw / 2; val b = bounds.bottom - sw / 2
        val pa = Path()
        pa.moveTo(l + tl, t); pa.lineTo(r - tr, t); pa.lineTo(r, t + tr); pa.lineTo(r, b - br); pa.lineTo(r - br, b); pa.lineTo(l + bl, b); pa.lineTo(l, b - bl); pa.lineTo(l, t + tl); pa.close()
        p.style = Paint.Style.FILL; p.color = fill; p.shader = if (fill2 != fill) LinearGradient(l, t, r, t, fill, fill2, Shader.TileMode.CLAMP) else null
        c.drawPath(pa, p)
        if (sw > 0) { p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = sw; p.color = stroke; c.drawPath(pa, p) }
    }
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(cf: ColorFilter?) {}
    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Ikon garis sederhana (tanpa emoji). */
class Ico(c: Context, private val kind: String, private var col: Int = ACC) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    fun tint(c: Int) { col = c; invalidate() }
    override fun onDraw(c: Canvas) {
        val s = Math.min(width, height).toFloat(); if (s <= 0f) return
        c.save(); c.translate((width - s) / 2, (height - s) / 2)
        p.color = col; p.style = Paint.Style.STROKE; p.strokeWidth = s * .09f
        fun l(a: Float, b: Float, x: Float, y: Float) { c.drawLine(a * s, b * s, x * s, y * s, p) }
        fun o(x: Float, y: Float, r: Float, f: Boolean = false) { p.style = if (f) Paint.Style.FILL else Paint.Style.STROKE; c.drawCircle(x * s, y * s, r * s, p); p.style = Paint.Style.STROKE }
        fun ar(a: Float, b: Float, x: Float, y: Float, st: Float, sw: Float) { c.drawArc(RectF(a * s, b * s, x * s, y * s), st, sw, false, p) }
        fun rc(a: Float, b: Float, x: Float, y: Float, f: Boolean = false) { p.style = if (f) Paint.Style.FILL else Paint.Style.STROKE; c.drawRoundRect(RectF(a * s, b * s, x * s, y * s), s * .06f, s * .06f, p); p.style = Paint.Style.STROKE }
        fun pg(f: Boolean, vararg v: Float) {
            val pa = Path(); pa.moveTo(v[0] * s, v[1] * s); var i = 2; while (i < v.size) { pa.lineTo(v[i] * s, v[i + 1] * s); i += 2 }; pa.close()
            p.style = if (f) Paint.Style.FILL else Paint.Style.STROKE; c.drawPath(pa, p); p.style = Paint.Style.STROKE
        }
        when (kind) {
            "grid" -> { rc(.1f, .1f, .46f, .46f, true); rc(.54f, .1f, .9f, .46f, true); rc(.1f, .54f, .46f, .9f, true); rc(.54f, .54f, .9f, .9f, true) }
            "bolt" -> pg(true, .6f, .04f, .2f, .56f, .46f, .56f, .38f, .96f, .8f, .4f, .54f, .4f)
            "flask" -> { pg(false, .38f, .1f, .62f, .1f, .62f, .38f, .86f, .86f, .14f, .86f, .38f, .38f); l(.3f, .1f, .7f, .1f) }
            "refresh" -> { ar(.15f, .15f, .85f, .85f, -50f, 280f); pg(true, .72f, .12f, .9f, .4f, .58f, .38f) }
            "info" -> { o(.5f, .5f, .38f); l(.5f, .46f, .5f, .72f); o(.5f, .3f, .035f, true) }
            "wifi" -> { ar(.05f, .35f, .95f, 1.25f, 225f, 90f); ar(.2f, .5f, .8f, 1.1f, 225f, 90f); ar(.33f, .63f, .67f, .97f, 225f, 90f); o(.5f, .82f, .05f, true) }
            "lock" -> { rc(.22f, .45f, .78f, .9f); ar(.32f, .12f, .68f, .8f, 180f, 180f) }
            "moon" -> {
                val a = Path(); a.addCircle(.5f * s, .5f * s, .4f * s, Path.Direction.CW)
                val b = Path(); b.addCircle(.68f * s, .38f * s, .34f * s, Path.Direction.CW); a.op(b, Path.Op.DIFFERENCE)
                p.style = Paint.Style.FILL; c.drawPath(a, p); p.style = Paint.Style.STROKE
            }
            "sun" -> {
                o(.5f, .5f, .2f, true)
                for (i in 0..7) { val t = Math.toRadians(i * 45.0); val cx = Math.cos(t).toFloat(); val cy = Math.sin(t).toFloat(); l(.5f + .3f * cx, .5f + .3f * cy, .5f + .44f * cx, .5f + .44f * cy) }
            }
            "cross" -> { o(.5f, .5f, .28f); l(.5f, .04f, .5f, .3f); l(.5f, .7f, .5f, .96f); l(.04f, .5f, .3f, .5f); l(.7f, .5f, .96f, .5f) }
            "speed" -> { ar(.08f, .2f, .92f, 1.04f, 180f, 180f); l(.5f, .62f, .72f, .36f); o(.5f, .62f, .05f, true) }
            "gyro" -> { o(.5f, .5f, .4f); o(.5f, .5f, .15f, true); l(.5f, .04f, .5f, .14f) }
            "touch" -> { o(.5f, .4f, .1f, true); o(.5f, .4f, .3f); l(.5f, .7f, .5f, .95f) }
            "shot" -> {
                l(.1f, .1f, .1f, .32f); l(.1f, .1f, .32f, .1f); l(.9f, .1f, .9f, .32f); l(.9f, .1f, .68f, .1f)
                l(.1f, .9f, .1f, .68f); l(.1f, .9f, .32f, .9f); l(.9f, .9f, .9f, .68f); l(.9f, .9f, .68f, .9f); o(.5f, .5f, .08f, true)
            }
            "ripple" -> { o(.5f, .5f, .1f, true); o(.5f, .5f, .38f) }
            "cpu" -> { rc(.25f, .25f, .75f, .75f); for (t in listOf(.38f, .62f)) { l(t, .1f, t, .25f); l(t, .75f, t, .9f); l(.1f, t, .25f, t); l(.75f, t, .9f, t) } }
            "ram" -> { rc(.08f, .3f, .92f, .7f); l(.28f, .42f, .28f, .58f); l(.5f, .42f, .5f, .58f); l(.72f, .42f, .72f, .58f) }
            "disk" -> { rc(.12f, .14f, .88f, .38f); rc(.12f, .42f, .88f, .66f); rc(.12f, .7f, .88f, .9f) }
            "power" -> { ar(.15f, .15f, .85f, .85f, -60f, 300f); l(.5f, .08f, .5f, .5f) }
            "gear" -> { o(.5f, .5f, .2f); o(.5f, .5f, .38f) }
            "bat" -> { rc(.15f, .28f, .8f, .72f); l(.88f, .42f, .88f, .58f) }
            "pad" -> { rc(.08f, .28f, .92f, .72f); l(.28f, .42f, .28f, .58f); l(.2f, .5f, .36f, .5f); o(.68f, .46f, .04f, true); o(.78f, .56f, .04f, true) }
            "rocket" -> pg(true, .5f, .04f, .72f, .4f, .72f, .78f, .5f, .9f, .28f, .78f, .28f, .4f)
        }
        c.restore()
    }
}

/** Sisi panel CPU / RAM: garis miring ungu + angka. */
class Side(c: Context, private val label: String, private val left: Boolean) : View(c) {
    private var v = 0
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD); textAlign = Paint.Align.CENTER; color = Color.WHITE }
    fun set(x: Int) { v = x; invalidate() }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val n = 5; val sh = h / n
        c.save(); if (!left) c.scale(-1f, 1f, w / 2, 0f)
        for (i in 0 until n) {
            val f = i / (n - 1f); p.color = Color.argb(255, (224 - 150 * f).toInt(), (64 - 30 * f).toInt(), (251 - 60 * f).toInt()); p.alpha = (110 + 140 * (1 - f)).toInt()
            val y0 = i * sh + 3f; val y1 = (i + 1) * sh - 3f; val wi = w * (0.55f + 0.1f * i); val pa = Path()
            pa.moveTo(0f, y0); pa.lineTo(wi - sh * .5f, y0); pa.lineTo(wi, y1); pa.lineTo(0f, y1); pa.close(); c.drawPath(pa, p)
        }
        c.restore()
        val cx = if (left) w * .4f else w * .6f
        t.textSize = h * .2f; c.drawText(label, cx, h * .5f, t); t.textSize = h * .13f; c.drawText("$v%", cx, h * .68f, t)
    }
}

/** Latar peluncur: hex samar + garis neon ungu. */
class NeonBg(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private fun hex(c: Canvas, x: Float, y: Float, r: Float) {
        val pa = Path(); for (i in 0..5) { val a = Math.toRadians(60.0 * i + 30); val px = x + r * Math.cos(a).toFloat(); val py = y + r * Math.sin(a).toFloat(); if (i == 0) pa.moveTo(px, py) else pa.lineTo(px, py) }
        pa.close(); c.drawPath(pa, p)
    }
    private fun neon(c: Canvas, col: Int, vararg v: Float) {
        val pa = Path(); pa.moveTo(v[0], v[1]); var i = 2; while (i < v.size) { pa.lineTo(v[i], v[i + 1]); i += 2 }
        for ((w, a) in listOf(16f to 40, 9f to 90, 3.5f to 255)) { p.strokeWidth = w; p.color = col; p.alpha = a; c.drawPath(pa, p) }
    }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); c.drawColor(0xFF0A0A0F.toInt())
        p.color = Color.WHITE; p.alpha = 14; p.strokeWidth = 1.5f
        val r = h / 12f; var y = 0f; var row = 0
        while (y < h + r) { var x = if (row % 2 == 0) 0f else r * .87f; while (x < w + r) { hex(c, x, y, r * .5f); x += r * 1.74f }; y += r * 1.5f; row++ }
        neon(c, ACC, .215f * w, 0f, .335f * w, .265f * h); neon(c, ACC, .785f * w, 0f, .665f * w, .265f * h)
        neon(c, ACC, .39f * w, 0f, .435f * w, .12f * h, .565f * w, .12f * h, .61f * w, 0f)
        neon(c, PINK, .215f * w, h, .335f * w, .735f * h); neon(c, PINK, .785f * w, h, .665f * w, .735f * h)
    }
}
