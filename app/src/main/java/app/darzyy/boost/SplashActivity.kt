package app.darzyy.boost

import android.animation.*
import android.app.Activity
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*
import android.view.animation.*
import android.widget.*

class Spot(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val pa = Path()
        pa.moveTo(w * .46f, 0f); pa.lineTo(w * .54f, 0f); pa.lineTo(w * .88f, h * .78f); pa.lineTo(w * .12f, h * .78f); pa.close()
        p.shader = LinearGradient(0f, 0f, 0f, h * .78f, 0x88E9D5FF.toInt(), 0x0DA855F7, Shader.TileMode.CLAMP); cv.drawPath(pa, p)
    }
}

class Curtain(c: Context, private val inner: Boolean) : View(c) {
    private val p = Paint()
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val sw = w / 5f
        for (i in 0 until 5) { p.color = if (i % 2 == 0) 0xFF4C1D95.toInt() else 0xFF3B1578.toInt(); cv.drawRect(i * sw, 0f, (i + 1) * sw + 1, h, p) }
        p.shader = LinearGradient(0f, 0f, 0f, h, 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP); cv.drawRect(0f, 0f, w, h, p); p.shader = null
        p.color = 0xFFFFD23F.toInt(); if (inner) cv.drawRect(w - 8f, 0f, w, h, p) else cv.drawRect(0f, 0f, 8f, h, p)
    }
}

/** Animasi masuk: tirai panggung terbuka, lampu sorot, joker jatuh, teks glitch. */
class SplashActivity : Activity() {
    private val ui = Handler(Looper.getMainLooper())
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val dm = resources.displayMetrics; val W = dm.widthPixels.toFloat(); val H = dm.heightPixels.toFloat()
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF07050D.toInt()) }
        val spot = Spot(this).apply { alpha = 0f }; root.addView(spot, FrameLayout.LayoutParams(-1, -1))
        val floor = View(this).apply { background = rr(0x66A855F7, 200); alpha = 0f }
        root.addView(floor, FrameLayout.LayoutParams(dpi(220), dpi(34), Gravity.CENTER).apply { topMargin = dpi(190) })
        val jes = ImageView(this).apply { setImageResource(R.drawable.jester); adjustViewBounds = true; translationY = -H }
        root.addView(jes, FrameLayout.LayoutParams((W * .6f).toInt(), -2, Gravity.CENTER).apply { bottomMargin = dpi(60) })
        val letters = "JESTER KIT".map { ch -> tx(if (ch == ' ') "\u00A0" else ch.toString(), 34f, TXT, true).apply { alpha = 0f; letterSpacing = .06f } }
        val word = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; letters.forEach { addView(it) } }
        root.addView(word, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { topMargin = dpi(230) })
        val sub = tx("G A M E   S P A C E", 12f, MUT, true).apply { alpha = 0f }
        root.addView(sub, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { topMargin = dpi(290) })
        val enter = tx("ENTER  ›››", 22f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; letterSpacing = .12f; background = Chamfer(ACD, ACC, dpi(2).toFloat(), dpi(16).toFloat(), fill2 = 0xFF6B21A8.toInt())
            alpha = 0f; translationY = dpi(30).toFloat(); isEnabled = false
        }
        root.addView(enter, FrameLayout.LayoutParams((W * .7f).toInt(), dpi(62), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dpi(56) })
        val cl = Curtain(this, true); val cr = Curtain(this, false)
        root.addView(cl, FrameLayout.LayoutParams((W / 2f).toInt() + 2, -1, Gravity.START)); root.addView(cr, FrameLayout.LayoutParams((W / 2f).toInt() + 2, -1, Gravity.END))
        setContentView(root)

        fun glitch() {
            var n = 0
            val r = object : Runnable { override fun run() {
                n++; val cols = intArrayOf(TXT, PINK, IND, ACC)
                word.translationX = if (n < 9) (Math.random() * dpi(10) - dpi(5)).toFloat() else 0f
                letters.forEach { it.setTextColor(if (n < 9) cols[(Math.random() * 4).toInt()] else TXT) }
                if (n < 10) ui.postDelayed(this, 55)
            } }
            ui.post(r)
        }
        ui.postDelayed({
            cl.animate().translationX(-W / 2f - 12).setDuration(650).setInterpolator(AccelerateDecelerateInterpolator()).start()
            cr.animate().translationX(W / 2f + 12).setDuration(650).setInterpolator(AccelerateDecelerateInterpolator()).start()
        }, 200)
        ui.postDelayed({
            spot.animate().alpha(1f).setDuration(300).start(); floor.animate().alpha(1f).setDuration(500).start()
            jes.animate().translationY(0f).setDuration(650).setInterpolator(BounceInterpolator()).start()
        }, 600)
        ui.postDelayed({
            letters.forEachIndexed { i, t -> t.animate().setStartDelay(i * 40L).alpha(1f).setDuration(120).start() }
            sub.animate().setStartDelay(300).alpha(1f).setDuration(250).start(); glitch()
        }, 1200)
        ui.postDelayed({
            enter.animate().alpha(1f).translationY(0f).setDuration(260).withEndAction {
                enter.isEnabled = true
                ObjectAnimator.ofPropertyValuesHolder(enter, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.04f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.04f))
                    .apply { duration = 650; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() }
            }.start()
        }, 1450)
        enter.setOnClickListener {
            enter.isEnabled = false; enter.animate().alpha(0f).setDuration(150).start()
            cl.animate().translationX(0f).setDuration(380).setInterpolator(AccelerateInterpolator()).start()
            cr.animate().translationX(0f).setDuration(380).setInterpolator(AccelerateInterpolator()).start()
            ui.postDelayed({ startActivity(Intent(this, MainActivity::class.java)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); finish() }, 400)
        }
    }
}
