package app.darzyy.boost

import android.app.*
import android.content.*
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.*
import android.view.*
import android.widget.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : Activity(), SensorEventListener {
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var frame: FrameLayout
    private lateinit var cur: LinearLayout
    private lateinit var libList: LinearLayout
    private lateinit var titleT: TextView
    private lateinit var stChip: TextView; private lateinit var stSub: TextView; private lateinit var lvT: TextView; private lateinit var scT: TextView; private lateinit var tuneSub: TextView
    private lateinit var ramT: TextView; private lateinit var stoT: TextView; private lateinit var cpuT: TextView; private lateinit var netT: TextView
    private lateinit var ramB: LinearLayout; private lateinit var stoB: LinearLayout
    private var gyT: TextView? = null
    private lateinit var xp: SharedPreferences
    private var nW = 1080; private var nH = 2400; private var nD = 420; private var cW = 1080; private var cH = 2400; private var cD = 420
    @Volatile private var apps = listOf<Pair<String, String>>()
    @Volatile private var usage = mapOf<String, Long>()
    private var gc = FloatArray(3); private var go = FloatArray(3); private var tk = 0
    private val perm = Shizuku.OnRequestPermissionResultListener { _, _ -> ui.post { refresh() } }
    private val bind = Shizuku.OnBinderReceivedListener { ui.post { refresh() } }

    // ---------- helper ----------
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
    private fun need(f: () -> Unit) { if (Sh.ready()) f() else toast("Aktifkan dan izinkan Shizuku dulu (tab Profile)") }
    private fun bg(f: () -> String) { thread { val r = f(); ui.post { toast(r) } } }
    private fun xput(k: String, v: Int) { xp.edit().putInt(k, v).apply() }
    private fun lp(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)
    private fun fl(w: Int, h: Int, g: Int) = FrameLayout.LayoutParams(w, h, g)
    private fun card(): LinearLayout {
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(18), dpi(16), dpi(18), dpi(16)); background = rr(CARD, 24) }
        cur.addView(c, lp(-1, -2).apply { topMargin = dpi(14) }); return c
    }
    private fun chip(t: String, col: Int = ACC, bgc: Int = ACD) = tx(t, 13f, col, true).apply { background = rr(bgc, 12); setPadding(dpi(12), dpi(6), dpi(12), dpi(6)) }
    private fun sec(t: String, right: View? = null) {
        val r = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(tx(t, 21f, 0xFFD9CCF2.toInt(), true), lp(0, -2, 1f)); if (right != null) addView(right) }
        cur.addView(r, lp(-1, -2).apply { topMargin = dpi(24) })
    }
    private fun iconBox(kind: String) = FrameLayout(this).apply { background = rr(ACD, 16); addView(Ico(this@MainActivity, kind), fl(dpi(26), dpi(26), Gravity.CENTER)) }
    private fun row(kind: String, title: String, sub: String?, right: View?, click: (() -> Unit)? = null): LinearLayout {
        val r = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dpi(8), 0, dpi(8)) }
        r.addView(iconBox(kind), lp(dpi(52), dpi(52)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(14), 0, dpi(8), 0); addView(tx(title, 18f, TXT, true)); if (sub != null) addView(tx(sub, 13f, MUT)) }
        r.addView(col, lp(0, -2, 1f)); if (right != null) r.addView(right)
        if (click != null) r.setOnClickListener { click() }
        return r
    }
    private fun div() = View(this).apply { setBackgroundColor(0xFF2A2D34.toInt()); layoutParams = LinearLayout.LayoutParams(-1, dpi(1)) }
    private fun pillBtn(t: String, f: () -> Unit) = tx(t, 17f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER; letterSpacing = .06f; background = rr(ACC, 30); setPadding(dpi(16), dpi(14), dpi(16), dpi(14)); setOnClickListener { f() }
    }
    private fun outBtn(t: String, f: () -> Unit) = tx(t, 15f, TXT, true).apply {
        gravity = Gravity.CENTER; background = rr(Color.TRANSPARENT, 26, 0xFF4A4A55.toInt(), 1); setPadding(dpi(12), dpi(12), dpi(12), dpi(12)); setOnClickListener { f() }
    }
    private fun swt(key: String, f: (Boolean) -> String): Switch {
        val sp = getSharedPreferences("st", 0)
        return Switch(this).apply {
            isChecked = sp.getBoolean(key, false); thumbTintList = ColorStateList.valueOf(ACC); trackTintList = ColorStateList.valueOf(ACD)
            setOnClickListener {
                val v = isChecked
                if (!Sh.ready()) { toast("Aktifkan Shizuku dulu"); isChecked = !v; return@setOnClickListener }
                sp.edit().putBoolean(key, v).apply(); bg { f(v) }
            }
        }
    }
    private fun slider(c: LinearLayout, label: String, lo: Int, hi: Int, v: Int, fmt: (Int) -> String, on: (Int) -> Unit) {
        val t = tx(label + ": " + fmt(v), 13f, MUT); val s = SeekBar(this); s.max = hi - lo; s.progress = v - lo
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { t.text = label + ": " + fmt(p + lo); if (u) on(p + lo) }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        c.addView(t, lp(-1, -2).apply { topMargin = dpi(8) }); c.addView(s)
    }
    private fun et(h: String, v: String) = EditText(this).apply {
        hint = h; setText(v); inputType = InputType.TYPE_CLASS_NUMBER; setTextColor(TXT); setHintTextColor(MUT)
        background = rr(0xFF14161B.toInt(), 12, 0xFF3A3D46.toInt(), 1); setPadding(dpi(14), dpi(12), dpi(14), dpi(12))
    }
    private fun watch(e: EditText, f: () -> Unit) {
        e.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { f() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }
    private fun bar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; background = rr(0xFF14161B.toInt(), 6)
        addView(View(this@MainActivity).apply { background = rr(ACC, 6) }, lp(0, dpi(7), 0f)); addView(View(this@MainActivity), lp(0, dpi(7), 100f))
    }
    private fun setBar(b: LinearLayout, p: Int) {
        (b.getChildAt(0).layoutParams as LinearLayout.LayoutParams).weight = p.toFloat()
        (b.getChildAt(1).layoutParams as LinearLayout.LayoutParams).weight = (100 - p).toFloat(); b.requestLayout()
    }
    private fun statTile(kind: String, title: String): Triple<View, TextView, LinearLayout> {
        val v = tx("-", 30f, ACC, true); val b = bar()
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(tx(title, 14f, TXT, true), lp(0, -2, 1f)); addView(iconBox(kind), lp(dpi(40), dpi(40))) }
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(14), dpi(12), dpi(14), dpi(14)); background = rr(CARD2, 20); addView(top); addView(v, lp(-2, -2).apply { topMargin = dpi(8) }); addView(b, lp(-1, -2).apply { topMargin = dpi(8) }) }
        return Triple(t, v, b)
    }
    private fun lib(): List<String> = getSharedPreferences("lib", 0).getString("p", "")!!.split(",").filter { it.isNotBlank() }
    private fun saveLib(l: List<String>) { getSharedPreferences("lib", 0).edit().putString("p", l.joinToString(",")).apply() }
    private fun label(p: String) = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(p, 0)).toString() } catch (t: Throwable) { p }
    private fun fmtT(ms: Long) = "${ms / 3600000}j ${ms / 60000 % 60}m"
    private fun freeMb(): Long { val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi); return mi.availMem / 1048576 }
    @Suppress("DEPRECATION")
    private fun maxHz(): Int = windowManager.defaultDisplay.supportedModes.maxOf { it.refreshRate }.toInt()
    private fun score() = (if (Sh.ready()) 50 else 0) + (if (Settings.canDrawOverlays(this)) 30 else 0) + (if (lib().isNotEmpty()) 20 else 0)
    private fun level() = (if (Sh.ready()) 1 else 0) + (if (Settings.canDrawOverlays(this)) 1 else 0) + (if (lib().isNotEmpty()) 1 else 0)

    // ---------- Shizuku + data ----------
    private fun refresh() {
        val alive = try { Shizuku.pingBinder() } catch (t: Throwable) { false }
        val ok = Sh.ready()
        stChip.text = if (ok) "ACTIVE" else "INACTIVE"; stChip.setTextColor(if (ok) ACC else MUT)
        stSub.text = if (ok) "Shizuku aktif dan diizinkan" else if (alive) "Shizuku berjalan, belum diberi izin" else "Shizuku belum berjalan"
        if (ok) thread {
            val sz = Sh.run("wm size"); val dn = Sh.run("wm density")
            Regex("Physical size: (\\d+)x(\\d+)").find(sz)?.let { nW = it.groupValues[1].toInt(); nH = it.groupValues[2].toInt() }
            Regex("Physical density: (\\d+)").find(dn)?.let { nD = it.groupValues[1].toInt() }
            val os = Regex("Override size: (\\d+)x(\\d+)").find(sz); cW = os?.groupValues?.get(1)?.toInt() ?: nW; cH = os?.groupValues?.get(2)?.toInt() ?: nH
            cD = Regex("Override density: (\\d+)").find(dn)?.groupValues?.get(1)?.toInt() ?: nD
            Sh.run("appops set $packageName GET_USAGE_STATS allow")
            try {
                val um = getSystemService(USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager; val now = System.currentTimeMillis()
                usage = um.queryAndAggregateUsageStats(now - 90L * 86400000, now).mapValues { it.value.totalTimeInForeground }
            } catch (t: Throwable) {}
            ui.post { tuneSub.text = "${cW}x$cH  •  ${cD}dp"; renderLib() }
        }
    }
    private fun applyDisplay(w: Int, h: Int, d: Int) {
        val bad = w < nW * 40 / 100 || w > nW || h < nH * 40 / 100 || h > nH || d < nD * 40 / 100 || d > nD || Math.abs(h.toDouble() / w - nH.toDouble() / nW) > 0.02
        if (bad) { toast("Nilai tidak aman: pakai 40-100% dan rasio layar sama."); return }
        need {
            thread { Feat.applyDisplay(w, h, d); cW = w; cH = h; cD = d; ui.post { tuneSub.text = "${w}x$h  •  ${d}dp"; confirmDisplay() } }
        }
    }
    private fun confirmDisplay() {
        val dlg = AlertDialog.Builder(this).setTitle("Pertahankan pengaturan layar?")
            .setMessage("Layar otomatis kembali normal dalam 20 detik jika tidak dipilih.").setCancelable(false)
            .setPositiveButton("Pertahankan") { _, _ -> thread { Feat.keep() } }
            .setNegativeButton("Kembalikan") { _, _ -> thread { Feat.resetDisplay() } }.show()
        ui.postDelayed({ if (dlg.isShowing) dlg.dismiss() }, 21000)
    }
    private fun presets(): MutableList<List<String>> = getSharedPreferences("pre", 0).getString("p", "")!!.split("\n").filter { it.isNotBlank() }.map { it.split("|") }.toMutableList()
    private fun savePresets(l: List<List<String>>) { getSharedPreferences("pre", 0).edit().putString("p", l.joinToString("\n") { it.joinToString("|") }).apply() }

    // ---------- dialog ----------
    private fun tuneDialog() {
        val w = et("Lebar px", "$cW"); val h = et("Tinggi px", "$cH"); val d = et("DPI", "$cD"); val pc = tx("", 13f, MUT)
        fun upd() { val a = w.text.toString().toIntOrNull() ?: 0; val b = d.text.toString().toIntOrNull() ?: 0; pc.text = "Resolusi ${a * 100 / nW}%   DPI ${b * 100 / nD}%\nAsli ${nW}x$nH, $nD dpi (aman 40-100%)" }
        listOf(w, h, d).forEach { watch(it) { upd() } }; upd()
        val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(22), dpi(10), dpi(22), 0)
            addView(w, lp(-1, -2).apply { topMargin = dpi(8) }); addView(h, lp(-1, -2).apply { topMargin = dpi(8) }); addView(d, lp(-1, -2).apply { topMargin = dpi(8) }); addView(pc, lp(-1, -2).apply { topMargin = dpi(8) }) }
        AlertDialog.Builder(this).setTitle("Display Tuning").setView(lay)
            .setPositiveButton("Terapkan") { _, _ -> applyDisplay(w.text.toString().toIntOrNull() ?: 0, h.text.toString().toIntOrNull() ?: 0, d.text.toString().toIntOrNull() ?: 0) }
            .setNeutralButton("Asli") { _, _ -> applyDisplay(nW, nH, nD) }.setNegativeButton("Batal", null).show()
    }
    private fun presetDialog() {
        val l = presets(); val names = l.filter { it.size >= 4 }.map { "${it[0]}   ${it[1]}x${it[2]} • ${it[3]}dp" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Manajer Preset (ketuk = pakai)").setItems(names) { _, i -> val p = l[i]; applyDisplay(p[1].toInt(), p[2].toInt(), p[3].toInt()) }
            .setNeutralButton("Simpan sekarang") { _, _ ->
                val inp = EditText(this).apply { hint = "Nama preset" }
                AlertDialog.Builder(this).setTitle("Simpan preset").setView(inp).setPositiveButton("Simpan") { _, _ ->
                    val nm = inp.text.toString().trim().replace("|", " ").replace("\n", " ")
                    if (nm.isNotEmpty()) { val m = presets(); m.add(listOf(nm, "$cW", "$cH", "$cD")); savePresets(m); toast("Preset disimpan") }
                }.setNegativeButton("Batal", null).show()
            }.setNegativeButton("Hapus semua") { _, _ -> savePresets(emptyList()); toast("Preset dihapus") }.show()
    }
    private fun exportPresets() {
        val s = presets().joinToString("\n") { it.joinToString("|") }
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(ClipData.newPlainText("preset", s)); toast(if (s.isEmpty()) "Belum ada preset" else "Preset disalin ke papan klip")
    }
    private fun xhDialog() {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(20), dpi(8), dpi(20), dpi(8)) }
        fun add(v: View) { col.addView(v, lp(-1, -2).apply { topMargin = dpi(8) }) }
        add(outBtn("1. Izin tampil di atas aplikasi lain") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) })
        add(pillBtn("2. Tampilkan crosshair") {
            if (!Settings.canDrawOverlays(this)) toast("Beri izin overlay dulu") else {
                if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
                xp.edit().putBoolean("on", true).apply(); startForegroundService(Intent(this, OverlayService::class.java))
            }
        })
        add(outBtn("Sembunyikan crosshair") { xp.edit().putBoolean("on", false).apply(); startService(Intent(this, OverlayService::class.java).setAction("stop")) })
        val shapes = LinearLayout(this); listOf("Titik", "Plus", "Lingkaran", "Bidik").forEachIndexed { i, n -> shapes.addView(outBtn(n) { xput("t", i) }, lp(0, -2, 1f).apply { setMargins(dpi(2), 0, dpi(2), 0) }) }; add(shapes)
        add(outBtn("Pilih gambar dari galeri") { pickImage() })
        slider(col, "Ukuran", 20, 200, xp.getInt("sz", 60), { "$it" }) { xput("sz", it) }
        slider(col, "Putar", 0, 360, xp.getInt("rot", 0), { "$it derajat" }) { xput("rot", it) }
        slider(col, "Geser kiri/kanan", -600, 600, xp.getInt("ox", 0), { "$it" }) { xput("ox", it) }
        slider(col, "Geser atas/bawah", -1200, 1200, xp.getInt("oy", 0), { "$it" }) { xput("oy", it) }
        val cs = LinearLayout(this); listOf(0xFF39FF6A.toInt(), 0xFFFF3B3B.toInt(), 0xFFFFD23F.toInt(), 0xFF63D8FF.toInt(), Color.WHITE, ACC).forEach { cc ->
            cs.addView(View(this).apply { background = rr(cc, 20); setOnClickListener { xput("col", cc) } }, lp(0, dpi(36), 1f).apply { setMargins(dpi(3), dpi(10), dpi(3), 0) }) }
        add(cs)
        AlertDialog.Builder(this).setTitle("Crosshair").setView(ScrollView(this).apply { addView(col) }).setPositiveButton("Tutup", null).show()
    }
    private fun gyroDialog() {
        val t = tx("-", 22f, ACC, true); gyT = t
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(22), dpi(14), dpi(22), 0)
            addView(t); addView(tx("Aplikasi hanya membaca sensor. Android tidak mengizinkan menyuntik gyro ke game lain.", 12f, MUT)) }
        AlertDialog.Builder(this).setTitle("Kalibrasi Gyro").setView(col).setPositiveButton("Kalibrasi titik nol") { _, _ -> go = gc.copyOf(); toast("Dikalibrasi") }
            .setNegativeButton("Tutup", null).setOnDismissListener { gyT = null }.show()
    }
    private fun listDialog(title: String, items: Array<String>, f: (Int) -> Unit) { AlertDialog.Builder(this).setTitle(title).setItems(items) { _, i -> f(i) }.show() }

    // ---------- onCreate ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        xp = getSharedPreferences("xh", 0); frame = FrameLayout(this)
        val main = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sv = ScrollView(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(18), dpi(36), dpi(18), dpi(20)) }
        sv.addView(root); main.addView(sv, lp(-1, 0, 1f))
        val uid = getSharedPreferences("lib", 0).getString("uid", null) ?: java.lang.Long.toHexString(System.nanoTime()).takeLast(8).also { getSharedPreferences("lib", 0).edit().putString("uid", it).apply() }
        titleT = tx("Home", 40f, 0xFFE9DEFF.toInt(), true)
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(titleT, lp(0, -2, 1f)); addView(tx("By Darzyy", 14f, MUT)); addView(chip("ID $uid"), lp(-2, -2).apply { leftMargin = dpi(10) }) }
        root.addView(head)
        val homeBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val labsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val profBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(homeBox); root.addView(labsBox); root.addView(profBox)
        val boxes = listOf(profBox, homeBox, labsBox); val keys = listOf("grid", "bolt", "flask"); val names = listOf("Profile", "Home", "Game-Labs")
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dpi(6), dpi(6), dpi(6), dpi(6)); background = Chamfer(0xFF1E2127.toInt(), 0xFF2D3038.toInt(), dpi(1).toFloat(), dpi(18).toFloat()) }
        val items = keys.map { LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dpi(20), dpi(12), dpi(20), dpi(12)) } }
        val icos = keys.map { Ico(this, it, MUT) }; val labs = names.map { tx(it, 17f, 0xFFE9DEFF.toInt(), true).apply { setPadding(dpi(8), 0, 0, 0) } }
        fun sel(i: Int) {
            boxes.forEachIndexed { j, bx -> bx.visibility = if (j == i) View.VISIBLE else View.GONE; labs[j].visibility = if (j == i) View.VISIBLE else View.GONE
                icos[j].tint(if (j == i) ACC else MUT); items[j].background = if (j == i) Chamfer(0xFF2B1F4D.toInt(), 0, 0f, dpi(14).toFloat()) else null }
            titleT.text = names[i]; sv.scrollTo(0, 0)
        }
        items.forEachIndexed { i, it2 -> it2.addView(icos[i], lp(dpi(26), dpi(26))); it2.addView(labs[i]); it2.setOnClickListener { sel(i) }; nav.addView(it2) }
        main.addView(nav, lp(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dpi(14); topMargin = dpi(4) })
        frame.addView(main, fl(-1, -1, Gravity.NO_GRAVITY)); setContentView(frame)
        thread { apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }.filter { it.first != packageName }.sortedBy { it.second.lowercase() } }
        Shizuku.addRequestPermissionResultListener(perm); Shizuku.addBinderReceivedListenerSticky(bind)

        // ===== HOME =====
        cur = homeBox
        val ban = FrameLayout(this).apply { background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(0xFF2B1B52.toInt(), 0xFF5B21B6.toInt())).apply { cornerRadius = dpi(24).toFloat() } }
        ban.addView(ImageView(this).apply { setImageResource(R.drawable.jester); alpha = .35f }, fl(dpi(190), dpi(210), Gravity.END or Gravity.TOP).apply { setMargins(0, dpi(-20), dpi(-10), 0) })
        val bc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(20), dpi(18), dpi(20), dpi(18))
            addView(tx("GAME", 16f, 0xFFD9CCF2.toInt())); addView(tx("JESTER KIT", 38f, Color.WHITE, true)); addView(tx("V4.0", 14f, 0xFFD9CCF2.toInt())) }
        val eg = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dpi(16), 0, 0)
            addView(FrameLayout(this@MainActivity).apply { background = rr(0x33FFFFFF, 26); addView(Ico(this@MainActivity, "bolt", Color.WHITE), fl(dpi(24), dpi(24), Gravity.CENTER)) }, lp(dpi(52), dpi(52)))
            addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(12), 0, 0, 0); addView(tx("Energi", 13f, 0xFFD9CCF2.toInt())); addView(tx("∞ / ∞", 24f, Color.WHITE, true)) }, lp(0, -2, 1f))
            addView(LinearLayout(this@MainActivity).apply { gravity = Gravity.CENTER; background = rr(0xFF7C3AED.toInt(), 30); setPadding(dpi(20), dpi(12), dpi(20), dpi(12))
                addView(tx("Game\nSpace", 17f, Color.WHITE, true)); addView(Ico(this@MainActivity, "rocket", Color.WHITE), lp(dpi(26), dpi(26)).apply { leftMargin = dpi(10) }); setOnClickListener { dive() } }) }
        bc.addView(eg); ban.addView(bc); cur.addView(ban, lp(-1, -2).apply { topMargin = dpi(16) })
        sec("Perpustakaan Game", chip("Tambah Game  +", TXT, 0xFF23272E.toInt()).apply { setOnClickListener { pickGame() } })
        libList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; cur.addView(libList)
        renderLib()

        // ===== PROFILE =====
        cur = profBox
        val ic = card()
        ic.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(chip("Gratis"), lp(0, -2, 1f).apply { }); addView(iconBox("bolt"), lp(dpi(48), dpi(48))) })
        ic.addView(tx(uid, 28f, Color.WHITE, true), lp(-2, -2).apply { topMargin = dpi(8) }); ic.addView(tx("Berlaku Sampai: Lifetime", 15f, MUT))
        ic.addView(pillBtn("AKTIFKAN SHIZUKU") {
            try { if (!Shizuku.pingBinder()) toast("Buka aplikasi Shizuku dan jalankan dulu") else Shizuku.requestPermission(100) }
            catch (t: Throwable) { toast("Shizuku belum terpasang atau belum berjalan") }
        }, lp(-1, -2).apply { topMargin = dpi(14) })
        ic.addView(outBtn("Buka aplikasi Shizuku") {
            val i = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api"); if (i != null) startActivity(i) else toast("Shizuku belum terpasang")
        }, lp(-1, -2).apply { topMargin = dpi(10) })
        ic.addView(outBtn("Izin tampil di atas aplikasi lain") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }, lp(-1, -2).apply { topMargin = dpi(10) })
        val sc = card()
        stChip = chip("INACTIVE", MUT, 0xFF2A2D34.toInt()); stSub = tx("...", 13f, MUT)
        sc.addView(row("bolt", "Layanan Istimewa", null, stChip)); sc.addView(stSub)
        lvT = tx("0 / 3", 30f, ACC, true); scT = tx("0 / 100", 30f, ACC, true)
        sc.addView(LinearLayout(this).apply { background = rr(CARD2, 18); setPadding(dpi(16), dpi(14), dpi(16), dpi(14))
            addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; addView(tx("Level Lingkungan", 14f, MUT)); addView(lvT) }, lp(0, -2, 1f))
            addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; addView(tx("Skor Lingkungan", 14f, MUT)); addView(scT) }, lp(0, -2, 1f)) }, lp(-1, -2).apply { topMargin = dpi(12) })
        sec("Pemantauan Real-time", chip("V4.0", TXT, 0xFF23272E.toInt()))
        val a = statTile("ram", "Penggunaan RAM"); val s = statTile("disk", "Penyimpanan"); val c = statTile("speed", "Kecepatan CPU"); val n = statTile("wifi", "Jaringan")
        ramT = a.second; ramB = a.third; stoT = s.second; stoB = s.third; cpuT = c.second; netT = n.second; setBar(c.third, 60); setBar(n.third, 40)
        listOf(listOf(a.first, s.first), listOf(c.first, n.first)).forEach { r ->
            cur.addView(LinearLayout(this).apply { r.forEach { addView(it, lp(0, -2, 1f).apply { setMargins(dpi(4), dpi(8), dpi(4), 0) }) } }) }
        cur.addView(tx("${Build.MODEL} • Android ${Build.VERSION.RELEASE} • ${Build.SUPPORTED_ABIS[0]}", 13f, MUT).apply { gravity = Gravity.CENTER; setPadding(0, dpi(16), 0, 0) })

        // ===== GAME-LABS =====
        cur = labsBox
        val c1 = card()
        c1.addView(row("touch", "Peningkat Sentuhan HW", "Respons sentuhan lebih cepat", swt("tac") { Feat.tac(it) })); c1.addView(div())
        c1.addView(row("ripple", "Tampilkan Ketukan", "Titik sentuhan di layar", swt("tch") { Feat.touches(it) }))
        sec("Setelan Tampilan")
        val c2 = card()
        c2.addView(row("gear", "Manajer Preset", "Simpan atau muat konfigurasi tampilan.", null))
        c2.addView(LinearLayout(this).apply { addView(outBtn("Ekspor") { exportPresets() }, lp(0, -2, 1f).apply { rightMargin = dpi(6) }); addView(pillBtn("Kelola") { presetDialog() }, lp(0, -2, 1f).apply { leftMargin = dpi(6) }) }, lp(-1, -2).apply { topMargin = dpi(8) })
        tuneSub = tx("${cW}x$cH  •  ${cD}dp", 14f, ACC, true)
        c2.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = rr(CARD2, 18); setPadding(dpi(14), dpi(12), dpi(14), dpi(12))
            addView(iconBox("pad"), lp(dpi(52), dpi(52)))
            addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(14), 0, 0, 0); addView(tx("Display Tuning", 18f, TXT, true)); addView(tuneSub) }, lp(0, -2, 1f))
            addView(pillBtn("Tune") { tuneDialog() }) }, lp(-1, -2).apply { topMargin = dpi(14) })
        val c3 = card()
        c3.addView(row("refresh", "Refresh Rate", "Auto / 60 / 90 / 120 Hz", null) { listDialog("Refresh Rate", arrayOf("Auto", "60 Hz", "90 Hz", "120 Hz")) { i -> need { bg { Feat.hz(intArrayOf(0, 60, 90, 120)[i]) } } } }); c3.addView(div())
        c3.addView(row("speed", "Kecepatan Animasi", "Normal, 0,75x, 0,5x, 0,3x", null) { listDialog("Animasi", arrayOf("Normal 1x", "0,75x", "0,5x", "0,3x")) { i -> need { bg {
            val v = floatArrayOf(1f, .75f, .5f, .3f)[i]; Sh.run("settings put global window_animation_scale $v;settings put global transition_animation_scale $v;settings put global animator_duration_scale $v"); "Animasi ${v}x" } } } })
        sec("Setelan Fitur")
        val c4 = card()
        c4.addView(row("wifi", "Pengatur DNS & Latensi", "Cloudflare, Google, AdGuard, tes ping", null) {
            val ks = listOf("auto", "cf", "g", "ag", "off", "ping")
            listDialog("DNS dan Latensi", arrayOf("Otomatis", "Cloudflare", "Google", "AdGuard", "Matikan", "Tes latensi")) { i -> need { bg { if (ks[i] == "ping") "Ping: " + Feat.pingMs() else Feat.dns(ks[i]) } } } }); c4.addView(div())
        c4.addView(row("gyro", "Kalibrasi Gyro", "Baca sensor dan nol-kan", null) { gyroDialog() }); c4.addView(div())
        c4.addView(row("cross", "Crosshair", "Bentuk, ukuran, putar 360, posisi, galeri", null) { xhDialog() }); c4.addView(div())
        c4.addView(row("lock", "Kunci Rotasi", null, swt("rot") { Feat.rot(it) })); c4.addView(div())
        c4.addView(row("moon", "Jangan Ganggu", null, swt("dnd") { Feat.dnd(it) })); c4.addView(div())
        c4.addView(row("sun", "Kunci Kecerahan", null, swt("bri") { Feat.bri(it) })); c4.addView(div())
        c4.addView(row("bolt", "Mode Game", "Animasi cepat, refresh tertinggi, DND, tutup aplikasi latar", swt("mg") { if (it) Feat.gameOn(this, maxHz()) else Feat.gameOff(this) })); c4.addView(div())
        c4.addView(row("ram", "Bersihkan RAM", "Tutup aplikasi latar belakang", null) { need { bg { val x = freeMb(); Feat.clean(); Thread.sleep(1500); "RAM bebas: $x -> ${freeMb()} MB" } } }); c4.addView(div())
        c4.addView(row("shot", "Tangkapan Layar", "Tersimpan di Pictures/JESTER-KIT", null) { need { bg { Feat.shot() } } })

        sel(1); refresh()
        if (intent.getBooleanExtra("pick", false)) pickImage()
    }

    private fun pickImage() { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 7) }
    override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        super.onActivityResult(r, c, d)
        if (r == 7 && c == RESULT_OK) d?.data?.let { u ->
            try {
                val bm = contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it) }
                val sc = Bitmap.createScaledBitmap(bm, 256, 256, true)
                java.io.FileOutputStream(filesDir.path + "/xh.png").use { sc.compress(Bitmap.CompressFormat.PNG, 100, it) }
                xput("t", 4); toast("Gambar crosshair dipakai")
            } catch (t: Throwable) { toast("Gagal membaca gambar") }
        }
    }

    // ---------- perpustakaan + animasi + Game Space ----------
    private fun pickGame() {
        if (lib().size >= 10) { toast("Maksimal 10 game"); return }
        if (apps.isEmpty()) { toast("Daftar aplikasi masih dimuat, coba lagi"); return }
        listDialog("Pilih game", apps.map { it.second }.toTypedArray()) { i -> val p = apps[i].first; if (p !in lib()) { saveLib(lib() + p); renderLib() } }
    }
    private fun renderLib() {
        libList.removeAllViews(); val l = lib()
        if (l.isEmpty()) libList.addView(tx("Belum ada game. Ketuk Tambah Game +.", 14f, MUT).apply { setPadding(0, dpi(14), 0, 0) })
        l.forEach { p ->
            val r = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = rr(CARD, 22); setPadding(dpi(14), dpi(14), dpi(14), dpi(14)) }
            val ic = ImageView(this); try { ic.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {}
            r.addView(ic, lp(dpi(60), dpi(60)))
            val tm = usage[p]; val sub = if (tm != null && tm > 0) "⏱ " + fmtT(tm) else "⏱ Dibuka ${getSharedPreferences("cnt", 0).getInt(p, 0)} kali"
            r.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(14), 0, 0, 0); addView(tx(label(p), 20f, Color.WHITE, true)); addView(tx(sub, 14f, MUT)) }, lp(0, -2, 1f))
            r.addView(tx("›", 24f, TXT, true).apply { gravity = Gravity.CENTER; background = rr(0xFF2A2D34.toInt(), 22) }, lp(dpi(44), dpi(44)))
            r.setOnClickListener { dive() }; r.setOnLongClickListener { saveLib(lib() - p); renderLib(); toast(label(p) + " dihapus"); true }
            libList.addView(r, lp(-1, -2).apply { topMargin = dpi(12) })
        }
    }

    private fun dive() {
        val ov = FrameLayout(this).apply { isClickable = true }
        ov.addView(WalkView(this), fl(-1, -1, Gravity.NO_GRAVITY))
        val txt = tx("GAME SPACE", 34f, Color.WHITE, true).apply { gravity = Gravity.CENTER; alpha = 0f; letterSpacing = .12f }
        ov.addView(txt, fl(-1, -2, Gravity.TOP).apply { topMargin = dpi(60) })
        frame.addView(ov, fl(-1, -1, Gravity.NO_GRAVITY))
        ui.postDelayed({ txt.animate().alpha(1f).setDuration(300).start() }, 900)
        ui.postDelayed({ frame.removeView(ov); openGS() }, 2700)
    }

    private fun openGS() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val ov = FrameLayout(this).apply { isClickable = true }
        ov.addView(NeonBg(this), fl(-1, -1, Gravity.NO_GRAVITY))
        val l = lib(); var si = 0
        ov.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.jester) }, lp(dpi(46), dpi(46))); addView(tx("JESTER KIT", 22f, TXT, true).apply { setPadding(dpi(8), 0, 0, 0) }) },
            fl(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(dpi(22), dpi(12), 0, 0) })
        ov.addView(ImageView(this).apply { setImageResource(R.drawable.jester) }, fl(dpi(34), dpi(34), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dpi(4) })
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)); val lv = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val clock = java.text.SimpleDateFormat("a hh:mm", java.util.Locale.getDefault()).format(java.util.Date())
        ov.addView(tx("▮▮▮▮ $lv%\n$clock", 16f, TXT, true).apply { gravity = Gravity.END }, fl(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(0, dpi(12), dpi(26), 0) })
        val tT = tx("-", 34f, Color.WHITE, true); val fT = tx("-", 22f, ACC, true); val pT = tx("-", 34f, Color.WHITE, true); val pT2 = tx("-", 22f, ACC, true)
        ov.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(tT); addView(tx("Suhu baterai", 13f, MUT)); addView(fT) }, fl(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL).apply { leftMargin = dpi(34) })
        ov.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END; addView(pT); addView(tx("Interval Ping", 13f, MUT)); addView(pT2) }, fl(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL).apply { rightMargin = dpi(34) })
        val temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0; tT.text = "%.1f°C".format(temp)
        thread { if (Sh.ready()) { val f = Feat.freq(); val p = Feat.pingMs(); ui.post { fT.text = "$f"; pT.text = p; pT2.text = "ping" } } }
        val gi = ImageView(this); val gn = tx("", 26f, Color.WHITE, true)
        val gcard = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dpi(20), dpi(16), dpi(20), dpi(16)); background = Chamfer(0xCC17141F.toInt(), 0x66FFFFFF, dpi(1).toFloat(), dpi(16).toFloat())
            addView(gi, lp(dpi(76), dpi(76))); addView(gn, lp(-2, -2).apply { leftMargin = dpi(18) }) }
        fun show() { if (l.isEmpty()) { gn.text = "Belum ada game"; gi.setImageDrawable(null); return }; val p = l[si]; gn.text = label(p); try { gi.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {} }
        show()
        ov.addView(gcard, fl(dpi(340), dpi(150), Gravity.CENTER))
        fun arrow(t: String, d: Int) = tx(t, 22f, Color.WHITE, true).apply { gravity = Gravity.CENTER; background = rr(0x6623272E, 14); setOnClickListener { if (l.isNotEmpty()) { si = (si + d + l.size) % l.size; show() } } }
        ov.addView(arrow("◀", -1), fl(dpi(46), dpi(60), Gravity.CENTER).apply { rightMargin = dpi(450) }); ov.addView(arrow("▶", 1), fl(dpi(46), dpi(60), Gravity.CENTER).apply { leftMargin = dpi(450) })
        ov.addView(tx("LUNCURKAN", 24f, 0xFF120A24.toInt(), true).apply { gravity = Gravity.CENTER; letterSpacing = .1f
            background = Chamfer(PINK, 0, 0f, dpi(24).toFloat(), dpi(24).toFloat(), 0f, 0f, ACC); setOnClickListener { if (l.isEmpty()) toast("Tambah game dulu di Home") else launchGame(l[si], ov) } },
            fl(dpi(300), dpi(58), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        ov.addView(FrameLayout(this).apply { setOnClickListener { closeGS(ov) }; addView(Ico(this@MainActivity, "power", MUT), fl(dpi(26), dpi(26), Gravity.CENTER)) }, fl(dpi(50), dpi(50), Gravity.BOTTOM or Gravity.START).apply { setMargins(dpi(24), 0, 0, dpi(18)) })
        ov.addView(tx(getSharedPreferences("lib", 0).getString("uid", "") ?: "", 12f, MUT), fl(-2, -2, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dpi(26), dpi(18)) })
        frame.addView(ov, fl(-1, -1, Gravity.NO_GRAVITY))
    }
    private fun closeGS(ov: View) { frame.removeView(ov); requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }

    private fun launchGame(p: String, ov: View) {
        if (!Settings.canDrawOverlays(this)) { toast("Beri izin tampil di atas aplikasi lain dulu"); startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        getSharedPreferences("lib", 0).edit().putString("cur", p).apply()
        val cn = getSharedPreferences("cnt", 0); cn.edit().putInt(p, cn.getInt(p, 0) + 1).apply()
        startForegroundService(Intent(this, FloatService::class.java))
        if (Sh.ready()) thread { Sh.run("cmd game mode performance $p") }
        packageManager.getLaunchIntentForPackage(p)?.let { startActivity(it) }
        closeGS(ov); renderLib()
    }

    // ---------- monitor + sensor ----------
    private val mon = object : Runnable {
        override fun run() {
            val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            val ram = (100 - mi.availMem * 100 / mi.totalMem).toInt()
            val st = StatFs(Environment.getDataDirectory().path); val sto = (100 - st.availableBytes * 100 / st.totalBytes).toInt(); tk++
            thread {
                val ok = Sh.ready(); val fq = if (ok) Feat.freq() else "-"; val pg = if (ok && tk % 3 == 1) Feat.pingMs() else null
                ui.post { ramT.text = "$ram%"; setBar(ramB, ram); stoT.text = "$sto%"; setBar(stoB, sto); cpuT.text = fq; if (pg != null) netT.text = pg
                    lvT.text = "${level()} / 3"; scT.text = "${score()} / 100" }
            }
            ui.postDelayed(this, 2000)
        }
    }
    override fun onResume() {
        super.onResume(); ui.post(mon); refresh()
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }
    override fun onPause() { super.onPause(); ui.removeCallbacks(mon); (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(this) }
    override fun onDestroy() { Shizuku.removeRequestPermissionResultListener(perm); Shizuku.removeBinderReceivedListener(bind); super.onDestroy() }
    override fun onSensorChanged(e: SensorEvent) {
        for (i in 0..2) gc[i] = Math.toDegrees(e.values[i].toDouble()).toFloat()
        gyT?.text = "X %.1f   Y %.1f   Z %.1f".format(gc[0] - go[0], gc[1] - go[1], gc[2] - go[2])
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
