package com.celikgames.hesapdefteri

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun App(d: UygulamaDurum) {
    HesapTema(d.v.ayar.tema) {
        // Surface: yazıların varsayılan rengi temaya göre (koyu temada açık renk) olsun
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // Uygulama kilidi: PIN girilene kadar hiçbir kayıt görünmez
            if (d.kilitli) { Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { KilitEkrani(d) }; return@Surface }
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Box(Modifier.weight(1f)) {
                    AnimatedContent(d.ekran to d.sekme, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "ekran") { (e, s) ->
                        when (e) {
                            is Ekran.Karsilama -> KarsilamaEkrani(d)
                            is Ekran.Ana -> when (s) {
                                Sekme.Ozet -> OzetEkrani(d)
                                Sekme.Islemler -> IslemlerEkrani(d)
                                Sekme.Kisiler -> KisilerEkrani(d)
                                Sekme.Rapor -> RaporEkrani(d)
                                Sekme.Daha -> DahaEkrani(d)
                            }
                            is Ekran.IslemDuzen -> IslemDuzenEkrani(d, e)
                            is Ekran.KisiE -> KisiEkrani(d, e.kisiId, e.gonder)
                            is Ekran.Hesaplar -> HesaplarEkrani(d)
                            is Ekran.Stok -> StokEkrani(d)
                            is Ekran.Kategoriler -> KategorilerEkrani(d)
                            is Ekran.Ayarlar -> AyarlarEkrani(d)
                            is Ekran.Yaklasan -> YaklasanEkrani(d)
                            is Ekran.Calisanlar -> CalisanlarEkrani(d)
                            is Ekran.Tekrarlar -> TekrarlarEkrani(d)
                            is Ekran.Butce -> ButceEkrani(d)
                        }
                    }
                    // Yeni işlem düğmesi (Özet ve İşlemler sekmelerinde)
                    // (kolay görünümde Özet'te büyük düğmeler var; orada gizli)
                    if (d.ekran is Ekran.Ana && ((d.sekme == Sekme.Ozet && !d.kolay) || d.sekme == Sekme.Islemler)) {
                        ExtendedFloatingActionButton(
                            onClick = { d.git(Ekran.IslemDuzen(null)) },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
                            icon = { Icon(Icons.Rounded.Add, null) },
                            text = { Text(if (d.kolay) "Yeni kayıt" else "Yeni işlem", fontWeight = FontWeight.Bold) },
                        )
                    }
                    d.mesaj?.let { m ->
                        LaunchedEffect(m) { delay(2600); d.mesaj = null }
                        Snackbar(Modifier.align(Alignment.BottomCenter).padding(12.dp)) { Text(m) }
                    }
                }
                if (d.ekran is Ekran.Ana) {
                    Box(Modifier.fillMaxWidth()) { ReklamSeridi() }
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        Sekme.entries.forEach { s ->
                            NavigationBarItem(
                                selected = d.sekme == s, onClick = { d.sekme = s },
                                label = {
                                    Text(
                                        if (d.kolay) when (s) { Sekme.Ozet -> "Ana sayfa"; Sekme.Islemler -> "Kayıtlar"; Sekme.Kisiler -> "Kişiler"; Sekme.Rapor -> "Rapor"; Sekme.Daha -> "Diğer" }
                                        else if (s == Sekme.Kisiler) (if (d.isModu) "Cariler" else "Borçlar") else s.ad,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                                icon = {
                                    Icon(when (s) {
                                        Sekme.Ozet -> Icons.Rounded.Dashboard
                                        Sekme.Islemler -> Icons.AutoMirrored.Rounded.ReceiptLong
                                        Sekme.Kisiler -> Icons.Rounded.Groups
                                        Sekme.Rapor -> Icons.Rounded.BarChart
                                        Sekme.Daha -> Icons.Rounded.MoreHoriz
                                    }, null)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
