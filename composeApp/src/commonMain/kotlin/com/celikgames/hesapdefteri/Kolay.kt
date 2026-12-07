package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Kolay görünüm: muhasebe sözleri yerine gündelik dil ("Gider" → "Para harcadım"),
 * büyük düğmeler ve "Nasıl kullanılır?" kartı. Ayarlar → Görünüm'den kapatılırsa eski görünüm gelir.
 */

/** İşlem türünün kolay adı ve bir satırlık açıklaması (seçim kutucukları için) */
fun kolayTur(t: Tur, isModu: Boolean): Pair<String, String> = when (t) {
    Tur.GIDER -> if (isModu) "Masraf / alış" to "Kasadan para çıktı" else "Para harcadım" to "Market, fatura, kira…"
    Tur.GELIR -> if (isModu) "Peşin sattım" to "Kasaya para girdi" else "Para geldi" to "Maaş, ek gelir…"
    Tur.VERDIM -> if (isModu) "Verdim" to "Veresiye satış ya da ödeme" else "Birine verdim" to "Borç verdim / borcumu ödedim"
    Tur.ALDIM -> if (isModu) "Aldım" to "Müşteri ödedi ya da veresiye mal" else "Birinden aldım" to "Borç aldım / bana ödendi"
    Tur.TRANSFER -> "Hesaptan hesaba" to "Bankadan para çektim gibi"
}

fun kolayTurEmoji(t: Tur, isModu: Boolean): String = when (t) {
    Tur.GIDER -> "💸"; Tur.GELIR -> if (isModu) "🛒" else "💰"; Tur.VERDIM -> "🤝"; Tur.ALDIM -> "🙌"; Tur.TRANSFER -> "↔️"
}

/** Hazır gelen (tür seçilmiş) formun başlığı: kullanıcının bastığı düğmenin adı */
fun kolayBaslik(t: Tur, hesapli: Boolean, isModu: Boolean): String = when (t) {
    Tur.GIDER -> if (isModu) "Masraf / alış" else "Para harcadım"
    Tur.GELIR -> if (isModu) "Peşin sattım" else "Para geldi"
    Tur.VERDIM -> if (isModu) (if (hesapli) "Ödeme yaptım" else "Veresiye sattım") else (if (hesapli) "Birine para verdim" else "Borç yazdım")
    Tur.ALDIM -> if (isModu) (if (hesapli) "Para aldım" else "Veresiye mal aldım") else (if (hesapli) "Birinden para aldım" else "Bana borç yazıldı")
    Tur.TRANSFER -> "Hesaptan hesaba"
}

/** Formun altındaki tek cümlelik "bu ne demek?" açıklaması (kolay görünüm) */
fun kolayAciklama(d: UygulamaDurum, t: Tur, hesapId: Int?): String {
    val h = d.hesap(hesapId)?.ad
    return when (t) {
        Tur.GIDER -> "Ne kadar harcadığını yaz, neye harcadığını seç, Kaydet'e bas."
        Tur.GELIR -> if (d.isModu) "Satıştan aldığın parayı yaz, Kaydet'e bas." else "Eline geçen parayı yaz, Kaydet'e bas."
        Tur.VERDIM -> if (h == null) (if (d.isModu) "Müşteri malı aldı ama parasını sonra verecek. Ona borç yazılır." else "Birine bir şey verdin, sonra geri alacaksın. O sana borçlu olur.")
            else "Para \"$h\" hesabından çıkar. Kime verdiğini seç; borcun varsa azalır."
        Tur.ALDIM -> if (h == null) (if (d.isModu) "Malı aldın ama parasını sonra vereceksin. Sen borçlu olursun." else "Birinden bir şey aldın, sonra ödeyeceksin. Sen borçlu olursun.")
            else "Para \"$h\" hesabına girer. Kimden aldığını seç; borcu varsa azalır."
        Tur.TRANSFER -> "Paranı bir yerden öbürüne taşıdın (ör. bankadan çektin). Harcama sayılmaz."
    }
}

/** Büyük, açıklamalı işlem düğmesi (ana sayfa ve tür seçimi) */
@Composable
fun KolayDugme(modifier: Modifier, emoji: String, baslik: String, alt: String, renk: Color, secili: Boolean = false, tik: () -> Unit) {
    val sekil = RoundedCornerShape(20.dp)
    Column(
        modifier.heightIn(min = 112.dp).clip(sekil)
            .background(if (secili) renk.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (secili) renk else renk.copy(alpha = 0.25f), sekil)
            .clickable(onClick = tik).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        EmojiKutu(emoji, renk.copy(alpha = 0.16f), 44.dp)
        Spacer(Modifier.height(4.dp))
        Text(baslik, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (secili) renk else MaterialTheme.colorScheme.onSurface, maxLines = 2)
        Soluk(alt, boyut = 12.sp, satir = 2)
    }
}

/** Geniş tek satırlık kolay düğme ("Başka bir işlem", "Hesaptan hesaba") */
@Composable
fun KolayGenisDugme(emoji: String, baslik: String, alt: String, renk: Color, secili: Boolean = false, tik: () -> Unit) {
    val sekil = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(sekil)
            .background(if (secili) renk.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (secili) renk else renk.copy(alpha = 0.2f), sekil)
            .clickable(onClick = tik).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiKutu(emoji, renk.copy(alpha = 0.16f), 40.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(baslik, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (secili) renk else MaterialTheme.colorScheme.onSurface)
            Soluk(alt, boyut = 12.sp)
        }
    }
}

/** Formun en üstünde: ne yaptığını büyük kutucuklardan seç */
@Composable
fun KolayTurSecici(d: UygulamaDurum, secili: Tur, renkVer: (Tur) -> Color, sec: (Tur) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ne yaptın?", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        val sira = if (d.isModu) listOf(Tur.GELIR, Tur.GIDER, Tur.VERDIM, Tur.ALDIM) else listOf(Tur.GIDER, Tur.GELIR, Tur.VERDIM, Tur.ALDIM)
        sira.chunked(2).forEach { ikili ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ikili.forEach { t ->
                    val (ad, alt) = kolayTur(t, d.isModu)
                    KolayDugme(Modifier.weight(1f), kolayTurEmoji(t, d.isModu), ad, alt, renkVer(t), secili == t) { sec(t) }
                }
            }
        }
        if (d.v.hesaplar.count { !it.arsiv } > 1 || secili == Tur.TRANSFER) {
            val (ad, alt) = kolayTur(Tur.TRANSFER, d.isModu)
            KolayGenisDugme("↔️", ad, alt, renkVer(Tur.TRANSFER), secili == Tur.TRANSFER) { sec(Tur.TRANSFER) }
        }
    }
}

/** Ana sayfadaki büyük düğmeler: en sık yapılan 4 iş + "başka bir işlem" */
@Composable
fun KolayAnaDugmeler(d: UygulamaDurum) {
    val kasa = d.v.hesaplar.firstOrNull { !it.arsiv }?.id
    data class D(val emoji: String, val ad: String, val alt: String, val renk: Color, val on: Islem)
    val liste = if (d.isModu) listOf(
        D("🛒", "Peşin sattım", "Para kasaya girdi", Renk.Gelir, bos(Tur.GELIR)),
        D("📒", "Veresiye sattım", "Müşteri sonra ödeyecek", Renk.Alacak, bos(Tur.VERDIM)),
        D("💵", "Müşteri ödedi", "Borcundan düşer", Renk.Zumrut, bos(Tur.ALDIM).copy(hesapId = kasa)),
        D("💸", "Masraf / alış", "Kasadan para çıktı", Renk.Gider, bos(Tur.GIDER)),
    ) else listOf(
        D("💸", "Para harcadım", "Market, fatura, kira…", Renk.Gider, bos(Tur.GIDER)),
        D("💰", "Para geldi", "Maaş, ek gelir…", Renk.Gelir, bos(Tur.GELIR)),
        D("🤝", "Birine para verdim", "Borç verdim / borcumu ödedim", Renk.Alacak, bos(Tur.VERDIM).copy(hesapId = kasa)),
        D("🙌", "Birinden para aldım", "Borç aldım / bana ödendi", Renk.Borc, bos(Tur.ALDIM).copy(hesapId = kasa)),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ne yapmak istiyorsun?", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        liste.chunked(2).forEach { ikili ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ikili.forEach { b -> KolayDugme(Modifier.weight(1f), b.emoji, b.ad, b.alt, b.renk) { d.git(Ekran.IslemDuzen(null, b.on)) } }
            }
        }
        KolayGenisDugme("➕", "Başka bir şey", if (d.isModu) "Veresiye mal aldım, tedarikçiye ödedim, hesaptan hesaba…" else "Veresiye aldım, hesaptan hesaba…", MaterialTheme.colorScheme.primary) {
            d.git(Ekran.IslemDuzen(null))
        }
    }
}

/** "Nasıl kullanılır?" kartı: üç adımda anlatır, "Anladım" ile kapanır */
@Composable
fun KolayYardimKarti(d: UygulamaDurum) {
    if (d.v.ayar.yardimKapali) return
    Kart(renk = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)) {
        Text("👋 Nasıl kullanılır?", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        Spacer(Modifier.height(6.dp))
        val adimlar = if (d.isModu) listOf(
            "1️⃣  Satış yapınca \"Peşin sattım\"a bas, tutarı yaz, Kaydet.",
            "2️⃣  Veresiye verince \"Veresiye sattım\", müşteri ödeyince \"Müşteri ödedi\".",
            "3️⃣  Kim ne kadar borçlu? Alttaki \"Kişiler\"e bak.",
        ) else listOf(
            "1️⃣  Para harcayınca \"Para harcadım\"a bas, tutarı yaz, Kaydet.",
            "2️⃣  Maaş ya da para gelince \"Para geldi\".",
            "3️⃣  Birine borç verince \"Birine para verdim\". Kim ne kadar borçlu, \"Kişiler\"de görünür.",
        )
        adimlar.forEach { Text(it, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp)) }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SecimHap("👍 Anladım", true) { d.ayar { it.copy(yardimKapali = true) } }
            Soluk("Yanlış girersen kayda dokunup düzeltebilirsin.", boyut = 12.sp, modifier = Modifier.weight(1f))
        }
    }
}
