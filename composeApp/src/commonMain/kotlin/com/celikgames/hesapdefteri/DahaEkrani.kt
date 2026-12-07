package com.celikgames.hesapdefteri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DahaEkrani(d: UygulamaDurum) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Baslik(if (d.kolay) "Diğer" else "Daha fazla", Modifier.padding(top = 10.dp), 24.sp)
        MenuSatiri("🏦", "Hesaplar", "Kasa, banka, kart bakiyeleri") { d.git(Ekran.Hesaplar) }
        if (d.isModu) MenuSatiri("📦", "Stok / Ürünler", "${d.v.urunler.size} ürün · satışta stok kendiliğinden düşer") { d.git(Ekran.Stok) }
        MenuSatiri("👷", "Çalışanlar", if (d.calisanlar.isEmpty()) "Avans, maaş ve prim takibi" else "${d.calisanlar.size} çalışan · avans, maaş, prim") { d.git(Ekran.Calisanlar) }
        MenuSatiri("⏰", "Yaklaşan ödemeler", "${d.yaklasanlar().size} bekleyen ödeme / tahsilat") { d.git(Ekran.Yaklasan) }
        MenuSatiri("🔁", "Tekrarlayan işlemler", d.v.tekrarlar.count { !it.durdu }.let { if (it == 0) "Kira, fatura, maaş, abonelik kendiliğinden gelsin" else "$it düzenli işlem · kira, fatura, abonelik" }) { d.git(Ekran.Tekrarlar) }
        MenuSatiri("🎯", "Aylık bütçe", d.butceler().let { l -> if (l.isEmpty()) "Kategoriye harcama sınırı koy, aşınca uyarsın" else "${l.size} kategoride sınır · ${l.count { it.oran >= 1f }} aşıldı" }) { d.git(Ekran.Butce) }
        MenuSatiri("🏷️", "Kategoriler", "Gelir ve gider kategorileri") { d.git(Ekran.Kategoriler) }
        MenuSatiri("📊", "Excel'e aktar", "Tüm işlemler tablo dosyası olarak (${d.v.islemler.size} işlem)") { d.excelPaylas() }
        MenuSatiri("⚙️", "Ayarlar ve yedek", if (d.kolay) "Kolay / ayrıntılı görünüm, kilit (PIN), yedekleme" else "Kilit (PIN), kullanım tipi, tema, para birimi, yedekleme") { d.git(Ekran.Ayarlar) }
        MenuSatiri("⭐", "Uygulamayı puanla", "Beğendiysen mağazada puan ver") { magazaSayfasiAc() }
        MenuSatiri("📣", "Arkadaşına öner", "Hesap Defteri'ni paylaş") { paylas("Gelir, gider, veresiye ve stok takibi için Hesap Defteri'ni kullanıyorum. Ücretsiz, hesap gerekmiyor.") }
        Spacer(Modifier.height(4.dp))
        Soluk("Hesap Defteri · Celik Games\nBilgilerin yalnız bu telefonda saklanır; düzenli yedek almayı unutma.", boyut = 12.5.sp)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MenuSatiri(emoji: String, baslik: String, alt: String, tik: () -> Unit) {
    Kart(onClick = tik, ic = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiKutu(emoji, MaterialTheme.colorScheme.primaryContainer, 42.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(baslik, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Soluk(alt, boyut = 12.5.sp) }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ============================================================ Hesaplar */

@Composable
fun HesaplarEkrani(d: UygulamaDurum) {
    var duzen by remember { mutableStateOf<Hesap?>(null) }
    var yeni by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Hesaplar", { d.kapat() }) { IconButton({ yeni = true }) { Icon(Icons.Rounded.Add, "Hesap ekle") } }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { GecisKart(Renk.anaGecis) { Text("Toplam", color = androidx.compose.ui.graphics.Color.White); Text(Para.yaz(d.toplamBakiye()), color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp) } }
            items(d.v.hesaplar.filter { !it.arsiv }, key = { it.id }) { h ->
                Kart(onClick = { duzen = h }, ic = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiKutu(h.tur.emoji, MaterialTheme.colorScheme.primaryContainer); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(h.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Soluk(h.tur.ad, boyut = 12.5.sp) }
                        val b = d.bakiye(h)
                        Text(Para.yaz(b), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = if (b < 0) Renk.Gider else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                IkinciDugme("🔁 Hesaplar arası transfer") { d.git(Ekran.IslemDuzen(null, bos(Tur.TRANSFER))) }
                Spacer(Modifier.height(8.dp))
                Soluk("Bakiyeyi düzeltmek için hesaba dokun ve \"Açılış bakiyesi\"ni değiştir. Kredi kartı borcu eksi bakiye olarak görünür.", boyut = 12.5.sp)
            }
        }
    }
    if (yeni) HesapPencere(d, null) { yeni = false }
    duzen?.let { h -> HesapPencere(d, h) { duzen = null } }
}

@Composable
private fun HesapPencere(d: UygulamaDurum, h: Hesap?, kapat: () -> Unit) {
    var ad by remember { mutableStateOf(h?.ad ?: "") }
    var tur by remember { mutableStateOf(h?.tur ?: HesapTuru.BANKA) }
    var bas by remember { mutableStateOf(h?.let { (if (it.baslangic < 0) "-" else "") + Para.duzenle(kotlin.math.abs(it.baslangic)) } ?: "") }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (h == null) "Yeni hesap" else "Hesabı düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.take(30) }, singleLine = true, label = { Text("Hesap adı") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { HesapTuru.entries.forEach { t -> SecimHap("${t.emoji} ${t.ad}", tur == t) { tur = t } } }
                OutlinedTextField(bas, { bas = it.filter { c -> c.isDigit() || c in ",.-" }.take(14) }, singleLine = true, label = { Text("Açılış bakiyesi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                if (h != null) Soluk("Şu anki bakiye: ${Para.yaz(d.bakiye(h))}", boyut = 13.sp)
            }
        },
        confirmButton = {
            TextButton({
                if (ad.isBlank()) return@TextButton
                val eksi = bas.trim().startsWith("-")
                val b = (Para.oku(bas.replace("-", "")) ?: 0L) * (if (eksi) -1 else 1)
                d.hesapKaydet(Hesap(h?.id ?: 0, ad.trim(), tur, b)); kapat()
            }) { Text("Kaydet") }
        },
        dismissButton = {
            Row {
                if (h != null && d.v.hesaplar.count { !it.arsiv } > 1) TextButton({ d.hesapSil(h.id); kapat() }) { Text("Sil", color = Renk.Gider) }
                TextButton(kapat) { Text("Vazgeç") }
            }
        },
    )
}

/* ============================================================ Stok */

@Composable
fun StokEkrani(d: UygulamaDurum) {
    var duzen by remember { mutableStateOf<Urun?>(null) }
    var yeni by remember { mutableStateOf(false) }
    var ara by remember { mutableStateOf("") }
    val q = trKucuk(ara.trim())
    val liste = d.v.urunler.filter { q.isEmpty() || trKucuk(it.ad).contains(q) }.sortedBy { trKucuk(it.ad) }
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Stok / Ürünler", { d.kapat() }) { IconButton({ yeni = true }) { Icon(Icons.Rounded.Add, "Ürün ekle") } }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val deger = d.v.urunler.sumOf { d.stok(it).coerceAtLeast(0) * it.alis / 1000 }
                Kart { Soluk("Stok değeri (alış fiyatıyla)", boyut = 13.sp); Text(Para.yaz(deger), fontWeight = FontWeight.Black, fontSize = 24.sp) }
            }
            item { OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ürün ara") }) }
            if (liste.isEmpty()) item { Kart { BosDurum("📦", "Ürün yok", "Sağ üstteki + ile ürün ekle. Satış/gelir kaydederken ürün seçersen stok kendiliğinden düşer, alışta artar.") } }
            items(liste, key = { it.id }) { u ->
                val s = d.stok(u)
                val az = u.kritik > 0 && s <= u.kritik
                Kart(onClick = { duzen = u }, ic = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Soluk("Alış ${Para.yaz(u.alis)} · Satış ${Para.yaz(u.satis)}", boyut = 12.5.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${miktarYaz(s)} ${u.birim}", fontWeight = FontWeight.ExtraBold, color = if (az || s < 0) Renk.Gider else MaterialTheme.colorScheme.onSurface)
                            if (az) Etiket("Azaldı", Renk.Borc)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (yeni) UrunPencere(d, null) { yeni = false }
    duzen?.let { u -> UrunPencere(d, u) { duzen = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UrunPencere(d: UygulamaDurum, u: Urun?, kapat: () -> Unit) {
    var ad by remember { mutableStateOf(u?.ad ?: "") }
    var birim by remember { mutableStateOf(u?.birim ?: "adet") }
    var alis by remember { mutableStateOf(Para.duzenle(u?.alis ?: 0)) }
    var satis by remember { mutableStateOf(Para.duzenle(u?.satis ?: 0)) }
    var stok by remember { mutableStateOf(if (u == null) "" else miktarYaz(d.stok(u))) }
    var kritik by remember { mutableStateOf(if ((u?.kritik ?: 0) > 0) miktarYaz(u!!.kritik) else "") }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (u == null) "Yeni ürün" else "Ürünü düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.take(40) }, singleLine = true, label = { Text("Ürün adı") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("adet", "kg", "lt", "paket", "kutu", "m").forEach { b -> SecimHap(b, birim == b) { birim = b } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(alis, { alis = it }, Modifier.weight(1f), singleLine = true, label = { Text("Alış fiyatı") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(satis, { satis = it }, Modifier.weight(1f), singleLine = true, label = { Text("Satış fiyatı") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(stok, { stok = it }, Modifier.weight(1f), singleLine = true, label = { Text("Eldeki stok") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(kritik, { kritik = it }, Modifier.weight(1f), singleLine = true, label = { Text("Uyarı sınırı") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            }
        },
        confirmButton = {
            TextButton({
                if (ad.isBlank()) return@TextButton
                val yeniUrun = Urun(u?.id ?: 0, ad.trim(), birim, Para.oku(alis) ?: 0, Para.oku(satis) ?: 0, 0, miktarOku(kritik) ?: 0)
                // Eldeki stok: açılış stoku, işlemlerden gelen değişim düşülerek ayarlanır
                val istenen = miktarOku(stok) ?: 0
                val degisim = if (u == null) 0 else d.stok(u) - u.baslangic
                d.urunKaydet(yeniUrun.copy(baslangic = istenen - degisim)); kapat()
            }) { Text("Kaydet") }
        },
        dismissButton = {
            Row {
                if (u != null) TextButton({ d.urunSil(u.id); kapat() }) { Text("Sil", color = Renk.Gider) }
                TextButton(kapat) { Text("Vazgeç") }
            }
        },
    )
}

/* ============================================================ Kategoriler */

private val EMOJILER = listOf("🛒", "💡", "🏠", "🚌", "🍽️", "💊", "📚", "👕", "🎬", "🧸", "📱", "📦", "⛽", "🚚", "📣", "🔧", "🧾", "🏢", "👷", "💼", "💰", "🎁", "🛍️", "🛠️", "🌐", "☕", "🐾", "✈️", "🏋️", "💄", "🎓", "📌")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KategorilerEkrani(d: UygulamaDurum) {
    var gelir by remember { mutableStateOf(false) }
    var yeni by remember { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<Kategori?>(null) }
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Kategoriler", { d.kapat() }) { IconButton({ yeni = true }) { Icon(Icons.Rounded.Add, "Kategori ekle") } }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecimHap("Gider", !gelir, Renk.Gider) { gelir = false }
            SecimHap("Gelir", gelir, Renk.Gelir) { gelir = true }
        }
        LazyColumn(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(d.v.kategoriler.filter { it.gelir == gelir }, key = { it.id }) { k ->
                Kart(ic = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiKutu(k.emoji, Renk.kat(k.renk).copy(alpha = 0.16f), 40.dp); Spacer(Modifier.width(12.dp))
                        Text(k.ad, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Soluk("${d.v.islemler.count { it.kategoriId == k.id }} işlem", boyut = 12.sp)
                        IconButton({ silinecek = k }) { Icon(Icons.Rounded.DeleteOutline, "Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }
    if (yeni) {
        var ad by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf(EMOJILER.first()) }
        AlertDialog(
            onDismissRequest = { yeni = false },
            title = { Text(if (gelir) "Yeni gelir kategorisi" else "Yeni gider kategorisi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(ad, { ad = it.take(24) }, singleLine = true, label = { Text("Ad") })
                    FlowRow(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EMOJILER.forEach { e -> SecimHap(e, emoji == e) { emoji = e } }
                    }
                }
            },
            confirmButton = { TextButton({ if (ad.isNotBlank()) { d.kategoriKaydet(Kategori(0, ad.trim(), emoji, gelir)); yeni = false } }) { Text("Ekle") } },
            dismissButton = { TextButton({ yeni = false }) { Text("Vazgeç") } },
        )
    }
    silinecek?.let { k ->
        AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Text("${k.emoji} ${k.ad} silinsin mi?") },
            text = { Text("Bu kategorideki işlemler silinmez, \"Kategorisiz\" olur.") },
            confirmButton = { TextButton({ d.kategoriSil(k.id); silinecek = null }) { Text("Sil", color = Renk.Gider) } },
            dismissButton = { TextButton({ silinecek = null }) { Text("Vazgeç") } },
        )
    }
}

/* ============================================================ Çalışanlar */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalisanlarEkrani(d: UygulamaDurum) {
    var yeni by remember { mutableStateOf(false) }
    var maasSor by remember { mutableStateOf(false) }
    var haftaSor by remember { mutableStateOf(false) }
    var yevmiye by remember { mutableStateOf(false) }
    /** null = hepsi */
    var filtre by remember { mutableStateOf<UcretTipi?>(null) }
    val hepsi = d.calisanlar
    val liste = hepsi.filter { filtre == null || it.ucretTipi == filtre }
    val yazilmamis = d.maasiYazilmamislar()
    val haftaYazilmamis = d.haftaligiYazilmamislar()
    val gunlukcu = d.gunlukculer.filter { it.maas > 0 }
    val bugunYazilmamis = gunlukcu.filter { !d.yevmiyeVar(it.id, Tarih.bugun()) }
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Çalışanlar", { d.kapat() }) { IconButton({ yeni = true }) { Icon(Icons.Rounded.Add, "Çalışan ekle") } }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val odenecek = hepsi.sumOf { (-d.kisiBakiye(it.id)).coerceAtLeast(0) }
                val avans = hepsi.sumOf { d.buAyAvans(it.id) }
                GecisKart(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF8B5CF6), androidx.compose.ui.graphics.Color(0xFF4C1D95)))) {
                    Text("Ödenecek ücret / maaş", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f))
                    Text(Para.yaz(odenecek), color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp)
                    val dagilim = UcretTipi.entries.mapNotNull { u -> hepsi.count { it.ucretTipi == u }.takeIf { it > 0 }?.let { "$it ${u.ad.lowercase()}" } }.joinToString(", ")
                    Text("Bu ay avans: ${Para.yaz(avans)} · ${dagilim.ifBlank { "${hepsi.size} çalışan" }}", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
            // Ücret düzenine göre süzgeç
            if (hepsi.map { it.ucretTipi }.distinct().size > 1) item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecimHap("Hepsi (${hepsi.size})", filtre == null, Renk.Mor) { filtre = null }
                    UcretTipi.entries.forEach { u ->
                        val n = hepsi.count { it.ucretTipi == u }
                        if (n > 0) SecimHap("${u.emoji} ${u.ad} ($n)", filtre == u, Renk.Mor) { filtre = u }
                    }
                }
            }
            // Toplu yazma kartları: günlükçü (bugün), haftalıkçı (bu hafta), aylıkçı (bu ay)
            if (gunlukcu.isNotEmpty() && (filtre == null || filtre == UcretTipi.GUNLUK)) item {
                TopluKart("☀️", "Yevmiye yaz", if (bugunYazilmamis.isEmpty()) "Bugünün yevmiyeleri yazıldı · başka bir gün için dokun"
                    else "Bugün kim çalıştı? ${bugunYazilmamis.size} günlükçü · tam / yarım gün") { yevmiye = true }
            }
            if (haftaYazilmamis.isNotEmpty() && (filtre == null || filtre == UcretTipi.HAFTALIK)) item {
                TopluKart("📆", "Bu haftanın ücretlerini yaz", "${haftaYazilmamis.size} haftalıkçı · toplam ${Para.yaz(haftaYazilmamis.sumOf { it.maas })}") { haftaSor = true }
            }
            if (yazilmamis.isNotEmpty() && (filtre == null || filtre == UcretTipi.AYLIK)) item {
                TopluKart("🗓️", "Bu ayın maaşlarını yaz", "${yazilmamis.size} aylıkçı · toplam ${Para.yaz(yazilmamis.sumOf { it.maas })}") { maasSor = true }
            }
            if (hepsi.isEmpty()) item {
                Kart { BosDurum("👷", "Henüz çalışan yok", "Sağ üstteki + ile çalışan ekle; günlükçü, haftalıkçı ya da aylıkçı olduğunu seç. Yevmiye, haftalık, maaş, avans ve primleri yaz; avanslar düşülmüş kalan ücreti gör, dökümü WhatsApp'tan gönder.") }
            }
            items(liste, key = { it.id }) { k ->
                val b = d.kisiBakiye(k.id)
                Kart(onClick = { d.git(Ekran.KisiE(k.id)) }, ic = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HarfYuvarlak(k.ad, Renk.Mor); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(k.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Soluk(listOf(d.ucretOzet(k), d.buAyAvans(k.id).let { if (it > 0) "avans ${Para.yaz(it)}" else "" }, k.not)
                                .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" }, boyut = 12.5.sp, satir = 2)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Para.yaz(kotlin.math.abs(b)), fontWeight = FontWeight.ExtraBold, color = when { b > 0 -> Renk.Alacak; b < 0 -> Renk.Borc; else -> MaterialTheme.colorScheme.onSurfaceVariant })
                            Soluk(when { b > 0 -> "avans"; b < 0 -> "ödenecek"; else -> "kapalı" }, boyut = 12.sp)
                        }
                    }
                }
            }
            item {
                Soluk("Nasıl çalışır: Günlükçüye çalıştığı her gün yevmiye, haftalıkçıya her hafta ücret, aylıkçıya ay sonunda maaş yazılır; bunlar gider sayılır ve çalışanın hesabına alacak olarak geçer. Avans ve ödemeler seçtiğin hesaptan (kasa/banka) çıkar ve bu tutardan düşülür.", boyut = 12.5.sp)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (yeni) KisiDuzenPencere(d, null, KisiTuru.CALISAN) { yeni = false }
    if (yevmiye) TopluYevmiyePencere(d) { yevmiye = false }
    if (maasSor) AlertDialog(
        onDismissRequest = { maasSor = false },
        title = { Text("${Tarih.ayAdi(Tarih.ayNo(Tarih.bugun()))} maaşları yazılsın mı?") },
        text = { Text(yazilmamis.joinToString("\n") { "• ${it.ad}: ${Para.yaz(it.maas)}" } + "\n\nKasadan para çıkmaz; ödediğinde çalışanın sayfasından \"Maaş öde\" de.") },
        confirmButton = { TextButton({ maasSor = false; d.maaslariYaz() }) { Text("Yaz", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ maasSor = false }) { Text("Vazgeç") } },
    )
    if (haftaSor) AlertDialog(
        onDismissRequest = { haftaSor = false },
        title = { Text("${d.haftaAdi()} ücretleri yazılsın mı?") },
        text = { Text(haftaYazilmamis.joinToString("\n") { "• ${it.ad}: ${Para.yaz(it.maas)}" } + "\n\nKasadan para çıkmaz; ödediğinde çalışanın sayfasından \"Ücret öde\" de.") },
        confirmButton = { TextButton({ haftaSor = false; d.haftaliklariYaz() }) { Text("Yaz", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ haftaSor = false }) { Text("Vazgeç") } },
    )
}

@Composable
private fun TopluKart(emoji: String, baslik: String, alt: String, tik: () -> Unit) {
    Kart(onClick = tik, ic = 12.dp, renk = Renk.Mor.copy(alpha = 0.1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiKutu(emoji, Renk.Mor.copy(alpha = 0.18f), 40.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(baslik, fontWeight = FontWeight.Bold, color = Renk.Mor)
                Soluk(alt, boyut = 12.5.sp)
            }
        }
    }
}

/* ============================================================ Yaklaşan */

@Composable
fun YaklasanEkrani(d: UygulamaDurum) {
    val liste = d.yaklasanlar()
    val bugun = Tarih.bugun()
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Yaklaşan ödemeler", { d.kapat() }) { IconButton({ d.git(Ekran.IslemDuzen(null, bos(Tur.GIDER).copy(planli = true))) }) { Icon(Icons.Rounded.Add, "Ekle") } }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val gider = liste.filter { it.tur == Tur.GIDER || (it.tur == Tur.VERDIM && it.hesapId != null) }.sumOf { it.tutar }
                val gelir = liste.filter { it.tur == Tur.GELIR || (it.tur == Tur.ALDIM && it.hesapId != null) }.sumOf { it.tutar }
                Kart { Row { OzetSutun(Modifier.weight(1f), "Ödenecek", Para.yaz(gider), Renk.Gider); OzetSutun(Modifier.weight(1f), "Tahsil edilecek", Para.yaz(gelir), Renk.Gelir) } }
            }
            if (liste.isEmpty()) item { Kart { BosDurum("⏰", "Bekleyen ödeme yok", "Kira, fatura, taksit ya da vadeli tahsilatları \"Henüz ödenmedi\" işaretleyerek ekle; burada sırayla görünür.") } }
            items(liste, key = { it.id }) { i ->
                Kart(ic = 10.dp) {
                    IslemSatiri(d, i, tarihGoster = true) { d.git(Ekran.IslemDuzen(i)) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val fark = i.gun - bugun
                        Soluk(when { fark < 0 -> "${-fark} gün gecikti"; fark == 0 -> "Bugün"; else -> "$fark gün kaldı" }, Modifier.weight(1f), boyut = 13.sp, renk = if (fark < 0) Renk.Gider else MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton({ d.odendi(i) }) { Text("✓ Ödendi", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
