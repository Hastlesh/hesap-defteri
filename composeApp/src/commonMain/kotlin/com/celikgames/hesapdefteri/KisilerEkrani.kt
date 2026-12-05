package com.celikgames.hesapdefteri

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class KisiFiltre(val ad: String) { Hepsi("Hepsi"), Alacak("Alacaklarım"), Borc("Borçlarım"), Musteri("Müşteriler"), Tedarikci("Tedarikçiler") }

@Composable
fun KisilerEkrani(d: UygulamaDurum) {
    var ara by remember { mutableStateOf("") }
    var filtre by remember { mutableStateOf(KisiFiltre.Hepsi) }
    var yeni by remember { mutableStateOf(false) }
    val q = trKucuk(ara.trim())
    val liste = d.v.kisiler.map { it to d.kisiBakiye(it.id) }.filter { (k, b) ->
        (q.isEmpty() || trKucuk(k.ad).contains(q) || k.tel.contains(q)) && when (filtre) {
            KisiFiltre.Hepsi -> true; KisiFiltre.Alacak -> b > 0; KisiFiltre.Borc -> b < 0
            KisiFiltre.Musteri -> k.tur == KisiTuru.MUSTERI; KisiFiltre.Tedarikci -> k.tur == KisiTuru.TEDARIKCI
        }
    }.sortedWith(compareByDescending<Pair<Kisi, Long>> { kotlin.math.abs(it.second) }.thenBy { trKucuk(it.first.ad) })

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Baslik(if (d.isModu) "Cari hesaplar" else "Borç / Alacak", Modifier.weight(1f), 24.sp)
                IconButton({ yeni = true }) { Icon(Icons.Rounded.PersonAdd, "Kişi ekle", tint = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kart(Modifier.weight(1f)) { Soluk("Toplam alacak", boyut = 13.sp); Text(Para.yaz(d.toplamAlacak()), color = Renk.Alacak, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
                Kart(Modifier.weight(1f)) { Soluk("Toplam borç", boyut = 13.sp); Text(Para.yaz(d.toplamBorc()), color = Renk.Borc, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            }
        }
        item { OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ara: ad ya da telefon") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KisiFiltre.entries.filter { d.isModu || (it != KisiFiltre.Musteri && it != KisiFiltre.Tedarikci) }.forEach { f -> SecimHap(f.ad, filtre == f) { filtre = f } }
            }
        }
        if (liste.isEmpty()) item {
            Kart { BosDurum("👥", if (d.v.kisiler.isEmpty()) "Henüz kimse yok" else "Sonuç yok", if (d.isModu) "Müşteri ve tedarikçilerini ekle; veresiye satış, tahsilat ve ödemeleri takip et." else "Borç verdiğin ya da borçlu olduğun kişileri ekle; kim kime ne kadar borçlu, unutma.") }
        }
        items(liste, key = { it.first.id }) { (k, b) ->
            Kart(onClick = { d.git(Ekran.KisiE(k.id)) }, ic = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HarfYuvarlak(k.ad, if (k.tur == KisiTuru.TEDARIKCI) Renk.Borc else Renk.Alacak)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(k.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Soluk(listOf(if (d.isModu) k.tur.ad else "", k.tel).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" }, boyut = 12.5.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Para.yaz(kotlin.math.abs(b)), fontWeight = FontWeight.ExtraBold, color = when { b > 0 -> Renk.Alacak; b < 0 -> Renk.Borc; else -> MaterialTheme.colorScheme.onSurfaceVariant })
                        Soluk(when { b > 0 -> "alacak"; b < 0 -> "borç"; else -> "kapalı" }, boyut = 12.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    if (yeni) KisiDuzenPencere(d, null) { yeni = false }
}

@Composable
fun KisiEkrani(d: UygulamaDurum, kisiId: Int) {
    val k = d.kisi(kisiId) ?: run { d.kapat(); return }
    var duzen by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    val b = d.kisiBakiye(k.id)
    val hareketler = d.v.islemler.filter { it.kisiId == k.id }.sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }.thenByDescending { it.id })
    Column(Modifier.fillMaxSize()) {
        UstCubuk(k.ad, { d.kapat() }) {
            IconButton({ paylas(hatirlatma(d, k, b)) }) { Icon(Icons.Rounded.Share, "Hatırlat / paylaş") }
            IconButton({ duzen = true }) { Icon(Icons.Rounded.Edit, "Düzenle") }
            IconButton({ silSor = true }) { Icon(Icons.Rounded.DeleteOutline, "Sil", tint = Renk.Gider) }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GecisKart(if (b < 0) androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF7B267), Color(0xFFE8590C))) else Renk.isGecis) {
                    Text(when { b > 0 -> "Sana borçlu"; b < 0 -> "Sen borçlusun"; else -> "Hesap kapalı" }, color = Color.White.copy(alpha = 0.85f))
                    Text(Para.yaz(kotlin.math.abs(b)), color = Color.White, fontWeight = FontWeight.Black, fontSize = 34.sp)
                    val ek = listOf(if (d.isModu) k.tur.ad else "", k.tel, k.not).filter { it.isNotBlank() }
                    if (ek.isNotEmpty()) Text(ek.joinToString(" · "), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                    KucukIslem(Modifier.weight(1f), "📤", if (d.isModu) "Veresiye sat" else "Verdim", Renk.Alacak) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id))) }
                    KucukIslem(Modifier.weight(1f), "💵", if (d.isModu) "Tahsilat" else "Geri aldım", Renk.Gelir) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, hesapId = kasa))) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                    KucukIslem(Modifier.weight(1f), "📥", if (d.isModu) "Veresiye al" else "Aldım", Renk.Borc) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id))) }
                    KucukIslem(Modifier.weight(1f), "💸", if (d.isModu) "Ödeme yap" else "Ödedim", Renk.Gider) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id, hesapId = kasa))) }
                }
            }
            item { BolumBaslik("Hareketler (${hareketler.size})") }
            if (hareketler.isEmpty()) item { Kart { BosDurum("📝", "Henüz hareket yok", "Yukarıdaki düğmelerle verdiğin ya da aldığın tutarı kaydet.") } }
            else item { Kart(ic = 8.dp) { hareketler.forEach { i -> IslemSatiri(d, i, tarihGoster = true) { d.git(Ekran.IslemDuzen(i)) } } } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (duzen) KisiDuzenPencere(d, k) { duzen = false }
    if (silSor) AlertDialog(
        onDismissRequest = { silSor = false },
        title = { Text("${k.ad} silinsin mi?") },
        text = { Text("Bu kişiye ait ${hareketler.count { it.tur == Tur.VERDIM || it.tur == Tur.ALDIM }} borç/alacak hareketi de silinecek. Geri alınamaz.") },
        confirmButton = { TextButton({ silSor = false; d.kisiSil(k.id); d.kapat() }) { Text("Sil", color = Renk.Gider) } },
        dismissButton = { TextButton({ silSor = false }) { Text("Vazgeç") } },
    )
}

private fun hatirlatma(d: UygulamaDurum, k: Kisi, b: Long): String {
    val kim = d.v.ayar.ad.ifBlank { "" }
    return when {
        b > 0 -> "Merhaba ${k.ad}, ${Tarih.noktali(Tarih.bugun())} itibarıyla hesabınızda ${Para.yaz(b, kurusGoster = true)} borç görünmektedir. Uygun olduğunuzda ödemenizi rica ederiz.${if (kim.isNotBlank()) "\n$kim" else ""}"
        b < 0 -> "Merhaba ${k.ad}, ${Tarih.noktali(Tarih.bugun())} itibarıyla size ${Para.yaz(-b, kurusGoster = true)} borcum görünüyor.${if (kim.isNotBlank()) "\n$kim" else ""}"
        else -> "Merhaba ${k.ad}, hesabımız kapalıdır, borç/alacak yoktur. Teşekkürler!"
    }
}

@Composable
private fun KucukIslem(modifier: Modifier, emoji: String, ad: String, renk: Color, tik: () -> Unit) {
    Kart(modifier, onClick = tik, ic = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiKutu(emoji, renk.copy(alpha = 0.14f), 36.dp); Spacer(Modifier.width(8.dp))
            Text(ad, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = renk)
        }
    }
}

@Composable
fun KisiDuzenPencere(d: UygulamaDurum, k: Kisi?, kapat: () -> Unit) {
    var ad by remember { mutableStateOf(k?.ad ?: "") }
    var tel by remember { mutableStateOf(k?.tel ?: "") }
    var not by remember { mutableStateOf(k?.not ?: "") }
    var tur by remember { mutableStateOf(k?.tur ?: if (d.isModu) KisiTuru.MUSTERI else KisiTuru.DIGER) }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (k == null) "Yeni kişi" else "Kişiyi düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.take(40) }, singleLine = true, label = { Text("Ad soyad / firma") })
                OutlinedTextField(tel, { tel = it.filter { c -> c.isDigit() || c in "+ ()-" }.take(20) }, singleLine = true, label = { Text("Telefon (isteğe bağlı)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                OutlinedTextField(not, { not = it.take(100) }, singleLine = true, label = { Text("Not (isteğe bağlı)") })
                if (d.isModu) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { KisiTuru.entries.forEach { t -> SecimHap(t.ad, tur == t) { tur = t } } }
            }
        },
        confirmButton = { TextButton({ if (ad.isNotBlank()) { d.kisiKaydet(Kisi(k?.id ?: 0, ad.trim(), tel.trim(), not.trim(), tur)); kapat() } }) { Text("Kaydet") } },
        dismissButton = { TextButton(kapat) { Text("Vazgeç") } },
    )
}
