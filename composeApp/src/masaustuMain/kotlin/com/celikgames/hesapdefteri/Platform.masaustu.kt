package com.celikgames.hesapdefteri

import androidx.compose.runtime.Composable
import java.util.Calendar

/** Masaüstü (yalnız test/ekran görüntüsü): bellekte depo, reklam yok */
actual object Depo {
    val harita = mutableMapOf<String, String>()
    actual fun oku(anahtar: String): String? = harita[anahtar]
    actual fun yaz(anahtar: String, deger: String?) { if (deger == null) harita.remove(anahtar) else harita[anahtar] = deger }
}

actual fun simdiMs(): Long = System.currentTimeMillis()

actual fun yerelTarih(ms: Long): IntArray {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val hg = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1
    return intArrayOf(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), hg)
}

actual fun titret(dogru: Boolean) {}

@Composable
actual fun ReklamSeridi() {}

actual object GecisReklami { actual fun goster(): Boolean = false }

actual fun magazaSayfasiAc() {}

actual fun paylas(metin: String) {}
