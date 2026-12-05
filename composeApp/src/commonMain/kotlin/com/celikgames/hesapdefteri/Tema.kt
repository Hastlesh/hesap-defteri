package com.celikgames.hesapdefteri

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object Renk {
    val Zumrut = Color(0xFF0E9F6E)
    val Lacivert = Color(0xFF1E3A8A)
    val Gelir = Color(0xFF12A150)
    val Gider = Color(0xFFE5484D)
    val Alacak = Color(0xFF2F80ED)
    val Borc = Color(0xFFF2994A)
    val Sari = Color(0xFFFFC53D)
    val Mor = Color(0xFF7C3AED)

    val anaGecis = Brush.linearGradient(listOf(Color(0xFF0FB57E), Color(0xFF0B7A6A), Color(0xFF134E6F)))
    val isGecis = Brush.linearGradient(listOf(Color(0xFF2F80ED), Color(0xFF1E3A8A)))
    val gelirGecis = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669)))
    val giderGecis = Brush.linearGradient(listOf(Color(0xFFFF7A7A), Color(0xFFE03131)))

    /** Kategori renkleri (Kategori.renk sırası) */
    val kategori = listOf(
        Color(0xFFFF6B6B), Color(0xFF4D96FF), Color(0xFFFFA94D), Color(0xFF20C997),
        Color(0xFF9775FA), Color(0xFFF06595), Color(0xFF51CF66), Color(0xFF339AF0),
    )
    fun kat(i: Int) = kategori[((i % kategori.size) + kategori.size) % kategori.size]
}

private val acik = lightColorScheme(
    primary = Renk.Zumrut, onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F5E8), onPrimaryContainer = Color(0xFF053D2C),
    secondary = Renk.Alacak, tertiary = Renk.Borc,
    background = Color(0xFFF3F6F5), onBackground = Color(0xFF14201C),
    surface = Color.White, onSurface = Color(0xFF14201C),
    surfaceVariant = Color(0xFFE9EFEC), onSurfaceVariant = Color(0xFF5A6B65),
    outline = Color(0xFFD3DDD9),
)

private val koyu = darkColorScheme(
    primary = Color(0xFF4ADE9E), onPrimary = Color(0xFF033122),
    primaryContainer = Color(0xFF0E4A37), onPrimaryContainer = Color(0xFFD5F5E8),
    secondary = Color(0xFF7DB3FF), tertiary = Color(0xFFFFB877),
    background = Color(0xFF0D1412), onBackground = Color(0xFFE6EEEA),
    surface = Color(0xFF16201D), onSurface = Color(0xFFE6EEEA),
    surfaceVariant = Color(0xFF22302B), onSurfaceVariant = Color(0xFFA7B8B1),
    outline = Color(0xFF2F3E39),
)

@Composable
fun HesapTema(tema: String, icerik: @Composable () -> Unit) {
    val k = when (tema) { "koyu" -> true; "acik" -> false; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (k) koyu else acik, content = icerik)
}
