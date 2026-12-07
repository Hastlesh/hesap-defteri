package com.celikgames.hesapdefteri

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.UIKit.UIViewController
import platform.posix.memcpy
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UIView

/**
 * iPhone'a özgü kütüphaneler (Google Mobile Ads, StoreKit) Swift tarafında.
 * Swift (iosApp/Sources/Kopru.swift) bu arayüzü uygular ve açılışta IosAyar.kopru'ya verir.
 */
interface IosKopru {
    fun seritGorunum(): UIView
    fun gecisGoster(): Boolean
    fun puanIste()
    /** Kamera ya da galeriden fotoğraf; küçültülmüş JPEG "hedef" yoluna yazılır. sonuc: yazılan yol ya da null */
    fun fotoAl(kamera: Boolean, hedef: String, sonuc: (String?) -> Unit)
    fun kameraVar(): Boolean
    /** PdfBelge JSON'unu çizip "hedef" yoluna yazar; resim adları "kok" klasörüne göre */
    fun pdfCiz(json: String, hedef: String, kok: String): Boolean
    /** Rehberden telefon seçimi: (ad, telefon) — vazgeçilirse (null, null) */
    fun rehberdenSec(sonuc: (String?, String?) -> Unit)
}

object IosAyar { var kopru: IosKopru? = null }

actual object Depo {
    private val d get() = NSUserDefaults.standardUserDefaults
    actual fun oku(anahtar: String): String? = d.stringForKey("hesapdefteri.$anahtar")
    actual fun yaz(anahtar: String, deger: String?) { if (deger == null) d.removeObjectForKey("hesapdefteri.$anahtar") else d.setObject(deger, "hesapdefteri.$anahtar") }
}

actual fun simdiMs(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun yerelTarih(ms: Long): IntArray {
    val t = NSCalendar.currentCalendar.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or NSCalendarUnitHour or NSCalendarUnitMinute or NSCalendarUnitWeekday,
        NSDate.dateWithTimeIntervalSince1970(ms / 1000.0),
    )
    val hg = ((t.weekday.toInt() + 5) % 7) + 1   // Pazar=1 → 7, Pazartesi=2 → 1
    return intArrayOf(t.year.toInt(), t.month.toInt(), t.day.toInt(), t.hour.toInt(), t.minute.toInt(), hg)
}

actual fun titret(dogru: Boolean) {
    if (dogru) UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
    else UINotificationFeedbackGenerator().notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
}

/** Gösterim modu (yalnız simülatör testi, CI): reklam alanı hiç yer kaplamaz */
internal fun gosterimModu(): Boolean = NSProcessInfo.processInfo.environment["HESAP_GOSTERIM"] == "1"

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ReklamSeridi() {
    val k = IosAyar.kopru ?: return
    if (gosterimModu()) return
    UIKitView(factory = { k.seritGorunum() }, modifier = Modifier.fillMaxWidth().height(50.dp))
}

actual object GecisReklami {
    private var son = 0L
    /** Deneme bitince: en fazla 10 dakikada bir */
    actual fun goster(): Boolean {
        if (simdiMs() - son < 10 * 60 * 1000L) return false
        val ok = IosAyar.kopru?.gecisGoster() ?: false
        if (ok) son = simdiMs()
        return ok
    }
}

actual fun magazaSayfasiAc() { IosAyar.kopru?.puanIste() }


private fun ustDenetleyici(): UIViewController? {
    var ust = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    while (ust.presentedViewController != null) ust = ust.presentedViewController!!
    return ust
}

actual fun paylas(metin: String) {
    ustDenetleyici()?.presentViewController(UIActivityViewController(listOf(metin), null), true, null)
}

@OptIn(ExperimentalForeignApi::class)
actual object Cihaz {
    /** Apple, dosyanın doğrudan bir WhatsApp kişisine gönderilmesine izin vermez: paylaşım menüsünden kişi seçilir */
    actual val dogrudanKisiye: Boolean = false

    private val fm get() = NSFileManager.defaultManager
    private fun kok(): String = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
    private fun yol(ad: String) = kok() + "/" + ad
    private fun klasorAc(ad: String) { fm.createDirectoryAtPath(yol(ad), true, null, null) }

    actual fun fotoAl(kamera: Boolean, sonuc: (String?) -> Unit) {
        val k = IosAyar.kopru ?: return sonuc(null)
        klasorAc("fisler")
        val ad = "fisler/f${simdiMs()}.jpg"
        k.fotoAl(kamera, yol(ad)) { r -> sonuc(if (r != null) ad else null) }
    }

    actual fun kameraVar(): Boolean = IosAyar.kopru?.kameraVar() ?: false

    actual fun dosyaOku(ad: String): ByteArray? {
        val d = NSData.dataWithContentsOfFile(yol(ad)) ?: return null
        val n = d.length.toInt()
        if (n == 0) return ByteArray(0)
        return ByteArray(n).apply { usePinned { memcpy(it.addressOf(0), d.bytes, d.length) } }
    }

    actual fun dosyaSil(ad: String) { fm.removeItemAtPath(yol(ad), null) }

    actual fun dosyaYaz(ad: String, veri: ByteArray): Boolean {
        if (ad.contains('/')) klasorAc(ad.substringBeforeLast('/'))
        val data = if (veri.isEmpty()) NSData() else veri.usePinned { NSData.create(bytes = it.addressOf(0), length = veri.size.toULong()) }
        return data.writeToFile(yol(ad), true)
    }

    actual fun dosyalar(klasor: String): List<String> =
        (fm.contentsOfDirectoryAtPath(yol(klasor), null) ?: emptyList<Any?>()).mapNotNull { (it as? String)?.let { a -> "$klasor/$a" } }

    actual fun pdfYaz(belge: PdfBelge, ad: String): Boolean {
        val k = IosAyar.kopru ?: return false
        fm.removeItemAtPath(yol("pdf"), null)
        klasorAc("pdf")
        return k.pdfCiz(JSON.encodeToString(PdfBelge.serializer(), belge), yol("pdf/$ad"), kok())
    }

    actual fun dosyaGonder(ad: String, mime: String, paket: String?, telefon: String?) {
        val url = NSURL.fileURLWithPath(yol(ad))
        ustDenetleyici()?.presentViewController(UIActivityViewController(listOf(url), null), true, null)
    }

    actual fun whatsappUygulamalari(): List<Pair<String, String>> {
        if (gosterimModu()) return listOf("WhatsApp" to "whatsapp")  // simülatörde WhatsApp yok; mağaza görüntüsü için
        val u = NSURL.URLWithString("whatsapp://") ?: return emptyList()
        return if (UIApplication.sharedApplication.canOpenURL(u)) listOf("WhatsApp" to "whatsapp") else emptyList()
    }

    actual fun whatsappMesaj(telefon: String, metin: String, paket: String?) {
        val u = NSURL.URLWithString("https://wa.me/$telefon?text=${urlKodla(metin)}") ?: return
        UIApplication.sharedApplication.openURL(u, emptyMap<Any?, Any>(), null)
    }

    actual fun rehberdenSec(sonuc: (Pair<String, String>?) -> Unit) {
        val k = IosAyar.kopru ?: return sonuc(null)
        k.rehberdenSec { a, t -> sonuc(if (t.isNullOrBlank()) null else (a ?: "") to t) }
    }
}
