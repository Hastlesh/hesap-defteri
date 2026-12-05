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
