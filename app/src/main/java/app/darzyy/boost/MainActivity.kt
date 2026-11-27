package app.darzyy.boost

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.*
import android.view.*
import android.view.animation.*
import android.animation.*
import android.widget.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : Activity(), SensorEventListener {
    private lateinit var root: LinearLayout
    private lateinit var cur: LinearLayout
    private lateinit var frame: FrameLayout
    private lateinit var homeBox: LinearLayout
    private lateinit var labsBox: LinearLayout
    private lateinit var profBox: LinearLayout
    private lateinit var libList: LinearLayout
    private lateinit var stT: TextView
    private lateinit var monT: TextView
    private lateinit var gyT: TextView
    private lateinit var xp: SharedPreferences
    private val ui = Handler(Looper.getMainLooper())
    private var nW = 1080; private var nH = 2400; private var nD = 420
    private var upd: () -> Unit = {}
    private var gc = FloatArray(3); private var go = FloatArray(3)
    private var lastCpu: LongArray? = null
    private var apps = listOf<Pair<String, String>>()
    private var animPct = 50
    private val bk = listOf("global window_animation_scale", "global transition_animation_scale", "global animator_duration_scale",
        "system min_refresh_rate", "system peak_refresh_rate", "global zen_mode")
    private val perm = Shizuku.OnRequestPermissionResultListener { _, _ -> ui.post { refresh() } }
    private val bind = Shizuku.OnBinderReceivedListener { ui.post { refresh() } }

    // ---------- helper UI ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
    private fun need(f: () -> Unit) { if (Sh.ready()) f() else toast("Aktifkan dan izinkan Shizuku dulu") }
    private fun bgToast(f: () -> String) { thread { val r = f(); ui.post { toast(r) } } }
    private fun xput(k: String, v: Int) { xp.edit().putInt(k, v).apply() }
    private fun tv(t: String, sz: Float = 14f, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = sz; setTextColor(0xFFF1F5FF.toInt()); if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, dp(4), 0, dp(4))
    }
    private fun card(t: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(16))
            background = GradientDrawable().apply { setColor(0xFF0E2160.toInt()); cornerRadius = dp(18).toFloat() }
        }
        cur.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        c.addView(tv(t, 18f, true)); return c
    }
    private fun btn(c: LinearLayout, t: String, f: () -> Unit) {
        c.addView(Button(this).apply {
            text = t; isAllCaps = false; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(0xFF1A5CFF.toInt()); cornerRadius = dp(14).toFloat() }
            setOnClickListener { f() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
    private fun slider(c: LinearLayout, label: String, min: Int, max: Int, v: Int, fmt: (Int) -> String, on: (Int) -> Unit) {
        val t = tv(label + ": " + fmt(v)); val s = SeekBar(this); s.max = max - min; s.progress = v - min
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { t.text = label + ": " + fmt(p + min); if (u) on(p + min) }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        c.addView(t); c.addView(s)
    }
    private fun et(h: String) = EditText(this).apply {
        hint = h; inputType = InputType.TYPE_CLASS_NUMBER; setTextColor(Color.WHITE); setHintTextColor(0xFF9DB0E6.toInt())
    }
    private fun watch(e: EditText, f: () -> Unit) {
        e.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { f() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }
    private fun freeMb(): Long { val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi); return mi.availMem / 1048576 }
    @Suppress("DEPRECATION")
    private fun maxHz(): Int = windowManager.defaultDisplay.supportedModes.maxOf { it.refreshRate }.toInt()

    // ---------- Shizuku ----------
    private fun refresh() {
        val alive = try { Shizuku.pingBinder() } catch (t: Throwable) { false }
        val ok = Sh.ready()
        stT.text = if (ok) "Shizuku: AKTIF dan diizinkan" else if (alive) "Shizuku berjalan, belum diberi izin" else "Shizuku belum berjalan"
        if (ok) thread {
            Regex("Physical size: (\\d+)x(\\d+)").find(Sh.run("wm size"))?.let { nW = it.groupValues[1].toInt(); nH = it.groupValues[2].toInt() }
            Regex("Physical density: (\\d+)").find(Sh.run("wm density"))?.let { nD = it.groupValues[1].toInt() }
            ui.post { upd() }
        }
    }

    private fun confirmDisplay() {
        val dlg = AlertDialog.Builder(this).setTitle("Pertahankan pengaturan layar?")
            .setMessage("Layar otomatis kembali normal dalam 20 detik jika tidak dipilih.").setCancelable(false)
            .setPositiveButton("Pertahankan") { _, _ -> thread { Sh.run("touch /data/local/tmp/dz_keep") } }
            .setNegativeButton("Kembalikan") { _, _ -> thread { Sh.run("wm size reset; wm density reset") } }.show()
        ui.postDelayed({ if (dlg.isShowing) dlg.dismiss() }, 21000)
    }

    // ---------- onCreate ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.setBackgroundColor(0xFF061236.toInt())
        xp = getSharedPreferences("xh", 0)
        frame = FrameLayout(this)
        val sv = ScrollView(this)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(40), dp(14), dp(110)) }
        sv.addView(root); frame.addView(sv)
        root.addView(ImageView(this).apply { setImageResource(R.drawable.logo); adjustViewBounds = true }, LinearLayout.LayoutParams(dp(240), -2))
        val title = tv("Home", 26f, true); root.addView(title)
        homeBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        profBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(homeBox); root.addView(labsBox); root.addView(profBox)
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply { setColor(0xF00E2160.toInt()); cornerRadius = dp(24).toFloat(); setStroke(dp(1), 0xFF1F3A8F.toInt()) }
        }
        val boxes = listOf(profBox, homeBox, labsBox); val names = listOf("Profile", "Home", "Game-Labs"); val icons = listOf("📊 ", "⚡ ", "🧪 ")
        val tb = names.indices.map { i -> TextView(this).apply { text = icons[i] + names[i]; textSize = 14f; setTypeface(null, Typeface.BOLD); setPadding(dp(14), dp(11), dp(14), dp(11)) } }
        fun sel(i: Int) {
            boxes.forEachIndexed { j, bx -> bx.visibility = if (j == i) View.VISIBLE else View.GONE }
            tb.forEachIndexed { j, t ->
                t.setTextColor(if (j == i) Color.WHITE else 0xFF9DB0E6.toInt())
                t.background = if (j == i) GradientDrawable().apply { setColor(0xFF1A5CFF.toInt()); cornerRadius = dp(18).toFloat() } else null
            }
            title.text = names[i]; sv.scrollTo(0, 0)
        }
        tb.forEachIndexed { i, t -> t.setOnClickListener { sel(i) }; nav.addView(t) }
        frame.addView(nav, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(18) })
        setContentView(frame); sel(1)
        Shizuku.addRequestPermissionResultListener(perm); Shizuku.addBinderReceivedListenerSticky(bind)

        cur = homeBox
        val hc = card("DARZYY BOOST")
        hc.addView(tv("Energi: ∞ (tak terbatas)", 20f, true))
        hc.addView(pill("🚀  Game Space", 0xFFFF4B52.toInt(), 0xFFE8262D.toInt()) { dive() }, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(10) })
        val libCard = card("Perpustakaan Game")
        libList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        libCard.addView(libList); btn(libCard, "Tambah Game +") { pickGame() }
        libCard.addView(tv("Ketuk game untuk membuka Game Space. Tahan lama untuk menghapus.", 12f))
        renderLib()

        cur = profBox
        val sc = card("Shizuku"); stT = tv("..."); sc.addView(stT)
        btn(sc, "Beri izin Shizuku") {
            try { if (!Shizuku.pingBinder()) toast("Buka aplikasi Shizuku dan mulai dulu") else Shizuku.requestPermission(100) }
            catch (t: Throwable) { toast("Shizuku belum terpasang atau belum berjalan") }
        }
        btn(sc, "Buka aplikasi Shizuku") {
            val i = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (i != null) startActivity(i) else toast("Shizuku belum terpasang")
        }

        val mc = card("Monitor"); monT = tv("..."); mc.addView(monT)

        cur = labsBox
        // Mode game satu tombol
        val bc = card("Mode Game")
        mc.addView(tv("RAM, CPU, refresh rate, suhu baterai.", 12f))
        bc.addView(tv("Animasi 0,5x, refresh rate tertinggi, Jangan Ganggu, tutup aplikasi latar. Bisa dikembalikan.", 12f))
        btn(bc, "Aktifkan Mode Game") { need { bgToast {
            val sp = getSharedPreferences("bk", 0)
            if (!sp.getBoolean("on", false)) { val e = sp.edit(); bk.forEach { e.putString(it, Sh.run("settings get $it")) }; e.putBoolean("on", true).apply() }
            val rr = maxHz()
            Sh.run("settings put global window_animation_scale 0.5;settings put global transition_animation_scale 0.5;" +
                "settings put global animator_duration_scale 0.5;settings put system min_refresh_rate $rr;" +
                "settings put system peak_refresh_rate $rr;cmd notification set_dnd priority;am kill-all")
            "Mode Game aktif"
        } } }
        btn(bc, "Matikan Mode Game (kembalikan)") { need { bgToast {
            val sp = getSharedPreferences("bk", 0)
            if (!sp.getBoolean("on", false)) return@bgToast "Mode Game belum aktif"
            bk.forEach { k ->
                val v = sp.getString(k, "null") ?: "null"; val ns = k.substringBefore(' '); val key = k.substringAfter(' ')
                if (k.endsWith("zen_mode")) { if (v == "null" || v == "0") Sh.run("cmd notification set_dnd off") }
                else if (v == "null") Sh.run("settings delete $ns $key") else Sh.run("settings put $ns $key $v")
            }
            sp.edit().putBoolean("on", false).apply(); "Pengaturan dikembalikan"
        } } }

        // Resolusi dan DPI
        val dc = card("Resolusi dan DPI (ketik sendiri)")
        val iw = et("Lebar px"); val ih = et("Tinggi px"); val id = et("DPI"); val pc = tv("")
        dc.addView(iw); dc.addView(ih); dc.addView(id); dc.addView(pc)
        upd = {
            val w = iw.text.toString().toIntOrNull() ?: 0; val h = ih.text.toString().toIntOrNull() ?: 0; val d = id.text.toString().toIntOrNull() ?: 0
            pc.text = "Resolusi ${w * 100 / nW}%   DPI ${d * 100 / nD}%\nAsli: ${nW}x$nH, $nD dpi (aman 40-100%)"
        }
        listOf(iw, ih, id).forEach { watch(it, upd) }
        btn(dc, "Isi nilai asli") { iw.setText("$nW"); ih.setText("$nH"); id.setText("$nD") }
        btn(dc, "Terapkan (kembali otomatis jika tidak dikonfirmasi)") { need {
            val w = iw.text.toString().toIntOrNull() ?: 0; val h = ih.text.toString().toIntOrNull() ?: 0; val d = id.text.toString().toIntOrNull() ?: 0
            val bad = w < nW * 40 / 100 || w > nW || h < nH * 40 / 100 || h > nH || d < nD * 40 / 100 || d > nD ||
                Math.abs(h.toDouble() / w - nH.toDouble() / nW) > 0.02
            if (bad) { toast("Nilai tidak aman: pakai 40-100% dan rasio layar sama."); return@need }
            thread {
                Sh.run("rm -f /data/local/tmp/dz_keep")
                Sh.bg("sleep 20; [ -f /data/local/tmp/dz_keep ] || { wm size reset; wm density reset; }")
                Sh.run("wm size ${w}x$h; wm density $d")
                ui.post { confirmDisplay() }
            }
        } }
        btn(dc, "Kembalikan layar ke asli") { need { bgToast { Sh.run("wm size reset; wm density reset"); "Layar kembali normal" } } }

        // Layar licin
        val rf = card("Layar licin")
        listOf("Auto" to 0, "60 Hz" to 60, "90 Hz" to 90, "120 Hz" to 120).forEach { (n, hz) ->
            btn(rf, "Refresh rate: $n") { need { bgToast {
                if (hz == 0) Sh.run("settings delete system min_refresh_rate;settings delete system peak_refresh_rate")
                else Sh.run("settings put system min_refresh_rate $hz;settings put system peak_refresh_rate $hz")
                "Refresh rate: $n"
            } } }
        }
        slider(rf, "Kecepatan animasi", 30, 100, 50, { "$it%" }) { animPct = it }
        btn(rf, "Terapkan animasi") { need { bgToast {
            val s = animPct / 100f
            Sh.run("settings put global window_animation_scale $s;settings put global transition_animation_scale $s;settings put global animator_duration_scale $s")
            "Animasi $animPct%"
        } } }
        btn(rf, "Animasi normal (100%)") { need { bgToast {
            Sh.run("settings put global window_animation_scale 1.0;settings put global transition_animation_scale 1.0;settings put global animator_duration_scale 1.0"); "Animasi normal"
        } } }
        btn(rf, "Sentuhan responsif (tekan lama 250 ms)") { need { bgToast { Sh.run("settings put secure long_press_timeout 250"); "Aktif" } } }
        btn(rf, "Sentuhan normal (400 ms)") { need { bgToast { Sh.run("settings put secure long_press_timeout 400"); "Normal" } } }

        // RAM
        val rc = card("Pembersih RAM")
        btn(rc, "Bersihkan RAM") { need { bgToast { val a = freeMb(); Sh.run("am kill-all"); Thread.sleep(1500); "RAM bebas: $a MB -> ${freeMb()} MB" } } }

        // Game
        val gcd = card("Game")
        apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }.sortedBy { it.second.lowercase() }
        val spn = Spinner(this); spn.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, apps.map { it.second }); gcd.addView(spn)
        fun pk() = apps.getOrNull(spn.selectedItemPosition)?.first
        btn(gcd, "Mode performa game (Android 12+)") { need { bgToast {
            val p = pk() ?: return@bgToast "Pilih game dulu"; Sh.run("cmd game mode performance $p").ifBlank { "Mode performa diterapkan" }
        } } }
        btn(gcd, "Optimasi aplikasi (bisa beberapa menit)") { need { bgToast {
            val p = pk() ?: return@bgToast "Pilih game dulu"; Sh.run("cmd package compile -m speed-profile -f $p")
        } } }
        btn(gcd, "Luncurkan game") { pk()?.let { p -> packageManager.getLaunchIntentForPackage(p)?.let { startActivity(it) } } }

        // Crosshair
        val xc = card("Crosshair")
        btn(xc, "1. Beri izin tampil di atas aplikasi lain") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn(xc, "2. Tampilkan crosshair") {
            if (!Settings.canDrawOverlays(this)) toast("Beri izin overlay dulu") else {
                if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
                startForegroundService(Intent(this, OverlayService::class.java))
            }
        }
        btn(xc, "Sembunyikan crosshair") { startService(Intent(this, OverlayService::class.java).setAction("stop")) }
        listOf("Titik", "Plus", "Lingkaran", "Bidik").forEachIndexed { i, n -> btn(xc, "Bentuk: $n") { xput("t", i) } }
        btn(xc, "Pilih gambar dari galeri") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 7)
        }
        slider(xc, "Ukuran", 20, 200, xp.getInt("sz", 60), { "$it" }) { xput("sz", it) }
        slider(xc, "Putar", 0, 360, xp.getInt("rot", 0), { "$it derajat" }) { xput("rot", it) }
        slider(xc, "Geser kiri/kanan", -600, 600, xp.getInt("ox", 0), { "$it" }) { xput("ox", it) }
        slider(xc, "Geser atas/bawah", -1200, 1200, xp.getInt("oy", 0), { "$it" }) { xput("oy", it) }
        btn(xc, "Kembali ke tengah") { xput("ox", 0); xput("oy", 0); toast("Posisi tengah") }
        listOf("Hijau" to 0xFF39FF6A.toInt(), "Merah" to 0xFFFF3B3B.toInt(), "Kuning" to 0xFFFFD23F.toInt(),
            "Cyan" to 0xFF63D8FF.toInt(), "Putih" to Color.WHITE).forEach { (n, c) -> btn(xc, "Warna: $n") { xput("col", c) } }

        // Gyro
        val gyc = card("Gyro (derajat/detik)"); gyT = tv("-", 18f); gyc.addView(gyT)
        btn(gyc, "Kalibrasi titik nol") { go = gc.copyOf(); toast("Dikalibrasi") }
        gyc.addView(tv("Aplikasi hanya membaca dan menampilkan sensor. Android tidak mengizinkan menyuntik gyro ke game lain.", 12f))

        cur = profBox
        card("Keamanan").addView(tv("Tidak ada fitur yang menghapus data atau mereset HP. Perubahan layar otomatis kembali dalam 20 detik jika tidak dikonfirmasi.", 13f))
        refresh()
    }

    override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        super.onActivityResult(r, c, d)
        if (r == 7 && c == RESULT_OK) d?.data?.let { u ->
            try {
                val bm = contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it) }
                val sc = Bitmap.createScaledBitmap(bm, 256, 256, true)
                java.io.FileOutputStream(filesDir.path + "/xh.png").use { sc.compress(Bitmap.CompressFormat.PNG, 100, it) }
                xput("t", 4)
            } catch (t: Throwable) { toast("Gagal membaca gambar") }
        }
    }

    // ---------- perpustakaan game, animasi jatuh, Game Space ----------
    private fun lib(): List<String> = getSharedPreferences("lib", 0).getString("p", "")!!.split(",").filter { it.isNotBlank() }
    private fun saveLib(l: List<String>) { getSharedPreferences("lib", 0).edit().putString("p", l.joinToString(",")).apply() }
    private fun label(p: String) = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(p, 0)).toString() } catch (t: Throwable) { p }
    private fun pill(t: String, c1: Int, c2: Int, f: () -> Unit) = Button(this).apply {
        text = t; textSize = 18f; setTypeface(null, Typeface.BOLD_ITALIC); setTextColor(Color.WHITE); isAllCaps = false; stateListAnimator = null
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(c1, c2)).apply { cornerRadius = dp(40).toFloat(); setStroke(dp(3), Color.WHITE) }
        setOnClickListener { f() }
    }

    private fun pickGame() {
        if (lib().size >= 10) { toast("Maksimal 10 game"); return }
        AlertDialog.Builder(this).setTitle("Pilih game").setItems(apps.map { it.second }.toTypedArray()) { _, i ->
            val p = apps[i].first; if (p !in lib()) { saveLib(lib() + p); renderLib() }
        }.show()
    }

    private fun renderLib() {
        libList.removeAllViews(); val l = lib()
        if (l.isEmpty()) libList.addView(tv("Belum ada game. Ketuk Tambah Game +.", 13f))
        l.forEach { p ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, dp(6)) }
            val ic = ImageView(this); try { ic.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {}
            r.addView(ic, LinearLayout.LayoutParams(dp(44), dp(44)))
            r.addView(tv(label(p), 16f).apply { setPadding(dp(12), 0, 0, 0) })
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
            val len = dp(60 + (Math.random() * 120).toInt())
            val w = View(this).apply { setBackgroundColor(0xAAFFFFFF.toInt()); x = (Math.random() * W).toFloat() }
            ov.addView(w, FrameLayout.LayoutParams(dp(2), len))
            an.add(ObjectAnimator.ofFloat(w, "translationY", H, -len.toFloat()).apply { duration = (500 + Math.random() * 600).toLong(); repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); start() })
        }
        repeat(5) {
            val c = View(this).apply { background = GradientDrawable().apply { setColor(0xDDFFFFFF.toInt()); cornerRadius = dp(30).toFloat() }; x = (Math.random() * W * 0.8).toFloat() }
            ov.addView(c, FrameLayout.LayoutParams(dp(140), dp(54)))
            an.add(ObjectAnimator.ofFloat(c, "translationY", H, -dp(60).toFloat()).apply { duration = (1400 + Math.random() * 1400).toLong(); repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); start() })
        }
        val hero = ImageView(this).apply { setImageResource(R.drawable.hero); translationY = -H; scaleX = .7f; scaleY = .7f }
        ov.addView(hero, FrameLayout.LayoutParams(dp(300), dp(313), Gravity.CENTER))
        val wob = ObjectAnimator.ofFloat(hero, "rotation", -9f, 9f).apply { duration = 320; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start() }
        hero.animate().translationY(0f).scaleX(1f).scaleY(1f).setDuration(1900).setInterpolator(BounceInterpolator()).start()
        val txt = tv("GAME SPACE", 34f, true).apply { gravity = Gravity.CENTER; alpha = 0f; setShadowLayer(8f, 0f, 6f, 0xFF0B2A8A.toInt()) }
        ov.addView(txt, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(90) })
        ui.postDelayed({ wob.cancel(); hero.animate().rotation(0f).setDuration(200).start(); txt.animate().alpha(1f).setDuration(400).start() }, 1900)
        ui.postDelayed({ an.forEach { it.cancel() }; frame.removeView(ov); openGS() }, 3200)
    }

    private fun openGS() {
        val ov = FrameLayout(this).apply { setBackgroundColor(0xFF061236.toInt()); isClickable = true }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(40), dp(16), dp(120)) }
        val sv = ScrollView(this); sv.addView(col); ov.addView(sv)
        col.addView(tv("Game Space", 26f, true))
        col.addView(tv("Pilih game, lalu luncurkan. Tombol ⚡ melayang muncul di dalam game.", 13f))
        val l = lib(); var selP: String? = l.firstOrNull(); val rows = mutableMapOf<String, LinearLayout>()
        fun paint() { rows.forEach { (p, r) -> r.background = GradientDrawable().apply { setColor(if (p == selP) 0xFF1A5CFF.toInt() else 0xFF0E2160.toInt()); cornerRadius = dp(16).toFloat() } } }
        if (l.isEmpty()) col.addView(tv("Belum ada game. Tutup, lalu ketuk Tambah Game + di Home.", 14f))
        l.forEach { p ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)) }
            val ic = ImageView(this); try { ic.setImageDrawable(packageManager.getApplicationIcon(p)) } catch (t: Throwable) {}
            r.addView(ic, LinearLayout.LayoutParams(dp(48), dp(48)))
            r.addView(tv(label(p), 17f, true).apply { setPadding(dp(12), 0, 0, 0) })
            r.setOnClickListener { selP = p; paint() }
            rows[p] = r; col.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        paint()
        ov.addView(pill("LUNCURKAN", 0xFFFF4B52.toInt(), 0xFFE8262D.toInt()) { launchGame(selP, ov) },
            FrameLayout.LayoutParams(-1, dp(60), Gravity.BOTTOM).apply { setMargins(dp(16), 0, dp(16), dp(24)) })
        ov.addView(btnX("✕ Tutup") { frame.removeView(ov) }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = dp(36); rightMargin = dp(14) })
        frame.addView(ov, FrameLayout.LayoutParams(-1, -1))
    }

    private fun btnX(t: String, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(0xFF1A5CFF.toInt()); cornerRadius = dp(14).toFloat() }; setOnClickListener { f() }
    }

    private fun launchGame(p: String?, ov: View) {
        if (p == null) { toast("Pilih game dulu"); return }
        if (!Settings.canDrawOverlays(this)) {
            toast("Beri izin tampil di atas aplikasi lain dulu")
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return
        }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        getSharedPreferences("lib", 0).edit().putString("cur", p).apply()
        startForegroundService(Intent(this, FloatService::class.java))
        if (Sh.ready()) thread { Sh.run("cmd game mode performance $p") }
        packageManager.getLaunchIntentForPackage(p)?.let { startActivity(it) }
        frame.removeView(ov)
    }

    // ---------- monitor + sensor ----------
    private val mon = object : Runnable {
        @Suppress("DEPRECATION")
        override fun run() {
            val mi = ActivityManager.MemoryInfo(); (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            val ramP = 100 - (mi.availMem * 100 / mi.totalMem)
            val bt = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)?.div(10.0)
            val hz = windowManager.defaultDisplay.refreshRate.toInt()
            thread {
                var cpu = "-"
                if (Sh.ready()) {
                    val l = Sh.run("head -1 /proc/stat").split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                    if (l.size >= 5) {
                        val idle = l[3] + l[4]; val tot = l.sum()
                        lastCpu?.let { p -> val dt = tot - p[0]; val di = idle - p[1]; if (dt > 0) cpu = "${(dt - di) * 100 / dt}%" }
                        lastCpu = longArrayOf(tot, idle)
                    }
                }
                ui.post { monT.text = "RAM $ramP%   CPU $cpu\nRefresh $hz Hz   Baterai $bt C" }
            }
            ui.postDelayed(this, 2000)
        }
    }

    override fun onResume() {
        super.onResume(); ui.post(mon)
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }
    override fun onPause() {
        super.onPause(); ui.removeCallbacks(mon); (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(this)
    }
    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(perm); Shizuku.removeBinderReceivedListener(bind); super.onDestroy()
    }
    override fun onSensorChanged(e: SensorEvent) {
        for (i in 0..2) gc[i] = Math.toDegrees(e.values[i].toDouble()).toFloat()
        gyT.text = "X %.1f   Y %.1f   Z %.1f".format(gc[0] - go[0], gc[1] - go[1], gc[2] - go[2])
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
