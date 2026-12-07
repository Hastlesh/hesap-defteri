package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

/** Form durumu ekran nesnesinde tutulur: Kategoriler/Stok ekranına gidip dönünce yazılanlar kaybolmaz */
@Composable
private fun <T : Any> Ekran.IslemDuzen.tut(ad: String, ilk: () -> T): T = remember { @Suppress("UNCHECKED_CAST") (bellek.getOrPut(ad) { ilk() } as T) }

private fun turAdi(t: Tur, isModu: Boolean) = when (t) {
    Tur.GIDER -> "Gider"; Tur.GELIR -> if (isModu) "Satış/Gelir" else "Gelir"; Tur.TRANSFER -> "Transfer"
    Tur.VERDIM -> "Verdim"; Tur.ALDIM -> "Aldım"
}

private fun turRengi(t: Tur): Color = when (t) {
    Tur.GIDER -> Renk.Gider; Tur.GELIR -> Renk.Gelir; Tur.TRANSFER -> Renk.Mor; Tur.VERDIM -> Renk.Alacak; Tur.ALDIM -> Renk.Borc
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IslemDuzenEkrani(d: UygulamaDurum, e: Ekran.IslemDuzen) {
    val islem = e.islem; val on = e.on
    val ilk = islem ?: on ?: bos(Tur.GIDER)
    val hesaplar = d.v.hesaplar.filter { !it.arsiv || it.id == ilk.hesapId || it.id == ilk.hedefHesapId }
    var tur by e.tut("tur") { mutableStateOf(ilk.tur) }
    var tutarMetin by e.tut("tutarMetin") { mutableStateOf(Para.duzenle(ilk.tutar)) }
    var gun by e.tut("gun") { mutableStateOf(ilk.gun) }
    var hesapId by e.tut("hesapId") { mutableStateOf(if (islem != null || on?.hesapId != null) ilk.hesapId else if (ilk.tur == Tur.VERDIM || ilk.tur == Tur.ALDIM) null else hesaplar.firstOrNull()?.id) }
    var hedefId by e.tut("hedefId") { mutableStateOf(ilk.hedefHesapId ?: hesaplar.getOrNull(1)?.id) }
    var kategoriId by e.tut("kategoriId") { mutableStateOf(ilk.kategoriId) }
    var kisiId by e.tut("kisiId") { mutableStateOf(ilk.kisiId) }
    var not by e.tut("not") { mutableStateOf(ilk.not) }
    var planli by e.tut("planli") { mutableStateOf(ilk.planli) }
    val formlar = e.tut("kalemler") { mutableStateListOf<KalemForm>().apply { addAll(ilk.kalemler.map { KalemForm.den(d, it) }) } }
    var indirimMetin by e.tut("indirim") { mutableStateOf(Para.duzenle(ilk.indirim)) }
    var kdv by e.tut("kdv") { mutableStateOf(ilk.kdv) }
    val fotolar = e.tut("fotolar") { mutableStateListOf<String>().apply { addAll(ilk.fotolar) } }
    /** yeni işlemde tekrar: null = tekrarlamaz */
    var siklik by e.tut("siklik") { mutableStateOf<Siklik?>(null) }
    var otomatik by e.tut("otomatik") { mutableStateOf(false) }
    /** çalışan hareketi (avans, maaş…): tür sabit, açıklamalar ona göre */
    val personel = ilk.personel
    val maasYazimi = personel == Personel.MAAS || personel == Personel.PRIM
    var takvim by remember { mutableStateOf(false) }
    var kisiSec by remember { mutableStateOf(false) }
    var urunSec by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    /** ileri tarihli (ödenmiş) kayıt için soru: ay yanlış seçilmiş olabilir */
    var ileriSor by remember { mutableStateOf(false) }
    var ileriOnay by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<String?>(null) }
    /** kolay görünüm: fiş, birimli hesap, "henüz ödenmedi", tekrar "Daha fazla seçenek"in altında */
    val kolay = d.kolay
    var ekAcik by e.tut("ekAcik") { mutableStateOf(ilk.fotolar.isNotEmpty() || ilk.planli || ilk.tekrarId != null) }

    val renk = turRengi(tur)
    val urunlu = tur != Tur.TRANSFER && personel == null
    val alis = tur == Tur.GIDER || tur == Tur.ALDIM
    val kalemler = if (urunlu) formlar.mapNotNull { it.kalem() } else emptyList()
    val kalemli = kalemler.isNotEmpty()
    /** satır açıksa tutar satırlardan hesaplanır (elle tutar kutusu gizlenir) */
    val satirli = urunlu && formlar.isNotEmpty()
    val araToplam = kalemler.sumOf { it.tutar }
    val kalemToplam = kalemliTutar(araToplam, Para.oku(indirimMetin) ?: 0L, kdv)
    /** yeni satırın birimi: bu kişiden son alınanın birimi, yoksa kg */
    fun yeniForm() = KalemForm(birim = d.kalemGecmisi(alis, kisiId).firstOrNull { it.second.urunId == 0 }?.second?.let { d.fiyatBirimi(it) } ?: "kg")

    fun kaydet() {
        val tutar = if (satirli) kalemToplam else tutarHesapla(tutarMetin)
        hata = when {
            satirli && (!kalemli || formlar.any { !it.bos && it.kalem() == null }) -> "Satırın fiyatını ve miktarını yaz (ya da satırı ✕ ile sil)"
            tutar == null || tutar <= 0 -> "Tutarı yaz"
            tur == Tur.TRANSFER && (hesapId == null || hedefId == null || hesapId == hedefId) -> "Transfer için iki farklı hesap seç"
            (tur == Tur.GELIR || tur == Tur.GIDER) && hesapId == null -> "Hesap seç"
            (tur == Tur.VERDIM || tur == Tur.ALDIM) && kisiId == null -> if (personel != null) "Çalışan seç" else "Kişi seç"
            personel != null && !maasYazimi && hesapId == null -> "Paranın çıktığı hesabı seç"
            else -> null
        }
        if (hata != null) return
        // tekrarlayan işlemin ilk kaydı ileri tarihli olabilir (ör. ayın 1'indeki kira): sormadan yaklaşanlara düşer
        val tekrarli = islem == null && siklik != null && personel == null
        if (tekrarli && gun > Tarih.bugun()) planli = true
        if (gun > Tarih.bugun() && !(planli && personel == null && tur != Tur.TRANSFER) && !ileriOnay) { ileriSor = true; ekAcik = true; return }
        val kayit =
            Islem(
                id = islem?.id ?: 0, tur = tur, tutar = tutar!!, gun = gun, dakika = islem?.dakika ?: Tarih.simdiDakika(),
                hesapId = if (maasYazimi) null else hesapId, hedefHesapId = if (tur == Tur.TRANSFER) hedefId else null,
                kategoriId = if (tur == Tur.GELIR || tur == Tur.GIDER) kategoriId else null,
                kisiId = if (tur == Tur.TRANSFER) null else kisiId, not = not.trim(), planli = planli && tur != Tur.TRANSFER && personel == null,
                // yevmiyenin "gün × ücret" satırı tutar değişmedikçe korunur (puantaj için)
                kalemler = if (urunlu) kalemler else if (personel != null && ilk.kalemler.isNotEmpty() && tutar == ilk.kalemler.sumOf { it.tutar }) ilk.kalemler else emptyList(),
                fotolar = fotolar.toList(), personel = personel,
                indirim = if (kalemli) Para.oku(indirimMetin) ?: 0L else 0, kdv = if (kalemli) kdv else 0,
                tekrarId = islem?.tekrarId,
            )
        if (tekrarli) {
            // önce tekrar kurulur, bu kayıt onun ilk dönemi sayılır
            val tid = d.tekrarKur(kayit, siklik!!, otomatik)
            d.islemKaydet(kayit.copy(tekrarId = tid))
            d.mesaj = "Kaydedildi · ${siklik!!.ad.lowercase()} tekrarlanacak"
        } else d.islemKaydet(kayit)
        d.kapat()
    }

    Column(Modifier.fillMaxSize()) {
        val ucretTipi = d.kisi(kisiId)?.ucretTipi ?: UcretTipi.AYLIK
        val baslik = when {
            islem != null -> if (personel != null) "${d.personelAdi(islem)} · düzenle" else "İşlemi düzenle"
            personel == Personel.AVANS -> "Avans ver"
            personel == Personel.MAAS -> when (ucretTipi) { UcretTipi.GUNLUK -> "Yevmiye yaz"; UcretTipi.HAFTALIK -> "Haftalık ücret yaz"; UcretTipi.AYLIK -> "Maaş yaz" }
            personel == Personel.PRIM -> "Prim / ek ödeme"
            personel == Personel.ODEME -> if (ucretTipi == UcretTipi.AYLIK) "Maaş öde" else "Ücret öde"
            kolay && on != null -> kolayBaslik(tur, hesapId != null, d.isModu)
            kolay -> "Yeni kayıt"
            else -> "Yeni işlem"
        }.let { if (kolay && islem != null && personel == null) "Kaydı düzelt" else it }
        fun turSec(t: Tur) {
            tur = t
            if ((t == Tur.GELIR || t == Tur.GIDER || t == Tur.TRANSFER) && hesapId == null) hesapId = hesaplar.firstOrNull()?.id
            if (kategoriId != null && d.kategori(kategoriId)?.gelir != (t == Tur.GELIR)) kategoriId = null
        }
        // Birimli hesap: kg / gram / metre / adet… fiyat × miktar = tutar
        val birimliBolum: @Composable () -> Unit = {
            val stoklu = d.isModu && d.v.urunler.isNotEmpty()
            if (formlar.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Kart(Modifier.weight(1f), onClick = { formlar += yeniForm() }, ic = 12.dp, renk = renk.copy(alpha = 0.07f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EmojiKutu("🧮", renk.copy(alpha = 0.15f), 36.dp); Spacer(Modifier.width(10.dp))
                            Column {
                                Text(if (kolay) "Kilo / adet hesapla" else "Birimli hesapla", fontWeight = FontWeight.Bold, color = renk)
                                Soluk(if (kolay) "Ör. 3 kg × 120 ₺ — tutarı kendisi bulur" else "kg, gram, metre, adet… fiyat × miktar", boyut = 12.sp)
                            }
                        }
                    }
                    if (stoklu) Kart(Modifier.weight(0.62f), onClick = { urunSec = true }, ic = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EmojiKutu("📦", MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), 36.dp); Spacer(Modifier.width(8.dp))
                            Text(if (kolay) "Ürünlerimden" else "Stoktan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BolumBaslik(if (alis) "Alınanlar" else "Verilenler / satılanlar")
                    formlar.forEachIndexed { idx, f ->
                        androidx.compose.runtime.key(f) {
                            KalemKart(d, f, alis, kisiId, islem?.id, renk) { formlar.removeAt(idx) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecimHap("+ Satır ekle", false, renk) { formlar += yeniForm() }
                        if (stoklu) SecimHap("📦 Stoktan ürün", false, renk) { urunSec = true }
                    }
                    if (kalemli) KalemToplamKart(d, araToplam, indirimMetin, { indirimMetin = it }, kdv, { kdv = it }, renk)
                }
            }
        }
        val notAlani: @Composable () -> Unit = {
            OutlinedTextField(not, { not = it.take(200) }, Modifier.fillMaxWidth(), label = { Text(if (kolay) "Not (istersen yaz)" else "Not (isteğe bağlı)") }, maxLines = 3)
        }
        UstCubuk(baslik, { d.kapat() }) {
            if (islem != null) IconButton({ silSor = true }) { Icon(Icons.Rounded.DeleteOutline, "Sil", tint = Renk.Gider) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Tür (çalışan hareketinde sabit)
            if (personel == null) {
                // kolay görünüm: yeni kayıtta büyük kutucuklar; düğmeden hazır geldiyse tür zaten belli (başlıkta yazar)
                if (kolay && islem == null) { if (on == null) KolayTurSecici(d, tur, ::turRengi) { turSec(it) } }
                else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tur.entries.forEach { t -> SecimHap(if (kolay) kolayTur(t, d.isModu).first else turAdi(t, d.isModu), tur == t, turRengi(t)) { turSec(t) } }
                }
            }
            if (kolay && personel == null) Text(kolayAciklama(d, tur, hesapId), fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else Soluk(personel?.let { personelAciklama(it, ucretTipi) } ?: turAciklama(d, tur, hesapId), boyut = 13.sp)

            // Tutar
            if (!satirli) {
                OutlinedTextField(
                    tutarMetin, { s -> tutarMetin = s.filter { it.isDigit() || it in ",.+-*/x×÷() " }.take(40) },
                    Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(if (kolay) "Ne kadar? (${d.v.ayar.para})" else "Tutar (${d.v.ayar.para})") },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, color = renk),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                // Hesap makinesi: sayı klavyesinde işaret olmadığı için düğmeyle eklenir (kolay görünümde "Daha fazla seçenek"le)
                if (!kolay || ekAcik || hesapMi(tutarMetin)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("+" to "+", "−" to "-", "×" to "*", "÷" to "/").forEach { (g, k) ->
                        SecimHap(g, false, renk, Modifier.width(48.dp)) { if (tutarMetin.isNotBlank() && tutarMetin.last() !in "+-*/") tutarMetin += k }
                    }
                    if (hesapMi(tutarMetin)) SecimHap("=", false, renk, Modifier.width(48.dp)) { tutarHesapla(tutarMetin)?.let { tutarMetin = Para.duzenle(it) } }
                    if (tutarMetin.isNotEmpty()) SecimHap("⌫", false, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.width(48.dp)) { tutarMetin = tutarMetin.dropLast(1) }
                }
                if (hesapMi(tutarMetin)) {
                    val sonuc = tutarHesapla(tutarMetin)
                    Soluk(if (sonuc != null) "= ${Para.yaz(sonuc, kurusGoster = sonuc % 100 != 0L)}" else "Hesap tamamlanmadı", boyut = 15.sp,
                        renk = if (sonuc != null) renk else Renk.Gider)
                }
            } else {
                Kart(renk = renk.copy(alpha = 0.1f)) {
                    Soluk(if ((Para.oku(indirimMetin) ?: 0L) > 0 || kdv > 0) "Toplam (indirim / KDV dahil)" else if (kalemli) "Tutar (kendiliğinden hesaplandı)" else "Tutar: aşağıya fiyat ve miktarı yaz", boyut = 13.sp)
                    Text(Para.yaz(kalemToplam, kurusGoster = kalemToplam % 100 != 0L), color = renk, fontWeight = FontWeight.Black, fontSize = 28.sp)
                }
            }

            // Birimli hesap (kolay görünümde satır yoksa "Daha fazla seçenek"in altında)
            if (urunlu && (!kolay || formlar.isNotEmpty())) birimliBolum()

            // Kişi
            if (tur == Tur.VERDIM || tur == Tur.ALDIM) {
                BolumBaslik(if (personel != null) "Çalışan" else if (kolay) (if (tur == Tur.VERDIM) "Kime?" else "Kimden?") else if (d.isModu) "Müşteri / tedarikçi" else "Kişi")
                val k = d.kisi(kisiId)
                Kart(onClick = { kisiSec = true }, ic = 12.dp, renk = if (kolay && k == null) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (k != null) { HarfYuvarlak(k.ad, Renk.Alacak, 38.dp); Spacer(Modifier.width(10.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(k?.ad ?: if (kolay) "👆 Kişi seçmek için dokun" else "Kişi seç", fontWeight = FontWeight.SemiBold, color = if (k == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            if (k != null) { val b = d.kisiBakiye(k.id); Soluk(bakiyeYazi(b, d.isModu, k.calisan), boyut = 12.5.sp) }
                        }
                        if (!kolay || k != null) Text("Değiştir", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }
                }
            }

            // Kategori
            if (tur == Tur.GELIR || tur == Tur.GIDER) {
                BolumBaslik(if (kolay) (if (tur == Tur.GIDER) "Neye harcadın?" else "Ne için geldi?") else "Kategori", "Düzenle") { d.git(Ekran.Kategoriler) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.v.kategoriler.filter { it.gelir == (tur == Tur.GELIR) }.forEach { k ->
                        SecimHap("${k.emoji} ${k.ad}", kategoriId == k.id, Renk.kat(k.renk)) { kategoriId = if (kategoriId == k.id) null else k.id }
                    }
                }
                // Bütçe: bu harcamayla kategorinin aylık sınırı nereye gelir
                val bk = d.kategori(kategoriId)
                if (tur == Tur.GIDER && bk != null && bk.butce > 0) {
                    val ay = Tarih.ayNo(gun)
                    val once = d.kategoriHarcama(bk.id, ay) - (if (islem != null && !islem.planli && islem.tur == Tur.GIDER && islem.kategoriId == bk.id && Tarih.ayNo(islem.gun) == ay) islem.tutar else 0L)
                    val bu = (if (satirli) kalemToplam else tutarHesapla(tutarMetin)) ?: 0L
                    val sonra = once + if (planli) 0L else bu
                    val oran = sonra.toFloat() / bk.butce
                    Soluk("🎯 ${bk.ad} bütçesi: ${Para.yaz(sonra)} / ${Para.yaz(bk.butce)}" + when { oran > 1f -> " · ${Para.yaz(sonra - bk.butce)} aşılıyor"; oran >= 0.8f -> " · %${(oran * 100).toInt()} doluyor"; else -> "" },
                        boyut = 13.sp, renk = when { oran > 1f -> Renk.Gider; oran >= 0.8f -> Renk.Borc; else -> MaterialTheme.colorScheme.onSurfaceVariant })
                }
            }

            // Hesap (maaş/prim yazımında para çıkmaz: hesap yok)
            // kolay görünümde düğmeden hazır gelen veresiye/borç kaydında para sorulmaz (veresiye olduğu belli);
            // parayla gelen kayıtta (ör. "Müşteri ödedi") "para girmedi" seçeneği gösterilmez
            val kisiTuru = (tur == Tur.VERDIM || tur == Tur.ALDIM) && personel == null
            val hazir = kolay && islem == null && on != null && kisiTuru
            val hesapGizli = maasYazimi || (hazir && on?.hesapId == null)
            if (!hesapGizli) BolumBaslik(
                if (kolay) when {
                    tur == Tur.TRANSFER -> "Nereden aldın?"
                    personel != null || tur == Tur.VERDIM -> "Para nereden çıktı?"
                    tur == Tur.GIDER -> "Hangi paradan ödedin?"
                    else -> "Para nereye girdi?"
                } else if (tur == Tur.TRANSFER) "Nereden" else if (personel != null) "Hangi hesaptan" else "Hesap",
            )
            if (!hesapGizli) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kisiTuru && !hazir) SecimHap(
                    if (kolay) (if (tur == Tur.VERDIM) "🚫 Para çıkmadı (veresiye)" else "🚫 Para girmedi (veresiye)")
                    else if (d.isModu) "Veresiye (kasaya işleme)" else "Hesaba işleme",
                    hesapId == null, Renk.Alacak,
                ) { hesapId = null }
                hesaplar.forEach { h -> SecimHap("${h.tur.emoji} ${h.ad}", hesapId == h.id) { hesapId = h.id } }
            }
            if (tur == Tur.TRANSFER) {
                BolumBaslik(if (kolay) "Nereye koydun?" else "Nereye")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    hesaplar.forEach { h -> SecimHap("${h.tur.emoji} ${h.ad}", hedefId == h.id, Renk.Mor) { hedefId = h.id } }
                }
            }

            // Tarih
            BolumBaslik(if (kolay) "Ne zaman?" else "Tarih")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val b = Tarih.bugun()
                SecimHap("Dün", gun == b - 1) { gun = b - 1 }
                SecimHap("Bugün", gun == b) { gun = b }
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface).clickable { takvim = true }.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.padding(end = 6.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(Tarih.noktali(gun), fontWeight = FontWeight.SemiBold)
                }
            }
            // Tarih yazıyla (ay açıkça görünsün); ileri tarihse uyar
            val ileri = gun - Tarih.bugun()
            if (ileri > 0 && !planli) Text("⚠️ ${Tarih.uzun(gun)} — bugünden $ileri gün sonra. Geçmiş bir alışsa takvimde AYI kontrol et.", color = Renk.Gider, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            else Soluk(Tarih.uzun(gun), boyut = 13.sp)

            // Kolay görünüm: not hemen burada, gerisi "Daha fazla seçenek"te
            if (kolay) {
                notAlani()
                if (!ekAcik) KolayGenisDugme(
                    "⚙️", "Daha fazla seçenek",
                    if (personel != null) "Fiş fotoğrafı" else "Fiş fotoğrafı, kilo/adet hesabı, sonra ödenecek, her ay tekrarla",
                    MaterialTheme.colorScheme.onSurfaceVariant,
                ) { ekAcik = true }
                else Soluk("⚙️ Daha fazla seçenek", boyut = 13.sp)
            }
            if (kolay && ekAcik && urunlu && formlar.isEmpty()) birimliBolum()

            // Fiş / fatura fotoğrafları
            if (!kolay || ekAcik) FisBolumu(fotolar)

            // Planlı
            if ((!kolay || ekAcik) && tur != Tur.TRANSFER && personel == null) {
                Kart(ic = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Henüz ödenmedi", fontWeight = FontWeight.SemiBold)
                            Soluk("Yaklaşan ödeme olarak hatırla; ödenince bakiyeye işlenir.", boyut = 12.5.sp)
                        }
                        Switch(planli, { planli = it })
                    }
                }
            }

            // Tekrarla (yalnız yeni işlemde; düzenlemede tekrar bilgisi gösterilir)
            if ((!kolay || ekAcik || islem?.tekrarId != null) && personel == null) {
                val tk = d.tekrar(islem?.tekrarId)
                if (islem != null) {
                    if (tk != null) Kart(onClick = { d.git(Ekran.Tekrarlar) }, ic = 12.dp, renk = Renk.Mor.copy(alpha = 0.08f)) {
                        Text("🔁 ${tk.siklik.ad} tekrarlanıyor" + if (tk.durdu) " (durduruldu)" else "", fontWeight = FontWeight.SemiBold, color = Renk.Mor)
                        Soluk("Bu kayıttaki değişiklik yalnız bu dönemi etkiler. Tutarı kalıcı değiştirmek ya da durdurmak için dokun.", boyut = 12.5.sp)
                    }
                } else Kart(ic = 12.dp) {
                    Text("🔁 Tekrarla", fontWeight = FontWeight.SemiBold)
                    Soluk("Kira, fatura, maaş, abonelik gibi düzenli işlemler kendiliğinden gelsin.", boyut = 12.5.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecimHap("Tekrarlama", siklik == null) { siklik = null }
                        Siklik.entries.forEach { s -> SecimHap(s.ad, siklik == s, Renk.Mor) { siklik = s } }
                    }
                    siklik?.let { s ->
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (otomatik) "Günü gelince kendiliğinden kaydet" else "Günü gelmeden hatırlat", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Soluk(if (otomatik) "Sormadan bakiyeye işlenir (ör. maaş, otomatik ödeme)." else "5 gün önce Yaklaşan ödemeler'e düşer; \"Ödendi\" deyince işlenir.", boyut = 12.sp)
                            }
                            Switch(otomatik, { otomatik = it })
                        }
                        Soluk("Sonraki: ${Tarih.uzun(sonrakiTarih(gun, s))}", boyut = 12.5.sp, renk = Renk.Mor)
                    }
                }
            }

            if (!kolay) notAlani()
            hata?.let { Text("⚠️ $it", color = Renk.Gider, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(16.dp)) {
            BuyukDugme(if (islem == null) "Kaydet" else "Güncelle", firca = androidx.compose.ui.graphics.Brush.linearGradient(listOf(renk, renk.copy(alpha = 0.8f)))) { kaydet() }
        }
    }

    if (takvim) {
        val st = rememberDatePickerState(initialSelectedDateMillis = gun * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { takvim = false },
            confirmButton = { TextButton({ st.selectedDateMillis?.let { gun = (it / 86_400_000L).toInt() }; takvim = false }) { Text("Tamam") } },
            dismissButton = { TextButton({ takvim = false }) { Text("Vazgeç") } },
        ) { DatePicker(st) }
    }
    if (kisiSec) KisiSecici(d, onKapat = { kisiSec = false }) { kisiId = it; kisiSec = false }
    if (urunSec) UrunSecici(d, onKapat = { urunSec = false }) { u ->
        val satis = tur == Tur.GELIR || tur == Tur.VERDIM
        formlar.removeAll { it.bos }
        formlar += KalemForm(u.id, "", u.birim, u.birim, "1", Para.duzenle(if (satis) u.satis else u.alis))
        if (tur == Tur.GELIR && kategoriId == null) kategoriId = d.v.kategoriler.firstOrNull { it.gelir }?.id
        urunSec = false
    }
    if (ileriSor) {
        AlertDialog(
            onDismissRequest = { ileriSor = false },
            title = { Text("Tarih ileride") },
            text = { Text("Seçtiğin tarih ${Tarih.uzun(gun)}; bugünden ${gun - Tarih.bugun()} gün sonra. Geçmiş bir alış/satışsa ay yanlış seçilmiş olabilir.\n\nHenüz ödenmediyse \"Henüz ödenmedi\" anahtarını aç.") },
            confirmButton = { TextButton({ ileriSor = false; ileriOnay = true; kaydet() }) { Text("Bu tarihle kaydet") } },
            dismissButton = { TextButton({ ileriSor = false; takvim = true }) { Text("Tarihi düzelt") } },
        )
    }
    if (silSor && islem != null) {
        AlertDialog(
            onDismissRequest = { silSor = false },
            title = { Text("İşlem silinsin mi?") },
            text = { Text("${d.islemBaslik(islem)} · ${Para.yaz(islem.tutar)} kalıcı olarak silinecek.") },
            confirmButton = { TextButton({ silSor = false; d.islemSil(islem.id); d.kapat() }) { Text("Sil", color = Renk.Gider) } },
            dismissButton = { TextButton({ silSor = false }) { Text("Vazgeç") } },
        )
    }
}

private fun personelAciklama(p: Personel, u: UcretTipi): String = when (p) {
    Personel.AVANS -> "Çalışana avans: seçtiğin hesaptan çıkar, ${if (u == UcretTipi.AYLIK) "maaşından" else "ücretinden"} düşülür."
    Personel.ODEME -> "${if (u == UcretTipi.AYLIK) "Maaş" else "Ücret"} ödemesi: seçtiğin hesaptan çıkar, çalışana borcun azalır."
    Personel.MAAS -> when (u) {
        UcretTipi.GUNLUK -> "Yevmiyeyi hesabına yaz: çalışana borçlanırsın (gider sayılır). Avanslar kendiliğinden düşülür; kalanı \"Ücret öde\" ile ödersin."
        UcretTipi.HAFTALIK -> "Haftalık ücreti hesabına yaz: çalışana borçlanırsın (gider sayılır). Avanslar kendiliğinden düşülür; kalanı \"Ücret öde\" ile ödersin."
        UcretTipi.AYLIK -> "Maaşı hesabına yaz: çalışana borçlanırsın (gider sayılır). Verdiğin avanslar kendiliğinden düşülür; kalanı \"Maaş öde\" ile ödersin."
    }
    Personel.PRIM -> "Prim, mesai ya da ek ödemeyi hesabına yaz: çalışana borçlanırsın (gider sayılır)."
}

private fun turAciklama(d: UygulamaDurum, t: Tur, hesapId: Int?): String {
    val h = d.hesap(hesapId)?.ad
    return when (t) {
        Tur.GIDER -> "Harcama: seçtiğin hesaptan para çıkar."
        Tur.GELIR -> if (d.isModu) "Peşin satış ya da gelir: seçtiğin hesaba para girer." else "Maaş, ek gelir vb.: seçtiğin hesaba para girer."
        Tur.TRANSFER -> "Hesaplar arası aktarım (ör. bankadan nakit çekme). Gelir/gider sayılmaz."
        Tur.VERDIM -> if (h == null) (if (d.isModu) "Veresiye satış: müşteri sana borçlanır, kasaya para girmez." else "Bir şey verdim, karşılığını alacağım: kişi sana borçlanır.")
            else "Para verdim (ödeme / borç verme): $h hesabından çıkar."
        Tur.ALDIM -> if (h == null) (if (d.isModu) "Veresiye alış: tedarikçiye borçlanırsın, kasadan para çıkmaz." else "Bir şey aldım, karşılığını ödeyeceğim: sen borçlanırsın.")
            else "Para aldım (tahsilat / borç alma): $h hesabına girer."
    }
}

fun bakiyeYazi(b: Long, isModu: Boolean, calisan: Boolean = false): String = when {
    calisan && b > 0 -> "Avans fazlası: ${Para.yaz(b)}"
    calisan && b < 0 -> "Ödenecek ücret: ${Para.yaz(-b)}"
    b > 0 -> "Sana borçlu: ${Para.yaz(b)}"
    b < 0 -> "Sen borçlusun: ${Para.yaz(-b)}"
    else -> "Hesap kapalı"
}

/** Kişi seçme penceresi (arama + yeni kişi) */
@Composable
fun KisiSecici(d: UygulamaDurum, onKapat: () -> Unit, sec: (Int) -> Unit) {
    var ara by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (d.isModu) "Müşteri / tedarikçi seç" else "Kişi seç") },
        text = {
            Column {
                OutlinedTextField(ara, { ara = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ara ya da yeni ad yaz") })
                Spacer(Modifier.height(8.dp))
                val q = trKucuk(ara.trim())
                val liste = d.v.kisiler.filter { q.isEmpty() || trKucuk(it.ad).contains(q) }.sortedBy { trKucuk(it.ad) }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    if (ara.isNotBlank() && d.v.kisiler.none { trKucuk(it.ad) == q }) item {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { sec(d.kisiKaydet(Kisi(0, ara.trim(), tur = if (d.isModu) KisiTuru.MUSTERI else KisiTuru.DIGER))) }.padding(10.dp)) {
                            Text("➕ \"${ara.trim()}\" ekle", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    items(liste, key = { it.id }) { k ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { sec(k.id) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            HarfYuvarlak(k.ad, Renk.Alacak, 34.dp); Spacer(Modifier.width(10.dp))
                            Column { Text(k.ad, fontWeight = FontWeight.SemiBold); Soluk(bakiyeYazi(d.kisiBakiye(k.id), d.isModu, k.calisan), boyut = 12.sp) }
                        }
                    }
                    if (liste.isEmpty() && ara.isBlank()) item { Soluk("Henüz kişi yok. Adını yazıp ekle.") }
                }
            }
        },
        confirmButton = { TextButton(onKapat) { Text("Kapat") } },
    )
}

/** Ürün seçme penceresi */
@Composable
fun UrunSecici(d: UygulamaDurum, onKapat: () -> Unit, sec: (Urun) -> Unit) {
    var ara by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Ürün seç") },
        text = {
            Column {
                OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ara") })
                Spacer(Modifier.height(8.dp))
                val q = trKucuk(ara.trim())
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(d.v.urunler.filter { q.isEmpty() || trKucuk(it.ad).contains(q) }.sortedBy { trKucuk(it.ad) }, key = { it.id }) { u ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { sec(u) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(u.ad, fontWeight = FontWeight.SemiBold); Soluk("Stok: ${miktarYaz(d.stok(u))} ${u.birim}", boyut = 12.sp) }
                            Text(Para.yaz(u.satis), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton({ onKapat(); d.git(Ekran.Stok) }) { Text("Ürünleri yönet") } },
        dismissButton = { TextButton(onKapat) { Text("Kapat") } },
    )
}
