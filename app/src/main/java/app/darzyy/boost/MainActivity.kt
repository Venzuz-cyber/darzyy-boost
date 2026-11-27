package app.darzyy.boost

import android.animation.*
import android.app.*
import android.content.*
import android.content.pm.ActivityInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.*
import android.view.*
import android.view.animation.*
import android.widget.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : Activity(), SensorEventListener {
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var frame: FrameLayout
    private lateinit var cur: LinearLayout
    private lateinit var libList: LinearLayout
    private lateinit var preBox: LinearLayout
    private lateinit var stT: TextView
    private lateinit var scT: TextView
    private lateinit var gyT: TextView
    private lateinit var ramT: TextView; private lateinit var stoT: TextView; private lateinit var cpuT: TextView; private lateinit var netT: TextView
    private lateinit var ramB: LinearLayout; private lateinit var stoB: LinearLayout
    private lateinit var iw: EditText; private lateinit var ih: EditText; private lateinit var idpi: EditText; private lateinit var pc: TextView
    private lateinit var xp: SharedPreferences
    private var nW = 1080; private var nH = 2400; private var nD = 420
    @Volatile private var apps = listOf<Pair<String, String>>()
    private var gc = FloatArray(3); private var go = FloatArray(3)
    private var animPct = 50; private var tk = 0
    private val perm = Shizuku.OnRequestPermissionResultListener { _, _ -> ui.post { refresh() } }
    private val bind = Shizuku.OnBinderReceivedListener { ui.post { refresh() } }

    // ---------- helper ----------
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
    private fun need(f: () -> Unit) { if (Sh.ready()) f() else toast("Aktifkan dan izinkan Shizuku dulu (tab Profile)") }
    private fun bg(f: () -> String) { thread { val r = f(); ui.post { toast(r) } } }
    private fun xput(k: String, v: Int) { xp.edit().putInt(k, v).apply() }
    private fun card(t: String): LinearLayout {
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(16), dpi(14), dpi(20), dpi(20)); background = toon(CARD, 20, 4) }
        cur.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(14); rightMargin = dpi(4); bottomMargin = dpi(4) })
        c.addView(tx(t, 18f, YEL, true)); return c
    }
    private fun btn(c: LinearLayout, t: String, col: Int = BLU, f: () -> Unit): Button {
        val b = Button(this).apply {
            text = t; isAllCaps = false; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            stateListAnimator = null; background = toon(col, 14, 3); setOnClickListener { f() }
        }
        c.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(10); rightMargin = dpi(3); bottomMargin = dpi(3) }); return b
    }
    private fun btnRow(c: LinearLayout, items: List<Pair<String, () -> Unit>>) {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        items.forEach { (n, f) ->
            r.addView(tx(n, 13f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(dpi(4), dpi(10), dpi(8), dpi(12)); background = toon(BLU, 12, 3); setOnClickListener { f() } },
                LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dpi(2), dpi(8), dpi(3), dpi(3)) })
        }
        c.addView(r)
    }
    private fun pill(t: String, col: Int, f: () -> Unit) = Button(this).apply {
        text = t; textSize = 20f; setTextColor(Color.WHITE); isAllCaps = false; typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        stateListAnimator = null; background = toon(col, 30, 4); setOnClickListener { f() }
    }
    private fun et(h: String) = EditText(this).apply {
        hint = h; inputType = InputType.TYPE_CLASS_NUMBER; setTextColor(Color.WHITE); setHintTextColor(0xFF9DB0E6.toInt())
        background = toon(0xFF0A1440.toInt(), 12, 2); setPadding(dpi(12), dpi(10), dpi(16), dpi(14))
    }
    private fun swRow(c: LinearLayout, label: String, key: String, f: (Boolean) -> String) {
        val sp = getSharedPreferences("st", 0)
        c.addView(Switch(this).apply {
            text = label; textSize = 15f; setTextColor(Color.WHITE); isChecked = sp.getBoolean(key, false)
            setOnClickListener {
                val v = isChecked
                if (!Sh.ready()) { toast("Aktifkan Shizuku dulu"); isChecked = !v; return@setOnClickListener }
                sp.edit().putBoolean(key, v).apply(); bg { f(v) }
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(8) })
    }
    private fun slider(c: LinearLayout, label: String, lo: Int, hi: Int, v: Int, fmt: (Int) -> String, on: (Int) -> Unit) {
        val t = tx(label + ": " + fmt(v), 13f); val s = SeekBar(this); s.max = hi - lo; s.progress = v - lo
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { t.text = label + ": " + fmt(p + lo); if (u) on(p + lo) }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        c.addView(t); c.addView(s)
    }
    private fun watch(e: EditText, f: () -> Unit) {
        e.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { f() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }
    private fun bar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; background = toon(0xFF0A1440.toInt(), 6, 2)
        addView(View(this@MainActivity).apply { setBackgroundColor(MNT) }, LinearLayout.LayoutParams(0, dpi(8), 0f))
        addView(View(this@MainActivity), LinearLayout.LayoutParams(0, dpi(8), 100f))
    }
    private fun setBar(b: LinearLayout, p: Int) {
        (b.getChildAt(0).layoutParams as LinearLayout.LayoutParams).weight = p.toFloat()
        (b.getChildAt(1).layoutParams as LinearLayout.LayoutParams).weight = (100 - p).toFloat(); b.requestLayout()
    }
    private fun statTile(title: String): Triple<View, TextView, LinearLayout> {
        val v = tx("-", 22f, MNT, true); val b = bar()
        val t = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dpi(12), dpi(10), dpi(16), dpi(16)); background = toon(0xFF2A4BC0.toInt(), 16, 3)
            addView(tx(title, 12f, Color.WHITE, true)); addView(v); addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(6) })
        }
        return Triple(t, v, b)
    }
    private fun lib(): List<String> = getSharedPreferences("lib", 0).getString("p", "")!!.split(",").filter { it.isNotBlank() }
    private fun saveLib(l: List<String>) { getSharedPreferences("lib", 0).edit().putString("p", l.joinToString(",")).apply() }
    private fun label(p: String) = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(p, 0)).toString() } catch (t: Throwable) { p }
    private fun freeScore(): Int = (if (Sh.ready()) 50 else 0) + (if (Settings.canDrawOverlays(this)) 30 else 0) + (if (lib().isNotEmpty()) 20 else 0)

    // ---------- Shizuku ----------
    private fun refresh() {
        val alive = try { Shizuku.pingBinder() } catch (t: Throwable) { false }
        val ok = Sh.ready()
        stT.text = if (ok) "Shizuku: AKTIF dan diizinkan" else if (alive) "Shizuku berjalan, belum diberi izin" else "Shizuku belum berjalan"
        if (ok) thread {
            Regex("Physical size: (\\d+)x(\\d+)").find(Sh.run("wm size"))?.let { nW = it.groupValues[1].toInt(); nH = it.groupValues[2].toInt() }
            Regex("Physical density: (\\d+)").find(Sh.run("wm density"))?.let { nD = it.groupValues[1].toInt() }
            ui.post { calc() }
        }
    }
    private fun calc() {
        val w = iw.text.toString().toIntOrNull() ?: 0; val d = idpi.text.toString().toIntOrNull() ?: 0
        pc.text = "Resolusi ${w * 100 / nW}%   DPI ${d * 100 / nD}%\nAsli: ${nW}x$nH, $nD dpi (aman 40-100%)"
    }
    private fun presets(): MutableList<List<String>> = getSharedPreferences("pre", 0).getString("p", "")!!.split("\n").filter { it.isNotBlank() }.map { it.split("|") }.toMutableList()
    private fun savePresets(l: List<List<String>>) { getSharedPreferences("pre", 0).edit().putString("p", l.joinToString("\n") { it.joinToString("|") }).apply() }
    private fun renderPre() {
        preBox.removeAllViews(); val l = presets()
        if (l.isEmpty()) preBox.addView(tx("Belum ada preset.", 12f))
        l.forEachIndexed { i, p ->
            if (p.size < 4) return@forEachIndexed
            preBox.addView(tx("▶ ${p[0]}   ${p[1]}x${p[2]} • ${p[3]} dpi", 14f, Color.WHITE, true).apply {
                setPadding(0, dpi(8), 0, dpi(8))
                setOnClickListener { iw.setText(p[1]); ih.setText(p[2]); idpi.setText(p[3]); toast("Preset dimuat, ketuk Tune") }
                setOnLongClickListener { val m = presets(); m.removeAt(i); savePresets(m); renderPre(); true }
            })
        }
    }
    private fun confirmDisplay() {
        val dlg = AlertDialog.Builder(this).setTitle("Pertahankan pengaturan layar?")
            .setMessage("Layar otomatis kembali normal dalam 20 detik jika tidak dipilih.").setCancelable(false)
            .setPositiveButton("Pertahankan") { _, _ -> thread { Feat.keep() } }
            .setNegativeButton("Kembalikan") { _, _ -> thread { Feat.resetDisplay() } }.show()
        ui.postDelayed({ if (dlg.isShowing) dlg.dismiss() }, 21000)
    }
    @Suppress("DEPRECATION")
    private fun maxHz(): Int = windowManager.defaultDisplay.supportedModes.maxOf { it.refreshRate }.toInt()

    // ---------- onCreate ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        xp = getSharedPreferences("xh", 0)
        frame = FrameLayout(this)
        val main = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sv = ScrollView(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(14), dpi(34), dpi(14), dpi(24)) }
        sv.addView(root); main.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(this).apply { setImageResource(R.drawable.logo); adjustViewBounds = true }, LinearLayout.LayoutParams(dpi(150), -2))
        val title = tx("Home", 28f, Color.WHITE, true).apply { gravity = Gravity.END }
        head.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); root.addView(head)
        val homeBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val labsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val profBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(homeBox); root.addView(labsBox); root.addView(profBox)
        val boxes = listOf(profBox, homeBox, labsBox); val names = listOf("Profile", "Home", "Game-Labs"); val icons = listOf("📊 ", "⚡ ", "🧪 ")
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dpi(8), dpi(8), dpi(12), dpi(12)); background = toon(CARD, 22, 4)
        }
        val tb = names.indices.map { i -> tx(icons[i] + names[i], 14f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(dpi(6), dpi(12), dpi(6), dpi(12)) } }
        fun sel(i: Int) {
            boxes.forEachIndexed { j, bx -> bx.visibility = if (j == i) View.VISIBLE else View.GONE }
            tb.forEachIndexed { j, t -> t.background = if (j == i) toon(YEL, 14, 2) else null; t.setTextColor(if (j == i) INK else Color.WHITE) }
            title.text = names[i]; sv.scrollTo(0, 0)
        }
        tb.forEachIndexed { i, t -> t.setOnClickListener { sel(i) }; nav.addView(t, LinearLayout.LayoutParams(0, -2, 1f)) }
        main.addView(nav, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dpi(14), dpi(4), dpi(18), dpi(14)) })
        frame.addView(main, FrameLayout.LayoutParams(-1, -1)); setContentView(frame)
        thread {
            apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }.filter { it.first != packageName }.sortedBy { it.second.lowercase() }
        }
        Shizuku.addRequestPermissionResultListener(perm); Shizuku.addBinderReceivedListenerSticky(bind)

        // ===== HOME =====
        cur = homeBox
        val hb = card("SPACE-D")
        hb.addView(tx("v3.0  •  by Darzyy", 12f)); hb.addView(tx("Energi  ∞ / ∞", 24f, YEL, true))
        hb.addView(pill("🚀  Game Space", RED) { dive() }, LinearLayout.LayoutParams(-1, dpi(60)).apply { topMargin = dpi(12); rightMargin = dpi(4) })
        val lc = card("Perpustakaan Game")
        libList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; lc.addView(libList)
        btn(lc, "Tambah Game +") { pickGame() }
        lc.addView(tx("Ketuk game untuk membuka Game Space. Tahan lama untuk menghapus.", 12f))
        renderLib()

        // ===== PROFILE =====
        cur = profBox
        val ic = card("SPACE-D")
        ic.addView(tx("GRATIS", 12f, INK, true).apply { background = toon(YEL, 10, 2); setPadding(dpi(10), dpi(4), dpi(14), dpi(8)) }, LinearLayout.LayoutParams(-2, -2))
        val uid = getSharedPreferences("lib", 0).getString("uid", null) ?: java.lang.Long.toHexString(System.nanoTime()).takeLast(8).also { getSharedPreferences("lib", 0).edit().putString("uid", it).apply() }
        ic.addView(tx(uid, 24f, Color.WHITE, true)); ic.addView(tx("Berlaku sampai: Lifetime", 13f))
        val lay = card("Layanan Istimewa")
        stT = tx("..."); lay.addView(stT); scT = tx("Skor kesiapan: -", 18f, YEL, true); lay.addView(scT)
        btn(lay, "Beri izin Shizuku") {
            try { if (!Shizuku.pingBinder()) toast("Buka aplikasi Shizuku dan mulai dulu") else Shizuku.requestPermission(100) }
            catch (t: Throwable) { toast("Shizuku belum terpasang atau belum berjalan") }
        }
        btn(lay, "Buka aplikasi Shizuku", MNT) {
            val i = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (i != null) startActivity(i) else toast("Shizuku belum terpasang")
        }
        btn(lay, "Beri izin tampil di atas aplikasi lain", RED) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        val mc = card("Pemantauan Real-time")
        val a = statTile("Penggunaan RAM"); val s = statTile("Penyimpanan"); val c = statTile("Kecepatan CPU"); val n = statTile("Jaringan")
        ramT = a.second; ramB = a.third; stoT = s.second; stoB = s.third; cpuT = c.second; netT = n.second; setBar(c.third, 60); setBar(n.third, 40)
        listOf(listOf(a.first, s.first), listOf(c.first, n.first)).forEach { r ->
            mc.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                r.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dpi(3), dpi(8), dpi(6), dpi(4)) }) } })
        }
        mc.addView(tx("${Build.MODEL} • Android ${Build.VERSION.RELEASE} • ${Build.SUPPORTED_ABIS[0]}", 12f).apply { gravity = Gravity.CENTER })

        // ===== GAME-LABS =====
        cur = labsBox
        val c1 = card("Sentuhan")
        swRow(c1, "Peningkat sentuhan", "tac") { Feat.tac(it) }
        swRow(c1, "Tampilkan ketukan", "tch") { Feat.touches(it) }
        val c2 = card("Display Tuning")
        iw = et("Lebar px"); ih = et("Tinggi px"); idpi = et("DPI"); pc = tx("", 13f)
        listOf(iw, ih, idpi).forEach { c2.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(8); rightMargin = dpi(4) }); watch(it) { calc() } }
        c2.addView(pc)
        btn(c2, "Isi nilai asli") { iw.setText("$nW"); ih.setText("$nH"); idpi.setText("$nD") }
        btn(c2, "Tune (kembali otomatis jika tidak dikonfirmasi)", RED) { need {
            val w = iw.text.toString().toIntOrNull() ?: 0; val h = ih.text.toString().toIntOrNull() ?: 0; val d = idpi.text.toString().toIntOrNull() ?: 0
            val bad = w < nW * 40 / 100 || w > nW || h < nH * 40 / 100 || h > nH || d < nD * 40 / 100 || d > nD || Math.abs(h.toDouble() / w - nH.toDouble() / nW) > 0.02
            if (bad) { toast("Nilai tidak aman: pakai 40-100% dan rasio layar sama."); return@need }
            thread { Feat.applyDisplay(w, h, d); ui.post { confirmDisplay() } }
        } }
        btn(c2, "Kembalikan layar ke asli") { need { bg { Feat.resetDisplay(); "Layar kembali normal" } } }
        val c3 = card("Manajer Preset")
        c3.addView(tx("Simpan atau muat konfigurasi tampilan. Tahan lama untuk menghapus.", 12f))
        preBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c3.addView(preBox)
        btn(c3, "Simpan sebagai preset", MNT) {
            val inp = EditText(this).apply { hint = "Nama preset" }
            AlertDialog.Builder(this).setTitle("Simpan preset").setView(inp).setPositiveButton("Simpan") { _, _ ->
                val nm = inp.text.toString().trim().replace("|", " ").replace("\n", " ")
                if (nm.isNotEmpty()) { val m = presets(); m.add(listOf(nm, iw.text.toString(), ih.text.toString(), idpi.text.toString())); savePresets(m); renderPre() }
            }.setNegativeButton("Batal", null).show()
        }
        renderPre()
        val c4 = card("Layar licin")
        btnRow(c4, listOf("Auto" to { need { bg { Feat.hz(0) } } }, "60" to { need { bg { Feat.hz(60) } } }, "90" to { need { bg { Feat.hz(90) } } }, "120" to { need { bg { Feat.hz(120) } } }))
        slider(c4, "Kecepatan animasi", 30, 100, 50, { "$it%" }) { animPct = it }
        btn(c4, "Terapkan animasi") { need { bg {
            val v = animPct / 100f
            Sh.run("settings put global window_animation_scale $v;settings put global transition_animation_scale $v;settings put global animator_duration_scale $v"); "Animasi $animPct%" } } }
        btn(c4, "Animasi normal (100%)") { need { bg {
            Sh.run("settings put global window_animation_scale 1.0;settings put global transition_animation_scale 1.0;settings put global animator_duration_scale 1.0"); "Animasi normal" } } }
        val c5 = card("Fitur")
        swRow(c5, "Kunci rotasi", "rot") { Feat.rot(it) }
        swRow(c5, "Jangan ganggu", "dnd") { Feat.dnd(it) }
        swRow(c5, "Kunci kecerahan", "bri") { Feat.bri(it) }
        btn(c5, "Pengatur DNS dan Latensi") {
            val ks = listOf("auto", "cf", "g", "ag", "off", "ping")
            AlertDialog.Builder(this).setTitle("DNS dan Latensi").setItems(arrayOf("Otomatis", "Cloudflare", "Google", "AdGuard", "Matikan", "Tes latensi")) { _, i ->
                need { bg { if (ks[i] == "ping") "Ping: " + Feat.pingMs() else Feat.dns(ks[i]) } } }.show()
        }
        btn(c5, "Aktifkan Mode Game", MNT) { need { bg { Feat.gameOn(this, maxHz()) } } }
        btn(c5, "Matikan Mode Game (kembalikan)") { need { bg { Feat.gameOff(this) } } }
        btn(c5, "Bersihkan RAM") { need { bg { Feat.clean() } } }
        btn(c5, "Tangkapan layar") { need { bg { Feat.shot() } } }
        val c6 = card("Crosshair")
        btn(c6, "1. Beri izin tampil di atas aplikasi lain") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        btn(c6, "2. Tampilkan crosshair", MNT) {
            if (!Settings.canDrawOverlays(this)) toast("Beri izin overlay dulu") else {
                if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
                xp.edit().putBoolean("on", true).apply(); startForegroundService(Intent(this, OverlayService::class.java))
            }
        }
        btn(c6, "Sembunyikan crosshair", RED) { xp.edit().putBoolean("on", false).apply(); startService(Intent(this, OverlayService::class.java).setAction("stop")) }
        btnRow(c6, listOf("Titik", "Plus", "Lingkaran", "Bidik").mapIndexed { i, nm -> nm to { xput("t", i) } })
        btn(c6, "Pilih gambar dari galeri") { pickImage() }
        slider(c6, "Ukuran", 20, 200, xp.getInt("sz", 60), { "$it" }) { xput("sz", it) }
        slider(c6, "Putar", 0, 360, xp.getInt("rot", 0), { "$it derajat" }) { xput("rot", it) }
        slider(c6, "Geser kiri/kanan", -600, 600, xp.getInt("ox", 0), { "$it" }) { xput("ox", it) }
        slider(c6, "Geser atas/bawah", -1200, 1200, xp.getInt("oy", 0), { "$it" }) { xput("oy", it) }
        btnRow(c6, listOf("Hijau" to 0xFF39FF6A.toInt(), "Merah" to 0xFFFF3B3B.toInt(), "Kuning" to 0xFFFFD23F.toInt(), "Cyan" to 0xFF63D8FF.toInt(), "Putih" to Color.WHITE)
            .map { (nm, col) -> nm to { xput("col", col) } })
        val c7 = card("Gyro (derajat/detik)")
        gyT = tx("-", 20f, YEL, true); c7.addView(gyT)
        btn(c7, "Kalibrasi titik nol", MNT) { go = gc.copyOf(); toast("Dikalibrasi") }
        c7.addView(tx("Aplikasi hanya membaca sensor. Android tidak mengizinkan menyuntik gyro ke game lain.", 12f))

        sel(1); refresh(); calc()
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
        AlertDialog.Builder(this).setTitle("Pilih game").setItems(apps.map { it.second }.toTypedArray()) { _, i ->
            val p = apps[i].first; if (p !in lib()) { saveLib(lib() + p); renderLib() }
        }.show()
    }
    private fun renderLib() {
        libList.removeAllViews(); val l = lib()
        if (l.isEmpty()) libList.addView(tx("Belum ada game. Ketuk Tambah Game +.", 13f))
        l.forEach { p ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dpi(6), 0, dpi(6)) }
            val ic = ImageView(this); try { ic.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {}
            r.addView(ic, LinearLayout.LayoutParams(dpi(46), dpi(46)))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dpi(12), 0, 0, 0)
                addView(tx(label(p), 16f, Color.WHITE, true)); addView(tx("Dibuka ${getSharedPreferences("cnt", 0).getInt(p, 0)} kali", 12f)) }
            r.addView(col)
            r.setOnClickListener { dive() }
            r.setOnLongClickListener { saveLib(lib() - p); renderLib(); toast(label(p) + " dihapus"); true }
            libList.addView(r)
        }
    }

    private fun dive() {
        val dm = resources.displayMetrics; val H = dm.heightPixels.toFloat(); val W = dm.widthPixels
        val ov = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF2F8CFF.toInt(), 0xFF8FD3FF.toInt(), 0xFFE1F4FF.toInt())); isClickable = true
        }
        frame.addView(ov, FrameLayout.LayoutParams(-1, -1))
        val an = mutableListOf<Animator>()
        repeat(16) {
            val len = dpi(60 + (Math.random() * 120).toInt())
            val w = View(this).apply { setBackgroundColor(0xAAFFFFFF.toInt()); x = (Math.random() * W).toFloat() }
            ov.addView(w, FrameLayout.LayoutParams(dpi(2), len))
            an.add(ObjectAnimator.ofFloat(w, "translationY", H, -len.toFloat()).apply { duration = (400 + Math.random() * 500).toLong(); repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); start() })
        }
        repeat(5) {
            val c = View(this).apply { background = GradientDrawable().apply { setColor(0xDDFFFFFF.toInt()); cornerRadius = dpi(30).toFloat() }; x = (Math.random() * W * 0.8).toFloat() }
            ov.addView(c, FrameLayout.LayoutParams(dpi(140), dpi(54)))
            an.add(ObjectAnimator.ofFloat(c, "translationY", H, -dpi(60).toFloat()).apply { duration = (1200 + Math.random() * 1200).toLong(); repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); start() })
        }
        val hero = ImageView(this).apply { setImageResource(R.drawable.hero); translationY = -H; scaleX = .7f; scaleY = .7f }
        ov.addView(hero, FrameLayout.LayoutParams(dpi(300), dpi(313), Gravity.CENTER))
        val wob = ObjectAnimator.ofFloat(hero, "rotation", -9f, 9f).apply { duration = 280; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() }
        hero.animate().translationY(0f).scaleX(1f).scaleY(1f).setDuration(1300).setInterpolator(BounceInterpolator()).start()
        val txt = tx("GAME SPACE", 34f, Color.WHITE, true).apply { gravity = Gravity.CENTER; alpha = 0f }
        ov.addView(txt, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dpi(90) })
        ui.postDelayed({ wob.cancel(); hero.animate().rotation(0f).setDuration(150).start(); txt.animate().alpha(1f).setDuration(250).start() }, 1300)
        ui.postDelayed({ an.forEach { it.cancel() }; frame.removeView(ov); openGS() }, 2100)
    }

    private fun openGS() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val ov = FrameLayout(this).apply { background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF1B3FA8.toInt(), 0xFF0A1440.toInt())); isClickable = true }
        val l = lib(); var si = 0
        ov.addView(ImageView(this).apply { setImageResource(R.drawable.logo); adjustViewBounds = true }, FrameLayout.LayoutParams(dpi(170), -2, Gravity.TOP or Gravity.START).apply { setMargins(dpi(22), dpi(14), 0, 0) })
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lv = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val clock = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
        ov.addView(tx("🔋 $lv%\n$clock", 15f, Color.WHITE, true).apply { gravity = Gravity.END }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(0, dpi(14), dpi(24), 0) })
        val tT = tx("-", 30f, YEL, true); val fT = tx("-", 30f, RED, true); val pT = tx("-", 30f, MNT, true)
        ov.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            addView(tT); addView(tx("Suhu baterai", 12f)); addView(fT); addView(tx("Kecepatan CPU", 12f)) },
            FrameLayout.LayoutParams(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL).apply { leftMargin = dpi(30) })
        ov.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END
            addView(pT); addView(tx("Interval ping", 12f)) }, FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL).apply { rightMargin = dpi(30) })
        val temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        tT.text = "%.1f C".format(temp)
        thread { if (Sh.ready()) { val f = Feat.freq(); val p = Feat.pingMs(); ui.post { fT.text = f; pT.text = p } } }
        val gi = ImageView(this); val gn = tx("", 22f, Color.WHITE, true).apply { gravity = Gravity.CENTER_VERTICAL }
        val gcard = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dpi(20), dpi(14), dpi(26), dpi(26)); background = toon(CARD, 24, 5)
            addView(gi, LinearLayout.LayoutParams(dpi(72), dpi(72))); addView(gn, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dpi(16) }) }
        fun show() {
            if (l.isEmpty()) { gn.text = "Belum ada game"; gi.setImageDrawable(null); return }
            val p = l[si]; gn.text = label(p); try { gi.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {}
        }
        show()
        ov.addView(gcard, FrameLayout.LayoutParams(dpi(330), -2, Gravity.CENTER))
        fun arrow(t: String, g: Int, d: Int) = tx(t, 22f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(dpi(16), dpi(10), dpi(20), dpi(16)); background = toon(BLU, 16, 3)
            setOnClickListener { if (l.isNotEmpty()) { si = (si + d + l.size) % l.size; show() } } }
        ov.addView(arrow("◀", 0, -1), FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { leftMargin = -dpi(250) * 2 + dpi(0) ; setMargins(0, 0, dpi(440), 0) })
        ov.addView(arrow("▶", 0, 1), FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { setMargins(dpi(440), 0, 0, 0) })
        ov.addView(pill("LUNCURKAN", RED) { if (l.isEmpty()) toast("Tambah game dulu di Home") else launchGame(l[si], ov) },
            FrameLayout.LayoutParams(dpi(300), dpi(62), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dpi(18) })
        ov.addView(tx("⏻", 24f, Color.WHITE, true).apply { gravity = Gravity.CENTER; background = toonOval(0xFF2A4BC0.toInt()); setOnClickListener { closeGS(ov) } },
            FrameLayout.LayoutParams(dpi(52), dpi(52), Gravity.BOTTOM or Gravity.START).apply { setMargins(dpi(24), 0, 0, dpi(20)) })
        frame.addView(ov, FrameLayout.LayoutParams(-1, -1))
    }
    private fun closeGS(ov: View) { frame.removeView(ov); requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }

    private fun launchGame(p: String, ov: View) {
        if (!Settings.canDrawOverlays(this)) {
            toast("Beri izin tampil di atas aplikasi lain dulu"); startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return
        }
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
            val st = StatFs(Environment.getDataDirectory().path); val sto = (100 - st.availableBytes * 100 / st.totalBytes).toInt()
            tk++
            thread {
                val ok = Sh.ready(); val fq = if (ok) Feat.freq() else "-"; val pg = if (ok && tk % 3 == 1) Feat.pingMs() else null
                ui.post {
                    ramT.text = "$ram%"; setBar(ramB, ram); stoT.text = "$sto%"; setBar(stoB, sto); cpuT.text = fq; if (pg != null) netT.text = pg
                    scT.text = "Skor kesiapan: ${freeScore()} / 100"
                }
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
        gyT.text = "X %.1f   Y %.1f   Z %.1f".format(gc[0] - go[0], gc[1] - go[1], gc[2] - go[2])
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
