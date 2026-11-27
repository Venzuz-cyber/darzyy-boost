package app.darzyy.boost

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.os.*
import android.view.*

class XView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 1; private var sz = 60f; private var rot = 0f; private var ox = 0f; private var oy = 0f
    private var col = Color.GREEN; private var bmp: Bitmap? = null

    fun reload() {
        val s = context.getSharedPreferences("xh", 0)
        t = s.getInt("t", 1); sz = s.getInt("sz", 60).toFloat(); rot = s.getInt("rot", 0).toFloat()
        ox = s.getInt("ox", 0).toFloat(); oy = s.getInt("oy", 0).toFloat(); col = s.getInt("col", Color.GREEN)
        bmp = if (t == 4) BitmapFactory.decodeFile(context.filesDir.path + "/xh.png") else null
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f + ox; val cy = height / 2f + oy
        c.save(); c.rotate(rot, cx, cy)
        p.color = col; p.strokeWidth = sz / 12f; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        when (t) {
            0 -> { p.style = Paint.Style.FILL; c.drawCircle(cx, cy, sz / 8f, p) }
            1 -> {
                c.drawLine(cx - sz, cy, cx - sz / 3, cy, p); c.drawLine(cx + sz / 3, cy, cx + sz, cy, p)
                c.drawLine(cx, cy - sz, cx, cy - sz / 3, p); c.drawLine(cx, cy + sz / 3, cx, cy + sz, p)
            }
            2 -> { c.drawCircle(cx, cy, sz * .75f, p); p.style = Paint.Style.FILL; c.drawCircle(cx, cy, sz / 14f, p) }
            3 -> {
                c.drawCircle(cx, cy, sz * .6f, p)
                c.drawLine(cx - sz, cy, cx - sz * .6f, cy, p); c.drawLine(cx + sz * .6f, cy, cx + sz, cy, p)
                c.drawLine(cx, cy - sz, cx, cy - sz * .6f, p); c.drawLine(cx, cy + sz * .6f, cx, cy + sz, p)
            }
            4 -> bmp?.let { c.drawBitmap(it, null, RectF(cx - sz, cy - sz, cx + sz, cy + sz), p) }
        }
        c.restore()
    }
}

class OverlayService : Service() {
    private var v: XView? = null
    private val ls = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> v?.reload() }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        if (i?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("dz", "Crosshair", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "dz").setContentTitle("Crosshair aktif")
            .setSmallIcon(android.R.drawable.ic_menu_compass).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        if (v == null) {
            val x = XView(this)
            val lp = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT)
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(x, lp)
            v = x
            getSharedPreferences("xh", 0).registerOnSharedPreferenceChangeListener(ls)
        }
        v?.reload()
        return START_STICKY
    }

    override fun onDestroy() {
        getSharedPreferences("xh", 0).unregisterOnSharedPreferenceChangeListener(ls)
        v?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        v = null
        super.onDestroy()
    }
}
