package com.celikgames.hesapdefteri

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    private lateinit var durum: UygulamaDurum
    private var izinSonuc: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidBaglam.ctx = applicationContext
        AndroidBaglam.etkinlik = WeakReference(this)
        AdMob.baslat(this)
        // Fiş fotoğrafı (kamera / galeri) ve rehberden kişi: izin istemeden, sistem seçicileriyle
        val kamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { Cihaz.kameraBitti(it) }
        val galeri = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { Cihaz.galeriBitti(it) }
        val rehber = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { Cihaz.rehberBitti(it.data?.data) }
        Cihaz.kameraIste = { kamera.launch(it) }
        Cihaz.galeriIste = { galeri.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        Cihaz.rehberIste = { rehber.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) }
        // Android 13+ bildirim izni (ilk yaklaşan ödeme kaydedilirken istenir)
        val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> izinSonuc?.invoke(ok); izinSonuc = null }
        Bildirim.izinIsteyici = { s -> izinSonuc = s; izin.launch(Manifest.permission.POST_NOTIFICATIONS) }
        durum = UygulamaDurum(lifecycleScope)
        durum.acilisBildirimleri()
        // Geri tuşu: uygulama içi ekran yığını; en baştaysa uygulamadan çık
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!durum.geri()) { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
            }
        })
        setContent { App(durum) }
    }

    override fun onResume() { super.onResume(); AndroidBaglam.etkinlik = WeakReference(this) }
    override fun onPause() { super.onPause(); durum.hemenKaydet() }
    // Uygulama kilidi + tekrarlayan işlemler: arka plana gidiş / dönüş
    override fun onStop() { super.onStop(); durum.arkaPlan() }
    override fun onRestart() { super.onRestart(); durum.onPlan() }
}
