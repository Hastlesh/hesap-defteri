package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.verticalScroll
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

private enum class KisiFiltre(val ad: String) { Hepsi("Hepsi"), Alacak("Alacaklarım"), Borc("Borçlarım"), Musteri("Müşteriler"), Tedarikci("Tedarikçiler"), Calisan("Çalışanlar") }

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
            KisiFiltre.Calisan -> k.calisan
        }
    }.sortedWith(compareByDescending<Pair<Kisi, Long>> { kotlin.math.abs(it.second) }.thenBy { trKucuk(it.first.ad) })

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Baslik(if (d.kolay) (if (d.isModu) "Müşteri ve tedarikçiler" else "Kim kime borçlu?") else if (d.isModu) "Cari hesaplar" else "Borç / Alacak", Modifier.weight(1f), 24.sp)
                IconButton({ yeni = true }) { Icon(Icons.Rounded.PersonAdd, "Kişi ekle", tint = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kart(Modifier.weight(1f)) { Soluk(if (d.kolay) "Bana borçlu olanlar" else "Toplam alacak", boyut = 13.sp); Text(Para.yaz(d.toplamAlacak()), color = Renk.Alacak, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
                Kart(Modifier.weight(1f)) { Soluk(if (d.kolay) "Benim borçlarım" else "Toplam borç", boyut = 13.sp); Text(Para.yaz(d.toplamBorc()), color = Renk.Borc, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            }
        }
        if (d.kolay && d.v.kisiler.isNotEmpty()) item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Soluk("Birine dokun: ne verdin, ne aldın, hepsi orada.", boyut = 13.sp, modifier = Modifier.weight(1f))
                SecimHap("➕ Kişi ekle", false) { yeni = true }
            }
        }
        item { OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ara: ad ya da telefon") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KisiFiltre.entries.filter {
                    when (it) {
                        KisiFiltre.Musteri, KisiFiltre.Tedarikci -> d.isModu
                        KisiFiltre.Calisan -> d.v.kisiler.any { k -> k.calisan }
                        else -> true
                    }
                }.forEach { f -> SecimHap(f.ad, filtre == f) { filtre = f } }
            }
        }
        if (liste.isEmpty()) item {
            Kart { BosDurum("👥", if (d.v.kisiler.isEmpty()) "Henüz kimse yok" else "Sonuç yok", if (d.isModu) "Müşteri ve tedarikçilerini ekle; veresiye satış, tahsilat ve ödemeleri takip et." else "Borç verdiğin ya da borçlu olduğun kişileri ekle; kim kime ne kadar borçlu, unutma.") }
        }
        items(liste, key = { it.first.id }) { (k, b) ->
            Kart(onClick = { d.git(Ekran.KisiE(k.id)) }, ic = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HarfYuvarlak(k.ad, when (k.tur) { KisiTuru.TEDARIKCI -> Renk.Borc; KisiTuru.CALISAN -> Renk.Mor; else -> Renk.Alacak })
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(k.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Soluk(listOf(if (d.isModu || k.calisan) k.tur.ad else "", k.tel).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" }, boyut = 12.5.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Para.yaz(kotlin.math.abs(b)), fontWeight = FontWeight.ExtraBold, color = when { b > 0 -> Renk.Alacak; b < 0 -> Renk.Borc; else -> MaterialTheme.colorScheme.onSurfaceVariant })
                        Soluk(
                            if (d.kolay) when { b > 0 -> if (k.calisan) "avans verdin" else "sana borçlu"; b < 0 -> if (k.calisan) "ödeyeceksin" else "sen borçlusun"; else -> "borç yok" }
                            else when { b > 0 -> if (k.calisan) "avans" else "alacak"; b < 0 -> if (k.calisan) "ödenecek" else "borç"; else -> "kapalı" },
                            boyut = 12.sp,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    if (yeni) KisiDuzenPencere(d, null) { yeni = false }
}

@Composable
fun KisiEkrani(d: UygulamaDurum, kisiId: Int, gonderBasla: Boolean = false) {
    val k = d.kisi(kisiId) ?: run { d.kapat(); return }
    var duzen by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    var gonder by remember { mutableStateOf(gonderBasla) }
    var ayGeriSor by remember { mutableStateOf(false) }
    var gunYaz by remember { mutableStateOf(false) }
    val b = d.kisiBakiye(k.id)
    val hareketler = d.v.islemler.filter { it.kisiId == k.id }.sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }.thenByDescending { it.id })
    Column(Modifier.fillMaxSize()) {
        UstCubuk(k.ad, { d.kapat() }) {
            IconButton({ gonder = true }) { Icon(Icons.Rounded.Share, "PDF / WhatsApp ile gönder") }
            IconButton({ duzen = true }) { Icon(Icons.Rounded.Edit, "Düzenle") }
            IconButton({ silSor = true }) { Icon(Icons.Rounded.DeleteOutline, "Sil", tint = Renk.Gider) }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GecisKart(if (b < 0) androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF7B267), Color(0xFFE8590C))) else Renk.isGecis) {
                    val baslik = if (k.calisan) when { b > 0 -> "Avans fazlası (sana borçlu)"; b < 0 -> if (k.ucretTipi == UcretTipi.AYLIK) "Ödenecek maaş" else "Ödenecek ücret"; else -> "Hesap kapalı" }
                        else when { b > 0 -> "Sana borçlu"; b < 0 -> "Sen borçlusun"; else -> "Hesap kapalı" }
                    Text(baslik, color = Color.White.copy(alpha = 0.85f))
                    Text(Para.yaz(kotlin.math.abs(b)), color = Color.White, fontWeight = FontWeight.Black, fontSize = 34.sp)
                    val ek = if (k.calisan) listOf(d.ucretOzet(k), "bu ay avans ${Para.yaz(d.buAyAvans(k.id))}", k.tel)
                        else listOf(if (d.isModu) k.tur.ad else "", k.tel, k.not)
                    if (ek.any { it.isNotBlank() }) Text(ek.filter { it.isNotBlank() }.joinToString(" · "), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
            // İleri tarihli kayıt uyarısı (takvimde ay yanlış seçilince)
            val ileri = d.ileriTarihliler(k.id)
            if (ileri.isNotEmpty()) item {
                Kart(ic = 12.dp, renk = Renk.Gider.copy(alpha = 0.1f)) {
                    Text("⚠️ ${ileri.size} kayıt ileri tarihli", fontWeight = FontWeight.Bold, color = Renk.Gider)
                    Soluk("${ileri.joinToString(", ") { Tarih.noktali(it.gun) }} — bugünden sonra. Takvimde ay yanlış seçilmiş olabilir; bu yüzden sıra karışık görünüyor.", boyut = 13.sp)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecimHap("Bir ay geriye al", true, Renk.Gider) { ayGeriSor = true }
                    }
                    Soluk("Ya da kayda dokunup tarihini tek tek düzelt.", boyut = 12.sp)
                }
            }
            // WhatsApp / PDF kısa yolu
            item {
                Kart(onClick = { gonder = true }, ic = 12.dp, renk = Renk.Gelir.copy(alpha = 0.1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiKutu("📄", Renk.Gelir.copy(alpha = 0.18f), 38.dp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (d.kolay) "Hesabını ona gönder" else "Ekstre gönder", fontWeight = FontWeight.Bold, color = Renk.Gelir)
                            Soluk(
                                if (d.kolay) "Ne kadar borçlu olduğunu WhatsApp'tan yolla"
                                else if (whatsappNo(k.tel) != null) "PDF ya da mesaj olarak doğrudan WhatsApp'tan" else "PDF hazırla, WhatsApp'tan ya da başka yolla gönder",
                                boyut = 12.5.sp,
                            )
                        }
                    }
                }
            }
            if (k.calisan) item {
                val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KucukIslem(Modifier.weight(1f), "💸", "Avans ver", Renk.Gider) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id, hesapId = kasa, personel = Personel.AVANS))) }
                    KucukIslem(Modifier.weight(1f), "✅", if (k.ucretTipi == UcretTipi.AYLIK) "Maaş öde" else "Ücret öde", Renk.Gelir) {
                        d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id, hesapId = kasa, tutar = (-b).coerceAtLeast(0), personel = Personel.ODEME)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (k.ucretTipi) {
                        UcretTipi.GUNLUK -> KucukIslem(Modifier.weight(1f), "☀️", "Gün yaz", Renk.Mor) { gunYaz = true }
                        UcretTipi.HAFTALIK -> KucukIslem(Modifier.weight(1f), "📆", "Haftalık yaz", Renk.Mor) {
                            d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, tutar = k.maas, not = "${d.haftaAdi()} ücreti", personel = Personel.MAAS)))
                        }
                        UcretTipi.AYLIK -> KucukIslem(Modifier.weight(1f), "🗓️", "Maaş yaz", Renk.Mor) {
                            d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, tutar = k.maas, not = "${Tarih.ayAdi(Tarih.ayNo(Tarih.bugun()))} maaşı", personel = Personel.MAAS)))
                        }
                    }
                    KucukIslem(Modifier.weight(1f), "🎁", "Prim / ek", Renk.Borc) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, personel = Personel.PRIM))) }
                }
                Spacer(Modifier.height(6.dp))
                Soluk(when (k.ucretTipi) {
                    UcretTipi.GUNLUK -> "Çalıştığı günleri \"Gün yaz\" ile işle (yarım gün de olur); verdiğin avanslar kendiliğinden düşülür, kalanı \"Ücret öde\" ile ödersin."
                    UcretTipi.HAFTALIK -> "Hafta sonunda \"Haftalık yaz\" ile ücretini hesabına işle; avanslar kendiliğinden düşülür, kalanı \"Ücret öde\" ile ödersin."
                    UcretTipi.AYLIK -> "Ay sonunda \"Maaş yaz\" ile maaşı hesabına işle; verdiğin avanslar kendiliğinden düşülür, kalanı \"Maaş öde\" ile ödersin."
                }, boyut = 12.5.sp)
            } else if (d.kolay && !d.isModu) item {
                // Ev, kolay görünüm: üstte para el değiştirenler, altta yalnız borç yazılanlar
                val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                Text("Ne oldu?", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp); Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KucukIslem(Modifier.weight(1f), "📤", "Ona para verdim", Renk.Alacak) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id, hesapId = kasa))) }
                    KucukIslem(Modifier.weight(1f), "📥", "Ondan para aldım", Renk.Gelir) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, hesapId = kasa))) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KucukIslem(Modifier.weight(1f), "📝", "Ona borç yazdım", Renk.Alacak) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id))) }
                    KucukIslem(Modifier.weight(1f), "📝", "Bana borç yazıldı", Renk.Borc) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id))) }
                }
                Spacer(Modifier.height(6.dp))
                Soluk("Üstteki düğmeler: para cebinden çıktı ya da cebine girdi (borç verdin, borcunu ödedin…). Alttakiler: para değişmedi, sadece borç yazıldı (ör. eşya verdin).", boyut = 12.5.sp)
            } else item {
                val kolay = d.kolay
                if (kolay) { Text("Ne oldu?", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp); Spacer(Modifier.height(8.dp)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                    KucukIslem(Modifier.weight(1f), "📤", if (kolay) (if (d.isModu) "Veresiye verdim" else "Ona verdim") else if (d.isModu) "Veresiye sat" else "Verdim", Renk.Alacak) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id))) }
                    KucukIslem(Modifier.weight(1f), "💵", if (kolay) "Bana ödedi" else if (d.isModu) "Tahsilat" else "Geri aldım", Renk.Gelir) { d.git(Ekran.IslemDuzen(null, bos(Tur.ALDIM).copy(kisiId = k.id, hesapId = kasa))) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
                    KucukIslem(Modifier.weight(1f), "📥", if (k.tur == KisiTuru.TEDARIKCI) "Mal aldım" else if (kolay) (if (d.isModu) "Veresiye aldım" else "Ondan aldım") else if (d.isModu) "Veresiye al" else "Aldım", Renk.Borc) {
                        // tedarikçiden alışta birimli hesap satırı hazır açılır (kg × fiyat…)
                        val on = bos(Tur.ALDIM).copy(kisiId = k.id)
                        d.git(Ekran.IslemDuzen(null, if (k.tur == KisiTuru.TEDARIKCI) on.copy(kalemler = listOf(bosKalem(d, k.id))) else on))
                    }
                    KucukIslem(Modifier.weight(1f), "💸", if (kolay) "Ben ödedim" else if (d.isModu) "Ödeme yap" else "Ödedim", Renk.Gider) { d.git(Ekran.IslemDuzen(null, bos(Tur.VERDIM).copy(kisiId = k.id, hesapId = kasa))) }
                }
                if (kolay) {
                    Spacer(Modifier.height(6.dp))
                    Soluk("Üstteki iki düğme: o sana borçlanır ya da borcunu öder. Alttaki iki düğme: sen borçlanırsın ya da borcunu ödersin.", boyut = 12.5.sp)
                }
            }
            // Bu kişiden alınan / verilen ürünler: son fiyat, fiyat değişimi, toplam miktar
            if (!k.calisan) {
                val alinan = d.kisiUrunleri(k.id, true)
                val verilen = d.kisiUrunleri(k.id, false)
                listOf(true to alinan, false to verilen).sortedBy { if (k.tur == KisiTuru.TEDARIKCI) !it.first else it.first }.forEach { (alis, liste) ->
                    if (liste.isNotEmpty()) {
                        item { BolumBaslik(if (alis) "Aldığın ürünler (${liste.size})" else "Verdiğin / sattığın ürünler (${liste.size})") }
                        item { Kart(ic = 8.dp) { liste.take(12).forEach { UrunOzetSatiri(d, k, it, alis) } } }
                    }
                }
            }
            item { BolumBaslik(if (d.kolay) "Geçmiş (${hareketler.size})" else "Hareketler (${hareketler.size})") }
            if (hareketler.isEmpty()) item { Kart { BosDurum("📝", "Henüz hareket yok", "Yukarıdaki düğmelerle verdiğin ya da aldığın tutarı kaydet.") } }
            else item { Kart(ic = 8.dp) { hareketler.forEach { i -> IslemSatiri(d, i, tarihGoster = true) { d.git(Ekran.IslemDuzen(i)) } } } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (duzen) KisiDuzenPencere(d, k) { duzen = false }
    if (gunYaz) GunYazPencere(d, k) { gunYaz = false }
    if (gonder) GonderPencere(d, k, kapat = { gonder = false }, telefonEkle = { gonder = false; duzen = true })
    if (ayGeriSor) {
        val ileri = d.ileriTarihliler(k.id)
        AlertDialog(
            onDismissRequest = { ayGeriSor = false },
            title = { Text("Tarihler bir ay geri alınsın mı?") },
            text = { Text(ileri.joinToString("\n") { "${Tarih.noktali(it.gun)} → ${Tarih.noktali(d.birAyGeri(it.gun))}  ·  ${Para.yaz(it.tutar)}" }) },
            confirmButton = { TextButton({ ayGeriSor = false; d.tarihleriBirAyGeriAl(ileri.map { it.id }.toSet()) }) { Text("Düzelt") } },
            dismissButton = { TextButton({ ayGeriSor = false }) { Text("Vazgeç") } },
        )
    }
    if (silSor) AlertDialog(
        onDismissRequest = { silSor = false },
        title = { Text("${k.ad} silinsin mi?") },
        text = { Text("Bu kişiye ait ${hareketler.count { it.tur == Tur.VERDIM || it.tur == Tur.ALDIM }} borç/alacak hareketi de silinecek. Geri alınamaz.") },
        confirmButton = { TextButton({ silSor = false; d.kisiSil(k.id); d.kapat() }) { Text("Sil", color = Renk.Gider) } },
        dismissButton = { TextButton({ silSor = false }) { Text("Vazgeç") } },
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KisiDuzenPencere(d: UygulamaDurum, k: Kisi?, varsayilan: KisiTuru? = null, kapat: () -> Unit) {
    var ad by remember { mutableStateOf(k?.ad ?: "") }
    var tel by remember { mutableStateOf(k?.tel ?: "") }
    var not by remember { mutableStateOf(k?.not ?: "") }
    var tur by remember { mutableStateOf(k?.tur ?: varsayilan ?: if (d.isModu) KisiTuru.MUSTERI else KisiTuru.DIGER) }
    var maas by remember { mutableStateOf(Para.duzenle(k?.maas ?: 0)) }
    var ucret by remember { mutableStateOf(k?.ucretTipi ?: UcretTipi.AYLIK) }
    val telTemizle = { s: String -> s.filter { c -> c.isDigit() || c in "+ ()-" }.take(20) }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (k == null) (if (tur == KisiTuru.CALISAN) "Yeni çalışan" else "Yeni kişi") else "Kişiyi düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.take(40) }, singleLine = true, label = { Text(if (tur == KisiTuru.CALISAN) "Ad soyad" else "Ad soyad / firma") })
                OutlinedTextField(tel, { tel = telTemizle(it) }, singleLine = true, label = { Text("Telefon (WhatsApp için)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                Text(
                    "📇 Rehberden seç", Modifier.clip(RoundedCornerShape(50)).clickable {
                        Cihaz.rehberdenSec { r -> r?.let { (a, t) -> if (ad.isBlank()) ad = a.take(40); tel = telTemizle(t) } }
                    }.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KisiTuru.entries.filter { d.isModu || it == KisiTuru.DIGER || it == KisiTuru.CALISAN || it == tur }.forEach { t -> SecimHap(t.ad, tur == t) { tur = t } }
                }
                if (tur == KisiTuru.CALISAN) {
                    Text("Nasıl çalışıyor?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        UcretTipi.entries.forEach { u -> SecimHap("${u.emoji} ${u.ad}", ucret == u, Renk.Mor) { ucret = u } }
                    }
                    OutlinedTextField(maas, { maas = it.filter { c -> c.isDigit() || c in ",." }.take(14) }, singleLine = true,
                        label = { Text(ucret.ucretAdi) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Soluk(when (ucret) {
                        UcretTipi.GUNLUK -> "Çalıştığı her gün için yevmiye yazılır (yarım gün de olur); ay sonunda kaç gün çalıştığını görürsün."
                        UcretTipi.HAFTALIK -> "Her hafta \"Bu haftanın ücretlerini yaz\" ile haftalığı hesabına işlenir."
                        UcretTipi.AYLIK -> "Ay sonunda \"Bu ayın maaşlarını yaz\" ile maaşı hesabına işlenir."
                    }, boyut = 12.5.sp)
                }
                OutlinedTextField(not, { not = it.take(100) }, singleLine = true, label = { Text(if (tur == KisiTuru.CALISAN) "Görevi / not (isteğe bağlı)" else "Not (isteğe bağlı)") })
            }
        },
        confirmButton = {
            TextButton({
                if (ad.isNotBlank()) {
                    d.kisiKaydet(Kisi(k?.id ?: 0, ad.trim(), tel.trim(), not.trim(), tur, if (tur == KisiTuru.CALISAN) Para.oku(maas) ?: 0 else 0, ucret)); kapat()
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(kapat) { Text("Vazgeç") } },
    )
}

/** Dönem seçimi (ekstre) */
private enum class EkstreDonem(val ad: String) { Hepsi("Tümü"), BuAy("Bu ay"), Son3Ay("Son 3 ay"), BuYil("Bu yıl") }

/** Ekstreyi PDF yapıp WhatsApp'tan (doğrudan kişiye) ya da başka yolla gönderir; ya da yazılı mesaj */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GonderPencere(d: UygulamaDurum, k: Kisi, kapat: () -> Unit, telefonEkle: () -> Unit) {
    var donem by remember { mutableStateOf(EkstreDonem.Hepsi) }
    val fotoSayisi = remember(k.id) { d.v.islemler.filter { it.kisiId == k.id && !it.planli }.sumOf { it.fotolar.size } }
    var fisler by remember { mutableStateOf(fotoSayisi in 1..20) }
    val no = whatsappNo(k.tel)
    val wa = remember { Cihaz.whatsappUygulamalari() }

    fun pdf(): String? {
        val aralik = when (donem) {
            EkstreDonem.Hepsi -> null
            EkstreDonem.BuAy -> d.donemAraligi(Donem.BuAy)
            EkstreDonem.Son3Ay -> d.donemAraligi(Donem.Son3Ay)
            EkstreDonem.BuYil -> d.donemAraligi(Donem.BuYil)
        }
        val ad = "Ekstre_${dosyaAdi(k.ad)}_${Tarih.noktali(Tarih.bugun()).replace(".", "-")}.pdf"
        val ok = runCatching { Cihaz.pdfYaz(kisiEkstresi(d, k, aralik, fisler && fotoSayisi > 0), ad) }.getOrDefault(false)
        if (!ok) d.mesaj = "PDF hazırlanamadı"
        return if (ok) "pdf/$ad" else null
    }

    AlertDialog(
        onDismissRequest = kapat,
        title = { Text("${k.ad} · gönder") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Soluk("Ekstre dönemi", boyut = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EkstreDonem.entries.forEach { p -> SecimHap(p.ad, donem == p) { donem = p } }
                }
                if (fotoSayisi > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fiş fotoğraflarını ekle ($fotoSayisi)", Modifier.weight(1f), fontSize = 14.sp)
                    androidx.compose.material3.Switch(fisler, { fisler = it })
                }
                if (no == null) {
                    Kart(onClick = telefonEkle, ic = 12.dp, renk = Renk.Borc.copy(alpha = 0.12f)) {
                        Text("📱 Telefon numarası yok", fontWeight = FontWeight.Bold)
                        Soluk("WhatsApp'tan doğrudan göndermek için numarasını ekle (rehberden de seçebilirsin).", boyut = 12.5.sp)
                    }
                }
                if (wa.isEmpty()) Soluk("Bu telefonda WhatsApp bulunamadı; PDF'i başka yolla paylaşabilirsin.", boyut = 12.5.sp)
                wa.forEach { (waAd, paket) ->
                    GonderDugme("📄", "PDF'i $waAd ile gönder", if (no != null && Cihaz.dogrudanKisiye) "Doğrudan ${k.ad} sohbetine" else "$waAd açılınca kişiyi seç", Renk.Gelir) {
                        pdf()?.let { Cihaz.dosyaGonder(it, "application/pdf", paket, no); kapat() }
                    }
                    if (no != null) GonderDugme("💬", "Mesaj olarak gönder ($waAd)", "Bakiye ve son 5 hareket yazılı olarak", Renk.Alacak) {
                        Cihaz.whatsappMesaj(no, kisiMesaji(d, k), paket); kapat()
                    }
                }
                GonderDugme("📤", "PDF'i başka yolla paylaş", "E-posta, Drive, yazdır…", MaterialTheme.colorScheme.onSurfaceVariant) {
                    pdf()?.let { Cihaz.dosyaGonder(it, "application/pdf", null, null); kapat() }
                }
            }
        },
        confirmButton = { TextButton(kapat) { Text("Kapat") } },
    )
}

@Composable
private fun GonderDugme(emoji: String, baslik: String, alt: String, renk: Color, tik: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(renk.copy(alpha = 0.1f)).clickable(onClick = tik).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 22.sp); Spacer(Modifier.width(10.dp))
        Column { Text(baslik, fontWeight = FontWeight.Bold, color = renk, fontSize = 14.5.sp); Soluk(alt, boyut = 12.sp) }
    }
}
