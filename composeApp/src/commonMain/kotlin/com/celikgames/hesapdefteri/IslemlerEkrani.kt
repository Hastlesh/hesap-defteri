package com.celikgames.hesapdefteri

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Filtre(val ad: String) { Hepsi("Hepsi"), Gelir("Gelir"), Gider("Gider"), Kisi("Veresiye / Borç"), Transfer("Transfer") }

@Composable
fun IslemlerEkrani(d: UygulamaDurum) {
    var ara by remember { mutableStateOf("") }
    var filtre by remember { mutableStateOf(Filtre.Hepsi) }
    val tum = d.ayIslemleri(d.ay)
    val (gelir, gider) = d.gelirGider(tum)
    val q = trKucuk(ara.trim())
    val liste = tum.filter { i ->
        when (filtre) {
            Filtre.Hepsi -> true; Filtre.Gelir -> i.tur == Tur.GELIR; Filtre.Gider -> i.tur == Tur.GIDER
            Filtre.Kisi -> i.tur == Tur.VERDIM || i.tur == Tur.ALDIM; Filtre.Transfer -> i.tur == Tur.TRANSFER
        } && (q.isEmpty() || trKucuk(d.islemBaslik(i) + " " + d.islemAlt(i)).contains(q) || Para.yaz(i.tutar).contains(q))
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ d.ay -= 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Önceki ay") }
                Text(Tarih.ayAdi(d.ay), Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                IconButton({ d.ay += 1 }, enabled = d.ay < Tarih.ayNo(Tarih.bugun()) + 12) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Sonraki ay") }
            }
        }
        item {
            Kart {
                Row {
                    OzetSutun(Modifier.weight(1f), "Gelir", Para.yaz(gelir), Renk.Gelir)
                    OzetSutun(Modifier.weight(1f), "Gider", Para.yaz(gider), Renk.Gider)
                    OzetSutun(Modifier.weight(1f), "Net", Para.yaz(gelir - gider, isaret = true), if (gelir >= gider) Renk.Gelir else Renk.Gider)
                }
            }
        }
        item {
            OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ara: kategori, kişi, not, tutar") }, leadingIcon = { Icon(Icons.Rounded.Search, null) })
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Filtre.entries.forEach { f -> SecimHap(f.ad, filtre == f) { filtre = f } }
            }
        }
        if (liste.isEmpty()) item { Kart { BosDurum("🗓️", "Bu ayda işlem yok", if (q.isNotEmpty() || filtre != Filtre.Hepsi) "Aramayı ya da filtreyi değiştir." else "\"Yeni işlem\" ile ekleyebilirsin.") } }
        liste.groupBy { it.gun }.forEach { (gun, gunluk) ->
            item(key = "g$gun") {
                val net = gunluk.sumOf { if (it.tur == Tur.GELIR || it.tur == Tur.GIDER) d.isaretliTutar(it) else 0L }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Tarih.goreli(gun).let { if (it == Tarih.kisa(gun)) Tarih.uzun(gun) else "$it · ${Tarih.kisa(gun)}" }, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (net != 0L) Text(Para.yaz(net, isaret = true), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (net > 0) Renk.Gelir else Renk.Gider)
                }
            }
            item(key = "l$gun") { Kart(ic = 8.dp) { gunluk.forEach { i -> IslemSatiri(d, i) { d.git(Ekran.IslemDuzen(i)) } } } }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

@Composable
fun OzetSutun(modifier: Modifier, baslik: String, deger: String, renk: androidx.compose.ui.graphics.Color) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Soluk(baslik, boyut = 13.sp)
        Text(deger, color = renk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1)
    }
}
