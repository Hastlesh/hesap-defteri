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
- fotolar: fiş/fatura fotoğrafları, uygulama klasöründe "fisler/f<ms>.jpg" (en fazla 1600 px). İşlem/kişi silinince dosya da silinir; açılışta sahipsiz dosyalar temizlenir. JSON yedeğe fotoğraf GİRMEZ.
- Çalışan: KisiTuru.CALISAN + Kisi.maas. Islem.personel: AVANS/ODEME (VERDIM, hesaptan çıkar) · MAAS/PRIM (ALDIM, hesapsız, gider sayılır).
  Bakiye − = ödenecek maaş, + = avans fazlası. "Bu ayın maaşlarını yaz" o ay MAAS'ı olmayanlara tek seferde yazar.
- Birimli hesap (KalemHesap.kt): Kalem.urunId=0 → serbest kalem (ad yazılır). fiyatBirim = fiyatın birimi (kg, m, adet…), birim = miktarın birimi;
  aynı ailede çevrilir (Birimler: ton/kg/g, lt/ml, m/cm/mm). tutar = miktar × çarpan × fiyat. Islem.indirim (kuruş) + Islem.kdv (%) → kalemliTutar.
  Önceki kalemlerden öneri + "son alış fiyatı ▲/▼"; kişi ekranında "Aldığın ürünler" (son fiyat, değişim, Tekrar al). Tedarikçide "Mal aldım" boş satırla açılır.

## Tekrar, bütçe, kilit, Excel, hesap makinesi (EkOzellikler.kt, 2026-12-07)
- Tekrar (Veri.tekrarlar): sablon Islem + Siklik (HAFTALIK/AYLIK/YILLIK) + sonraki gün + otomatik. `tekrarlariIsle()` açılışta ve öne gelişte:
  otomatik → günü gelen kayıtlar planlı olmadan yazılır; hatırlatmalı → 5 gün önceden planlı (Yaklaşan). Islem.tekrarId bağlar. Bir tekrar bir seferde en çok 24 kayıt üretir.
  Formda "Tekrarla" yalnız yeni işlemde; ilk kayıt formdaki işlemdir (ileri tarihse planlı). Silince yalnız planlı kopyalar kalkar.
- Bütçe: Kategori.butce (aylık, kuruş). Özet'te ButceKarti, Daha → Aylık bütçe; formda seçili kategorinin "bu harcamayla" durumu. %80 turuncu, %100 kırmızı.
- Kilit: Ayarlar.pinOzet (FNV-1a 2000 tur özeti; PIN saklanmaz, sıfırlanamaz → yedekten geri yükleme). Açılışta ve 60 sn'den uzun arka planda kalınca (Android onStop/onRestart, iOS NSNotification) kilitlenir.
- Excel: `csvMetni()` UTF-8 BOM + ";" + virgül ondalık; `Cihaz.dosyaYaz` → "pdf/…csv" → dosyaGonder. Daha, Ayarlar ve Rapor (seçili dönem) menülerinde.
- Hesap makinesi: `tutarHesapla()` (+ − × ÷ parantez, Türkçe sayı); tutar kutusunun altında işaret düğmeleri ve "= sonuç".
- Çalışan ücret düzeni (Calisan.kt): Kisi.ucretTipi GUNLUK/HAFTALIK/AYLIK, Kisi.maas = dönem başına ücret (yevmiye / haftalık / aylık). Eski kayıtlar AYLIK.
  Yevmiye = Personel.MAAS + Kalem(0, gün×1000, yevmiye, "Yevmiye", "gün", "gün") → puantaj `calisilanGun`; toplu "Yevmiye yaz" (tam/yarım/gelmedi), kişide "Gün yaz".
  Haftalıkçı: `haftaliklariYaz` (Pzt–Paz haftası). Aylıkçı: `maaslariYaz` artık yalnız AYLIK. `personelAdi` etiketleri (Yevmiye / Haftalık ücret / Maaş).
- Masaüstü senaryoları 30–42 (`_uzun` sonekli senaryo 5200 px yüksek çizilir).

## Kolay görünüm (Kolay.kt, 2026-12-07, varsayılan AÇIK)
- Ayarlar.kolay (true) · Ayarlar.yardimKapali. Ayarlar → "Ekran düzeni" anahtarı kapatınca eski ayrıntılı görünüm. Eski kodun tamamı: git etiketi `eski-gorunum-107`.
- Ana sayfa: "Nasıl kullanılır?" kartı, 4 büyük düğme (Ev: Para harcadım / Para geldi / Birine para verdim / Birinden para aldım;
  İş: Peşin sattım / Veresiye sattım / Müşteri ödedi / Masraf-alış) + "Başka bir şey"; Hesaplarım satırı ve "Yeni işlem" düğmesi gizli.
- Form: düğmeden gelince tür seçici yok, başlık = düğmenin adı; boş formda "Ne yaptın?" kutucukları. Başlıklar soru ("Ne kadar?", "Kime?"…).
  Fiş, kilo/adet hesabı, hesap makinesi, "Henüz ödenmedi", Tekrarla → "Daha fazla seçenek" (düzenlemede doluysa açık gelir).
  Düğmeden hazır gelen veresiye (hesapId=null) kaydında para bölümü gizli; parayla gelende "para girmedi" seçeneği yok.
- Kişi ekranı: "Ne oldu?" düğmeleri (Ev: Ona para verdim / Ondan para aldım / Ona borç yazdım / Bana borç yazıldı). Alt menü: Ana sayfa · Kayıtlar · Kişiler · Rapor · Diğer.
- Masaüstü senaryoları 50–60 (`-Psenaryo=kolay`).

## PDF ekstre ve WhatsApp (Pdf.kt, Cihaz)
- Yerleşim ortak kodda (PdfOp listesi, A4 punto); çizim Android'de PdfDocument, iPhone'da Kopru.swift (JSON → UIGraphicsPDFRenderer).
- Ekstre: Borç/Alacak/Bakiye (B/A), dönem seçimi (devreden bakiye), planlı hareketler, isteğe bağlı fiş sayfaları.
- Android: WhatsApp / WhatsApp Business'a "jid" ekstrasıyla doğrudan kişiye. iPhone: paylaşım menüsü (Apple doğrudan kişiye izin vermez). Yazılı mesaj her ikisinde wa.me ile doğrudan sohbete.
- Masaüstü testi `-Psenaryo=21` → ekran/pdf_*.png (PDF sayfaları resim olarak).

## Ekranlar
Karşılama (Ev/İş seçimi) · Özet (bakiye kartı, ayın gelir/gider, hızlı 4 düğme, alacak/borç, kritik stok, hesaplar, yaklaşan, son işlemler)
· İşlemler (ay ay, arama, filtre, günlere göre) · Borçlar/Cariler (liste, kişi sayfası: 4 hızlı işlem, hatırlatma mesajı paylaş)
· Rapor (dönem, gelir-gider, son 6 ay grafik, kategori dağılımı, en çok satan ürün, en çok alacak, paylaş)
· Daha: Hesaplar (transfer, açılış bakiyesi), Çalışanlar (avans, maaş, prim), Stok, Yaklaşan, Kategoriler (emoji), Ayarlar (mod, ad, tema, para birimi, yedek, sıfırla)

## Reklam
AdMob (celikgames.studio, authuser=3), 2026-12-05: Android "Hesap Defteri" ~3246862743 şerit /1047899800; iOS "Hesap Defteri iOS" ~2807704033 şerit /5681454393
(hepsi ca-app-pub-6396011409934303). Yalnız şerit (ana sekmelerde); tam ekran reklam YOK; işlem ekleme ekranında reklam yok. Debug'da Google test birimi. Mağazaya çıkınca AdMob'da mağazaya bağla.

## İmza
imza\imza.jks (takma ad hesapdefteri, şifre imza\imza_sifre.txt) — yedek ..\HesapDefteri_imza_yedek. **Depoya koyma.** `yap.ps1` → imzalı HesapDefteri.apk + .aab.
Xiaomi'de deneme kurulumu: `adb push apk /data/local/tmp/hd.apk` + `adb shell pm install -r /data/local/tmp/hd.apk`.

## Sıradakiler
1. GitHub deposu Hastlesh/hesap-defteri (yerel commit c8d4aee hazır; açık depo oluşturma kullanıcı onayı bekliyor) + Pages gizlilik sayfası (docs/) · 2. Play Console + App Store Connect kaydı
5. İleride: Pro (reklamsız, PIN kilidi, Excel/PDF dışa aktarım), bildirimle ödeme hatırlatma, fatura/fiş fotoğrafı.
