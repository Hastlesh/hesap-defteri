package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/* ============================================================ Uygulama kilidi */

/** 4 haneli PIN tuş takımı (kilit ekranı ve PIN koyma ortak) */
@Composable
private fun PinTuslari(girilen: String, hatali: Boolean, ekle: (Char) -> Unit, sil: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { n ->
            Box(Modifier.size(18.dp).clip(CircleShape).background(
                when { hatali -> Renk.Gider; n < girilen.length -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) },
            ))
        }
    }
    Spacer(Modifier.height(28.dp))
    listOf("123", "456", "789", " 0<").forEach { satir ->
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            satir.forEach { c ->
                Box(
                    Modifier.size(72.dp).clip(CircleShape)
                        .background(if (c == ' ') Color.Transparent else MaterialTheme.colorScheme.surface)
                        .clickable(enabled = c != ' ') { if (c == '<') sil() else ekle(c) },
                    contentAlignment = Alignment.Center,
                ) { if (c != ' ') Text(if (c == '<') "⌫" else c.toString(), fontSize = 26.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun KilitEkrani(d: UygulamaDurum) {
    var pin by remember { mutableStateOf("") }
    var hatali by remember { mutableStateOf(false) }
    var unuttum by remember { mutableStateOf(false) }
    LaunchedEffect(hatali) { if (hatali) { delay(700); hatali = false; pin = "" } }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        EmojiKutu("🔒", MaterialTheme.colorScheme.primaryContainer, 64.dp)
        Spacer(Modifier.height(14.dp))
        Baslik("Hesap Defteri kilitli", boyut = 22.sp)
        Soluk(if (hatali) "PIN yanlış, tekrar dene" else "Açmak için PIN'ini gir", renk = if (hatali) Renk.Gider else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(26.dp))
        PinTuslari(pin, hatali, { c ->
            if (pin.length < 4 && !hatali) {
                pin += c
                if (pin.length == 4 && !d.pinDene(pin)) { hatali = true; titret(false) }
            }
        }, { pin = pin.dropLast(1) })
        TextButton({ unuttum = true }) { Text("PIN'i unuttum") }
    }
    if (unuttum) AlertDialog(
        onDismissRequest = { unuttum = false },
        title = { Text("PIN'i unuttun mu?") },
        text = { Text("Güvenliğin için PIN telefonda açık olarak saklanmaz ve sıfırlanamaz.\n\nYedeğin varsa: uygulamayı silip yeniden kur, Daha → Ayarlar → \"Yedekten yükle\" ile kayıtlarını geri al.") },
        confirmButton = { TextButton({ unuttum = false }) { Text("Tamam") } },
    )
}

/** PIN koyma / değiştirme: iki kez aynı PIN istenir */
@Composable
fun PinKoyPencere(d: UygulamaDurum, kapat: () -> Unit) {
    var ilk by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var hatali by remember { mutableStateOf(false) }
    LaunchedEffect(hatali) { if (hatali) { delay(800); hatali = false; pin = ""; ilk = null } }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (ilk == null) "Yeni PIN (4 hane)" else "PIN'i tekrar gir") },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Soluk(if (hatali) "İki PIN aynı değil, baştan yaz" else "Uygulama her açılışta ve 1 dakikadan uzun arkada kalınca bu PIN'i sorar.", boyut = 13.sp, hiza = TextAlign.Center,
                    renk = if (hatali) Renk.Gider else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                PinTuslari(pin, hatali, { c ->
                    if (pin.length < 4 && !hatali) {
                        pin += c
                        if (pin.length == 4) {
                            val once = ilk
                            if (once == null) { ilk = pin; pin = "" }
                            else if (once == pin) { d.pinKoy(pin); kapat() }
                            else { hatali = true; titret(false) }
                        }
                    }
                }, { pin = pin.dropLast(1) })
            }
        },
        confirmButton = { TextButton(kapat) { Text("Vazgeç") } },
    )
}

/* ============================================================ Tekrarlayan işlemler */

@Composable
fun TekrarlarEkrani(d: UygulamaDurum) {
    var silinecek by remember { mutableStateOf<Tekrar?>(null) }
    var tutarDegis by remember { mutableStateOf<Tekrar?>(null) }
    val liste = d.v.tekrarlar.sortedWith(compareBy<Tekrar> { it.durdu }.thenBy { it.sonraki })
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Tekrarlayan işlemler", { d.kapat() })
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val aylikGider = liste.filter { !it.durdu && isaret(d, it.sablon) < 0 }.sumOf { aylikKarsilik(it) }
                val aylikGelir = liste.filter { !it.durdu && isaret(d, it.sablon) > 0 }.sumOf { aylikKarsilik(it) }
                Kart { Row { OzetSutun(Modifier.weight(1f), "Aylık sabit gider", Para.yaz(aylikGider), Renk.Gider); OzetSutun(Modifier.weight(1f), "Aylık sabit gelir", Para.yaz(aylikGelir), Renk.Gelir) } }
            }
            if (liste.isEmpty()) item {
                Kart { BosDurum("🔁", "Tekrarlayan işlem yok", "Kira, fatura, maaş, abonelik gibi düzenli işlemleri eklerken \"Tekrarla\" bölümünden sıklığını seç. Günü gelince kendiliğinden yazılır ya da yaklaşan ödemelere düşer.") }
            }
            items(liste, key = { it.id }) { t ->
                val i = t.sablon
                Kart(ic = 12.dp, renk = if (t.durdu) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiKutu(d.islemEmoji(i), Renk.kat(d.kategori(i.kategoriId)?.renk ?: 0).copy(alpha = 0.16f), 42.dp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.islemBaslik(i), fontWeight = FontWeight.SemiBold, maxLines = 1)
                            val tarih = if (Tarih.ymd(t.sonraki)[0] == Tarih.ymd(Tarih.bugun())[0]) Tarih.kisa(t.sonraki) else Tarih.noktali(t.sonraki)
                            Soluk(listOf(t.siklik.ad, if (t.durdu) "durduruldu" else "sonraki $tarih", i.not).filter { it.isNotBlank() }.joinToString(" · "), boyut = 12.5.sp, satir = 2)
                        }
                        Text(Para.yaz(i.tutar), Modifier.clickable { tutarDegis = t }, fontWeight = FontWeight.ExtraBold, color = if (isaret(d, i) < 0) Renk.Gider else Renk.Gelir)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Etiket(if (t.otomatik) "Kendiliğinden işlenir" else "Önceden hatırlatır", if (t.otomatik) Renk.Zumrut else Renk.Alacak)
                        Spacer(Modifier.weight(1f))
                        TextButton({ d.tekrarDurdur(t.id, !t.durdu) }) { Text(if (t.durdu) "▶ Başlat" else "⏸ Durdur") }
                        IconButton({ silinecek = t }) { Icon(Icons.Rounded.DeleteOutline, "Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            item {
                Soluk("\"Önceden hatırlatır\": günü gelmeden ${5} gün önce Yaklaşan ödemeler'e düşer, \"Ödendi\" deyince bakiyeye işlenir. \"Kendiliğinden işlenir\": günü gelince sormadan kaydedilir. Tutara dokunarak değiştirebilirsin.", boyut = 12.5.sp)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    silinecek?.let { t ->
        AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Text("Tekrar silinsin mi?") },
            text = { Text("${d.islemBaslik(t.sablon)} · ${t.siklik.ad}\n\nDaha önce kaydedilenler silinmez; henüz ödenmemiş bekleyen kopyaları kaldırılır.") },
            confirmButton = { TextButton({ d.tekrarSil(t.id); silinecek = null }) { Text("Sil", color = Renk.Gider) } },
            dismissButton = { TextButton({ silinecek = null }) { Text("Vazgeç") } },
        )
    }
    tutarDegis?.let { t ->
        var metin by remember(t.id) { mutableStateOf(Para.duzenle(t.sablon.tutar)) }
        AlertDialog(
            onDismissRequest = { tutarDegis = null },
            title = { Text("Yeni tutar") },
            text = {
                Column {
                    Soluk("${d.islemBaslik(t.sablon)} · bundan sonraki kayıtlar bu tutarla gelir (zam, tarife değişikliği…).", boyut = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(metin, { metin = it.take(14) }, singleLine = true, label = { Text("Tutar (${d.v.ayar.para})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            confirmButton = { TextButton({ tutarHesapla(metin)?.takeIf { it > 0 }?.let { d.tekrarTutar(t.id, it); tutarDegis = null } }) { Text("Kaydet") } },
            dismissButton = { TextButton({ tutarDegis = null }) { Text("Vazgeç") } },
        )
    }
}

/** Kasaya etkisinin yönü: + giriş, − çıkış */
private fun isaret(d: UygulamaDurum, i: Islem): Int = d.isaretliTutar(i).let { if (it > 0) 1 else if (it < 0) -1 else 0 }

/** Aylık karşılığı: haftalık ×52/12, yıllık /12 */
private fun aylikKarsilik(t: Tekrar): Long = when (t.siklik) {
    Siklik.HAFTALIK -> t.sablon.tutar * 52 / 12
    Siklik.AYLIK -> t.sablon.tutar
    Siklik.YILLIK -> t.sablon.tutar / 12
}

/* ============================================================ Bütçe */

private fun butceRengi(oran: Float): Color = when { oran >= 1f -> Renk.Gider; oran >= 0.8f -> Renk.Borc; else -> Renk.Zumrut }

/** Tek bütçe satırı (Özet kartında ve Bütçe ekranında) */
@Composable
fun ButceSatiri(s: ButceSatir) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${s.kategori.emoji} ${s.kategori.ad}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("${Para.yaz(s.harcanan)} / ${Para.yaz(s.sinir)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = butceRengi(s.oran))
        }
        Spacer(Modifier.height(4.dp))
        Cubuk(s.oran, butceRengi(s.oran), yukseklik = 8.dp)
        Soluk(when {
            s.oran >= 1f -> "⚠️ Bütçe ${Para.yaz(-s.kalan)} aşıldı"
            s.oran >= 0.8f -> "Bütçenin %${(s.oran * 100).toInt()}'i doldu · kalan ${Para.yaz(s.kalan)}"
            else -> "Kalan ${Para.yaz(s.kalan)}"
        }, boyut = 12.sp, renk = if (s.oran >= 0.8f) butceRengi(s.oran) else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Özet ekranındaki bütçe kartı (sınır konmuşsa) */
@Composable
fun ButceKarti(d: UygulamaDurum) {
    val liste = d.butceler()
    if (liste.isEmpty()) return
    val harcanan = liste.sumOf { it.harcanan }; val sinir = liste.sumOf { it.sinir }
    BolumBaslik("Bu ayın bütçesi", "Düzenle") { d.git(Ekran.Butce) }
    Kart(onClick = { d.git(Ekran.Butce) }) {
        val oran = if (sinir > 0) harcanan.toFloat() / sinir else 0f
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Soluk("Harcanan / bütçe", boyut = 13.sp)
                Text("${Para.yaz(harcanan)} / ${Para.yaz(sinir)}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            Etiket("%${(oran * 100).toInt()}", butceRengi(oran))
        }
        Spacer(Modifier.height(6.dp))
        Cubuk(oran, butceRengi(oran))
        Spacer(Modifier.height(6.dp))
        liste.take(3).forEach { ButceSatiri(it) }
        if (liste.size > 3) Soluk("+${liste.size - 3} kategori daha", boyut = 12.5.sp)
    }
}

@Composable
fun ButceEkrani(d: UygulamaDurum) {
    var duzenle by remember { mutableStateOf<Kategori?>(null) }
    val ay = Tarih.ayNo(Tarih.bugun())
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Aylık bütçe", { d.kapat() })
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val l = d.butceler()
                val toplam = l.sumOf { it.sinir }; val harc = l.sumOf { it.harcanan }
                GecisKart(Renk.anaGecis) {
                    Text("${Tarih.ayAdi(ay)} bütçesi", color = Color.White.copy(alpha = 0.85f))
                    Text(if (toplam > 0) "${Para.yaz(harc)} / ${Para.yaz(toplam)}" else "Henüz sınır yok", color = Color.White, fontWeight = FontWeight.Black, fontSize = 26.sp)
                    Text(if (toplam > 0) (if (harc > toplam) "Bütçe ${Para.yaz(harc - toplam)} aşıldı" else "Kalan ${Para.yaz(toplam - harc)} · ay sonuna ${Tarih.aySonu(ay) - Tarih.bugun()} gün") else "Kategoriye dokun, aylık sınır koy",
                        color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                }
            }
            item { Soluk("Her gider kategorisine aylık harcama sınırı koy; %80'e gelince ve aşınca Özet'te uyarı görürsün.", boyut = 13.sp) }
            items(d.v.kategoriler.filter { !it.gelir }, key = { it.id }) { k ->
                val harc = d.kategoriHarcama(k.id, ay)
                Kart(onClick = { duzenle = k }, ic = 12.dp) {
                    if (k.butce > 0) ButceSatiri(ButceSatir(k, harc, k.butce))
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${k.emoji} ${k.ad}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Soluk("Bu ay ${Para.yaz(harc)} · ", boyut = 12.5.sp)
                        Text("Sınır koy", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    duzenle?.let { k ->
        var metin by remember(k.id) { mutableStateOf(Para.duzenle(k.butce)) }
        // son 3 ayın ortalaması: sınır önerisi
        val ort = (1..3).sumOf { d.kategoriHarcama(k.id, ay - it) } / 3
        AlertDialog(
            onDismissRequest = { duzenle = null },
            title = { Text("${k.emoji} ${k.ad} · aylık sınır") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(metin, { metin = it.take(14) }, singleLine = true, label = { Text("Aylık bütçe (${d.v.ayar.para})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    if (ort > 0) Soluk("Son 3 ayın ortalaması: ${Para.yaz(ort)}", Modifier.clickable { metin = Para.duzenle(ort) }, boyut = 13.sp, renk = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton({ d.butceKoy(k.id, tutarHesapla(metin) ?: 0L); duzenle = null }) { Text("Kaydet") } },
            dismissButton = { Row { if (k.butce > 0) TextButton({ d.butceKoy(k.id, 0); duzenle = null }) { Text("Sınırı kaldır", color = Renk.Gider) }; TextButton({ duzenle = null }) { Text("Vazgeç") } } },
        )
    }
}
