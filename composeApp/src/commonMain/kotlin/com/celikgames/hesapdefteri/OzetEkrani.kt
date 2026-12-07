package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OzetEkrani(d: UygulamaDurum) {
    val bugun = Tarih.bugun()
    val ay = Tarih.ayNo(bugun)
    val (gelir, gider) = d.gelirGider(d.ayIslemleri(ay))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Soluk(Tarih.uzun(bugun), boyut = 13.sp)
                Baslik(d.v.ayar.ad.ifBlank { if (d.isModu) "İşletmem" else "Defterim" }, boyut = 24.sp)
            }
            Etiket(if (d.isModu) "🏪 İş" else "🏠 Ev", if (d.isModu) Renk.Alacak else Renk.Zumrut)
        }

        val kolay = d.kolay
        if (kolay) KolayYardimKarti(d)

        // Büyük bakiye kartı
        GecisKart(if (d.isModu) Renk.isGecis else Renk.anaGecis, onClick = if (kolay) ({ d.git(Ekran.Hesaplar) }) else null) {
            Text(if (kolay) (if (d.isModu) "Kasadaki ve bankadaki param" else "Elimdeki param") else "Toplam bakiye", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            Text(Para.yaz(d.toplamBakiye()), color = Color.White, fontWeight = FontWeight.Black, fontSize = 34.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OzetKutu(Modifier.weight(1f), if (kolay) "Bu ay giren" else if (d.isModu) "Bu ay satış/gelir" else "Bu ay gelir", Para.yaz(gelir), "↑")
                OzetKutu(Modifier.weight(1f), if (kolay) "Bu ay çıkan" else if (d.isModu) "Bu ay alış/gider" else "Bu ay gider", Para.yaz(gider), "↓")
            }
            Spacer(Modifier.height(8.dp))
            val net = gelir - gider
            Text(
                if (kolay) (if (net >= 0) "👍 Bu ay ${Para.yaz(net)} artıdasın" else "👎 Bu ay ${Para.yaz(-net)} eksidesin")
                else "${Tarih.AYLAR[(ay % 12)]} sonucu: ${Para.yaz(net, isaret = true)}",
                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            )
        }

        // Hızlı ekleme
        if (kolay) KolayAnaDugmeler(d)
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HizliDugme(Modifier.weight(1f), "➖", "Gider", Renk.Gider) { d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER))) }
            HizliDugme(Modifier.weight(1f), "➕", if (d.isModu) "Satış" else "Gelir", Renk.Gelir) { d.git(Ekran.IslemDuzen(null, bos(Tur.GELIR))) }
            HizliDugme(Modifier.weight(1f), "📤", if (d.isModu) "Veresiye" else "Verdim", Renk.Alacak) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM))) }
            HizliDugme(Modifier.weight(1f), "📥", if (d.isModu) "Tahsilat" else "Aldım", Renk.Borc) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(hesapId = if (d.isModu) d.v.hesaplar.firstOrNull()?.id else null))) }
        }

        // Alacak / borç
        val alacak = d.toplamAlacak(); val borc = d.toplamBorc()
        if (alacak != 0L || borc != 0L || d.isModu) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kart(Modifier.weight(1f), onClick = { d.sekme = Sekme.Kisiler }) {
                    Soluk(if (kolay) "Bana borçlu olanlar" else if (d.isModu) "Müşteri alacağı" else "Alacağım", boyut = 13.sp)
                    Text(Para.yaz(alacak), color = Renk.Alacak, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    if (kolay) Soluk("Alacağım para", boyut = 11.5.sp)
                }
                Kart(Modifier.weight(1f), onClick = { d.sekme = Sekme.Kisiler }) {
                    Soluk(if (kolay) "Benim borçlarım" else if (d.isModu) "Tedarikçi borcu" else "Borcum", boyut = 13.sp)
                    Text(Para.yaz(borc), color = Renk.Borc, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    if (kolay) Soluk("Ödeyeceğim para", boyut = 11.5.sp)
                }
            }
        }

        // Kritik stok
        if (d.isModu) {
            val azalan = d.v.urunler.filter { it.kritik > 0 && d.stok(it) <= it.kritik }
            if (azalan.isNotEmpty()) Kart(onClick = { d.git(Ekran.Stok) }, renk = Renk.Borc.copy(alpha = 0.14f)) {
                Text("⚠️ Stoku azalan ${azalan.size} ürün", fontWeight = FontWeight.Bold)
                Soluk(azalan.take(4).joinToString(", ") { "${it.ad} (${miktarYaz(d.stok(it))} ${it.birim})" }, boyut = 13.sp)
            }
        }

        // Aylık bütçe (sınır konmuşsa)
        ButceKarti(d)

        // Hesaplar (kolay görünümde gizli: büyük karta dokununca açılır)
        if (!kolay) BolumBaslik("Hesaplarım", "Düzenle") { d.git(Ekran.Hesaplar) }
        if (!kolay) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            d.v.hesaplar.filter { !it.arsiv }.forEach { h ->
                Column(Modifier.width(150.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).clickable { d.git(Ekran.Hesaplar) }.padding(14.dp)) {
                    Text("${h.tur.emoji} ${h.ad}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val b = d.bakiye(h)
                    Text(Para.yaz(b), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = if (b < 0) Renk.Gider else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Yaklaşan
        val yaklasan = d.yaklasanlar()
        if (yaklasan.isNotEmpty()) {
            BolumBaslik("Yaklaşan ödemeler", "Tümü (${yaklasan.size})") { d.git(Ekran.Yaklasan) }
            Kart(ic = 10.dp) {
                yaklasan.take(3).forEach { i ->
                    val gecikti = i.gun < bugun
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { IslemSatiri(d, i, tarihGoster = true) { d.git(Ekran.IslemDuzen(i)) } }
                        if (gecikti) Etiket("Gecikti", Renk.Gider)
                    }
                }
            }
        }

        // Son işlemler
        BolumBaslik(if (kolay) "Son yazdıklarım" else "Son işlemler", "Tümü") { d.sekme = Sekme.Islemler }
        val son = d.v.islemler.filter { !it.planli }.sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }.thenByDescending { it.id }).take(8)
        if (son.isEmpty()) Kart { BosDurum("🧾", if (kolay) "Henüz bir şey yazmadın" else "Henüz işlem yok", if (kolay) "Yukarıdaki büyük düğmelerden birine bas, tutarı yaz, Kaydet." else "Sağ alttaki \"Yeni işlem\" ile ilk gelir ya da giderini ekle.") }
        else Kart(ic = 10.dp) { son.forEach { i -> IslemSatiri(d, i, tarihGoster = true) { d.git(Ekran.IslemDuzen(i)) } } }
        Spacer(Modifier.height(90.dp))
    }
}

fun bos(t: Tur) = Islem(0, t, 0, Tarih.bugun(), Tarih.simdiDakika())

@Composable
private fun OzetKutu(modifier: Modifier, baslik: String, deger: String, ok: String) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)).padding(12.dp)) {
        Text("$ok $baslik", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(deger, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1)
    }
}

@Composable
private fun HizliDugme(modifier: Modifier, emoji: String, ad: String, renk: Color, tik: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).clickable(onClick = tik).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmojiKutu(emoji, renk.copy(alpha = 0.14f), 40.dp)
        Spacer(Modifier.height(4.dp))
        Text(ad, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
