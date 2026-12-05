package com.celikgames.hesapdefteri

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val JSON = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true; coerceInputValues = true }

/** Kullanım tipi: Ev bütçesi (masraf takibi) ya da İş yönetimi (satış, cari, stok) */
enum class Mod { EV, IS }

/**
 * İşlem türleri.
 * GELIR/GIDER: hesaba para girer/çıkar (kategori ile).
 * TRANSFER: bir hesaptan diğerine.
 * VERDIM: kişiye mal ya da para verdim → kişi bana borçlanır (alacağım artar). Hesap seçiliyse para kasadan çıkar (borç verme / tedarikçiye ödeme).
 * ALDIM: kişiden mal ya da para aldım → alacağım azalır / borcum artar. Hesap seçiliyse para kasaya girer (tahsilat).
 */
enum class Tur { GIDER, GELIR, TRANSFER, VERDIM, ALDIM }

enum class HesapTuru(val ad: String, val emoji: String) { NAKIT("Nakit", "💵"), BANKA("Banka", "🏦"), KART("Kredi kartı", "💳") }

enum class KisiTuru(val ad: String) { MUSTERI("Müşteri"), TEDARIKCI("Tedarikçi"), DIGER("Kişi"), CALISAN("Çalışan") }

/**
 * Çalışan hareketleri (kişi hesabının içinde, VERDIM/ALDIM üzerine etiket):
 * MAAS/PRIM = ALDIM, hesapsız → çalışana borçlanırım (gider sayılır).
 * AVANS/ODEME = VERDIM, hesaptan → kasadan çıkar, borcum azalır.
 */
enum class Personel(val ad: String, val emoji: String) {
    AVANS("Avans", "💸"), MAAS("Maaş", "🗓️"), PRIM("Prim / ek ödeme", "🎁"), ODEME("Maaş ödemesi", "✅")
}

@Serializable
data class Hesap(val id: Int, val ad: String, val tur: HesapTuru = HesapTuru.NAKIT, val baslangic: Long = 0, val arsiv: Boolean = false)

@Serializable
data class Kategori(val id: Int, val ad: String, val emoji: String, val gelir: Boolean, val renk: Int = 0)

@Serializable
data class Kisi(
    val id: Int, val ad: String, val tel: String = "", val not: String = "", val tur: KisiTuru = KisiTuru.DIGER,
    /** yalnız çalışan: aylık maaş (kuruş) */
    val maas: Long = 0,
) {
    val calisan: Boolean get() = tur == KisiTuru.CALISAN
}

@Serializable
data class Urun(
    val id: Int, val ad: String, val birim: String = "adet",
    val alis: Long = 0, val satis: Long = 0,
    /** ilk stok (×1000: 1,5 kg = 1500) */
    val baslangic: Long = 0,
    /** bu miktarın altına düşünce uyarı (×1000) */
    val kritik: Long = 0,
)

/** Satış/alış satırı: miktar ×1000, birim fiyat kuruş */
@Serializable
data class Kalem(val urunId: Int, val miktar: Long, val fiyat: Long) {
    val tutar: Long get() = miktar * fiyat / 1000
}

@Serializable
data class Islem(
    val id: Int,
    val tur: Tur,
    /** kuruş, her zaman pozitif */
    val tutar: Long,
    /** gün numarası (1970-01-01 = 0) */
    val gun: Int,
    /** gün içindeki sıra için dakika */
    val dakika: Int = 0,
    val hesapId: Int? = null,
    val hedefHesapId: Int? = null,
    val kategoriId: Int? = null,
    val kisiId: Int? = null,
    val not: String = "",
    /** true = henüz ödenmedi (yaklaşan ödeme / vade); bakiyeye işlemez */
    val planli: Boolean = false,
    val kalemler: List<Kalem> = emptyList(),
    /** fiş / fatura fotoğrafları: uygulama klasöründeki dosya adları ("fisler/….jpg") */
    val fotolar: List<String> = emptyList(),
    /** çalışan hareketi etiketi (avans, maaş…) */
    val personel: Personel? = null,
)

@Serializable
data class Ayarlar(
    val karsilamaGoruldu: Boolean = false,
    val mod: Mod = Mod.EV,
    val ad: String = "",
    val para: String = "₺",
    val tema: String = "",
)

@Serializable
data class Veri(
    val ayar: Ayarlar = Ayarlar(),
    val hesaplar: List<Hesap> = emptyList(),
    val kategoriler: List<Kategori> = emptyList(),
    val kisiler: List<Kisi> = emptyList(),
    val urunler: List<Urun> = emptyList(),
    val islemler: List<Islem> = emptyList(),
    val sonId: Int = 0,
)

/* ------------------------------------------------------------ hazır kategoriler */

fun varsayilanKategoriler(mod: Mod): List<Kategori> {
    val gider = if (mod == Mod.EV) listOf(
        "Market" to "🛒", "Fatura" to "💡", "Kira" to "🏠", "Ulaşım" to "🚌", "Yemek" to "🍽️", "Sağlık" to "💊",
        "Eğitim" to "📚", "Giyim" to "👕", "Eğlence" to "🎬", "Çocuk" to "🧸", "Telefon/İnternet" to "📱", "Diğer" to "📦",
    ) else listOf(
        "Mal alımı" to "📦", "Kira" to "🏢", "Maaş" to "👷", "Fatura" to "💡", "Vergi/SGK" to "🧾", "Ulaşım/Yakıt" to "⛽",
        "Kargo" to "🚚", "Reklam" to "📣", "Bakım/Onarım" to "🔧", "Banka/Komisyon" to "🏦", "Diğer" to "📌",
    )
    val gelir = if (mod == Mod.EV) listOf(
        "Maaş" to "💼", "Ek gelir" to "💰", "Kira geliri" to "🏘️", "Hediye" to "🎁", "Diğer" to "➕",
    ) else listOf(
        "Satış" to "🛍️", "Hizmet" to "🛠️", "Online satış" to "🌐", "Diğer" to "➕",
    )
    var id = 0
    return gider.map { (a, e) -> Kategori(++id, a, e, false, id % 8) } + gelir.map { (a, e) -> Kategori(++id, a, e, true, id % 8) }
}

/* ------------------------------------------------------------ tarih (gün numarası) */

object Tarih {
    /** yıl/ay/gün → 1970-01-01'den beri gün */
    fun gunNo(y: Int, m: Int, d: Int): Int {
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val mp = (m + 9) % 12
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    /** gün → [yıl, ay, gün] */
    fun ymd(g: Int): IntArray {
        val z = g + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        return intArrayOf(yoe + era * 400 + (if (m <= 2) 1 else 0), m, d)
    }

    fun bugun(): Int { val t = yerelTarih(simdiMs()); return gunNo(t[0], t[1], t[2]) }
    fun simdiDakika(): Int { val t = yerelTarih(simdiMs()); return t[3] * 60 + t[4] }

    /** 1=Pzt .. 7=Paz */
    fun haftaGunu(g: Int): Int = ((g + 3) % 7 + 7) % 7 + 1

    /** ay anahtarı: yıl*12 + (ay-1) */
    fun ayNo(g: Int): Int { val t = ymd(g); return t[0] * 12 + t[1] - 1 }
    fun ayBasi(ayNo: Int): Int = gunNo(ayNo / 12, ayNo % 12 + 1, 1)
    fun aySonu(ayNo: Int): Int = ayBasi(ayNo + 1) - 1

    val AYLAR = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
    val GUNLER = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

    fun ayAdi(ayNo: Int) = "${AYLAR[ayNo % 12]} ${ayNo / 12}"
    fun kisa(g: Int): String { val t = ymd(g); return "${t[2]} ${AYLAR[t[1] - 1]}" }
    fun uzun(g: Int): String { val t = ymd(g); return "${t[2]} ${AYLAR[t[1] - 1]} ${t[0]}, ${GUNLER[haftaGunu(g) - 1]}" }
    fun noktali(g: Int): String { val t = ymd(g); return "${t[2].toString().padStart(2, '0')}.${t[1].toString().padStart(2, '0')}.${t[0]}" }

    /** Bugün/Dün/Yarın ya da kısa tarih */
    fun goreli(g: Int): String = when (g - bugun()) {
        0 -> "Bugün"; -1 -> "Dün"; 1 -> "Yarın"; else -> kisa(g)
    }
}

/* ------------------------------------------------------------ para */

object Para {
    var simge = "₺"

    /** 123456 kuruş → "1.234,56 ₺" (kuruş 0 ise gösterilmez) */
    fun yaz(kurus: Long, isaret: Boolean = false, kurusGoster: Boolean = false): String {
        val n = if (kurus < 0) -kurus else kurus
        val tl = n / 100; val kr = (n % 100).toInt()
        val tlMetin = tl.toString().reversed().chunked(3).joinToString(".").reversed()
        val govde = if (kr != 0 || kurusGoster) "$tlMetin,${kr.toString().padStart(2, '0')}" else tlMetin
        val on = when { kurus < 0 -> "-"; isaret && kurus > 0 -> "+"; else -> "" }
        return if (simge == "₺") "$on$govde $simge" else "$on$simge$govde"
    }

    /** "1.234,5" / "1234.50" / "12" → kuruş; okunamazsa null */
    fun oku(metin: String): Long? {
        var s = metin.trim().replace(" ", "").replace("₺", "").replace("$", "").replace("€", "")
        if (s.isEmpty()) return null
        // Türkçe: nokta binlik, virgül kuruş. Yalnız nokta varsa ve sonda 1-2 hane kalıyorsa ondalık say.
        s = if (s.contains(',')) s.replace(".", "").replace(',', '.')
        else if (s.count { it == '.' } == 1 && s.substringAfter('.').length in 1..2) s
        else s.replace(".", "")
        val d = s.toDoubleOrNull() ?: return null
        if (d < 0 || d > 1e12) return null
        return kotlin.math.round(d * 100).toLong()
    }

    /** kuruş → düzenleme kutusu metni: "1234,5" */
    fun duzenle(kurus: Long): String {
        if (kurus == 0L) return ""
        val tl = kurus / 100; val kr = kurus % 100
        return if (kr == 0L) "$tl" else "$tl,${kr.toString().padStart(2, '0').trimEnd('0')}"
    }
}

/** Miktar ×1000 → "1,5" */
fun miktarYaz(m: Long): String {
    val tam = m / 1000; val kes = kotlin.math.abs(m % 1000)
    return if (kes == 0L) "$tam" else "$tam,${kes.toString().padStart(3, '0').trimEnd('0')}"
}

fun miktarOku(metin: String): Long? {
    val d = metin.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (d < 0 || d > 1e9) return null
    return kotlin.math.round(d * 1000).toLong()
}

/** Türkçe küçük harf (arama için) */
fun trKucuk(s: String): String = s.replace('I', 'ı').replace('İ', 'i').lowercase()

/** Telefonu WhatsApp biçimine çevirir: "0532 111 22 33" → "905321112233". Uygun değilse null. */
fun whatsappNo(tel: String): String? {
    val r = tel.filter { it.isDigit() }
    val n = when {
        tel.trim().startsWith("+") -> r
        r.startsWith("00") -> r.drop(2)
        r.length == 11 && r.startsWith("0") -> "9$r"
        r.length == 10 && r.startsWith("5") -> "90$r"
        r.length == 12 && r.startsWith("90") -> r
        else -> r
    }
    return if (n.length in 10..15) n else null
}

/** URL için yüzde kodlama (UTF-8) */
fun urlKodla(s: String): String {
    val sb = StringBuilder()
    for (b in s.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        if ((c in 'a'.code..'z'.code) || (c in 'A'.code..'Z'.code) || (c in '0'.code..'9'.code) || c == '-'.code || c == '.'.code || c == '_'.code || c == '~'.code) sb.append(c.toChar())
        else { sb.append('%'); sb.append("0123456789ABCDEF"[c shr 4]); sb.append("0123456789ABCDEF"[c and 15]) }
    }
    return sb.toString()
}
