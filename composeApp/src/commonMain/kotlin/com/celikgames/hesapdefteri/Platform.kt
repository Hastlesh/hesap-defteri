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

/** Yerel bildirimler (sunucu yok): Android AlarmManager · iPhone UNUserNotificationCenter */
expect object Bildirim {
    /** İzin iste (Android 13+ / iPhone); sonuç ana iş parçacığında */
    fun izinIste(sonuc: (Boolean) -> Unit)
    /** Eskileri silip bu listeyi kurar (en fazla 60) */
    fun kur(liste: List<Planli>)
}

/** Mağazada puan verme penceresi (kullanıcı isterse) */
expect fun magazaSayfasiAc()

/** Uygulamayı arkadaşla paylaş */
expect fun paylas(metin: String)

/**
 * Telefona özgü dosya işleri. Dosya adları uygulama klasörüne göre ("fisler/a.jpg", "pdf/ekstre.pdf").
 * Sonuç geri çağrıları ana iş parçacığında gelir.
 */
expect object Cihaz {
    /** Android: dosya doğrudan kişinin WhatsApp sohbetine gider · iPhone: Apple izin vermez, kişi WhatsApp'ta seçilir */
    val dogrudanKisiye: Boolean
    /** Kamera (true) ya da galeri: fotoğraf küçültülüp "fisler/" içine JPEG kaydedilir; vazgeçilirse null */
    fun fotoAl(kamera: Boolean, sonuc: (String?) -> Unit)
    fun kameraVar(): Boolean
    fun dosyaOku(ad: String): ByteArray?
    fun dosyaSil(ad: String)
    /** klasördeki dosya adları ("fisler/…") */
    fun dosyalar(klasor: String): List<String>
    /** PDF çizip "pdf/<ad>" olarak kaydeder */
    fun pdfYaz(belge: PdfBelge, ad: String): Boolean
    /** Baytları dosyaya yazar ("pdf/islemler.csv"; klasör yoksa açılır). Paylaşılacak dosyalar "pdf/" içinde olmalı. */
    fun dosyaYaz(ad: String, veri: ByteArray): Boolean
    /**
     * Dosyayı gönderir. paket: WhatsApp uygulaması (whatsappUygulamalari'ndan) ya da null = paylaşım menüsü.
     * Android'de telefon verilirse doğrudan o kişinin sohbeti açılır; iPhone'da kişi WhatsApp'ta seçilir.
     */
    fun dosyaGonder(ad: String, mime: String, paket: String?, telefon: String?)
    /** Kurulu WhatsApp'lar: (görünen ad, paket) */
    fun whatsappUygulamalari(): List<Pair<String, String>>
    /** WhatsApp'ta o numaraya yazılı mesaj (sohbet doğrudan açılır) */
    fun whatsappMesaj(telefon: String, metin: String, paket: String?)
    /** Rehberden kişi seç: (ad, telefon) ya da null */
    fun rehberdenSec(sonuc: (Pair<String, String>?) -> Unit)
}
