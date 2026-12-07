package com.celikgames.hesapdefteri

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

actual object Cihaz {
    actual val dogrudanKisiye: Boolean = true
    private val ctx get() = AndroidBaglam.ctx
    private val ana = Handler(Looper.getMainLooper())
    private val yetki get() = ctx.packageName + ".dosya"

    // MainActivity açılırken bağlanır (ActivityResult başlatıcıları)
    internal var kameraIste: ((Uri) -> Unit)? = null
    internal var galeriIste: (() -> Unit)? = null
    internal var rehberIste: (() -> Unit)? = null
    private var fotoSonuc: ((String?) -> Unit)? = null
    private var rehberSonuc: ((Pair<String, String>?) -> Unit)? = null

    private val kameraDosya get() = File(File(ctx.cacheDir, "kamera").apply { mkdirs() }, "cek.jpg")
    private fun dosya(ad: String) = File(ctx.filesDir, ad)

    /* ---------------- fotoğraf ---------------- */

    actual fun kameraVar(): Boolean = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    actual fun fotoAl(kamera: Boolean, sonuc: (String?) -> Unit) {
        fotoSonuc = sonuc
        try {
            if (kamera) {
                kameraDosya.delete()
                kameraIste!!(FileProvider.getUriForFile(ctx, yetki, kameraDosya))
            } else galeriIste!!()
        } catch (_: Exception) {
            fotoBitir(null)
            AndroidBaglam.etkinlik.get()?.let { android.widget.Toast.makeText(it, if (kamera) "Kamera açılamadı" else "Galeri açılamadı", android.widget.Toast.LENGTH_SHORT).show() }
        }
    }

    internal fun kameraBitti(ok: Boolean) {
        val f = kameraDosya
        if (!ok || !f.exists() || f.length() == 0L) { fotoBitir(null); return }
        isle { kaydet { f.inputStream() }.also { f.delete() } }
    }

    internal fun galeriBitti(uri: Uri?) {
        if (uri == null) { fotoBitir(null); return }
        isle { kaydet { ctx.contentResolver.openInputStream(uri)!! } }
    }

    private fun isle(is_: () -> String?) {
        Thread {
            val ad = runCatching(is_).getOrNull()
            ana.post { fotoBitir(ad) }
        }.start()
    }

    private fun fotoBitir(ad: String?) { val s = fotoSonuc; fotoSonuc = null; s?.invoke(ad) }

    /** En fazla 1600 px, EXIF yönü düzeltilmiş JPEG olarak fisler/ içine yazar */
    private fun kaydet(ac: () -> InputStream): String? {
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ac().use { BitmapFactory.decodeStream(it, null, sinir) }
        if (sinir.outWidth <= 0) return null
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / (ornek * 2) >= 1600) ornek *= 2
        var bmp = ac().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = ornek }) } ?: return null
        val yon = runCatching { ac().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) } }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val m = Matrix()
        val buyuk = maxOf(bmp.width, bmp.height)
        if (buyuk > 1600) { val s = 1600f / buyuk; m.postScale(s, s) }
        when (yon) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        val ad = "fisler/f${System.currentTimeMillis()}.jpg"
        val f = dosya(ad).apply { parentFile?.mkdirs() }
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        return ad
    }

    actual fun dosyaOku(ad: String): ByteArray? = runCatching { dosya(ad).takeIf { it.exists() }?.readBytes() }.getOrNull()
    actual fun dosyaSil(ad: String) { runCatching { dosya(ad).delete() } }
    actual fun dosyaYaz(ad: String, veri: ByteArray): Boolean = runCatching { dosya(ad).apply { parentFile?.mkdirs() }.writeBytes(veri) }.isSuccess
    actual fun dosyalar(klasor: String): List<String> = dosya(klasor).list()?.map { "$klasor/$it" } ?: emptyList()

    /* ---------------- PDF ---------------- */

    actual fun pdfYaz(belge: PdfBelge, ad: String): Boolean {
        val doc = PdfDocument()
        try {
            belge.sayfalar.forEachIndexed { n, ops ->
                val sayfa = doc.startPage(PdfDocument.PageInfo.Builder(belge.gen.toInt(), belge.yuk.toInt(), n + 1).create())
                val c = sayfa.canvas
                for (o in ops) {
                    val renk = o.renk.toInt()
                    when (o.t) {
                        "k" -> c.drawRoundRect(RectF(o.x, o.y, o.x + o.g, o.y + o.h), o.yaricap, o.yaricap, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk })
                        "c" -> c.drawLine(o.x, o.y, o.g, o.h, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; strokeWidth = o.boyut })
                        "r" -> resimCiz(c, o)
                        "y" -> {
                            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; textSize = o.boyut; typeface = if (o.kalin) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
                            val m = if (o.g > 0) TextUtils.ellipsize(o.s, p, o.g, TextUtils.TruncateAt.END).toString() else o.s
                            val w = p.measureText(m)
                            val x = when (o.hiza) { 1 -> o.x - w / 2; 2 -> o.x - w; else -> o.x }
                            c.drawText(m, x, o.y - p.ascent(), p)
                        }
                    }
                }
                doc.finishPage(sayfa)
            }
            val klasor = dosya("pdf").apply { deleteRecursively(); mkdirs() }
            FileOutputStream(File(klasor, ad)).use { doc.writeTo(it) }
            return true
        } catch (_: Exception) {
            return false
        } finally { doc.close() }
    }

    private fun resimCiz(c: android.graphics.Canvas, o: PdfOp) {
        val f = dosya(o.s); if (!f.exists()) return
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, sinir)
        if (sinir.outWidth <= 0) return
        // PDF'te ~1,5 kat çözünürlük yeter (dosya küçük kalsın)
        var ornek = 1
        while (sinir.outWidth / (ornek * 2) >= o.g * 1.5f && sinir.outHeight / (ornek * 2) >= o.h * 1.5f) ornek *= 2
        val bmp = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = ornek }) ?: return
        val s = minOf(o.g / bmp.width, o.h / bmp.height)
        val w = bmp.width * s; val h = bmp.height * s
        val x = o.x + (o.g - w) / 2; val y = o.y + (o.h - h) / 2
        c.drawBitmap(bmp, null, RectF(x, y, x + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
        bmp.recycle()
    }

    /* ---------------- gönderme ---------------- */

    private fun baslat(i: Intent): Boolean {
        val a = AndroidBaglam.etkinlik.get() ?: return false
        return try { a.startActivity(i); true } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }
    }

    actual fun dosyaGonder(ad: String, mime: String, paket: String?, telefon: String?) {
        val uri = runCatching { FileProvider.getUriForFile(ctx, yetki, dosya(ad)) }.getOrNull() ?: return
        fun niyet() = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri("", uri) }
        if (paket != null) {
            // "jid": WhatsApp'ın kişiye doğrudan gönderme ekstrası (numara WhatsApp'ta kayıtlı olmalı)
            val i = niyet().setPackage(paket).apply { if (telefon != null) putExtra("jid", "$telefon@s.whatsapp.net") }
            if (baslat(i)) return
        }
        baslat(Intent.createChooser(niyet(), "Gönder").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    actual fun whatsappUygulamalari(): List<Pair<String, String>> =
        listOf("WhatsApp" to "com.whatsapp", "WhatsApp Business" to "com.whatsapp.w4b").filter { (_, p) ->
            runCatching { ctx.packageManager.getApplicationInfo(p, 0); true }.getOrDefault(false)
        }

    actual fun whatsappMesaj(telefon: String, metin: String, paket: String?) {
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$telefon&text=${urlKodla(metin)}")
        if (paket != null && baslat(Intent(Intent.ACTION_VIEW, uri).setPackage(paket))) return
        baslat(Intent(Intent.ACTION_VIEW, uri))
    }

    /* ---------------- rehber ---------------- */

    actual fun rehberdenSec(sonuc: (Pair<String, String>?) -> Unit) {
        rehberSonuc = sonuc
        try { rehberIste!!() } catch (_: Exception) { rehberBitti(null) }
    }

    /** Seçilen telefon satırı: geçici okuma izni seçimle gelir, rehber izni gerekmez */
    internal fun rehberBitti(uri: Uri?) {
        val s = rehberSonuc; rehberSonuc = null
        val r = uri?.let {
            runCatching {
                ctx.contentResolver.query(it, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { c ->
                    if (c.moveToFirst()) (c.getString(0) ?: "") to (c.getString(1) ?: "") else null
                }
            }.getOrNull()
        }
        s?.invoke(r)
    }
}
