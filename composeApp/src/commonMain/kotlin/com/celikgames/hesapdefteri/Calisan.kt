package com.celikgames.hesapdefteri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tek günlükçüye gün yaz: kaç gün (yarım gün adımlı) + hangi gün */
@Composable
fun GunYazPencere(d: UygulamaDurum, k: Kisi, kapat: () -> Unit) {
    val b = Tarih.bugun()
    var gun by remember { mutableStateOf(b) }
    var sayi by remember { mutableStateOf(1000L) }   // ×1000: 1 gün
    val tek = sayi <= 1000L
    val zatenVar = tek && d.yevmiyeVar(k.id, gun)
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text("☀️ ${k.ad} · gün yaz") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (k.maas <= 0) Text("Önce kişiyi düzenleyip yevmiyesini (günlük ücretini) yaz.", color = Renk.Gider, fontWeight = FontWeight.SemiBold)
                Text("Kaç gün çalıştı?", fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecimHap("−", false) { if (sayi > 500) sayi -= 500 }
                    Text("${miktarYaz(sayi)} gün", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    SecimHap("+", false) { if (sayi < 31_000) sayi += 500 }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(500L to "Yarım", 1000L to "1 gün", 6000L to "6 gün").forEach { (m, a) -> SecimHap(a, sayi == m, Renk.Mor) { sayi = m } }
                }
                Text(if (tek) "Hangi gün?" else "Son çalıştığı gün", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SecimHap("Bugün", gun == b) { gun = b }
                    SecimHap("Dün", gun == b - 1) { gun = b - 1 }
                    SecimHap("Önceki gün", gun == b - 2) { gun = b - 2 }
                }
                if (k.maas > 0) Soluk("${miktarYaz(sayi)} gün × ${Para.yaz(k.maas)} = ${Para.yaz(Kalem(0, sayi, k.maas, "", "gün", "gün").tutar)} hesabına yazılır.", boyut = 13.sp, renk = Renk.Mor)
                if (zatenVar) Text("⚠️ ${Tarih.kisa(gun)} için yevmiye zaten yazılmış.", color = Renk.Gider, fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton({ if (k.maas > 0 && !zatenVar) { d.yevmiyeYaz(listOf(k to sayi), gun, tek); kapat() } }) { Text("Yaz", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(kapat) { Text("Vazgeç") } },
    )
}

/** Günlükçüler: o gün kim tam, kim yarım gün çalıştı, kim gelmedi → tek seferde yevmiye */
@Composable
fun TopluYevmiyePencere(d: UygulamaDurum, kapat: () -> Unit) {
    val b = Tarih.bugun()
    var gun by remember { mutableStateOf(b) }
    val liste = d.gunlukculer.filter { it.maas > 0 }
    /** kişi → gün (×1000): 1000 tam, 500 yarım, 0 gelmedi */
    val secim = remember { mutableStateMapOf<Int, Long>().apply { liste.forEach { put(it.id, 1000L) } } }
    val yazilacak = liste.filter { (secim[it.id] ?: 0L) > 0 && !d.yevmiyeVar(it.id, gun) }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text("☀️ Yevmiye yaz") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SecimHap("Bugün", gun == b) { gun = b }
                    SecimHap("Dün", gun == b - 1) { gun = b - 1 }
                    SecimHap("Önceki gün", gun == b - 2) { gun = b - 2 }
                }
                Soluk("${Tarih.uzun(gun)} · kim çalıştı?", boyut = 13.sp)
                if (liste.isEmpty()) Soluk("Yevmiyesi girilmiş günlükçü yok. Çalışanı düzenleyip \"Günlükçü\" seç ve yevmiyesini yaz.")
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(liste, key = { it.id }) { k ->
                        val yazildi = d.yevmiyeVar(k.id, gun)
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(k.ad, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Soluk(if (yazildi) "✓ yazıldı" else Para.yaz(k.maas), boyut = 12.5.sp, renk = if (yazildi) Renk.Gelir else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!yazildi) {
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1000L to "Tam gün", 500L to "Yarım", 0L to "Gelmedi").forEach { (m, a) ->
                                        SecimHap(a, secim[k.id] == m, if (m == 0L) Renk.Gider else Renk.Mor) { secim[k.id] = m }
                                    }
                                }
                            }
                        }
                    }
                }
                if (yazilacak.isNotEmpty()) Text("${yazilacak.size} kişi · toplam ${Para.yaz(yazilacak.sumOf { Kalem(0, secim[it.id] ?: 0, it.maas, "", "gün", "gün").tutar })}",
                    fontWeight = FontWeight.Bold, color = Renk.Mor)
            }
        },
        confirmButton = { TextButton({ d.yevmiyeYaz(yazilacak.map { it to (secim[it.id] ?: 0L) }, gun); kapat() }, enabled = yazilacak.isNotEmpty()) { Text("Yaz", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(kapat) { Text("Vazgeç") } },
    )
}
