package com.celikgames.hesapdefteri

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun KarsilamaEkrani(d: UygulamaDurum) {
    var mod by remember { mutableStateOf<Mod?>(null) }
    var ad by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background)))
            .verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        Text("📒", fontSize = 64.sp)
        Text("Hesap Defteri", fontWeight = FontWeight.Black, fontSize = 30.sp)
        Soluk("Gelir, gider, veresiye ve stok — hepsi tek defterde.\nHesap gerekmez, bilgilerin yalnız telefonunda.", hiza = TextAlign.Center)
        Spacer(Modifier.height(26.dp))
        Text("Nasıl kullanacaksın?", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModKart(Modifier.weight(1f), "🏠", "Ev Bütçesi", "Maaş, market, fatura, borç-alacak takibi", Renk.Zumrut, mod == Mod.EV) { mod = Mod.EV }
            ModKart(Modifier.weight(1f), "🏪", "İş Yönetimi", "Satış, ödeme, müşteri, tedarikçi, stok", Renk.Alacak, mod == Mod.IS) { mod = Mod.IS }
        }
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            ad, { ad = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (mod == Mod.IS) "İşletme adı (isteğe bağlı)" else "Adın (isteğe bağlı)") },
        )
        Spacer(Modifier.height(6.dp))
        Soluk("Tercihini sonra Daha → Ayarlar'dan değiştirebilirsin.", boyut = 13.sp, hiza = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        BuyukDugme("Başla", etkin = mod != null) { mod?.let { d.basla(it, ad) } }
    }
}

@Composable
private fun ModKart(modifier: Modifier, emoji: String, baslik: String, aciklama: String, renk: Color, secili: Boolean, tik: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface)
            .border(if (secili) 3.dp else 1.dp, if (secili) renk else MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            .clickable(onClick = tik).padding(vertical = 22.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EmojiKutu(emoji, renk.copy(alpha = 0.15f), 64.dp)
        Text(baslik, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = renk)
        Soluk(aciklama, boyut = 13.sp, hiza = TextAlign.Center)
        if (secili) Etiket("Seçildi ✓", renk)
    }
}
