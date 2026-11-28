package app.darzyy.boost

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.Icon
import android.hardware.*
import android.os.*
import android.util.DisplayMetrics
import android.view.*
import android.widget.*
import kotlin.concurrent.thread

/** Tombol logo joker melayang + dashboard gaya gamer di atas game. */
class FloatService : Service(), SensorEventListener {
    private lateinit var wm: WindowManager
    private val ui = Handler(Looper.getMainLooper())
    private var bubble: View? = null
    private var bp: WindowManager.LayoutParams? = null
    private var panelWin: View? = null
    private var panelLp: WindowManager.LayoutParams? = null
    private var panel: LinearLayout? = null
    private var page = "main"
    private var cpuSide: Side? = null; private var ramSide: Side? = null
    private var infoT: TextView? = null; private var gyrT: TextView? = null; private var cenT: TextView? = null
    private var cpu = 0; private var ram = 0; private var freq = "-"; private var temp = 0.0; private var freeMb = 0L; private var pingS = "-"; private var batt = 0
    private var gcur = FloatArray(3); private var goff = FloatArray(3)
    private val t0 = System.currentTimeMillis()
    private val sp by lazy { getSharedPreferences("st", 0) }
    private val xp by lazy { getSharedPreferences("xh", 0) }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    private fun xput(k: String, v: Int) { xp.edit().putInt(k, v).apply() }
    private fun shz(f: () -> String) { if (!Sh.ready()) { toast("Aktifkan Shizuku dulu"); return }; thread { val r = f(); ui.post { toast(r) } } }
    @Suppress("DEPRECATION")
    private fun scr(): DisplayMetrics { val m = DisplayMetrics(); wm.defaultDisplay.getRealMetrics(m); return m }
    private fun lp(w: Int, h: Int) = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }
    private fun ll(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        if (i?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("dz", "JESTER KIT", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getService(this, 0, Intent(this, FloatService::class.java).setAction("show"), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "dz").setContentTitle("JESTER KIT aktif").setContentText("Tombol hilang? Ketuk Tampilkan tombol")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_menu_view), "Tampilkan tombol", pi).build()).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(2, n)
        if (!::wm.isInitialized) wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (bubble == null) addBubble() else if (i?.action == "show") resetBubble()
        return START_STICKY
    }

    // ---------- tombol melayang: hanya logo joker ----------
    private fun addBubble() {
        val size = dpi(58)
        val v = ImageView(this).apply { setImageResource(R.drawable.jester); alpha = .92f }
        val p = lp(size, size); bp = p
        val m = scr(); p.x = m.widthPixels - size; p.y = dpi(120)
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = p.x; sy = p.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val mx = (e.rawX - dx).toInt(); val my = (e.rawY - dy).toInt()
                    if (Math.abs(mx) + Math.abs(my) > 12) moved = true
                    if (moved) { p.x = sx + mx; p.y = sy + my; clamp() }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel() else { p.x = if (p.x + size / 2 < scr().widthPixels / 2) 0 else scr().widthPixels - size; clamp() }
                    true
                }
                else -> false
            }
        }
        wm.addView(v, p); bubble = v
    }
    private fun clamp() {
        val b = bubble ?: return; val p = bp ?: return; val m = scr(); val s = dpi(58)
        p.x = p.x.coerceIn(0, Math.max(0, m.widthPixels - s)); p.y = p.y.coerceIn(0, Math.max(0, m.heightPixels - s))
        try { wm.updateViewLayout(b, p) } catch (t: Throwable) {}
    }
    private fun resetBubble() { val m = scr(); bp?.let { it.x = m.widthPixels - dpi(58); it.y = dpi(120) }; clamp() }
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); closePanel(); ui.postDelayed({ clamp() }, 300) }

    // ---------- komponen ----------
    private fun tile(kind: String, label: String, on: Boolean, f: () -> Unit): View {
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dpi(2), dpi(4), dpi(2), dpi(4)); setOnClickListener { f() } }
        val b = FrameLayout(this).apply { background = if (on) rr(ACD, 24, ACC, 2) else rr(0xFF1A1724.toInt(), 24, 0xFF4A4560.toInt(), 1) }
        b.addView(Ico(this, kind, if (on) 0xFFE9D5FF.toInt() else 0xFFB9B3CC.toInt()), FrameLayout.LayoutParams(dpi(22), dpi(22), Gravity.CENTER))
        c.addView(b, ll(dpi(44), dpi(44))); c.addView(tx(label, 11f, 0xFFCFC9DE.toInt()).apply { gravity = Gravity.CENTER })
        return c
    }
    private fun tog(key: String, kind: String, label: String, f: (Boolean) -> String): View {
        val on = sp.getBoolean(key, false)
        return tile(kind, label, on) {
            if (!Sh.ready()) toast("Aktifkan Shizuku dulu") else { val v = !on; sp.edit().putBoolean(key, v).apply(); thread { val r = f(v); ui.post { toast(r) } }; render() }
        }
    }
    private fun small(t: String, col: Int = 0xFF2A2440.toInt(), f: () -> Unit) = tx(t, 13f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER; setPadding(dpi(12), dpi(8), dpi(12), dpi(8)); background = rr(col, 12); setOnClickListener { f() }
    }
    private fun hrow(vararg v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        v.forEach { addView(it, ll(0, -2, 1f).apply { setMargins(dpi(3), dpi(4), dpi(3), dpi(4)) }) }
    }
    private fun grid(v: List<View>, cols: Int) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; v.chunked(cols).forEach { r -> addView(hrow(*r.toTypedArray())) } }
    private fun sb(label: String, lo: Int, hi: Int, key: String, def: Int): View {
        val t = tx("$label: ${xp.getInt(key, def)}", 12f, MUT); val s = SeekBar(this); s.max = hi - lo; s.progress = xp.getInt(key, def) - lo
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { t.text = "$label: ${p + lo}"; if (u) xput(key, p + lo) }
            override fun onStartTrackingTouch(b: SeekBar?) {}
            override fun onStopTrackingTouch(b: SeekBar?) {}
        })
        return LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(t); addView(s) }
    }

    // ---------- halaman ----------
    private fun mainPage(): View {
        val wide = scr().let { it.widthPixels > it.heightPixels }
        val cs = Side(this, "CPU", true); val rs = Side(this, "RAM", false); cpuSide = cs; ramSide = rs
        val ct = tx("", 12f, MUT).apply { gravity = Gravity.CENTER }; cenT = ct
        val center = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(tx("JESTER KIT", 20f, Color.WHITE, true)); addView(tx("MODE GAME", 12f, ACC, true)); addView(ct) }
        val left = grid(listOf(
            tile("refresh", "Refresh Rate", false) { page = "rr"; render() },
            tile("info", "Info Monitor", false) { page = "info"; render(); thread { val p = if (Sh.ready()) Feat.pingMs() else "-"; ui.post { pingS = p } } },
            tile("wifi", "Tuner DNS", false) { page = "dns"; render() },
            tog("rot", "lock", "Kunci Rotasi") { Feat.rot(it) }, tog("dnd", "moon", "Jangan Ganggu") { Feat.dnd(it) }, tog("bri", "sun", "Kunci Kecerahan") { Feat.bri(it) }), 3)
        val right = grid(listOf(
            tile("cross", "Crosshair", xp.getBoolean("on", false)) { page = "xh"; render() },
            tile("speed", "Boost Cepat", false) { shz { Feat.boost(this@FloatService) } },
            tile("gyro", "Kalibrasi Gyro", false) { page = "gyro"; render() },
            tog("tac", "touch", "Akselerasi Sentuhan") { Feat.tac(it) },
            tile("shot", "Tangkapan Layar", false) { shz { Feat.shot() } },
            tog("tch", "ripple", "Tampilkan Ketukan") { Feat.touches(it) }), 3)
        return if (wide) LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(cs, ll(dpi(86), dpi(150))); addView(left, ll(0, -2, 2.2f)); addView(center, ll(0, -2, 1.2f)); addView(right, ll(0, -2, 2.2f)); addView(rs, ll(dpi(86), dpi(150)))
        } else LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(LinearLayout(this@FloatService).apply { gravity = Gravity.CENTER_VERTICAL; addView(cs, ll(dpi(80), dpi(110))); addView(center, ll(0, -2, 1f)); addView(rs, ll(dpi(80), dpi(110))) })
            addView(left); addView(right)
        }
    }

    private fun xhPage(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(hrow(
            small("ON", 0xFF6B21A8.toInt()) { xp.edit().putBoolean("on", true).apply(); startForegroundService(Intent(this@FloatService, OverlayService::class.java)) },
            small("OFF") { xp.edit().putBoolean("on", false).apply(); startService(Intent(this@FloatService, OverlayService::class.java).setAction("stop")) },
            small("Galeri") { startActivity(Intent(this@FloatService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("pick", true)) }))
        col.addView(hrow(*listOf("Titik", "Plus", "Lingkaran", "Bidik").mapIndexed { i, n -> small(n) { xput("t", i) } }.toTypedArray()))
        col.addView(sb("Ukuran", 20, 200, "sz", 60)); col.addView(sb("Putar (derajat)", 0, 360, "rot", 0))
        col.addView(sb("Geser kiri/kanan", -1200, 1200, "ox", 0)); col.addView(sb("Geser atas/bawah", -1200, 1200, "oy", 0))
        val cols = listOf(0xFF39FF6A.toInt(), 0xFFFF3B3B.toInt(), 0xFFFFD23F.toInt(), 0xFF63D8FF.toInt(), Color.WHITE, ACC)
        col.addView(hrow(small("Ke tengah") { xput("ox", 0); xput("oy", 0); render() }, small("Ganti warna") { val i = (xp.getInt("ci", 0) + 1) % cols.size; xput("ci", i); xput("col", cols[i]) }))
        return col
    }

    private fun render() {
        val p = panel ?: return
        p.removeAllViews(); cpuSide = null; ramSide = null; infoT = null; gyrT = null; cenT = null
        val tabs = listOf("bolt" to "main", "speed" to "info", "cross" to "xh", "gyro" to "gyro")
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(small("Hentikan", 0xFF4A1530.toInt()) { stopSelf() }, ll(-2, -2)); head.addView(View(this), ll(0, 1, 1f))
        tabs.forEach { (k, pg) ->
            val on = page == pg || (page in listOf("rr", "dns") && pg == "main")
            head.addView(FrameLayout(this).apply { background = if (on) rr(ACD, 26, ACC, 2) else rr(0xFF1A1724.toInt(), 26, 0xFF4A4560.toInt(), 1); setOnClickListener { page = pg; render() }
                addView(Ico(this@FloatService, k, if (on) 0xFFE9D5FF.toInt() else 0xFF9A94B0.toInt()), FrameLayout.LayoutParams(dpi(22), dpi(22), Gravity.CENTER)) }, ll(dpi(46), dpi(46)).apply { setMargins(dpi(5), 0, dpi(5), 0) })
        }
        head.addView(View(this), ll(0, 1, 1f)); head.addView(small("✕") { closePanel() }, ll(-2, -2))
        p.addView(head)
        if (page != "main" && page != "info" && page != "xh" && page != "gyro") p.addView(small("◀ Kembali") { page = "main"; render() }, ll(-2, -2).apply { topMargin = dpi(6) })
        p.addView(when (page) {
            "rr" -> LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                addView(hrow(small("Auto") { shz { Feat.hz(0) } }, small("60 Hz") { shz { Feat.hz(60) } }, small("90 Hz") { shz { Feat.hz(90) } }, small("120 Hz") { shz { Feat.hz(120) } })) }
            "dns" -> LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                addView(hrow(small("Otomatis") { shz { Feat.dns("auto") } }, small("Cloudflare") { shz { Feat.dns("cf") } }, small("Google") { shz { Feat.dns("g") } }))
                addView(hrow(small("AdGuard") { shz { Feat.dns("ag") } }, small("Matikan") { shz { Feat.dns("off") } }, small("Tes ping", 0xFF6B21A8.toInt()) { shz { "Ping: " + Feat.pingMs() } })) }
            "info" -> LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; val i2 = tx("", 15f, Color.WHITE); infoT = i2; addView(i2) }
            "gyro" -> LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                val g2 = tx("-", 20f, ACC, true); gyrT = g2; addView(g2); addView(hrow(small("Kalibrasi titik nol", 0xFF6B21A8.toInt()) { goff = gcur.copyOf(); toast("Dikalibrasi") })) }
            "xh" -> xhPage()
            else -> mainPage()
        })
        paint(); fit()
    }

    private fun fit() {
        val w = panelWin ?: return; val p = panelLp ?: return; val maxH = (scr().heightPixels * 0.92f).toInt()
        p.height = -2; try { wm.updateViewLayout(w, p) } catch (t: Throwable) { return }
        w.post { if (w.height > maxH) { p.height = maxH; try { wm.updateViewLayout(w, p) } catch (t: Throwable) {} } }
    }
    private fun togglePanel() { if (panelWin != null) closePanel() else showPanel() }

    private fun showPanel() {
        val m = scr(); page = "main"
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(4), dpi(2), dpi(4), dpi(2)) }
        val sv = ScrollView(this).apply { setPadding(dpi(14), dpi(10), dpi(16), dpi(12)); background = Chamfer(0xEE0E0B16.toInt(), ACC, dpi(2).toFloat(), dpi(22).toFloat()); addView(box) }
        val p = lp(Math.min((m.widthPixels * 0.96f).toInt(), dpi(880)), -2); p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        wm.addView(sv, p); panelWin = sv; panelLp = p; panel = box
        render()
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        ui.post(tick)
    }
    private fun closePanel() {
        ui.removeCallbacks(tick); (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(this)
        panelWin?.let { try { wm.removeView(it) } catch (t: Throwable) {} }
        panelWin = null; panelLp = null; panel = null; cpuSide = null; ramSide = null; infoT = null; gyrT = null; cenT = null
    }
    private fun paint() {
        cpuSide?.set(cpu); ramSide?.set(ram)
        val clock = java.text.SimpleDateFormat("a hh:mm", java.util.Locale.getDefault()).format(java.util.Date())
        cenT?.text = "$clock   🔋$batt%\n${"%.1f".format(temp)}°C  •  $freq"
        val min = (System.currentTimeMillis() - t0) / 60000
        infoT?.text = "Suhu baterai: ${"%.1f".format(temp)}°C\nRAM terpakai: $ram% (bebas $freeMb MB)\nCPU: $cpu%  $freq\nPing: $pingS\nWaktu sesi: $min menit"
    }
    private val tick = object : Runnable {
        override fun run() {
            if (panelWin == null) return
            val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            ram = (100 - mi.availMem * 100 / mi.totalMem).toInt(); freeMb = mi.availMem / 1048576
            val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0; batt = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            thread { if (Sh.ready()) { val c = Feat.cpuPct(); val fq = Feat.freq(); ui.post { cpu = c; freq = fq; paint() } } else ui.post { paint() } }
            ui.postDelayed(this, 1200)
        }
    }
    override fun onSensorChanged(e: SensorEvent) {
        for (i in 0..2) gcur[i] = Math.toDegrees(e.values[i].toDouble()).toFloat()
        gyrT?.text = "X %.1f   Y %.1f   Z %.1f".format(gcur[0] - goff[0], gcur[1] - goff[1], gcur[2] - goff[2])
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onDestroy() {
        if (::wm.isInitialized) { closePanel(); bubble?.let { try { wm.removeView(it) } catch (t: Throwable) {} } }
        bubble = null; super.onDestroy()
    }
}
