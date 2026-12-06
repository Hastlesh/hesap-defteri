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
        "21_pdf" to (fisliVeri() to { d ->
            fisResmiYaz()
            Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(150)!!, null, true), "musteri.pdf")
            Cihaz.pdfYaz(kisiEkstresi(d, d.kisi(154)!!, d.donemAraligi(Donem.BuAy), false), "calisan.pdf")
            d.git(Ekran.KisiE(150))
        }),
    )
    val sec = args.firstOrNull() ?: "hepsi"
    senaryolar.filterKeys { sec == "hepsi" || it.contains(sec) }.forEach { (ad, s) ->
        Depo.harita.clear()
        s.first?.let { Depo.yaz("veri", JSON.encodeToString(Veri.serializer(), it)) }
        val d = UygulamaDurum(CoroutineScope(Dispatchers.Unconfined))
        s.second(d)
        val sahne = ImageComposeScene(1030, 2288, Density(2.5f)) { App(d) }
        var t = 0L
        repeat(30) { sahne.render(t); t += 100_000_000L }
        val resim = sahne.render(t)
        File(klasor, "$ad.png").writeBytes(resim.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        sahne.close()
        println("ekran/$ad.png")
    }
    kotlin.system.exitProcess(0)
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
