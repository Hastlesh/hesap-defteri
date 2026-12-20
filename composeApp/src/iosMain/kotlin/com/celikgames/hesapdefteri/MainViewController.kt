package com.celikgames.hesapdefteri

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification

/** iOS uygulamasının giriş noktası (iosApp/Sources/HesapDefteriApp.swift). kopru: Swift'teki iPhone kütüphaneleri köprüsü. */
fun MainViewController(kopru: IosKopru?) = ComposeUIViewController {
    IosAyar.kopru = kopru
    val kapsam = rememberCoroutineScope()
    val durum = remember {
        gosterimHazirla()
        UygulamaDurum(kapsam).also { d ->
            when (ortam("HESAP_EKRAN")) {
                "islemler" -> d.sekme = Sekme.Islemler
                "kisiler" -> d.sekme = Sekme.Kisiler
                "rapor" -> d.sekme = Sekme.Rapor
                "stok" -> d.git(Ekran.Stok)
                "calisanlar" -> d.git(Ekran.Calisanlar)
                "calisan" -> d.git(Ekran.KisiE(154))
                "gonder" -> d.git(Ekran.KisiE(150, gonder = true))
                "karsilama" -> d.git(Ekran.Karsilama)
            }
            if (ortam("HESAP_ORNEK") == null) d.acilisBildirimleri()
            // Uygulama kilidi + tekrarlayan işlemler: arka plana gidiş / dönüş
            val merkez = NSNotificationCenter.defaultCenter
            merkez.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, NSOperationQueue.mainQueue) { _ -> d.arkaPlan() }
            merkez.addObserverForName(UIApplicationWillEnterForegroundNotification, null, NSOperationQueue.mainQueue) { _ -> d.onPlan() }
        }
    }
    App(durum)
}

/**
 * Gösterim modu — YALNIZ simülatör testinde (CI: SIMCTL_CHILD_* ortam değişkenleri). Normal açılışta bu değişkenler yoktur.
 *  HESAP_ORNEK=ev|is → örnek veri · HESAP_TEMA=koyu · HESAP_EKRAN=islemler|kisiler|rapor|stok|karsilama
 */
private fun ortam(ad: String): String? = NSProcessInfo.processInfo.environment[ad] as? String

private fun gosterimHazirla() {
    val o = ortam("HESAP_ORNEK") ?: return
    val v = Ornek.veri(if (o == "is") Mod.IS else Mod.EV, ortam("HESAP_TEMA") ?: "")
    Depo.yaz("veri", JSON.encodeToString(Veri.serializer(), v))
}
