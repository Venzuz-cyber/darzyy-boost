package app.darzyy.boost

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.os.*
import android.view.*
import android.widget.*
import kotlin.concurrent.thread

/** Tombol melayang + dashboard di atas game. */
class FloatService : Service(), SensorEventListener {
    private lateinit var wm: WindowManager
    private val ui = Handler(Looper.getMainLooper())
    private var bubble: View? = null
    private var panel: View? = null
    private var stat: TextView? = null
    private var gyr: TextView? = null
    private var lastCpu: LongArray? = null
    private var cpu = "-"
    private val xp by lazy { getSharedPreferences("xh", 0) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    private fun xput(k: String, v: Int) { xp.edit().putInt(k, v).apply() }
    private fun xadd(k: String, d: Int, lo: Int, hi: Int) { xput(k, (xp.getInt(k, if (k == "sz") 60 else 0) + d).coerceIn(lo, hi)) }
    private fun shz(f: () -> String) { if (!Sh.ready()) { toast("Shizuku belum aktif"); return }; thread { val r = f(); ui.post { toast(r) } } }
    private fun freeMb(): Long { val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi); return mi.availMem / 1048576 }
    private fun lp(w: Int, h: Int) = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        .apply { gravity = Gravity.TOP or Gravity.START }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        if (i?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("dz", "Darzyy Boost", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "dz").setContentTitle("Darzyy Boost aktif").setSmallIcon(android.R.drawable.ic_menu_compass).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(2, n)
        if (bubble == null) { wm = getSystemService(WINDOW_SERVICE) as WindowManager; addBubble() }
        return START_STICKY
    }

    private fun addBubble() {
        val size = dp(48); val sw = resources.displayMetrics.widthPixels
        val v = TextView(this).apply {
            text = "⚡"; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); alpha = .9f
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFE8262D.toInt()); setStroke(dp(2), Color.WHITE) }
        }
        val p = lp(size, size); p.x = sw - size; p.y = dp(200)
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = p.x; sy = p.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val mx = (e.rawX - dx).toInt(); val my = (e.rawY - dy).toInt()
                    if (Math.abs(mx) + Math.abs(my) > 12) moved = true
                    if (moved) { p.x = sx + mx; p.y = sy + my; wm.updateViewLayout(v, p) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel() else { p.x = if (p.x + size / 2 < sw / 2) 0 else sw - size; wm.updateViewLayout(v, p) }
                    true
                }
                else -> false
            }
        }
        wm.addView(v, p); bubble = v
    }

    private fun b(t: String, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 12f; setTextColor(Color.WHITE); minWidth = 0; minimumWidth = 0; setPadding(dp(4), 0, dp(4), 0)
        background = GradientDrawable().apply { setColor(0xFF1A5CFF.toInt()); cornerRadius = dp(12).toFloat() }
        setOnClickListener { f() }
    }
    private fun row(vararg v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        v.forEach { addView(it, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }) }
    }
    private fun tv(t: String, sz: Float) = TextView(this).apply { text = t; textSize = sz; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(2)) }

    private fun togglePanel() { if (panel != null) closePanel() else showPanel() }

    private fun closePanel() {
        panel?.let { wm.removeView(it) }; panel = null; stat = null; gyr = null
        ui.removeCallbacks(tick); (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(this)
    }

    private fun showPanel() {
        val dm = resources.displayMetrics
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        stat = tv("...", 18f).also { it.setTypeface(null, Typeface.BOLD); col.addView(it) }
        gyr = tv("Gyro: -", 12f).also { col.addView(it) }
        col.addView(row(b("Bersihkan RAM") { shz { val a = freeMb(); Sh.run("am kill-all"); Thread.sleep(1500); "RAM bebas: $a -> ${freeMb()} MB" } },
            b("Mode performa") { shz { val p = getSharedPreferences("lib", 0).getString("cur", "") ?: ""; if (p.isEmpty()) "Pilih game lewat Game Space" else Sh.run("cmd game mode performance $p").ifBlank { "Mode performa diterapkan" } } }))
        col.addView(tv("Crosshair", 13f))
        col.addView(row(b("ON") { startForegroundService(Intent(this, OverlayService::class.java)) },
            b("OFF") { startService(Intent(this, OverlayService::class.java).setAction("stop")) },
            b("Bentuk") { var t = (xp.getInt("t", 1) + 1) % 5; if (t == 4 && !java.io.File(filesDir, "xh.png").exists()) t = 0; xput("t", t) }))
        col.addView(row(b("Ukuran -") { xadd("sz", -8, 20, 200) }, b("Ukuran +") { xadd("sz", 8, 20, 200) }, b("Putar 15") { xput("rot", (xp.getInt("rot", 0) + 15) % 360) }))
        col.addView(row(b("◀") { xadd("ox", -20, -1200, 1200) }, b("▲") { xadd("oy", -20, -1200, 1200) }, b("▶") { xadd("ox", 20, -1200, 1200) },
            b("▼") { xadd("oy", 20, -1200, 1200) }, b("●") { xput("ox", 0); xput("oy", 0) }))
        col.addView(tv("Refresh rate", 13f))
        col.addView(row(b("Auto") { shz { Sh.run("settings delete system min_refresh_rate;settings delete system peak_refresh_rate"); "Auto" } },
            b("60") { shz { Sh.run("settings put system min_refresh_rate 60;settings put system peak_refresh_rate 60"); "60 Hz" } },
            b("90") { shz { Sh.run("settings put system min_refresh_rate 90;settings put system peak_refresh_rate 90"); "90 Hz" } },
            b("120") { shz { Sh.run("settings put system min_refresh_rate 120;settings put system peak_refresh_rate 120"); "120 Hz" } }))
        col.addView(row(b("Tutup") { closePanel() }, b("Hentikan") { stopSelf() }))
        val sv = ScrollView(this).apply {
            background = GradientDrawable().apply { setColor(0xF2061236.toInt()); cornerRadius = dp(20).toFloat(); setStroke(dp(2), 0xFFE8262D.toInt()) }
            addView(col)
        }
        val p = lp(Math.min((dm.widthPixels * 0.92f).toInt(), dp(420)), -2); p.gravity = Gravity.CENTER
        wm.addView(sv, p); panel = sv
        val maxH = (dm.heightPixels * 0.85f).toInt()
        sv.post { if (sv.height > maxH) { p.height = maxH; wm.updateViewLayout(sv, p) } }
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        ui.post(tick)
    }

    private val tick = object : Runnable {
        @Suppress("DEPRECATION")
        override fun run() {
            val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            val ram = 100 - (mi.availMem * 100 / mi.totalMem)
            val hz = wm.defaultDisplay.refreshRate.toInt()
            thread {
                if (Sh.ready()) {
                    val l = Sh.run("head -1 /proc/stat").split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                    if (l.size >= 5) {
                        val idle = l[3] + l[4]; val tot = l.sum()
                        lastCpu?.let { p -> val dt = tot - p[0]; val di = idle - p[1]; if (dt > 0) cpu = "${(dt - di) * 100 / dt}%" }
                        lastCpu = longArrayOf(tot, idle)
                    }
                }
                ui.post { stat?.text = "RAM $ram%   CPU $cpu   $hz Hz" }
            }
            ui.postDelayed(this, 1500)
        }
    }

    override fun onSensorChanged(e: SensorEvent) {
        gyr?.text = "Gyro  X %.1f  Y %.1f  Z %.1f".format(Math.toDegrees(e.values[0].toDouble()), Math.toDegrees(e.values[1].toDouble()), Math.toDegrees(e.values[2].toDouble()))
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    override fun onDestroy() {
        if (::wm.isInitialized) { closePanel(); bubble?.let { wm.removeView(it) } }
        bubble = null; super.onDestroy()
    }
}
