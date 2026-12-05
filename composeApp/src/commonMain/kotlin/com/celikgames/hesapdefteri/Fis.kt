package com.celikgames.hesapdefteri

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Kayıtlı fotoğrafı arka planda açar */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun fotoYukle(ad: String): ImageBitmap? {
    val r by produceState<ImageBitmap?>(null, ad) {
        value = withContext(Dispatchers.Default) { runCatching { Cihaz.dosyaOku(ad)?.decodeToImageBitmap() }.getOrNull() }
    }
    return r
}

@Composable
fun FotoKucuk(ad: String, boyut: Dp = 76.dp, tik: () -> Unit) {
    val resim = fotoYukle(ad)
    Box(
        Modifier.size(boyut).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = tik),
        contentAlignment = Alignment.Center,
    ) {
        if (resim != null) Image(resim, "Fiş", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text("🧾", fontSize = 26.sp)
    }
}

@Composable
private fun EkleKutu(emoji: String, ad: String, boyut: Dp, tik: () -> Unit) {
    Column(
        Modifier.size(boyut).clip(RoundedCornerShape(14.dp)).border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = tik),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 22.sp)
        Text(ad, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

/** İşlem formundaki fiş / fatura bölümü: çek, galeriden seç, büyüt, kaldır */
@Composable
fun FisBolumu(fotolar: MutableList<String>) {
    var buyuk by remember { mutableStateOf<String?>(null) }
    var bekliyor by remember { mutableStateOf(false) }
    fun al(kamera: Boolean) {
        bekliyor = true
        Cihaz.fotoAl(kamera) { ad -> bekliyor = false; if (ad != null) fotolar += ad }
    }
    BolumBaslik("Fiş / fatura fotoğrafı")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        fotolar.forEach { f -> FotoKucuk(f) { buyuk = f } }
        if (bekliyor) Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
        if (fotolar.size < 6) {
            if (Cihaz.kameraVar()) EkleKutu("📷", "Çek", 76.dp) { al(true) }
            EkleKutu("🖼️", "Galeri", 76.dp) { al(false) }
        }
    }
    buyuk?.let { f ->
        FotoBuyuk(f, kapat = { buyuk = null }, kaldir = { fotolar.remove(f); buyuk = null })
    }
}

/** Tam ekran fotoğraf: paylaş, kaldır */
@Composable
fun FotoBuyuk(ad: String, kapat: () -> Unit, kaldir: (() -> Unit)?) {
    Dialog(onDismissRequest = kapat, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.94f)).padding(12.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val r = fotoYukle(ad)
                if (r != null) Image(r, "Fiş", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                else CircularProgressIndicator()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton({ Cihaz.dosyaGonder(ad, "image/jpeg", null, null) }) { Text("Paylaş", color = Color.White, fontWeight = FontWeight.Bold) }
                if (kaldir != null) TextButton(kaldir) { Text("Kaldır", color = Color(0xFFFF8A8A), fontWeight = FontWeight.Bold) }
                TextButton(kapat) { Text("Kapat", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
