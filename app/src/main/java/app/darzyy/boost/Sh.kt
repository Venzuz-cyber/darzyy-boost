package app.darzyy.boost

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Menjalankan perintah shell lewat Shizuku (hak akses shell/ADB). */
object Sh {
    fun ready(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (t: Throwable) { false }

    private val np by lazy {
        Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            .apply { isAccessible = true }
    }

    fun run(cmd: String): String = try {
        val p = np.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        val o = p.inputStream.bufferedReader().readText()
        val e = p.errorStream.bufferedReader().readText()
        p.waitFor()
        (o + e).trim()
    } catch (t: Throwable) { "ERR: " + t.message }

    /** Jalan di latar belakang, tetap hidup walau aplikasi ditutup. */
    fun bg(cmd: String) = run("nohup sh -c '$cmd' >/dev/null 2>&1 &")
}
