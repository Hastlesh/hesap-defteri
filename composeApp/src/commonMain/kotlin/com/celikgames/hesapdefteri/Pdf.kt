package com.celikgames.hesapdefteri

import kotlinx.serialization.Serializable

/**
 * Basit PDF çizim listesi: yerleşim burada (ortak kod), çizim telefonda (Android PdfDocument · iPhone UIGraphicsPDFRenderer).
 * Koordinatlar punto, sol üst köşe (0,0), A4 = 595 × 842.
 */
@Serializable
data class PdfOp(
    /** "y" yazı · "k" dolu kutu · "c" çizgi · "r" resim */
    val t: String,
    val x: Float, val y: Float,
    /** yazı: en fazla genişlik (0 = sınırsız) · kutu/resim: genişlik · çizgi: bitiş x */
    val g: Float = 0f,
    /** kutu/resim: yükseklik · çizgi: bitiş y */
    val h: Float = 0f,
    /** yazı metni ya da resim dosyası adı */
    val s: String = "",
    /** yazı boyu · çizgi kalınlığı */
    val boyut: Float = 10f,
    val kalin: Boolean = false,
    /** ARGB */
    val renk: Long = 0xFF1F2937,
    /** yazı hizası: 0 sol (x = sol kenar) · 1 orta · 2 sağ (x = sağ kenar) */
    val hiza: Int = 0,
    /** kutu köşe yuvarlaklığı */
    val yaricap: Float = 0f,
)

@Serializable
data class PdfBelge(val sayfalar: List<List<PdfOp>>, val gen: Float = 595f, val yuk: Float = 842f)

private class Cizim {
    val sayfalar = mutableListOf<MutableList<PdfOp>>()
    private var s = mutableListOf<PdfOp>()
    fun yeniSayfa() { s = mutableListOf(); sayfalar += s }
    fun yazi(x: Float, y: Float, metin: String, boyut: Float = 10f, kalin: Boolean = false, renk: Long = KOYU, hiza: Int = 0, gen: Float = 0f) {
        if (metin.isNotEmpty()) s += PdfOp("y", x, y, gen, 0f, metin, boyut, kalin, renk, hiza)
    }
    fun kutu(x: Float, y: Float, g: Float, h: Float, renk: Long, yaricap: Float = 0f) { s += PdfOp("k", x, y, g, h, renk = renk, yaricap = yaricap) }
    fun cizgi(x1: Float, y1: Float, x2: Float, y2: Float, renk: Long = CIZGI, kalinlik: Float = 0.6f) { s += PdfOp("c", x1, y1, x2, y2, boyut = kalinlik, renk = renk) }
    fun resim(x: Float, y: Float, g: Float, h: Float, ad: String) { s += PdfOp("r", x, y, g, h, ad) }
    fun ekle(sayfa: Int, op: PdfOp) { sayfalar[sayfa] += op }
}

private const val KOYU = 0xFF1F2937
private const val SOLUK = 0xFF6B7280
private const val CIZGI = 0xFFE5E7EB
private const val ANA = 0xFF0B7A6A
private const val ANA_ACIK = 0xFFE6F4F1
private const val ZEBRA = 0xFFF8FAF9
private const val KIRMIZI = 0xFFD9363E
private const val MAVI = 0xFF1F6FD1
private const val BEYAZ = 0xFFFFFFFF

private const val GEN = 595f
private const val YUK = 842f
private const val KENAR = 36f
private const val ALT_SINIR = YUK - 56f

/** Bakiye yazısı: + kişi borçlu (B), - kişi alacaklı (A) */
private fun bakiyeHucre(b: Long): String = when {
    b > 0 -> "${Para.yaz(b, kurusGoster = true)} (B)"
    b < 0 -> "${Para.yaz(-b, kurusGoster = true)} (A)"
    else -> Para.yaz(0, kurusGoster = true)
}

/** Dosya adında Türkçe harf ve boşluk olmasın (WhatsApp / e-posta sorun çıkarmasın) */
fun dosyaAdi(s: String): String {
    val tr = mapOf('ç' to 'c', 'Ç' to 'C', 'ğ' to 'g', 'Ğ' to 'G', 'ı' to 'i', 'İ' to 'I', 'ö' to 'o', 'Ö' to 'O', 'ş' to 's', 'Ş' to 'S', 'ü' to 'u', 'Ü' to 'U')
    return s.map { tr[it] ?: it }.joinToString("").map { if (it.isLetterOrDigit() && it.code < 128) it else '_' }.joinToString("")
        .replace(Regex("_+"), "_").trim('_').take(40).ifEmpty { "Hesap" }
}

/**
 * Kişi / çalışan hesap ekstresi.
 * aralik: null = tüm hareketler; verilirse öncesi "Devreden bakiye" olur.
 * fisler: fiş fotoğrafları sonda ayrı sayfalarda.
 */
fun kisiEkstresi(d: UygulamaDurum, k: Kisi, aralik: IntRange?, fisler: Boolean): PdfBelge {
    val c = Cizim()
    val bugun = Tarih.bugun()
    val tum = d.v.islemler.filter { it.kisiId == k.id && !it.planli && (it.tur == Tur.VERDIM || it.tur == Tur.ALDIM) }
        .sortedWith(compareBy<Islem> { it.gun }.thenBy { it.dakika }.thenBy { it.id })
    val etki = { i: Islem -> if (i.tur == Tur.VERDIM) i.tutar else -i.tutar }
    val devreden = if (aralik == null) 0L else tum.filter { it.gun < aralik.first }.sumOf(etki)
    val liste = if (aralik == null) tum else tum.filter { it.gun in aralik }
    val son = devreden + liste.sumOf(etki)
    val isletme = d.v.ayar.ad.ifBlank { "Hesap Defteri" }
    val fisNo = mutableMapOf<Int, Int>()
    if (fisler) { var n = 0; liste.filter { it.fotolar.isNotEmpty() }.forEach { fisNo[it.id] = ++n } }

    // ---------------- 1. sayfa başlığı
    c.yeniSayfa()
    c.kutu(0f, 0f, GEN, 92f, ANA)
    c.yazi(KENAR, 24f, isletme, 20f, true, BEYAZ, gen = 330f)
    c.yazi(KENAR, 54f, if (k.calisan) "Çalışan Hesap Dökümü" else "Hesap Ekstresi", 12f, false, 0xFFD1FAE5)
    c.yazi(GEN - KENAR, 26f, "Düzenleme: ${Tarih.noktali(bugun)}", 10f, false, BEYAZ, 2)
    c.yazi(GEN - KENAR, 44f, if (aralik == null) "Dönem: tüm hareketler" else "Dönem: ${Tarih.noktali(aralik.first)} – ${Tarih.noktali(minOf(aralik.last, bugun))}", 10f, false, 0xFFD1FAE5, 2)

    var y = 112f
    c.yazi(KENAR, y, if (k.calisan) "Çalışan" else "Sayın", 9.5f, false, SOLUK)
    c.yazi(KENAR, y + 14f, k.ad, 16f, true, gen = 280f)
    // Günlükçüde dönemde çalışılan gün (yevmiye kalemlerinden)
    val gunler = if (k.calisan && k.ucretTipi == UcretTipi.GUNLUK)
        liste.filter { it.personel == Personel.MAAS }.sumOf { i -> i.kalemler.filter { it.birim == "gün" }.sumOf { it.miktar }.takeIf { it > 0 } ?: 1000L } else 0L
    val ucret = if (k.calisan && k.maas > 0) "${k.ucretTipi.ucretAdi.substringBefore(" (")}: ${Para.yaz(k.maas, kurusGoster = true)}" else ""
    val bilgi = listOf(k.tel, ucret, if (gunler > 0) "Çalışılan: ${miktarYaz(gunler)} gün" else "", k.not).filter { it.isNotBlank() }.joinToString(" · ")
    c.yazi(KENAR, y + 36f, bilgi, 9.5f, false, SOLUK, gen = 280f)
    // Bakiye kutusu
    c.kutu(GEN - KENAR - 210f, y - 4f, 210f, 60f, ANA_ACIK, 8f)
    val (baslik, renk) = when {
        son > 0 -> (if (k.calisan) "Avans fazlası (borcunuz)" else "Borcunuz") to KIRMIZI
        son < 0 -> (if (k.calisan) "Alacağınız (ödenecek)" else "Alacağınız") to MAVI
        else -> "Hesap kapalı" to ANA
    }
    c.yazi(GEN - KENAR - 196f, y + 4f, baslik, 9.5f, false, SOLUK)
    c.yazi(GEN - KENAR - 196f, y + 20f, Para.yaz(kotlin.math.abs(son), kurusGoster = true), 18f, true, renk)

    // ---------------- tablo
    val xTarih = KENAR + 6f; val xAciklama = KENAR + 70f
    val xBorc = 398f; val xAlacak = 476f; val xBakiye = GEN - KENAR - 6f
    fun tabloBasligi(yy: Float) {
        c.kutu(KENAR, yy, GEN - 2 * KENAR, 22f, ANA, 4f)
        c.yazi(xTarih, yy + 6f, "Tarih", 9f, true, BEYAZ)
        c.yazi(xAciklama, yy + 6f, "Açıklama", 9f, true, BEYAZ)
        c.yazi(xBorc, yy + 6f, "Borç", 9f, true, BEYAZ, 2)
        c.yazi(xAlacak, yy + 6f, "Alacak", 9f, true, BEYAZ, 2)
        c.yazi(xBakiye, yy + 6f, "Bakiye", 9f, true, BEYAZ, 2)
    }
    y = 190f
    tabloBasligi(y); y += 26f
    var bakiye = devreden
    var sira = 0
    fun satir(tarih: String, aciklama: String, borc: Long?, alacak: Long?, bak: Long, kalin: Boolean = false) {
        if (y + 20f > ALT_SINIR) { c.yeniSayfa(); y = KENAR; tabloBasligi(y); y += 26f }
        if (sira++ % 2 == 1) c.kutu(KENAR, y - 2f, GEN - 2 * KENAR, 20f, ZEBRA)
        c.yazi(xTarih, y + 3f, tarih, 9f, kalin)
        c.yazi(xAciklama, y + 3f, aciklama, 9f, kalin, gen = xBorc - 72f - xAciklama)
        borc?.let { c.yazi(xBorc, y + 3f, Para.yaz(it, kurusGoster = true), 9f, kalin, KIRMIZI, 2) }
        alacak?.let { c.yazi(xAlacak, y + 3f, Para.yaz(it, kurusGoster = true), 9f, kalin, MAVI, 2) }
        c.yazi(xBakiye, y + 3f, bakiyeHucre(bak), 9f, true, KOYU, 2)
        y += 20f
    }
    if (aralik != null) satir(Tarih.noktali(aralik.first), "Devreden bakiye", null, null, devreden, true)
    for (i in liste) {
        bakiye += etki(i)
        val aciklama = buildString {
            append(d.islemAlt(i, kalemsiz = true).ifBlank { if (i.tur == Tur.VERDIM) "Verilen" else "Alınan" })
            fisNo[i.id]?.let { append("  [Fiş $it]") }
        }
        satir(Tarih.noktali(i.gun), aciklama, if (i.tur == Tur.VERDIM) i.tutar else null, if (i.tur == Tur.ALDIM) i.tutar else null, bakiye)
        // kalem ayrıntısı: "• Un: 25 kg × 30 ₺/kg = 750 ₺"
        val zebra = (sira - 1) % 2 == 1
        // yevmiyede "gün × ücret" zaten açıklama satırında: ayrıca alt satır açılmaz
        val ekler = (if (i.personel != null) emptyList() else i.kalemler.map { "• ${d.kalemAdi(it)}: ${d.kalemHesap(it)}" }) +
            listOfNotNull(
                if (i.indirim > 0) "İndirim: −${Para.yaz(i.indirim, kurusGoster = true)}" else null,
                if (i.kdv > 0) "KDV %${i.kdv} dahil" else null,
            ).let { if (it.isEmpty() || i.kalemler.isEmpty()) emptyList() else listOf("  " + it.joinToString(" · ")) }
        for (s in ekler) {
            if (y + 14f > ALT_SINIR) { c.yeniSayfa(); y = KENAR; tabloBasligi(y); y += 26f }
            if (zebra) c.kutu(KENAR, y - 2f, GEN - 2 * KENAR, 14f, ZEBRA)
            c.yazi(xAciklama + 8f, y, s, 8f, false, SOLUK, gen = xBorc - 72f - xAciklama - 8f)
            y += 14f
        }
    }
    if (liste.isEmpty()) satir("", "Bu dönemde hareket yok", null, null, bakiye)
    // Toplam
    if (y + 30f > ALT_SINIR) { c.yeniSayfa(); y = KENAR }
    c.cizgi(KENAR, y + 2f, GEN - KENAR, y + 2f, KOYU, 0.8f)
    y += 8f
    c.yazi(xAciklama, y, "Toplam", 9.5f, true)
    c.yazi(xBorc, y, Para.yaz(liste.filter { it.tur == Tur.VERDIM }.sumOf { it.tutar }, kurusGoster = true), 9.5f, true, KIRMIZI, 2)
    c.yazi(xAlacak, y, Para.yaz(liste.filter { it.tur == Tur.ALDIM }.sumOf { it.tutar }, kurusGoster = true), 9.5f, true, MAVI, 2)
    c.yazi(xBakiye, y, bakiyeHucre(son), 9.5f, true, KOYU, 2)
    y += 26f

    // Açıklama
    val aciklamalar = mutableListOf(
        "Borç: size verilen mal / para · Alacak: sizden alınan ödeme.",
        "(B) bakiye bize borcunuzu, (A) bakiye alacağınızı gösterir.",
    )
    if (k.calisan) aciklamalar[0] = "Borç: verilen avans ve ödemeler · Alacak: hak edilen " + when (k.ucretTipi) {
        UcretTipi.GUNLUK -> "yevmiye"; UcretTipi.HAFTALIK -> "haftalık ücret"; UcretTipi.AYLIK -> "maaş"
    } + " ve primler."
    // Planlı (vadesi gelmemiş) hareketler
    val planli = d.v.islemler.filter { it.kisiId == k.id && it.planli }.sortedBy { it.gun }
    if (planli.isNotEmpty()) {
        if (y + 40f + planli.size * 16f > ALT_SINIR) { c.yeniSayfa(); y = KENAR }
        c.yazi(KENAR, y, "Planlanan ödemeler / tahsilatlar (bakiyeye işlenmedi)", 10f, true)
        y += 18f
        for (p in planli) {
            c.yazi(xTarih, y, Tarih.noktali(p.gun), 9f, false, SOLUK)
            c.yazi(xAciklama, y, d.islemAlt(p).ifBlank { "—" }, 9f, false, SOLUK, gen = xAlacak - 80f - xAciklama)
            c.yazi(xBakiye, y, Para.yaz(p.tutar, kurusGoster = true), 9f, true, KOYU, 2)
            y += 16f
        }
        y += 10f
    }
    if (y + 40f > ALT_SINIR) { c.yeniSayfa(); y = KENAR }
    aciklamalar.forEach { c.yazi(KENAR, y, it, 8.5f, false, SOLUK); y += 13f }

    // ---------------- fiş fotoğrafları (sayfa başına 2)
    if (fisler) {
        val fotoluIslemler = liste.filter { it.id in fisNo }
        val tumFotolar = fotoluIslemler.flatMap { i -> i.fotolar.mapIndexed { n, f -> Triple(i, n, f) } }
        tumFotolar.forEachIndexed { sira2, (i, n, f) ->
            val ust = sira2 % 2 == 0
            if (ust) {
                c.yeniSayfa()
                c.yazi(KENAR, KENAR - 6f, "Fişler / belgeler · ${k.ad}", 11f, true, ANA)
            }
            val yy = if (ust) KENAR + 18f else KENAR + 18f + 386f
            val etiket = "Fiş ${fisNo[i.id]}${if (i.fotolar.size > 1) "-${n + 1}" else ""} · ${Tarih.noktali(i.gun)} · ${d.islemAlt(i)} · ${Para.yaz(i.tutar, kurusGoster = true)}"
            c.yazi(KENAR, yy, etiket, 9.5f, true, gen = GEN - 2 * KENAR)
            c.kutu(KENAR, yy + 16f, GEN - 2 * KENAR, 354f, ZEBRA, 6f)
            c.resim(KENAR + 4f, yy + 20f, GEN - 2 * KENAR - 8f, 346f, f)
        }
    }

    // ---------------- alt bilgi ve sayfa numarası
    val n = c.sayfalar.size
    c.sayfalar.indices.forEach { s ->
        c.ekle(s, PdfOp("c", KENAR, YUK - 34f, GEN - KENAR, YUK - 34f, boyut = 0.5f, renk = CIZGI))
        c.ekle(s, PdfOp("y", KENAR, YUK - 28f, 0f, 0f, "$isletme · Hesap Defteri ile hazırlandı", 8f, false, SOLUK))
        c.ekle(s, PdfOp("y", GEN - KENAR, YUK - 28f, 0f, 0f, "Sayfa ${s + 1} / $n", 8f, false, SOLUK, 2))
    }
    return PdfBelge(c.sayfalar)
}

/** WhatsApp'a yazılı özet (PDF'siz, doğrudan sohbete) */
fun kisiMesaji(d: UygulamaDurum, k: Kisi): String {
    val b = d.kisiBakiye(k.id)
    val kim = d.v.ayar.ad.trim()
    val imza = if (kim.isNotBlank()) "\n\n$kim" else ""
    val tarih = Tarih.noktali(Tarih.bugun())
    val son = d.v.islemler.filter { it.kisiId == k.id && !it.planli && (it.tur == Tur.VERDIM || it.tur == Tur.ALDIM) }
        .sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }).take(5)
    val ozet = if (son.isEmpty()) "" else "\n\nSon hareketler:\n" + son.joinToString("\n") {
        "• ${Tarih.noktali(it.gun)}  ${d.islemAlt(it).ifBlank { if (it.tur == Tur.VERDIM) "Verilen" else "Alınan" }}  ${if (it.tur == Tur.VERDIM) "+" else "−"}${Para.yaz(it.tutar, kurusGoster = true)}"
    }
    val govde = if (k.calisan) when {
        b < 0 -> "Merhaba ${k.ad}, $tarih itibarıyla ödenecek ${if (k.ucretTipi == UcretTipi.AYLIK) "maaş" else "ücret"} alacağınız ${Para.yaz(-b, kurusGoster = true)}." +
            (if (k.ucretTipi == UcretTipi.GUNLUK) d.calisilanGun(k.id).let { if (it > 0) " Bu ay ${miktarYaz(it)} gün çalıştınız." else "" } else "")
        b > 0 -> "Merhaba ${k.ad}, $tarih itibarıyla ${if (k.ucretTipi == UcretTipi.AYLIK) "maaşınızdan" else "ücretinizden"} düşülecek avans ${Para.yaz(b, kurusGoster = true)}."
        else -> "Merhaba ${k.ad}, $tarih itibarıyla hesabınız kapalıdır."
    } else when {
        b > 0 -> "Merhaba ${k.ad}, $tarih itibarıyla hesabınızda ${Para.yaz(b, kurusGoster = true)} borç görünmektedir. Uygun olduğunuzda ödemenizi rica ederiz."
        b < 0 -> "Merhaba ${k.ad}, $tarih itibarıyla size ${Para.yaz(-b, kurusGoster = true)} borcumuz görünüyor."
        else -> "Merhaba ${k.ad}, hesabımız kapalıdır, borç/alacak yoktur. Teşekkürler!"
    }
    return govde + ozet + imza
}
