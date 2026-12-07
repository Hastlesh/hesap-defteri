package com.celikgames.hesapdefteri

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RaporEkrani(d: UygulamaDurum) {
    val r = d.donemAraligi(d.donem)
    val liste = d.aralikIslemleri(r)
    val (gelir, gider) = d.gelirGider(liste)
    val net = gelir - gider
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Baslik("Rapor", Modifier.weight(1f), 24.sp)
            // Seçili dönemin işlemleri Excel'de açılan tablo dosyası olarak
            androidx.compose.material3.TextButton({ d.excelPaylas(r, d.donem.name) }) { Text("📊 Excel", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            IconButton({ paylas(raporMetni(d, r, gelir, gider)) }) { Icon(Icons.Rounded.Share, "Raporu paylaş") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Donem.entries.forEach { p -> SecimHap(p.ad, d.donem == p) { d.donem = p } }
        }
        Soluk("${Tarih.noktali(r.first)} – ${Tarih.noktali(minOf(r.last, Tarih.bugun()))}", boyut = 13.sp)

        // Gelir - gider karşılaştırma
        Kart {
            Row {
                OzetSutun(Modifier.weight(1f), if (d.isModu) "Satış/Gelir" else "Gelir", Para.yaz(gelir), Renk.Gelir)
                OzetSutun(Modifier.weight(1f), if (d.isModu) "Alış/Gider" else "Gider", Para.yaz(gider), Renk.Gider)
            }
            Spacer(Modifier.height(12.dp))
            val enCok = maxOf(gelir, gider, 1)
            Cubuk(gelir.toFloat() / enCok, Renk.Gelir, yukseklik = 14.dp)
            Spacer(Modifier.height(6.dp))
            Cubuk(gider.toFloat() / enCok, Renk.Gider, yukseklik = 14.dp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (d.isModu) "Kâr / zarar" else "Kalan", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(Para.yaz(net, isaret = true), fontWeight = FontWeight.Black, fontSize = 20.sp, color = if (net >= 0) Renk.Gelir else Renk.Gider)
            }
            if (gelir > 0) Soluk("Gelirin %${(gider * 100 / gelir).coerceAtMost(999)}'ini harcadın.", boyut = 13.sp)
        }

        // Aylık grafik (son 6 ay)
        BolumBaslik("Son 6 ay")
        Kart { AylikGrafik(d) }

        // Kategoriler
        GiderKategorileri(d, liste.filter { it.tur == Tur.GIDER || it.personel == Personel.MAAS || it.personel == Personel.PRIM }, "Giderler kategoriye göre", Renk.Gider)
        GiderKategorileri(d, liste.filter { it.tur == Tur.GELIR }, if (d.isModu) "Satış/gelir kategoriye göre" else "Gelirler kategoriye göre", Renk.Gelir)

        // İş: en çok satan ürünler + en çok alacak
        if (d.isModu) {
            fun urunToplam(alis: Boolean) = liste.filter { it.personel == null && (if (alis) it.tur == Tur.GIDER || it.tur == Tur.ALDIM else it.tur == Tur.GELIR || it.tur == Tur.VERDIM) }
                .flatMap { it.kalemler }.groupBy { trKucuk(d.kalemAdi(it)) + "|" + d.fiyatBirimi(it) }
                .map { (_, k) -> Triple(d.kalemAdi(k.first()), "${miktarYaz(k.sumOf { it.olcuMiktar })} ${d.fiyatBirimi(k.first())}", k.sumOf { it.tutar }) }
                .sortedByDescending { it.third }.take(8)
            listOf(false to "En çok satan ürünler", true to "En çok alınan mal / malzeme").forEach { (alis, baslik) ->
                val l = urunToplam(alis)
                if (l.isNotEmpty()) {
                    BolumBaslik(baslik)
                    Kart {
                        val enCok = l.maxOf { it.third }.coerceAtLeast(1)
                        l.forEach { (ad, m, t) -> OranSatiri(ad, m, Para.yaz(t), t.toFloat() / enCok, if (alis) Renk.Borc else Renk.Alacak) }
                    }
                }
            }
            val alacaklilar = d.v.kisiler.map { it to d.kisiBakiye(it.id) }.filter { it.second > 0 }.sortedByDescending { it.second }.take(5)
            if (alacaklilar.isNotEmpty()) {
                BolumBaslik("En çok alacağın olanlar", "Tümü") { d.sekme = Sekme.Kisiler }
                Kart(ic = 10.dp) {
                    alacaklilar.forEach { (k, b) ->
                        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HarfYuvarlak(k.ad, Renk.Alacak, 34.dp); Spacer(Modifier.width(10.dp))
                            Text(k.ad, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(Para.yaz(b), color = Renk.Alacak, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GiderKategorileri(d: UygulamaDurum, liste: List<Islem>, baslik: String, renk: androidx.compose.ui.graphics.Color) {
    if (liste.isEmpty()) return
    val toplam = liste.sumOf { it.tutar }.coerceAtLeast(1)
    // çalışan maaş/primleri ayrı satır (kategori id'si -1)
    val gruplar = liste.groupBy { if (it.personel != null) -1 else it.kategoriId }.map { (id, l) -> id to l.sumOf { it.tutar } }.sortedByDescending { it.second }
    BolumBaslik(baslik)
    Kart {
        gruplar.forEach { (id, t) ->
            val k = d.kategori(id)
            val ad = if (id == -1) "👷 Çalışan maaş / prim" else "${k?.emoji ?: "📌"} ${k?.ad ?: "Kategorisiz"}"
            OranSatiri(ad, "%${t * 100 / toplam}", Para.yaz(t), t.toFloat() / gruplar.first().second.coerceAtLeast(1), if (k != null) Renk.kat(k.renk) else if (id == -1) Renk.Mor else renk)
        }
    }
}

@Composable
private fun OranSatiri(ad: String, alt: String, deger: String, oran: Float, renk: androidx.compose.ui.graphics.Color) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ad, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Soluk(alt, boyut = 12.sp); Spacer(Modifier.width(10.dp))
            Text(deger, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        Cubuk(oran, renk, yukseklik = 8.dp)
    }
}

@Composable
private fun AylikGrafik(d: UygulamaDurum) {
    val buAy = Tarih.ayNo(Tarih.bugun())
    val aylar = (5 downTo 0).map { buAy - it }
    val veriler = aylar.map { a -> d.gelirGider(d.ayIslemleri(a)) }
    val enCok = veriler.maxOf { maxOf(it.first, it.second) }.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        aylar.forEachIndexed { i, a ->
            val (g, c) = veriler[i]
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    GrafikCubuk(g.toFloat() / enCok, Renk.Gelir)
                    GrafikCubuk(c.toFloat() / enCok, Renk.Gider)
                }
                Spacer(Modifier.height(4.dp))
                Text(Tarih.AYLAR[a % 12].take(3), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (a == buAy) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 8.dp)) {
        Lejant("Gelir", Renk.Gelir); Lejant("Gider", Renk.Gider)
    }
}

@Composable
private fun GrafikCubuk(oran: Float, renk: androidx.compose.ui.graphics.Color) {
    val a by animateFloatAsState(oran.coerceIn(0f, 1f), tween(800))
    Box(Modifier.width(12.dp).fillMaxHeight(a.coerceAtLeast(0.02f)).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(renk))
}

@Composable
private fun Lejant(ad: String, renk: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(12.dp).height(12.dp).clip(RoundedCornerShape(3.dp)).background(renk)); Spacer(Modifier.width(6.dp)); Soluk(ad, boyut = 12.sp)
    }
}

private fun raporMetni(d: UygulamaDurum, r: IntRange, gelir: Long, gider: Long): String = buildString {
    appendLine("📒 ${d.v.ayar.ad.ifBlank { "Hesap Defteri" }} — ${d.donem.ad} raporu")
    appendLine("${Tarih.noktali(r.first)} – ${Tarih.noktali(minOf(r.last, Tarih.bugun()))}")
    appendLine("Gelir: ${Para.yaz(gelir, kurusGoster = true)}")
    appendLine("Gider: ${Para.yaz(gider, kurusGoster = true)}")
    appendLine("Net: ${Para.yaz(gelir - gider, isaret = true, kurusGoster = true)}")
    appendLine("Toplam bakiye: ${Para.yaz(d.toplamBakiye(), kurusGoster = true)}")
    if (d.toplamAlacak() > 0) appendLine("Alacak: ${Para.yaz(d.toplamAlacak(), kurusGoster = true)}")
    if (d.toplamBorc() > 0) appendLine("Borç: ${Para.yaz(d.toplamBorc(), kurusGoster = true)}")
}
