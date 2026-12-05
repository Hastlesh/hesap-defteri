# Hesap Defteri — gelir-gider, veresiye ve stok defteri (Celik Games)

**Paket:** com.celikgames.hesapdefteri · **Sürüm:** 1.0 (vc 1) · Kotlin Multiplatform + Compose (Android + iPhone, aynı kod)
**Esin:** Play'deki "Account Book / Defter" (com.bizce.accountbook) — kodu ya da tasarımı KOPYALANMADI; yalnız özellik fikri (iki kullanım tipi: Ev Bütçesi / İş Yönetimi).
**İlke:** üyelik yok, internetsiz, veriler yalnız telefonda (Depo = SharedPreferences / NSUserDefaults, tek JSON "veri"); yedek = metin paylaş / yapıştır.

## Derleme
- Android: `powershell -ExecutionPolicy Bypass -File yap.ps1` (yayın: imza\imza.jks GEREK — henüz YOK) · `-deneme -kur` telefona "Hesap Defteri K"
- Xiaomi'de `adb install` "INSTALL_FAILED_USER_RESTRICTED" verir (Geliştirici seçenekleri → "USB üzerinden yükle" kapalı) → `adb push apk /sdcard/Download/` ile koy, telefondan aç.
- Bilgisayarda ekran görüntüsü: `gradle :composeApp:ekranlar` (+ `-Psenaryo=07_ozet`) → `ekran\*.png`; `python -I tasarim\pano.py` → 4'lü panolar. Örnek veri: `Ornek.kt`.
- iPhone: GitHub Actions (ios.yml simülatör + 6 ekran görüntüsü, HESAP_ORNEK=ev|is, HESAP_EKRAN, HESAP_TEMA) — depo henüz AÇILMADI.

## Veri modeli (Model.kt)
- Tutarlar kuruş (Long), miktarlar ×1000, tarih = gün numarası (1970-01-01=0; Tarih nesnesi).
- İşlem türleri: GIDER, GELIR, TRANSFER, VERDIM, ALDIM. VERDIM/ALDIM kişiye bağlı (borç/alacak); hesap seçilmezse "veresiye" (kasaya işlemez).
  Kişi bakiyesi = Σverdim − Σaldım (+ alacak, − borç). İş modunda veresiye satış/alış rapordaki gelir/gidere sayılır.
- Ürün stoku = başlangıç − satış kalemleri (GELIR/VERDIM) + alış kalemleri (GIDER/ALDIM). "Eldeki stok" düzeltmesi başlangıcı ayarlar.
- planli=true → "Yaklaşan ödemeler", bakiyeye işlemez; "Ödendi" bugünün tarihiyle işler.

## Ekranlar
Karşılama (Ev/İş seçimi) · Özet (bakiye kartı, ayın gelir/gider, hızlı 4 düğme, alacak/borç, kritik stok, hesaplar, yaklaşan, son işlemler)
· İşlemler (ay ay, arama, filtre, günlere göre) · Borçlar/Cariler (liste, kişi sayfası: 4 hızlı işlem, hatırlatma mesajı paylaş)
· Rapor (dönem, gelir-gider, son 6 ay grafik, kategori dağılımı, en çok satan ürün, en çok alacak, paylaş)
· Daha: Hesaplar (transfer, açılış bakiyesi), Stok, Yaklaşan, Kategoriler (emoji), Ayarlar (mod, ad, tema, para birimi, yedek, sıfırla)

## Reklam
AdMob'da "Hesap Defteri" Android + iOS uygulaması HENÜZ AÇILMADI → build.gradle.kts, Kopru.swift ve project.yml şu an Google TEST kimlikleriyle (REKLAM_TEST=true).
Yayından önce gerçek kimliklerle değiştir. Şerit yalnız ana sekmelerde; işlem ekleme ekranında reklam yok.

## Sıradakiler
1. Telefonda deneme (kullanıcı) · 2. Simge (tasarim\ikon_yap.py KPSS'ten kaldı, yeniden çiz) · 3. AdMob + imza anahtarı · 4. GitHub deposu (izin) + gizlilik sayfası
5. İleride: Pro (reklamsız, PIN kilidi, Excel/PDF dışa aktarım), bildirimle ödeme hatırlatma, fatura/fiş fotoğrafı.
- Bilinen: İşlem ekranından "Kategoriler → Düzenle"ye gidip dönünce yazılan tutar sıfırlanır.
