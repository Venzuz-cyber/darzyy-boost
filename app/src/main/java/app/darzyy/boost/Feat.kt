package app.darzyy.boost

import android.content.Context

/** Semua fitur sistem (lewat Shizuku). Panggil dari thread latar belakang. */
object Feat {
    private var lastCpu: LongArray? = null
    private val bk = listOf("global window_animation_scale", "global transition_animation_scale", "global animator_duration_scale",
        "system min_refresh_rate", "system peak_refresh_rate", "global zen_mode")

    fun hz(h: Int): String {
        if (h == 0) Sh.run("settings delete system min_refresh_rate;settings delete system peak_refresh_rate")
        else Sh.run("settings put system min_refresh_rate $h;settings put system peak_refresh_rate $h")
        return if (h == 0) "Refresh rate: Auto" else "Refresh rate: $h Hz"
    }
    fun dnd(on: Boolean): String { Sh.run("cmd notification set_dnd " + if (on) "priority" else "off"); return "Jangan ganggu " + if (on) "aktif" else "mati" }
    fun rot(on: Boolean): String { Sh.run("settings put system accelerometer_rotation " + if (on) 0 else 1); return "Rotasi " + if (on) "dikunci" else "bebas" }
    fun bri(on: Boolean): String { Sh.run("settings put system screen_brightness_mode " + if (on) 0 else 1); return "Kecerahan " + if (on) "dikunci (manual)" else "otomatis" }
    fun touches(on: Boolean): String { Sh.run("settings put system show_touches " + if (on) 1 else 0); return "Tampilkan ketukan " + if (on) "aktif" else "mati" }
    fun tac(on: Boolean): String { Sh.run("settings put secure long_press_timeout " + if (on) 250 else 400); return "Akselerasi sentuhan " + if (on) "aktif" else "normal" }
    fun shot(): String {
        val f = "/sdcard/Pictures/JESTER-KIT/ss_" + System.currentTimeMillis() / 1000 + ".png"
        val o = Sh.run("mkdir -p /sdcard/Pictures/JESTER-KIT; screencap -p $f && echo OK")
        return if (o.contains("OK")) "Tersimpan di Pictures/JESTER-KIT" else "Gagal: $o"
    }
    fun clean(): String { Sh.run("am kill-all"); return "RAM dibersihkan" }
    fun boost(c: Context): String {
        val p = c.getSharedPreferences("lib", 0).getString("cur", "") ?: ""
        Sh.run("am kill-all" + if (p.isNotEmpty()) ";cmd game mode performance $p" else "")
        return "Boost selesai"
    }
    fun dns(k: String): String {
        val h = mapOf("cf" to "1dot1dot1dot1.cloudflare-dns.com", "g" to "dns.google", "ag" to "dns.adguard-dns.com")[k]
        when {
            h != null -> Sh.run("settings put global private_dns_mode hostname;settings put global private_dns_specifier $h")
            k == "auto" -> Sh.run("settings put global private_dns_mode opportunistic")
            else -> Sh.run("settings put global private_dns_mode off")
        }
        return "DNS: " + (h ?: if (k == "auto") "otomatis" else "mati")
    }
    fun pingMs(): String {
        val m = Regex("= [\\d.]+/([\\d.]+)/").find(Sh.run("ping -c 2 -W 2 8.8.8.8")) ?: return "-"
        return m.groupValues[1].toDouble().toInt().toString() + " ms"
    }
    fun freq(): String {
        val s = Sh.run("cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq 2>/dev/null | sort -n | tail -1").trim().toLongOrNull() ?: return "-"
        return "%.2f GHz".format(s / 1e6)
    }
    fun cpuPct(): Int {
        val l = Sh.run("head -1 /proc/stat").split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (l.size < 5) return 0
        val idle = l[3] + l[4]; val tot = l.sum(); var r = 0
        lastCpu?.let { p -> val dt = tot - p[0]; val di = idle - p[1]; if (dt > 0) r = ((dt - di) * 100 / dt).toInt() }
        lastCpu = longArrayOf(tot, idle); return r
    }
    fun gameOn(c: Context, rr: Int): String {
        val sp = c.getSharedPreferences("bk", 0)
        if (!sp.getBoolean("on", false)) { val e = sp.edit(); bk.forEach { e.putString(it, Sh.run("settings get $it")) }; e.putBoolean("on", true).apply() }
        Sh.run("settings put global window_animation_scale 0.5;settings put global transition_animation_scale 0.5;settings put global animator_duration_scale 0.5;" +
            "settings put system min_refresh_rate $rr;settings put system peak_refresh_rate $rr;cmd notification set_dnd priority;am kill-all")
        return "Mode Game aktif"
    }
    fun gameOff(c: Context): String {
        val sp = c.getSharedPreferences("bk", 0)
        if (!sp.getBoolean("on", false)) return "Mode Game belum aktif"
        bk.forEach { k ->
            val v = sp.getString(k, "null") ?: "null"; val ns = k.substringBefore(' '); val key = k.substringAfter(' ')
            if (k.endsWith("zen_mode")) { if (v == "null" || v == "0") Sh.run("cmd notification set_dnd off") }
            else if (v == "null") Sh.run("settings delete $ns $key") else Sh.run("settings put $ns $key $v")
        }
        sp.edit().putBoolean("on", false).apply(); return "Pengaturan dikembalikan"
    }
    /** Ubah layar; otomatis kembali normal dalam 20 detik jika tidak dikonfirmasi. */
    fun applyDisplay(w: Int, h: Int, d: Int) {
        Sh.run("rm -f /data/local/tmp/dz_keep")
        Sh.bg("sleep 20; [ -f /data/local/tmp/dz_keep ] || { wm size reset; wm density reset; }")
        Sh.run("wm size ${w}x$h; wm density $d")
    }
    fun keep() { Sh.run("touch /data/local/tmp/dz_keep") }
    fun resetDisplay() { Sh.run("wm size reset; wm density reset") }
}
