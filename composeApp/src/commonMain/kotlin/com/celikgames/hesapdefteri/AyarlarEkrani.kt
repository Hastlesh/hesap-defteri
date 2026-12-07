package com.celikgames.hesapdefteri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AyarlarEkrani(d: UygulamaDurum) {
    var ad by remember { mutableStateOf(d.v.ayar.ad) }
    var yukle by remember { mutableStateOf(false) }
    var sifirlaSor by remember { mutableStateOf(false) }
    var pinKoy by remember { mutableStateOf(false) }
    var kilitKaldir by remember { mutableStateOf(false) }
    if (pinKoy) PinKoyPencere(d) { pinKoy = false }
    if (kilitKaldir) AlertDialog(
        onDismissRequest = { kilitKaldir = false },
        title = { Text("Kilit kaldırılsın mı?") },
        text = { Text("Uygulama açılırken artık PIN sorulmayacak.") },
        confirmButton = { TextButton({ d.pinKoy(null); kilitKaldir = false }) { Text("Kaldır", color = Renk.Gider) } },
        dismissButton = { TextButton({ kilitKaldir = false }) { Text("Vazgeç") } },
    )
    Column(Modifier.fillMaxSize()) {
        UstCubuk("Ayarlar ve yedek", { d.ayar { it.copy(ad = ad.trim()) }; d.kapat() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BolumBaslik("Ekran düzeni")
            Kart {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (d.kolay) "😊 Kolay görünüm açık" else "📋 Ayrıntılı görünüm", fontWeight = FontWeight.SemiBold)
                        Soluk(
                            if (d.kolay) "Büyük düğmeler, sade sözler. Kapatırsan eski (ayrıntılı) görünüm gelir; kayıtların değişmez."
                            else "Muhasebe sözleri (gelir, gider, tahsilat…) ve tüm seçenekler açık. Açarsan büyük düğmeli kolay görünüm gelir.",
                            boyut = 13.sp,
                        )
                    }
                    androidx.compose.material3.Switch(d.kolay, { k -> d.ayar { it.copy(kolay = k, yardimKapali = if (k) false else it.yardimKapali) } })
                }
            }

            BolumBaslik("Kullanım tipi")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecimHap("🏠 Ev Bütçesi", d.mod == Mod.EV, Renk.Zumrut) { d.modDegistir(Mod.EV) }
                SecimHap("🏪 İş Yönetimi", d.mod == Mod.IS, Renk.Alacak) { d.modDegistir(Mod.IS) }
            }
            Soluk(if (d.isModu) "İş modunda stok, müşteri/tedarikçi ve veresiye satış öne çıkar." else "Ev modunda gelir-gider ve kişisel borç-alacak öne çıkar. Kayıtların değişmez.", boyut = 13.sp)

            OutlinedTextField(ad, { ad = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(if (d.isModu) "İşletme adı" else "Ad") })

            BolumBaslik("Uygulama kilidi")
            Kart {
                val acik = d.v.ayar.pinOzet.isNotEmpty()
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (acik) "🔒 PIN kilidi kullanılıyor" else "🔓 Kilit yok", fontWeight = FontWeight.SemiBold)
                        Soluk("Telefonun başkasının elindeyken kayıtların görünmesin: açılışta 4 haneli PIN sorulur.", boyut = 13.sp)
                    }
                    androidx.compose.material3.Switch(acik, { if (it) pinKoy = true else kilitKaldir = true })
                }
                if (acik) { Spacer(Modifier.height(8.dp)); IkinciDugme("PIN'i değiştir") { pinKoy = true } }
            }

            BolumBaslik("Görünüm")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("" to "Telefona göre", "acik" to "Açık", "koyu" to "Koyu").forEach { (k, a) -> SecimHap(a, d.v.ayar.tema == k) { d.ayar { it.copy(tema = k) } } }
            }

            BolumBaslik("Para birimi")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("₺", "$", "€", "£").forEach { p -> SecimHap(p, d.v.ayar.para == p) { d.ayar { it.copy(para = p) } } }
            }

            BolumBaslik("Yedekleme")
            Kart {
                Text("Bilgilerin yalnız bu telefonda", fontWeight = FontWeight.SemiBold)
                Soluk("Telefon değiştirirken ya da silinmeye karşı yedeğini WhatsApp, e-posta ya da Drive'a gönder. Yeni telefonda \"Yedekten yükle\" ile geri al.", boyut = 13.sp)
                Spacer(Modifier.height(10.dp))
                IkinciDugme("📤 Yedeği paylaş (${d.v.islemler.size} işlem)") { paylas(d.yedekMetni()) }
                Spacer(Modifier.height(8.dp))
                IkinciDugme("📥 Yedekten yükle") { yukle = true }
                Spacer(Modifier.height(8.dp))
                IkinciDugme("📊 Excel'e aktar (tablo dosyası)") { d.excelPaylas() }
            }

            BolumBaslik("Tehlikeli bölge")
            IkinciDugme("Tüm verileri sil", renk = Renk.Gider) { sifirlaSor = true }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (yukle) {
        var metin by remember { mutableStateOf("") }
        var hata by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { yukle = false },
            title = { Text("Yedekten yükle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Soluk("Paylaştığın yedek metnini kopyalayıp buraya yapıştır. Şu anki veriler yedektekilerle DEĞİŞİR.", boyut = 13.sp)
                    OutlinedTextField(metin, { metin = it; hata = false }, Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp), label = { Text("Yedek metni") })
                    if (hata) Text("Bu metin geçerli bir yedek değil.", color = Renk.Gider)
                }
            },
            confirmButton = { TextButton({ if (d.yedektenYukle(metin)) yukle = false else hata = true }) { Text("Yükle") } },
            dismissButton = { TextButton({ yukle = false }) { Text("Vazgeç") } },
        )
    }
    if (sifirlaSor) AlertDialog(
        onDismissRequest = { sifirlaSor = false },
        title = { Text("Tüm veriler silinsin mi?") },
        text = { Text("${d.v.islemler.size} işlem, ${d.v.kisiler.size} kişi ve ${d.v.urunler.size} ürün kalıcı olarak silinecek. Önce yedek almanı öneririz.") },
        confirmButton = { TextButton({ sifirlaSor = false; d.sifirla() }) { Text("Hepsini sil", color = Renk.Gider) } },
        dismissButton = { TextButton({ sifirlaSor = false }) { Text("Vazgeç") } },
    )
}
