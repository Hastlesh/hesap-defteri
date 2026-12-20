package com.celikgames.hesapdefteri

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * Başsız ekran görüntüsü üretici: her senaryo için uygulamayı kurar, bir ekrana götürür, PNG kaydeder.
 * Telefon boyutu 412x915 dp, yoğunluk 2.5 → 1030x2288 px. Çıktı: ekran/<ad>.png
 */
fun main(args: Array<String>) {
    val klasor = File("ekran").apply { mkdirs() }
    val senaryolar = linkedMapOf<String, Pair<Veri?, (UygulamaDurum) -> Unit>>(
        "01_karsilama" to (null to { _ -> }),
        "02_ozet_ev" to (Ornek.veri(Mod.EV) to { _ -> }),
        "03_islemler_ev" to (Ornek.veri(Mod.EV) to { d -> d.sekme = Sekme.Islemler }),
        "04_borclar_ev" to (Ornek.veri(Mod.EV) to { d -> d.sekme = Sekme.Kisiler }),
        "05_rapor_ev" to (Ornek.veri(Mod.EV) to { d -> d.sekme = Sekme.Rapor }),
        "06_yeni_gider" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 1))) }),
        "07_ozet_is" to (Ornek.veri(Mod.IS) to { _ -> }),
        "08_cariler_is" to (Ornek.veri(Mod.IS) to { d -> d.sekme = Sekme.Kisiler }),
        "09_cari_kisi" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.KisiE(150)) }),
        "10_stok" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.Stok) }),
        "11_rapor_is" to (Ornek.veri(Mod.IS) to { d -> d.sekme = Sekme.Rapor }),
        "12_satis_urunlu" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.IslemDuzen(d.v.islemler.first { it.kalemler.isNotEmpty() && it.tur == Tur.GELIR })) }),
        "13_daha" to (Ornek.veri(Mod.IS) to { d -> d.sekme = Sekme.Daha }),
        "14_yaklasan" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.Yaklasan) }),
        "15_ozet_koyu" to (Ornek.veri(Mod.IS, "koyu") to { _ -> }),
        "16_hesaplar" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.Hesaplar) }),
        "17_calisanlar" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.Calisanlar) }),
        "18_calisan" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.KisiE(154)) }),
        "19_avans" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = 154, hesapId = 1, personel = Personel.AVANS))) }),
        "20_fisli_islem" to (fisliVeri() to { d -> fisResmiYaz(); d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 1, tutar = 1_540_00, fotolar = listOf(FIS), kategoriId = d.v.kategoriler.first().id))) }),
        "23_birimli_alis" to (Ornek.veri(Mod.IS) to { d ->
            d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = 152, kalemler = listOf(Kalem(0, 25_000, 31_00, "Un", "kg", "kg"), Kalem(0, 750_000, 104_00, "Beyaz peynir", "g", "kg")))))
        }),
        "24_tedarikci" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.KisiE(152)) }),
        "25_mal_aldim" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = 152, kalemler = listOf(bosKalem(d, 152))))) }),
        "26_ev_birimli" to (Ornek.veri(Mod.EV) to { d ->
            d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 1, kalemler = listOf(Kalem(0, 2_000, 0, "", "kg", "kg")))))
        }),
        "27_tedarikci_pdf" to (Ornek.veri(Mod.IS) to { d -> Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(152)!!, null, false), "tedarikci.pdf"); d.git(Ekran.KisiE(152)) }),
        "28_ileri_tarih" to (Ornek.veri(Mod.IS) to { d ->
            d.islemKaydet(bos(Tur.ALDIM).copy(kisiId = 152, tutar = 4_200_00, gun = Tarih.bugun() + 22, not = "500x8,4=4200"))
            d.git(Ekran.KisiE(152)); d.git(Ekran.IslemDuzen(d.v.islemler.last()))
        }),
        "29_ileri_liste" to (Ornek.veri(Mod.IS) to { d ->
            d.islemKaydet(bos(Tur.ALDIM).copy(kisiId = 152, tutar = 4_200_00, gun = Tarih.bugun() + 22, not = "500x8,4=4200"))
            d.git(Ekran.KisiE(152))
        }),
        "22_gonder" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.KisiE(150, gonder = true)) }),
        "30_butce_ozet" to (Ornek.veri(Mod.EV) to { d -> butceKur(d) }),
        "31_butce" to (Ornek.veri(Mod.EV) to { d -> butceKur(d); d.git(Ekran.Butce) }),
        "32_tekrar_form" to (Ornek.veri(Mod.EV) to { d ->
            val e = Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 2, tutar = 15_000_00, kategoriId = kat(d, "Kira"), not = "Ev kirası"))
            e.bellek["siklik"] = androidx.compose.runtime.mutableStateOf<Siklik?>(Siklik.AYLIK)
            d.git(e)
        }),
        "32_tekrar_form_uzun" to (Ornek.veri(Mod.EV) to { d ->
            butceKur(d)
            val e = Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 2, tutar = 15_000_00, kategoriId = kat(d, "Market"), not = "Haftalık market"))
            e.bellek["siklik"] = androidx.compose.runtime.mutableStateOf<Siklik?>(Siklik.HAFTALIK)
            e.bellek["tutarMetin"] = androidx.compose.runtime.mutableStateOf("1.250+340,5*2")
            d.git(e)
        }),
        "33_tekrarlar" to (Ornek.veri(Mod.EV) to { d -> ornekTekrarlar(d); d.git(Ekran.Tekrarlar) }),
        "34_kilit" to (Ornek.veri(Mod.EV) to { d -> d.pinKoy("1234"); d.kilitli = true }),
        "35_hesap_makinesi" to (Ornek.veri(Mod.EV) to { d ->
            val e = Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(hesapId = 1, kategoriId = kat(d, "Market")))
            e.bellek["tutarMetin"] = androidx.compose.runtime.mutableStateOf("1.250+340,5*2")
            butceKur(d); d.git(e)
        }),
        "36_ayarlar_kilit" to (Ornek.veri(Mod.EV) to { d -> d.pinKoy("1234"); d.git(Ekran.Ayarlar) }),
        "37_yaklasan_tekrar" to (Ornek.veri(Mod.EV) to { d -> ornekTekrarlar(d); d.git(Ekran.Yaklasan) }),
        "39_excel" to (Ornek.veri(Mod.IS) to { d -> d.excelPaylas(); d.sekme = Sekme.Rapor }),
        "40_calisan_tipleri" to (Ornek.veri(Mod.IS) to { d -> tipliCalisanlar(d); d.git(Ekran.Calisanlar) }),
        "41_gunlukcu" to (Ornek.veri(Mod.IS) to { d -> val id = tipliCalisanlar(d); d.git(Ekran.KisiE(id)) }),
        "42_gunlukcu_pdf" to (Ornek.veri(Mod.IS) to { d -> val id = tipliCalisanlar(d); Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(id)!!, d.donemAraligi(Donem.BuAy), false), "gunlukcu.pdf"); d.git(Ekran.KisiE(id)) }),
        "38_daha_ev" to (Ornek.veri(Mod.EV) to { d -> butceKur(d); ornekTekrarlar(d); d.sekme = Sekme.Daha }),
    // Kolay görünüm (varsayılan) ve karşılaştırma için ayrıntılı görünüm
    "50_kolay_ozet_ev_uzun" to (Ornek.veri(Mod.EV) to { _ -> }),
    "51_kolay_ozet_is_uzun" to (Ornek.veri(Mod.IS) to { _ -> }),
    "52_kolay_yeni_kayit_uzun" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.IslemDuzen(null)) }),
    "53_kolay_para_harcadim" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER))) }),
    "54_kolay_veresiye_sattim" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM))) }),
    "55_kolay_daha_fazla_uzun" to (Ornek.veri(Mod.EV) to { d -> val e = Ekran.IslemDuzen(null, bos(Tur.GIDER)); e.bellek["ekAcik"] = androidx.compose.runtime.mutableStateOf(true); d.git(e) }),
    "56_kolay_kisi" to (Ornek.veri(Mod.IS) to { d -> d.git(Ekran.KisiE(150)) }),
    "56_kolay_kisi_ev" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.KisiE(d.v.kisiler.first { !it.calisan }.id)) }),
    "57_kolay_kisiden_borc_ev" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = d.v.kisiler.first { !it.calisan }.id))) }),
    "57_kolay_kisiler" to (Ornek.veri(Mod.IS) to { d -> d.sekme = Sekme.Kisiler }),
    "58_kolay_ayarlar" to (Ornek.veri(Mod.EV) to { d -> d.git(Ekran.Ayarlar) }),
    "59_kolay_kapali_ozet" to (Ornek.veri(Mod.IS) to { d -> d.ayar { it.copy(kolay = false) } }),
    "60_kolay_ozet_anladim" to (Ornek.veri(Mod.EV) to { d -> d.ayar { it.copy(yardimKapali = true) } }),
        "21_pdf" to (fisliVeri() to { d ->
            fisResmiYaz()
            Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(150)!!, null, true), "musteri.pdf")
            Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(154)!!, d.donemAraligi(Donem.BuAy), false), "calisan.pdf")
            d.git(Ekran.KisiE(150))
        }),
    )
    val sec = args.firstOrNull() ?: "hepsi"
    if (sec == "bildirim") {
        Depo.harita.clear(); Depo.yaz("veri", JSON.encodeToString(Veri.serializer(), Ornek.veri(Mod.EV)))
        val d = UygulamaDurum(CoroutineScope(Dispatchers.Unconfined))
        d.islemKaydet(bos(Tur.GIDER).copy(hesapId = 1, tutar = 2_500_00, gun = Tarih.bugun() + 3, planli = true, not = "Elektrik faturası"))
        d.islemKaydet(bos(Tur.VERDIM).copy(kisiId = d.v.kisiler.first().id, tutar = 800_00, gun = Tarih.bugun(), planli = true))
        d.bildirimleriKur()
        Bildirim.son.forEach { println("BILDIRIM ${it.no} ${it.yil}-${it.ay}-${it.gun} ${it.dakika / 60}:${it.dakika % 60} | ${it.baslik} | ${it.metin}") }
        println("planli islem: ${d.v.islemler.count { it.planli }}, bildirim: ${Bildirim.son.size}")
        kotlin.system.exitProcess(0)
    }
    senaryolar.filterKeys { sec == "hepsi" || it.contains(sec) }.forEach { (ad, s) ->
        Depo.harita.clear()
        s.first?.let { Depo.yaz("veri", JSON.encodeToString(Veri.serializer(), it)) }
        val d = UygulamaDurum(CoroutineScope(Dispatchers.Unconfined))
        s.second(d)
        // "_uzun" senaryolar: kaydırmadan formun altını da görmek için uzun ekran
        val sahne = ImageComposeScene(1030, if (ad.endsWith("_uzun")) 5200 else 2288, Density(2.5f)) { App(d) }
        var t = 0L
        repeat(30) { sahne.render(t); t += 100_000_000L }
        val resim = sahne.render(t)
        File(klasor, "$ad.png").writeBytes(resim.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        sahne.close()
        println("ekran/$ad.png")
    }
    kotlin.system.exitProcess(0)
}

/** İki günlükçü + bir haftalıkçı ekler, bu aya birkaç gün yevmiye yazar; günlükçü Hasan'ın kimliğini döndürür */
private fun tipliCalisanlar(d: UygulamaDurum): Int {
    val hasan = d.kisiKaydet(Kisi(0, "Hasan Usta", "0532 444 55 66", "Usta", KisiTuru.CALISAN, 1_200_00, UcretTipi.GUNLUK))
    val ali = d.kisiKaydet(Kisi(0, "Ali Çırak", "", "Çırak", KisiTuru.CALISAN, 750_00, UcretTipi.GUNLUK))
    d.kisiKaydet(Kisi(0, "Mehmet Şoför", "", "Dağıtım", KisiTuru.CALISAN, 7_500_00, UcretTipi.HAFTALIK))
    val b = Tarih.bugun()
    val ayBasi = Tarih.ayBasi(Tarih.ayNo(b))
    (ayBasi until b).forEach { g -> if (Tarih.haftaGunu(g) != 7) d.yevmiyeYaz(listOf(d.kisi(hasan)!! to 1000L, d.kisi(ali)!! to if (g % 3 == 0) 500L else 1000L), g) }
    d.islemKaydet(bos(Tur.VERDIM).copy(kisiId = hasan, hesapId = 1, tutar = 3_000_00, gun = b - 2, personel = Personel.AVANS))
    return hasan
}

private fun kat(d: UygulamaDurum, ad: String): Int = d.v.kategoriler.first { it.ad == ad }.id

/** Örnek bütçe: Market, Yemek, Fatura, Ulaşım, Eğlence sınırları */
private fun butceKur(d: UygulamaDurum) {
    listOf("Market" to 6_000_00L, "Yemek" to 1_500_00L, "Fatura" to 2_500_00L, "Ulaşım" to 1_200_00L, "Eğlence" to 800_00L)
        .forEach { (a, s) -> d.v.kategoriler.firstOrNull { it.ad == a && !it.gelir }?.let { d.butceKoy(it.id, s) } }
}

/** Örnek tekrarlar: kira (hatırlatır), maaş (otomatik), internet ve spor salonu */
private fun ornekTekrarlar(d: UygulamaDurum) {
    val b = Tarih.bugun()
    d.tekrarKur(bos(Tur.GIDER).copy(hesapId = 2, tutar = 15_000_00, kategoriId = kat(d, "Kira"), not = "Ev kirası", gun = b - 27), Siklik.AYLIK, false)
    d.tekrarKur(bos(Tur.GELIR).copy(hesapId = 2, tutar = 42_000_00, kategoriId = d.v.kategoriler.first { it.gelir && it.ad == "Maaş" }.id, gun = b - 20), Siklik.AYLIK, true)
    d.tekrarKur(bos(Tur.GIDER).copy(hesapId = 2, tutar = 449_90, kategoriId = kat(d, "Telefon/İnternet"), not = "Fiber internet", gun = b - 26), Siklik.AYLIK, false)
    d.tekrarKur(bos(Tur.GIDER).copy(hesapId = 3, tutar = 9_600_00, kategoriId = kat(d, "Eğlence"), not = "Spor salonu üyeliği", gun = b + 40), Siklik.YILLIK, true)
}

/** İş örneği + Hasan Usta'nın veresiye satışına sahte bir fiş fotoğrafı */
private const val FIS = "fisler/ornek.jpg"

/** Sahte fiş resmi (açılıştaki temizlik silebildiği için senaryoda yeniden yazılır) */
private fun fisResmiYaz() {
    val ad = FIS
    val img = java.awt.image.BufferedImage(600, 900, java.awt.image.BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = java.awt.Color(0xF4F1EA); g.fillRect(0, 0, 600, 900)
    g.color = java.awt.Color(0x333333); g.font = java.awt.Font("Monospaced", java.awt.Font.BOLD, 34)
    g.drawString("YILDIZ TOPTAN", 150, 90)
    g.font = java.awt.Font("Monospaced", java.awt.Font.PLAIN, 24)
    listOf("Un 10 kg      x3   1.020,00", "Çay 1 kg      x2     520,00", "", "TOPLAM          1.540,00", "", "NAKİT", "Teşekkürler").forEachIndexed { i, s -> g.drawString(s, 60, 200 + i * 48) }
    g.dispose()
    java.io.File(Cihaz.kok, "fisler").mkdirs()
    javax.imageio.ImageIO.write(img, "jpg", java.io.File(Cihaz.kok, ad))
}

private fun fisliVeri(): Veri {
    val ad = FIS
    val v = Ornek.veri(Mod.IS)
    val hedef = v.islemler.first { it.kisiId == 150 && it.kalemler.isNotEmpty() }
    return v.copy(islemler = v.islemler.map { if (it.id == hedef.id) it.copy(fotolar = listOf(ad)) else it })
}
