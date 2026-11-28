package app.darzyy.boost

import android.content.Context
import android.graphics.*
import android.view.View

/** Animasi: joker ungu berjalan di trotoar malam. HP di tangan kiri, pisau mainan kartun di tangan kanan. */
class WalkView(c: Context) : View(c) {
    private val bust = BitmapFactory.decodeResource(resources, R.drawable.jester)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t0 = System.nanoTime()
    private val win = FloatArray(48) { java.util.Random(it * 31L + 7).nextFloat() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val t = (System.nanoTime() - t0) / 1e9f
        val cx = w / 2; val hv = h * .36f; val speed = .9f; val ph = t * 2f * Math.PI.toFloat() * 1.5f
        // langit + bulan
        p.shader = LinearGradient(0f, 0f, 0f, hv, 0xFF1B0F3A.toInt(), 0xFF3B1D6E.toInt(), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, hv + 2, p); p.shader = null
        p.color = 0xFFEDE7FA.toInt(); c.drawCircle(w * .8f, h * .12f, h * .045f, p); p.color = 0xFF2A1458.toInt(); c.drawCircle(w * .8f + h * .02f, h * .11f, h * .04f, p)
        p.color = 0xFF0B0716.toInt(); c.drawRect(0f, hv, w, h, p)
        // gedung kiri/kanan (jauh -> dekat)
        val n = 9
        for (side in intArrayOf(-1, 1)) for (k in 0 until n) {
            val z = (k + (t * speed) % 1f) / n; val s = z * z; val y = hv + (h - hv) * s
            val edge = w * (.09f + .56f * s); val bh = h * (.10f + .9f * s) * (.7f + .6f * ((k * 37 % 10) / 10f)); val bw = w * (.35f * s + .05f)
            val x0 = if (side < 0) cx - edge - bw else cx + edge; val x1 = if (side < 0) cx - edge else cx + edge + bw
            p.color = Color.rgb((22 + 20 * s).toInt(), (14 + 8 * s).toInt(), (40 + 30 * s).toInt()); c.drawRect(x0, y - bh, x1, y, p)
            p.color = 0xFFFFD27A.toInt(); p.alpha = (60 + 150 * s).toInt(); val ww = (x1 - x0) / 6f
            for (r in 0 until 4) for (q in 0 until 3) if (win[(k * 5 + r * 3 + q + (side + 1) * 7) % 48] > .45f)
                c.drawRect(x0 + ww * (q * 2 + .5f), y - bh + bh * (.1f + r * .2f), x0 + ww * (q * 2 + 1.3f), y - bh + bh * (.18f + r * .2f), p)
            p.alpha = 255
        }
        // trotoar
        val pa = Path(); pa.moveTo(cx - w * .09f, hv); pa.lineTo(cx + w * .09f, hv); pa.lineTo(cx + w * .65f, h); pa.lineTo(cx - w * .65f, h); pa.close()
        p.shader = LinearGradient(0f, hv, 0f, h, 0xFF2B2640.toInt(), 0xFF4A4468.toInt(), Shader.TileMode.CLAMP); c.drawPath(pa, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = 0xFF14101F.toInt()
        for (k in 0 until 14) { val z = (k + (t * speed * 2f) % 1f) / 14f; val s = z * z; val y = hv + (h - hv) * s; val half = w * (.09f + .56f * s); c.drawLine(cx - half, y, cx + half, y, p) }
        for (f in listOf(-.5f, 0f, .5f)) c.drawLine(cx + f * w * .09f, hv, cx + f * w * .65f, h, p)
        p.style = Paint.Style.FILL
        // lampu jalan
        for (side in intArrayOf(-1, 1)) for (k in 0 until 4) {
            val z = (k + (t * speed * .5f) % 1f) / 4f; val s = z * z; val y = hv + (h - hv) * s; val x = cx + side * w * (.09f + .56f * s) * .97f; val ph2 = h * (.05f + .28f * s)
            p.color = 0xFF2A2440.toInt(); p.strokeWidth = 2f + 6f * s; p.style = Paint.Style.STROKE; c.drawLine(x, y, x, y - ph2, p); p.style = Paint.Style.FILL
            p.color = 0x55C084FC; c.drawCircle(x, y - ph2, h * (.015f + .07f * s), p); p.color = 0xFFEDE7FA.toInt(); c.drawCircle(x, y - ph2, h * (.006f + .02f * s), p)
        }
        // ---- karakter ----
        val ap = Math.min(1f, t / 1.5f); val sc = .62f + .38f * (1 - (1 - ap) * (1 - ap)); val u = h * sc; val base = h * .9f
        val bob = Math.abs(Math.sin(ph.toDouble())).toFloat() * u * .018f; val sway = Math.sin(ph / 2.0).toFloat() * u * .012f
        c.save(); c.translate(sway, -bob)
        p.color = 0x66000000; c.drawOval(cx - u * .22f, base - u * .02f, cx + u * .22f, base + u * .04f, p)
        // kaki
        for (i in 0..1) {
            val sg = if (i == 0) -1f else 1f; val pi2 = ph + i * Math.PI.toFloat(); val lift = Math.max(0f, Math.sin(pi2.toDouble()).toFloat()) * u * .07f
            val hx = cx + sg * u * .05f; val hy = base - u * .26f; val fx = cx + sg * u * .075f + Math.cos(pi2.toDouble()).toFloat() * u * .015f; val fy = base - lift - u * .015f
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = u * .08f; p.color = 0xFF4C1D95.toInt(); c.drawLine(hx, hy, fx, fy, p)
            p.strokeWidth = u * .02f; p.color = 0xFFC084FC.toInt(); c.drawLine(hx + sg * u * .03f, hy, fx + sg * u * .03f, fy, p); p.style = Paint.Style.FILL
            p.color = 0xFF111111.toInt(); c.drawOval(fx - u * .06f, fy - u * .02f, fx + u * .06f + sg * u * .02f, fy + u * .035f, p)
        }
        // badan
        val tb = Path(); tb.moveTo(cx - u * .13f, base - u * .50f); tb.lineTo(cx + u * .13f, base - u * .50f); tb.lineTo(cx + u * .10f, base - u * .24f); tb.lineTo(cx - u * .10f, base - u * .24f); tb.close()
        p.color = 0xFF6D28D9.toInt(); c.drawPath(tb, p)
        p.color = 0xFF4C1D95.toInt(); val dm = Path(); dm.moveTo(cx - u * .065f, base - u * .46f); dm.lineTo(cx, base - u * .39f); dm.lineTo(cx - u * .065f, base - u * .32f); dm.lineTo(cx - u * .13f, base - u * .39f); dm.close(); c.drawPath(dm, p)
        for (k in 0..2) { p.color = 0xFFEDE7FA.toInt(); c.drawCircle(cx, base - u * (.44f - k * .07f), u * .012f, p) }
        val sw = Math.sin(ph.toDouble()).toFloat() * u * .03f
        // lengan kiri layar: HP
        arm(c, cx - u * .13f, base - u * .49f, cx - u * .22f, base - u * .36f + sw, cx - u * .17f, base - u * .45f + sw * .5f, u)
        val phx = cx - u * .185f; val phy = base - u * .53f + sw * .5f
        val gl = .8f + .2f * Math.sin(t * 9.0).toFloat(); p.color = Color.argb((90 * gl).toInt(), 179, 136, 255); c.drawCircle(phx, phy - u * .02f, u * .16f, p)
        c.save(); c.rotate(-12f, phx, phy); p.color = 0xFF0B0B10.toInt(); c.drawRoundRect(RectF(phx - u * .04f, phy - u * .07f, phx + u * .04f, phy + u * .07f), u * .012f, u * .012f, p)
        p.shader = LinearGradient(phx, phy - u * .06f, phx, phy + u * .06f, 0xFF7DD3FC.toInt(), 0xFFA855F7.toInt(), Shader.TileMode.CLAMP); c.drawRoundRect(RectF(phx - u * .033f, phy - u * .06f, phx + u * .033f, phy + u * .06f), u * .008f, u * .008f, p); p.shader = null; c.restore()
        p.color = 0xFFEDE7FA.toInt(); c.drawCircle(cx - u * .17f, base - u * .45f + sw * .5f, u * .03f, p)
        // lengan kanan layar: pisau (mainan kartun)
        val hx2 = cx + u * .27f; val hy2 = base - u * .22f - sw * .5f
        arm(c, cx + u * .13f, base - u * .49f, cx + u * .23f, base - u * .35f - sw, hx2, hy2, u)
        p.color = 0xFF1B1B22.toInt(); c.drawRoundRect(RectF(hx2 - u * .018f, hy2 - u * .07f, hx2 + u * .018f, hy2 + u * .01f), u * .006f, u * .006f, p)
        val bl = Path(); bl.moveTo(hx2 - u * .022f, hy2 + u * .01f); bl.lineTo(hx2 + u * .022f, hy2 + u * .01f); bl.lineTo(hx2 + u * .03f, hy2 + u * .2f); bl.close()
        p.color = 0xFFD1D5DB.toInt(); c.drawPath(bl, p)
        p.color = Color.argb((140 + 110 * Math.sin(t * 4.0)).toInt().coerceIn(0, 255), 255, 255, 255); p.style = Paint.Style.STROKE; p.strokeWidth = u * .006f; c.drawLine(hx2 - u * .004f, hy2 + u * .03f, hx2 + u * .012f, hy2 + u * .15f, p); p.style = Paint.Style.FILL
        p.color = 0xFFEDE7FA.toInt(); c.drawCircle(hx2, hy2 - u * .02f, u * .03f, p)
        // kepala (bust joker)
        val bh = u * .38f; val bw2 = bh * bust.width / bust.height; c.save(); c.rotate(Math.sin(ph / 2.0).toFloat() * 2f, cx, base - u * .48f)
        c.drawBitmap(bust, null, RectF(cx - bw2 / 2, base - u * .48f - bh * .93f, cx + bw2 / 2, base - u * .48f + bh * .07f), p); c.restore()
        c.restore()
        p.shader = RadialGradient(cx, h * .5f, h * .95f, 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, h, p); p.shader = null
        postInvalidateOnAnimation()
    }

    private fun arm(c: Canvas, sx: Float, sy: Float, ex: Float, ey: Float, hx: Float, hy: Float, u: Float) {
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = u * .065f; p.color = 0xFF7C3AED.toInt()
        c.drawLine(sx, sy, ex, ey, p); c.drawLine(ex, ey, hx, hy, p); p.style = Paint.Style.FILL
    }
}
