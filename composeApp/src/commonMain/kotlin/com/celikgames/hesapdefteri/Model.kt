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

/** butce: yalnız gider kategorisinde aylık harcama sınırı (kuruş, 0 = yok) */
@Serializable
data class Kategori(val id: Int, val ad: String, val emoji: String, val gelir: Boolean, val renk: Int = 0, val butce: Long = 0)

/** Tekrarlayan işlemin sıklığı */
enum class Siklik(val ad: String, val kisa: String) { HAFTALIK("Her hafta", "haftalık"), AYLIK("Her ay", "aylık"), YILLIK("Her yıl", "yıllık") }

/**
 * Tekrarlayan işlem (kira, fatura, maaş, abonelik…).
 * sablon: kaydedilecek işlemin kalıbı (id 0). sonraki: henüz üretilmemiş ilk tarih.
 * otomatik = true → günü gelince sormadan işlenir · false → birkaç gün önceden "Yaklaşan ödemeler"e düşer, "Ödendi" ile işlenir.
 * gun: aylık/yıllıkta ayın günü (31 → kısa aylarda ayın son günü).
 */
@Serializable
data class Tekrar(val id: Int, val sablon: Islem, val siklik: Siklik, val sonraki: Int, val otomatik: Boolean = false, val gun: Int = 1, val durdu: Boolean = false)

/** Sıklığa göre bir sonraki tarih; ayın günü (ayGunu) korunur, kısa ayda ayın son gününe çekilir */
fun sonrakiTarih(g: Int, s: Siklik, ayGunu: Int = Tarih.ymd(g)[2]): Int = when (s) {
    Siklik.HAFTALIK -> g + 7
    Siklik.AYLIK -> { val ay = Tarih.ayNo(g) + 1; minOf(Tarih.ayBasi(ay) + ayGunu - 1, Tarih.aySonu(ay)) }
    Siklik.YILLIK -> { val ay = Tarih.ayNo(g) + 12; minOf(Tarih.ayBasi(ay) + ayGunu - 1, Tarih.aySonu(ay)) }
}

/** Çalışanın ücret düzeni: günlükçü (yevmiye), haftalıkçı, aylıkçı */
enum class UcretTipi(val ad: String, val ucretAdi: String, val kisa: String, val emoji: String) {
    GUNLUK("Günlükçü", "Yevmiye (günlük ücret)", "yevmiye", "☀️"),
    HAFTALIK("Haftalıkçı", "Haftalık ücret", "haftalık", "📆"),
    AYLIK("Aylıkçı", "Aylık maaş", "maaş", "🗓️"),
}

@Serializable
data class Kisi(
    val id: Int, val ad: String, val tel: String = "", val not: String = "", val tur: KisiTuru = KisiTuru.DIGER,
    /** yalnız çalışan: dönem başına ücret (kuruş) — günlükçüde yevmiye, haftalıkçıda haftalık, aylıkçıda aylık maaş */
    val maas: Long = 0,
    /** yalnız çalışan: ücret düzeni (eski kayıtlar aylıkçı sayılır) */
    val ucretTipi: UcretTipi = UcretTipi.AYLIK,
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

/**
 * Satış/alış satırı: miktar ×1000, birim fiyat kuruş.
 * urunId = 0 → stokta olmayan serbest kalem (ad yazılır: "Un", "Kumaş"…).
 * birim: miktarın birimi · fiyatBirim: fiyatın birimi (ör. 750 g alındı, fiyat 1 kg için). Boşsa ürünün birimi / aynı birim.
 */
@Serializable
data class Kalem(
    val urunId: Int, val miktar: Long, val fiyat: Long,
    val ad: String = "", val birim: String = "", val fiyatBirim: String = "",
) {
    /** miktar, fiyat biriminde (×1000): 750 g, fiyat kg ise → 750 (0,75 kg) */
    val olcuMiktar: Long get() = kotlin.math.round(miktar * Birimler.carpan(birim, fiyatBirim)).toLong()
    val tutar: Long get() = kotlin.math.round(miktar / 1000.0 * Birimler.carpan(birim, fiyatBirim) * fiyat).toLong()
}

/** Ölçü birimleri: aynı ailedekiler birbirine çevrilir (kg ↔ g, m ↔ cm ↔ mm, lt ↔ ml) */
object Birimler {
    /** fiyat için seçilebilen birimler (sırasıyla ekranda) */
    val liste = listOf("kg", "adet", "g", "lt", "m", "cm", "m²", "paket", "koli", "kutu", "ton", "ml", "mm", "saat", "gün")
    private val aile = mapOf(
        "ton" to ("a" to 1000.0), "kg" to ("a" to 1.0), "g" to ("a" to 0.001),
        "lt" to ("h" to 1.0), "ml" to ("h" to 0.001),
        "m" to ("u" to 1.0), "cm" to ("u" to 0.01), "mm" to ("u" to 0.001),
    )
    /** Aynı ailedeki birimler (miktar birimi seçimi için): kg → [kg, g, ton] */
    fun kardesler(b: String): List<String> {
        val a = aile[b]?.first ?: return listOf(b)
        return listOf(b) + aile.filter { it.value.first == a && it.key != b }.keys.sortedBy { k -> if (k == "ton") 1 else 0 }
    }
    /** miktar birimindeki 1 birim, fiyat biriminde kaç eder (g → kg: 0,001) */
    fun carpan(miktarB: String, fiyatB: String): Double {
        if (miktarB.isEmpty() || fiyatB.isEmpty() || miktarB == fiyatB) return 1.0
        val m = aile[miktarB] ?: return 1.0; val f = aile[fiyatB] ?: return 1.0
        return if (m.first == f.first) m.second / f.second else 1.0
    }
    /** "kg fiyatı", "metre fiyatı" … */
    fun fiyatEtiketi(b: String): String = when (b) {
        "adet" -> "Adet fiyatı"; "saat" -> "Saatlik ücret"; "gün" -> "Günlük ücret"
        "m" -> "1 metre fiyatı"; "lt" -> "1 litre fiyatı"; "kg" -> "1 kilo fiyatı"; "g" -> "1 gram fiyatı"
        else -> "1 $b fiyatı"
    }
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
    /** kalemli işlemde: ara toplamdan düşülen indirim (kuruş) */
    val indirim: Long = 0,
    /** kalemli işlemde: eklenen KDV yüzdesi (0 = yok) */
    val kdv: Int = 0,
    /** tekrarlayan işlemden üretildiyse onun kimliği */
    val tekrarId: Int? = null,
)

/** Kalemli tutar: ara toplam − indirim, üstüne KDV */
fun kalemliTutar(ara: Long, indirim: Long, kdv: Int): Long {
    val net = (ara - indirim).coerceAtLeast(0)
    return net + kotlin.math.round(net * kdv / 100.0).toLong()
}

@Serializable
data class Ayarlar(
    val karsilamaGoruldu: Boolean = false,
    val mod: Mod = Mod.EV,
    val ad: String = "",
    val para: String = "₺",
    val tema: String = "",
    /** uygulama kilidi: 4 haneli PIN'in özeti (boş = kilit yok). PIN'in kendisi saklanmaz. */
    val pinOzet: String = "",
    /** Kolay görünüm: sade sözler, büyük düğmeler, ayrıntılar "Daha fazla seçenek"te. false = eski (ayrıntılı) görünüm */
    val kolay: Boolean = true,
    /** Ana sayfadaki "Nasıl kullanılır?" kartı kapatıldı mı */
    val yardimKapali: Boolean = false,
)

/** Telefona kurulacak tek bir hatırlatma bildirimi (yerel saat) */
@Serializable
data class Planli(val no: Int, val yil: Int, val ay: Int, val gun: Int, val dakika: Int, val baslik: String, val metin: String)

@Serializable
data class Veri(
    val ayar: Ayarlar = Ayarlar(),
    val hesaplar: List<Hesap> = emptyList(),
    val kategoriler: List<Kategori> = emptyList(),
    val kisiler: List<Kisi> = emptyList(),
    val urunler: List<Urun> = emptyList(),
    val islemler: List<Islem> = emptyList(),
    val sonId: Int = 0,
    val tekrarlar: List<Tekrar> = emptyList(),
)

/** PIN özeti (FNV-1a 64, sabit tuzla, 2000 tur). Telefonda saklanan yalnız bu; PIN'i göstermeye yetmez, kilit içindir. */
fun pinOzeti(pin: String): String {
    var h = -0x340d631b7bdddcdbL
    repeat(2000) { tur -> for (c in "hd-kilit:$tur:$pin") { h = h xor c.code.toLong(); h *= 0x100000001b3L } }
    return h.toULong().toString(16)
}

/**
 * Tutar kutusunda basit hesap: "120+35,5*2", "1.250 - 300", "3x45" → kuruş.
 * Türkçe yazım (nokta binlik, virgül kuruş); + − × ÷ ve parantez. Hesap değilse Para.oku gibi davranır.
 */
fun tutarHesapla(metin: String): Long? {
    val s = metin.replace(" ", "").replace('x', '*').replace('X', '*').replace('×', '*').replace('÷', '/').replace('−', '-')
    if (s.none { it in "+-*/()" }) return Para.oku(s)
    var i = 0
    fun sayi(): Double? {
        val b = i
        while (i < s.length && (s[i].isDigit() || s[i] == ',' || s[i] == '.')) i++
        return Para.oku(s.substring(b, i))?.let { it / 100.0 }
    }
    lateinit var ifade: () -> Double?
    fun oge(): Double? = when {
        i < s.length && s[i] == '(' -> { i++; val v = ifade(); if (i < s.length && s[i] == ')') { i++; v } else null }
        i < s.length && s[i] == '-' -> { i++; oge()?.let { -it } }
        else -> sayi()
    }
    fun terim(): Double? {
        var v = oge() ?: return null
        while (i < s.length && (s[i] == '*' || s[i] == '/')) {
            val op = s[i++]; val r = oge() ?: return null
            v = if (op == '*') v * r else { if (r == 0.0) return null; v / r }
        }
        return v
    }
    ifade = {
        var v = terim()
        while (v != null && i < s.length && (s[i] == '+' || s[i] == '-')) {
            val op = s[i++]; val r = terim(); v = if (r == null) null else if (op == '+') v + r else v - r
        }
        v
    }
    val sonuc = ifade() ?: return null
    if (i != s.length || sonuc < 0 || sonuc > 1e12) return null
    return kotlin.math.round(sonuc * 100).toLong()
}

/** Yazılanda işlem işareti var mı (sonucu göstermek için) */
fun hesapMi(metin: String): Boolean = metin.trim().drop(1).any { it in "+-*/x×÷" }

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
