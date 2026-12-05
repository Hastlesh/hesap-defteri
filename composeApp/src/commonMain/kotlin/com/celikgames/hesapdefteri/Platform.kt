package com.celikgames.hesapdefteri

import androidx.compose.runtime.Composable

/** Küçük anahtar-değer deposu (yalnız bu telefonda). Android: SharedPreferences · iOS: NSUserDefaults */
expect object Depo {
    fun oku(anahtar: String): String?
    fun yaz(anahtar: String, deger: String?)
}

expect fun simdiMs(): Long

/** Yerel saatle [yıl, ay, gün, saat, dakika, haftanın günü (1=Pzt..7=Paz)] */
expect fun yerelTarih(ms: Long): IntArray

/** Kısa titreşim: doğru cevapta hafif, yanlışta uyarı */
expect fun titret(dogru: Boolean)

/** Alt şerit reklam (yalnız ana ekranlarda; test ve kartlarda hiç yok) */
@Composable
expect fun ReklamSeridi()

/** Tam ekran reklam: yalnız deneme bitince, en fazla 10 dakikada bir. Gösterildiyse true. */
expect object GecisReklami {
    fun goster(): Boolean
}

/** Mağazada puan verme penceresi (kullanıcı isterse) */
expect fun magazaSayfasiAc()

/** Uygulamayı arkadaşla paylaş */
expect fun paylas(metin: String)
