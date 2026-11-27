package app.darzyy.boost

import android.animation.*
import android.app.Activity
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.view.animation.*
import android.widget.*

class Streaks(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 4f; strokeCap = Paint.Cap.ROUND }
    private val ys = FloatArray(26) { Math.random().toFloat() }
    private val ls = FloatArray(26) { 120f + Math.random().toFloat() * 260f }
    private val sp = FloatArray(26) { 0.4f + Math.random().toFloat() * 1.1f }
    var boost = 1f
    override fun onDraw(cv: Canvas) {
        val t = System.nanoTime() / 1e9f
        for (i in ys.indices) {
            val x = ((t * sp[i] * 600f * boost + i * 97f) % (width + ls[i] * 2)) - ls[i]
            p.alpha = (60 + sp[i] * 100).toInt().coerceAtMost(255)
            val y = ys[i] * height
            cv.drawLine(x, y, x + ls[i], y, p)
        }
        postInvalidateOnAnimation()
    }
}

class SplashActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val dm = resources.displayMetrics
        val root = FrameLayout(this)
        root.background = GradientDrawable().apply {
            gradientType = GradientDrawable.RADIAL_GRADIENT; gradientRadius = dp(520).toFloat()
            setGradientCenter(.5f, .5f)
            colors = intArrayOf(0xFF1F6BFF.toInt(), 0xFF0B2A8A.toInt(), 0xFF06143A.toInt())
        }
        val st = Streaks(this); root.addView(st, FrameLayout.LayoutParams(-1, -1))
        val lw = (dm.widthPixels * 0.86f).toInt()
        val box = FrameLayout(this)
        for (i in 8 downTo 1) {   // lapisan belakang = efek tebal 3D
            val iv = ImageView(this); iv.setImageResource(R.drawable.logo); iv.adjustViewBounds = true
            iv.setColorFilter(0xFF0A2A9A.toInt(), PorterDuff.Mode.SRC_ATOP)
            iv.translationX = i * dp(1) * 1.1f; iv.translationY = i * dp(1) * 1.1f
            box.addView(iv, FrameLayout.LayoutParams(lw, -2))
        }
        val front = ImageView(this); front.setImageResource(R.drawable.logo); front.adjustViewBounds = true
        box.addView(front, FrameLayout.LayoutParams(lw, -2))
        root.addView(box, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { bottomMargin = dp(60) })
        box.cameraDistance = 12000f * dm.density
        box.alpha = 0f
        val ring = View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(dp(4), 0xFF63D8FF.toInt()) }
            alpha = 0f
        }
        root.addView(ring, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
        val enter = Button(this).apply {
            text = "ENTER  ›››"; textSize = 24f; setTypeface(null, Typeface.BOLD_ITALIC); letterSpacing = .12f
            setTextColor(Color.WHITE); isAllCaps = false; stateListAnimator = null
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFFFF4B52.toInt(), 0xFFE8262D.toInt())).apply {
                cornerRadius = dp(40).toFloat(); setStroke(dp(3), Color.WHITE)
            }
            alpha = 0f; translationY = dp(40).toFloat(); isEnabled = false
        }
        root.addView(enter, FrameLayout.LayoutParams((dm.widthPixels * 0.8f).toInt(), dp(66), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(60) })
        val sd = tx("SPACE-D", 30f, YEL, true).apply { alpha = 0f; gravity = Gravity.CENTER }
        root.addView(sd, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply { topMargin = dp(190) })
        setContentView(root)

        val idle = mutableListOf<Animator>()
        fun landed() {
            sd.animate().alpha(1f).setDuration(200).start()
            ring.alpha = .9f; ring.animate().scaleX(30f).scaleY(30f).alpha(0f).setDuration(700).start()
            idle.add(ObjectAnimator.ofFloat(box, "rotationY", -10f, 10f).apply { duration = 2200; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() })
            idle.add(ObjectAnimator.ofFloat(box, "translationY", -dp(8).toFloat(), dp(8).toFloat()).apply { duration = 1500; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() })
            enter.isEnabled = true; enter.animate().alpha(1f).translationY(0f).setDuration(200).start()
            idle.add(ObjectAnimator.ofPropertyValuesHolder(enter, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.05f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.05f))
                .apply { duration = 700; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() })
        }
        root.post {
            ObjectAnimator.ofPropertyValuesHolder(box,
                PropertyValuesHolder.ofFloat("rotationY", -360f, 0f), PropertyValuesHolder.ofFloat("scaleX", .25f, 1f),
                PropertyValuesHolder.ofFloat("scaleY", .25f, 1f), PropertyValuesHolder.ofFloat("alpha", 0f, 1f)).apply {
                duration = 800; interpolator = OvershootInterpolator(1.1f)
                addListener(object : AnimatorListenerAdapter() { override fun onAnimationEnd(a: Animator) { landed() } })
                start()
            }
        }
        enter.setOnClickListener {
            enter.isEnabled = false; idle.forEach { it.cancel() }
            box.animate().rotationY(540f).scaleX(1.7f).scaleY(1.7f).alpha(0f).setDuration(450).setInterpolator(AccelerateInterpolator()).start()
            enter.animate().alpha(0f).translationY(dp(40).toFloat()).setDuration(400).start()
            st.boost = 4f
            root.postDelayed({
                startActivity(Intent(this, MainActivity::class.java))
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); finish()
            }, 500)
        }
    }
}
