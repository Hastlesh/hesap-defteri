package com.celikgames.hesapdefteri

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.lang.ref.WeakReference
import java.util.Calendar

/** Uygulama bağlamı ve açık ekran: MainActivity açılırken atanır. */
@SuppressLint("StaticFieldLeak")
object AndroidBaglam {
    lateinit var ctx: Context
    var etkinlik = WeakReference<Activity>(null)
}

actual object Depo {
    private val sp get() = AndroidBaglam.ctx.getSharedPreferences("hesapdefteri", Context.MODE_PRIVATE)
    actual fun oku(anahtar: String): String? = sp.getString(anahtar, null)
    actual fun yaz(anahtar: String, deger: String?) { sp.edit().apply { if (deger == null) remove(anahtar) else putString(anahtar, deger) }.apply() }
}

actual fun simdiMs(): Long = System.currentTimeMillis()

actual fun yerelTarih(ms: Long): IntArray {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val hg = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1   // Pazar=1 → 7, Pazartesi=2 → 1
    return intArrayOf(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), hg)
}

actual fun titret(dogru: Boolean) {
    runCatching {
        val v = if (Build.VERSION.SDK_INT >= 31) (AndroidBaglam.ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") (AndroidBaglam.ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
        v.vibrate(if (dogru) VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE) else VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), -1))
    }
}

actual fun magazaSayfasiAc() {
    val a = AndroidBaglam.etkinlik.get() ?: return
    val paket = a.packageName.removeSuffix(".deneme")
    try { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$paket"))) }
    catch (_: ActivityNotFoundException) { runCatching { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$paket"))) } }
}

actual fun paylas(metin: String) {
    val a = AndroidBaglam.etkinlik.get() ?: return
    runCatching { a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, metin), "Paylaş")) }
}
