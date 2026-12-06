package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Birimli hesap satırının düzenleme durumu (yazılan metinler olduğu gibi tutulur; "1," yazarken virgül kaybolmaz).
 * birim: miktarın birimi · fiyatBirim: fiyatın birimi (ör. fiyat kg, miktar gram).
 */
class KalemForm(urunId: Int = 0, ad: String = "", birim: String = "kg", fiyatBirim: String = birim, miktar: String = "", fiyat: String = "") {
    var urunId by mutableStateOf(urunId)
    var ad by mutableStateOf(ad)
    var birim by mutableStateOf(birim)
    var fiyatBirim by mutableStateOf(fiyatBirim)
    var miktar by mutableStateOf(miktar)
    var fiyat by mutableStateOf(fiyat)

    /** hiçbir şey yazılmamış satır (kaydederken atlanır) */
    val bos: Boolean get() = urunId == 0 && ad.isBlank() && miktar.isBlank() && fiyat.isBlank()

    /** Geçerli kalem ya da (miktar/fiyat eksikse) null */
    fun kalem(): Kalem? {
        val m = miktarOku(miktar)?.takeIf { it > 0 } ?: return null
        val f = Para.oku(fiyat) ?: return null
        return Kalem(urunId, m, f, if (urunId == 0) ad.trim() else "", birim, fiyatBirim)
    }

    companion object {
        fun den(d: UygulamaDurum, k: Kalem) = KalemForm(
            k.urunId, k.ad, d.miktarBirimi(k), d.fiyatBirimi(k),
            if (k.miktar == 0L) "" else miktarYaz(k.miktar), Para.duzenle(k.fiyat),
        )
    }
}

private fun sayiSuz(s: String) = s.filter { it.isDigit() || it == ',' || it == '.' }.take(12)

/** Küçük seçim hapı (birim seçimi) */
@Composable
private fun BirimHap(metin: String, secili: Boolean, renk: Color, tik: () -> Unit) {
    Box(
        Modifier.clip(CircleShape)
            .background(if (secili) renk else Color.Transparent)
            .border(1.dp, if (secili) renk else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = tik).padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(metin, color = if (secili) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1) }
}

/**
 * Tek kalem: ne alındı, hangi birimle satılıyor, birim fiyatı, miktar → tutar kendiliğinden.
 * alis: alış (tedarikçi / gider) mı — öneriler ve son fiyat buna göre.
 */
@Composable
fun KalemKart(d: UygulamaDurum, f: KalemForm, alis: Boolean, kisiId: Int?, islemId: Int?, renk: Color, kaldir: () -> Unit) {
    val u = if (f.urunId != 0) d.urun(f.urunId) else null
    val k = f.kalem()
    Kart(ic = 12.dp) {
        // Ad
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (f.urunId != 0) {
                Column(Modifier.weight(1f)) {
                    Text("📦 ${u?.ad ?: "Silinmiş ürün"}", fontWeight = FontWeight.SemiBold)
                    if (u != null) Soluk("Stok: ${miktarYaz(d.stok(u))} ${u.birim}", boyut = 12.sp)
                }
            } else OutlinedTextField(
                f.ad, { f.ad = it.take(40) }, Modifier.weight(1f), singleLine = true,
                label = { Text(if (alis) "Ne aldın? (ör. un, kumaş, kablo)" else "Ne verdin / sattın?") },
            )
            IconButton(kaldir) { Icon(Icons.Rounded.Close, "Satırı sil") }
        }

        // Daha önce yazılanlar: dokununca ad, birim ve son fiyat gelir
        if (f.urunId == 0 && f.fiyat.isBlank()) {
            val oneriler = d.kalemOnerileri(f.ad, alis, kisiId, islemId).filter { trKucuk(it.second.ad) != trKucuk(f.ad.trim()) || f.fiyat.isBlank() }
            if (oneriler.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    oneriler.forEach { (_, ok) ->
                        val fb = d.fiyatBirimi(ok)
                        BirimHap("${ok.ad} · ${Para.yaz(ok.fiyat)}/$fb", false, renk) {
                            f.ad = ok.ad; f.fiyatBirim = fb; f.birim = d.miktarBirimi(ok).takeIf { it in Birimler.kardesler(fb) } ?: fb
                            f.fiyat = Para.duzenle(ok.fiyat)
                        }
                    }
                }
            }
        }

        // Birim (yalnız serbest kalemde; stok ürününün birimi sabit)
        if (f.urunId == 0) {
            Soluk("Neyle satılıyor?", Modifier.padding(top = 10.dp, bottom = 4.dp), boyut = 12.5.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Birimler.liste.forEach { b -> BirimHap(b, f.fiyatBirim == b, renk) { f.fiyatBirim = b; f.birim = b } }
            }
        }

        // Fiyat × miktar
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                f.fiyat, { f.fiyat = sayiSuz(it) }, Modifier.weight(1f), singleLine = true,
                label = { Text(Birimler.fiyatEtiketi(f.fiyatBirim)) }, suffix = { Text(d.v.ayar.para) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            OutlinedTextField(
                f.miktar, { f.miktar = sayiSuz(it) }, Modifier.weight(1f), singleLine = true,
                label = { Text(if (f.birim == "adet") "Kaç adet?" else "Ne kadar?") }, suffix = { Text(f.birim) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        // Miktar başka birimle (kg fiyatı, gram miktar…)
        val kardes = Birimler.kardesler(f.fiyatBirim)
        if (kardes.size > 1) {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Soluk("Miktarı", boyut = 12.5.sp)
                kardes.forEach { b -> BirimHap(b, f.birim == b, renk) { f.birim = b } }
                Soluk("ile yaz", boyut = 12.5.sp)
            }
        }

        // Sonuç
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(renk.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (k != null) {
                Soluk(hesapMetni(d, k), Modifier.weight(1f), boyut = 13.sp)
                Spacer(Modifier.width(8.dp))
                Text(Para.yaz(k.tutar, kurusGoster = k.tutar % 100 != 0L), color = renk, fontWeight = FontWeight.Black, fontSize = 18.sp)
            } else Soluk("Fiyatı ve miktarı yaz, tutar kendiliğinden hesaplansın.", boyut = 13.sp)
        }

        // Son alış / satış fiyatı ile karşılaştırma
        val ad = if (f.urunId != 0) u?.ad ?: "" else f.ad
        val son = if (ad.isNotBlank()) d.sonFiyat(ad, f.fiyatBirim, alis, kisiId, islemId) else null
        if (son != null) {
            val (si, sk) = son
            val kimden = d.kisi(si.kisiId)?.takeIf { it.id != kisiId }?.ad?.let { " · $it" } ?: ""
            val yeni = Para.oku(f.fiyat)
            val fark = if (yeni != null && sk.fiyat > 0) ((yeni - sk.fiyat) * 1000 / sk.fiyat) else null
            val farkMetin = when {
                fark == null || fark == 0L -> ""
                fark > 0 -> "  ▲ %${yuzde(fark)} pahalı"
                else -> "  ▼ %${yuzde(-fark)} ucuz"
            }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Son ${if (alis) "alış" else "satış"}: ${Para.yaz(sk.fiyat, kurusGoster = sk.fiyat % 100 != 0L)}/${d.fiyatBirimi(sk)} · ${Tarih.goreli(si.gun)}$kimden$farkMetin",
                    Modifier.weight(1f), fontSize = 12.5.sp,
                    color = when { fark == null || fark == 0L -> MaterialTheme.colorScheme.onSurfaceVariant; (fark > 0) == alis -> Renk.Gider; else -> Renk.Gelir },
                )
                if (f.fiyat.isBlank()) Text("Aynı fiyat", Modifier.clip(RoundedCornerShape(8.dp)).clickable { f.fiyat = Para.duzenle(sk.fiyat) }.padding(6.dp),
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

/** Boş birimli satır: birimi bu kişiden son alınanınki, yoksa kg */
fun bosKalem(d: UygulamaDurum, kisiId: Int?): Kalem {
    val b = d.kalemGecmisi(true, kisiId).firstOrNull { it.second.urunId == 0 }?.second?.let { d.fiyatBirimi(it) } ?: "kg"
    return Kalem(0, 0, 0, "", b, b)
}

/** Kişi ekranında bir ürün satırı: son fiyat, değişim, toplam; dokununca aynı üründen yeni kayıt */
@Composable
fun UrunOzetSatiri(d: UygulamaDurum, k: Kisi, o: UygulamaDurum.UrunOzet, alis: Boolean) {
    val (si, sk) = o.son
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
            val kalem = Kalem(sk.urunId, 0, sk.fiyat, sk.ad, d.fiyatBirimi(sk), d.fiyatBirimi(sk))
            d.git(Ekran.IslemDuzen(null, bos(if (alis) Tur.ALDIM else Tur.VERDIM).copy(kisiId = k.id, kalemler = listOf(kalem))))
        }.padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(o.ad, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Soluk(
                "Son: ${Para.yaz(sk.fiyat, kurusGoster = sk.fiyat % 100 != 0L)}/${o.birim} · ${Tarih.goreli(si.gun)} · toplam ${miktarYaz(o.miktar)} ${o.birim}" +
                    if (o.sayi > 1) " (${o.sayi} kez)" else "",
                boyut = 12.5.sp,
            )
        }
        o.onceki?.takeIf { it > 0 }?.let { once ->
            val binde = (sk.fiyat - once) * 1000 / once
            if (binde != 0L) Text(
                if (binde > 0) "▲ %${yuzde(binde)}" else "▼ %${yuzde(-binde)}",
                Modifier.padding(end = 6.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                color = if ((binde > 0) == alis) Renk.Gider else Renk.Gelir,
            )
        }
        Text(if (alis) "Tekrar al" else "Tekrar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/** binde → "12,5" */
private fun yuzde(binde: Long): String = if (binde % 10 == 0L) "${binde / 10}" else "${binde / 10},${binde % 10}"

/** "750 g = 0,75 kg × 120 ₺ = 90 ₺" ya da "2,5 kg × 120 ₺" */
fun hesapMetni(d: UygulamaDurum, k: Kalem): String {
    val mb = d.miktarBirimi(k); val fb = d.fiyatBirimi(k)
    val fiyat = Para.yaz(k.fiyat, kurusGoster = k.fiyat % 100 != 0L)
    return if (mb != fb) "${miktarYaz(k.miktar)} $mb = ${miktarYaz(k.olcuMiktar)} $fb × $fiyat"
    else "${miktarYaz(k.miktar)} $mb × $fiyat"
}

/** Kalemlerin altında: ara toplam, indirim, KDV, genel toplam */
@Composable
fun KalemToplamKart(d: UygulamaDurum, ara: Long, indirimMetin: String, indirimDegis: (String) -> Unit, kdv: Int, kdvDegis: (Int) -> Unit, renk: Color) {
    val indirim = Para.oku(indirimMetin) ?: 0L
    val net = (ara - indirim).coerceAtLeast(0)
    val kdvTutar = kalemliTutar(ara, indirim, kdv) - net
    Kart(ic = 12.dp, renk = renk.copy(alpha = 0.06f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ara toplam", Modifier.weight(1f)); Text(Para.yaz(ara, kurusGoster = ara % 100 != 0L), fontWeight = FontWeight.Bold)
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                indirimMetin, { indirimDegis(sayiSuz(it)) }, Modifier.weight(1f), singleLine = true,
                label = { Text("İndirim (isteğe bağlı)") }, suffix = { Text(d.v.ayar.para) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Soluk("KDV ekle", boyut = 13.sp)
            listOf(0, 1, 10, 20).forEach { o -> BirimHap(if (o == 0) "Yok" else "%$o", kdv == o, renk) { kdvDegis(o) } }
        }
        if (indirim > 0 || kdv > 0) {
            Spacer(Modifier.padding(top = 6.dp))
            if (indirim > 0) Soluk("İndirim: −${Para.yaz(indirim, kurusGoster = indirim % 100 != 0L)}", boyut = 13.sp)
            if (kdv > 0) Soluk("KDV %$kdv: +${Para.yaz(kdvTutar, kurusGoster = kdvTutar % 100 != 0L)}", boyut = 13.sp)
        }
    }
}
