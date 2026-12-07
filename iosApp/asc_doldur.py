"""Hesap Defteri — App Store Connect kaydını API ile doldurur (tarayıcı gerekmez). Tekrar çalıştırılabilir.
Çalıştır: python iosApp\\asc_doldur.py [--ekran] [--video yol.mp4] [--gonder]
App Privacy (gizlilik etiketleri) API'de yok → ASC web oturumunda iris ile girilir (AdMob etiketleri).
Fiyat: ÜCRETSİZ, AdMob şerit reklamlı.
"""
import argparse, glob, os, sys
sys.path.insert(0, r"C:\Users\GAMEPOWER\Desktop\Uygulamalar")
sys.stdout.reconfigure(encoding="utf-8")
import asc

APP = "6843346849"
KOK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GIZLILIK = "https://hastlesh.github.io/hesap-defteri/"
DESTEK = "https://hastlesh.github.io/hesap-defteri/#destek"

ALT_BASLIK = "Gelir gider, borç, stok takibi"
ANAHTAR = "gelir,gider,bütçe,masraf,veresiye,alacak,cari,kasa,esnaf,stok,muhasebe,maaş,avans,fiş,ekstre,defter"
TANITIM = ("Yeni: fiş fotoğrafı, çalışan avans ve maaş takibi, PDF ekstreyi WhatsApp'tan gönder. "
           "Gelir, gider, veresiye ve stok tek defterde; üyelik yok, internet gerekmez.")
ACIKLAMA = """Hesap Defteri; evde aile bütçesini, dükkânda kasa, veresiye ve stoku takip etmenin en kolay yolu. Üyelik yok, internet gerekmez, bilgilerin yalnızca telefonunda kalır.

İKİ KULLANIM TİPİ
• Ev Bütçesi: maaş, market, fatura, kira… gelir ve giderini kategorilere ayır, ay sonunda ne kaldığını gör.
• İş Yönetimi: satış, alış, müşteri ve tedarikçi hesapları (cari), veresiye, stok ve çalışan takibi.
İstediğin zaman Ayarlar'dan değiştirebilirsin.

YENİ
• Tekrarlayan işlemler: kira, fatura, maaş, abonelik her hafta, her ay ya da her yıl kendiliğinden gelsin; günü gelmeden hatırlatsın ya da sormadan kaydetsin.
• Aylık bütçe: market, yemek, fatura gibi kategorilere harcama sınırı koy; %80'e gelince ve aşınca uyarsın.
• Uygulama kilidi: 4 haneli PIN ile kayıtların başkasının gözünden uzak kalsın.
• Excel'e aktar: tüm işlemleri ya da seçtiğin dönemi Excel'de açılan tablo dosyası olarak paylaş.
• Günlükçü, haftalıkçı, aylıkçı: çalışanın ücret düzenini seç. Günlükçüye çalıştığı günlerin yevmiyesini (yarım gün dahil) tek dokunuşla yaz, ay sonunda kaç gün çalıştığını gör; haftalıkçının haftalığını, aylıkçının maaşını toplu işle.
• Hesap makinesi: tutar kutusuna 120+35×2 gibi hesabı yaz, sonucu kendisi bulsun.
• Fiş ve fatura fotoğrafı: aldığın malın fişini kameradan çek ya da galeriden seç, işleme ekle; kaybolmasın.
• Çalışanlar: avans ver, maaşı yaz, prim ekle, kalan maaşı öde. Ay sonunda avanslar düşülmüş net tutarı gör; tüm çalışanların maaşını tek dokunuşla işle.
• PDF ekstre: müşterinin, tedarikçinin ya da çalışanın hesap dökümünü tarih, borç, alacak ve bakiyeyle düzgün bir PDF olarak hazırla; istersen fişleri de ekle.
• WhatsApp'tan gönder: ekstreyi ya da bakiye mesajını kişinin WhatsApp sohbetine gönder. Kişiyi rehberden seç.
• Birimli hesap: kilo, gram, metre, cm, litre ya da adetle aldığın malın birim fiyatını ve miktarını yaz, tutar kendiliğinden çıksın. 750 gram yazsan da kilo fiyatından hesaplar; indirim ve KDV ekle.
• Fiyat geçmişi: tedarikçiden aldığın her ürünün son fiyatını ve zam oranını gör, "Tekrar al" ile tek dokunuşla yeniden yaz.

ÖZELLİKLER
• Gelir, gider ve hesaplar arası transfer: nakit, banka, kredi kartı ayrı ayrı.
• Borç / alacak defteri: kime ne verdin, kimden ne aldın; kişi bazında bakiye.
• Veresiye satış ve tahsilat; tedarikçiye borç ve ödeme.
• Tek dokunuşla hatırlatma mesajı: "Hesabınızda 1.250 ₺ borç görünmektedir" — WhatsApp'tan ya da başka uygulamayla gönder.
• Stok: ürün ekle, satışta stok kendiliğinden düşer, alışta artar; azalan ürün uyarısı.
• Yaklaşan ödemeler: kira, fatura, taksit ve vadeli tahsilatları unutma; "Ödendi" ile işle.
• Raporlar: bu ay, geçen ay, son 3 ay, bu yıl; gelir-gider karşılaştırması, son 6 ay grafiği, kategori dağılımı, en çok satan ürünler. Raporu paylaş.
• Arama ve filtre, ay ay işlem listesi.
• Açık / koyu tema, ₺ $ € £ para birimi.
• Yedeği paylaş, yeni telefonda geri yükle.

Hesap Defteri bir muhasebe programı ya da resmî defter değildir; vergi işlemleri için mali müşavirine danış."""

NOT = """{video}1. PURPOSE & AUDIENCE
Hesap Defteri ("Account Book") is a simple offline bookkeeping app for individuals and small shop owners in Turkey. On first launch the user picks a usage type: "Ev Butcesi" (household budget: income/expense tracking with categories) or "Is Yonetimi" (small business: sales, purchases, customer/supplier credit accounts and stock). The user can switch later in Settings.

2. HOW TO USE
- No account, no login, no registration, no in-app purchases. The app is free.
- First screen: choose "Ev Butcesi" or "Is Yonetimi", optionally type a name, tap "Basla".
- "Yeni islem" button: add an expense (Gider), income (Gelir), transfer between accounts, or a credit entry with a person ("Verdim" = I gave / sold on credit, "Aldim" = I received / collected).
- Tabs: Ozet (summary), Islemler (transactions by month), Borclar/Cariler (people and their balances), Rapor (charts), Daha (accounts, employees "Calisanlar", stock, upcoming payments, categories, settings and backup).
- Receipt photo: on the transaction form, "Cek" opens the camera (NSCameraUsageDescription) and "Galeri" opens the system photo picker (PHPicker, no library permission). Photos are stored only inside the app's own folder.
- Employees ("Calisanlar"): record advances, salary and bonus for staff; the app shows the remaining salary to pay. Nothing is paid or transferred by the app; these are only records.
- Statement: on a person's page, "Ekstre gonder" creates a PDF statement on the device. It is sent only when the user taps a button: the system share sheet opens (the user can pick WhatsApp, Mail, Files...). "Mesaj olarak gonder" opens a wa.me link with a pre-filled text that the user sends in WhatsApp.
- "Rehberden sec" opens the system contact picker (CNContactPickerViewController); only the one phone number the user taps is read, no contacts permission is requested.
- All data stays on the device; backup is exported only when the user taps "Yedegi paylas" (system share sheet). "Excel'e aktar" writes a CSV file of the user's own records and opens the system share sheet.
- Optional app lock: Settings > "Uygulama kilidi" sets a 4-digit PIN asked at launch. It is OFF by default, so the reviewer will not see a lock screen.
- Recurring entries and monthly category budgets are local records only; nothing is charged or paid by the app.

3. EXTERNAL SERVICES
- Google AdMob only: one banner at the bottom of the main tabs; no interstitial or rewarded ads; no ads on the entry form. The App Tracking Transparency prompt is shown before ads start; if the user declines, non-personalized ads are shown.
- Apple StoreKit rating prompt (SKStoreReviewController).
- No analytics SDK, no AI services, no payment processing, no bank connections, no authentication, no user-generated content shared with others.

4. REGIONAL DIFFERENCES
The app is in Turkish and distributed only in Turkey. It works the same everywhere.

5. REGULATED CONTENT
The app does not provide financial services, loans, investment or tax advice, and does not move money. It is a personal record-keeping tool; the description states it is not an official accounting ledger."""

YAS = {"advertising": True, "alcoholTobaccoOrDrugUseOrReferences": "NONE", "contests": "NONE",
       "datingAndRelationships": False, "gambling": False, "gamblingSimulated": "NONE", "gunsOrOtherWeapons": "NONE",
       "healthOrWellnessTopics": False, "lootBox": False, "medicalOrTreatmentInformation": "NONE",
       "messagingAndChat": False, "parentalControls": False, "profanityOrCrudeHumor": "NONE", "ageAssurance": False,
       "sexualContentGraphicAndNudity": "NONE", "sexualContentOrNudity": "NONE", "sharedLocation": False,
       "socialMedia": False, "socialMediaAgeRestricted": False, "horrorOrFearThemes": "NONE",
       "matureOrSuggestiveThemes": "NONE", "unrestrictedWebAccess": False, "userGeneratedContent": False,
       "violenceCartoonOrFantasy": "NONE", "violenceRealisticProlongedGraphicOrSadistic": "NONE",
       "violenceRealistic": "NONE"}


def adim(ad, f):
    try:
        f(); print("TAMAM ", ad)
    except Exception as e:
        print("HATA  ", ad, str(e)[:600])


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--ekran", action="store_true", help="magaza/ios_ham/*.png ekran görüntülerini yükle")
    p.add_argument("--video", help="inceleme için gerçek iPhone ekran kaydı (.mp4)")
    p.add_argument("--gonder", action="store_true", help="Apple incelemesine gönder")
    o = p.parse_args()
    assert len(ALT_BASLIK) <= 30 and len(ANAHTAR) <= 100 and len(TANITIM) <= 170, (len(ALT_BASLIK), len(ANAHTAR), len(TANITIM))
    a = asc.Asc()

    info = a.get(f"/v1/apps/{APP}/appInfos")["data"][0]["id"]
    iloc = a.get(f"/v1/appInfos/{info}/appInfoLocalizations")["data"][0]["id"]
    ver = next(v for v in a.get(f"/v1/apps/{APP}/appStoreVersions")["data"]
               if v["attributes"]["appStoreState"] in ("PREPARE_FOR_SUBMISSION", "DEVELOPER_REJECTED", "REJECTED", "METADATA_REJECTED"))
    vid = ver["id"]
    vloc = a.get(f"/v1/appStoreVersions/{vid}/appStoreVersionLocalizations")["data"][0]["id"]

    if o.gonder:
        acik = a.get(f"/v1/reviewSubmissions?filter[app]={APP}&filter[state]=READY_FOR_REVIEW")["data"]
        rs = acik[0]["id"] if acik else a.post("reviewSubmissions", {"platform": "IOS"}, {"app": {"data": {"type": "apps", "id": APP}}})["data"]["id"]
        if not a.get(f"/v1/reviewSubmissions/{rs}/items")["data"]:
            a.post("reviewSubmissionItems", None, {"reviewSubmission": {"data": {"type": "reviewSubmissions", "id": rs}},
                                                   "appStoreVersion": {"data": {"type": "appStoreVersions", "id": vid}}})
        print("gönderim:", a.patch("reviewSubmissions", rs, {"submitted": True})["data"]["attributes"])
        print("durum:", a.get(f"/v1/appStoreVersions/{vid}")["data"]["attributes"]["appStoreState"])
        return

    adim("ad bilgisi (alt başlık, gizlilik URL)", lambda: a.patch("appInfoLocalizations", iloc,
         {"subtitle": ALT_BASLIK, "privacyPolicyUrl": GIZLILIK}))
    adim("kategori Finans / İş", lambda: a.patch("appInfos", info, iliski={
        "primaryCategory": {"data": {"type": "appCategories", "id": "FINANCE"}},
        "secondaryCategory": {"data": {"type": "appCategories", "id": "BUSINESS"}}}))
    adim("yaş derecelendirmesi (4+, reklam var)", lambda: a.patch("ageRatingDeclarations", info, YAS))
    adim("içerik hakları (üçüncü taraf içerik yok)", lambda: a.patch("apps", APP,
         {"contentRightsDeclaration": "DOES_NOT_USE_THIRD_PARTY_CONTENT"}))

    def fiyat():
        try:
            if a.istek("GET", f"/v1/appPriceSchedules/{APP}/manualPrices", sessiz=True).get("data"): return  # boş liste = fiyat yok
        except RuntimeError:
            pass
        pp = a.get(f"/v1/apps/{APP}/appPricePoints?filter[territory]=TUR&limit=1")["data"][0]
        assert float(pp["attributes"]["customerPrice"]) == 0, pp
        g = "${f}"
        a.istek("POST", "/v1/appPriceSchedules", {"data": {"type": "appPriceSchedules", "relationships": {
            "app": {"data": {"type": "apps", "id": APP}},
            "baseTerritory": {"data": {"type": "territories", "id": "TUR"}},
            "manualPrices": {"data": [{"type": "appPrices", "id": g}]}}},
            "included": [{"type": "appPrices", "id": g, "attributes": {"startDate": None},
                          "relationships": {"appPricePoint": {"data": {"type": "appPricePoints", "id": pp["id"]}}}}]})
    adim("fiyat: ücretsiz", fiyat)

    def bolge():
        try:
            a.istek("GET", f"/v1/apps/{APP}/appAvailabilityV2", sessiz=True); return
        except RuntimeError:
            pass
        ulkeler = [t["id"] for t in a.get("/v1/territories?limit=200")["data"]]
        a.istek("POST", "/v2/appAvailabilities", {"data": {"type": "appAvailabilities",
            "attributes": {"availableInNewTerritories": False}, "relationships": {
                "app": {"data": {"type": "apps", "id": APP}},
                "territoryAvailabilities": {"data": [{"type": "territoryAvailabilities", "id": "${%s}" % u} for u in ulkeler]}}},
            "included": [{"type": "territoryAvailabilities", "id": "${%s}" % u, "attributes": {"available": u == "TUR"},
                          "relationships": {"territory": {"data": {"type": "territories", "id": u}}}} for u in ulkeler]})
    adim("satış bölgesi: yalnız Türkiye", bolge)

    adim("sürüm metinleri", lambda: a.patch("appStoreVersionLocalizations", vloc, {
        "description": ACIKLAMA, "keywords": ANAHTAR, "promotionalText": TANITIM, "supportUrl": DESTEK,
        "marketingUrl": "https://hastlesh.github.io/"}))  # AdMob app-ads.txt doğrulaması bu alan adına bakar

    def surum():
        yapilar = a.get(f"/v1/builds?filter[app]={APP}&filter[processingState]=VALID&sort=-uploadedDate&limit=1")["data"]
        a.patch("appStoreVersions", vid, {"copyright": "2026 Celik Games", "releaseType": "AFTER_APPROVAL"},
                {"build": {"data": {"type": "builds", "id": yapilar[0]["id"]}}})
        print("       yapı:", yapilar[0]["attributes"]["version"])
    adim("telif + yapı seçimi", surum)

    def inceleme():
        nit = {"contactFirstName": "Hasan", "contactLastName": "Çelik", "contactPhone": "+905534311699",
               "contactEmail": "celikgames.studio@gmail.com", "demoAccountRequired": False,
               "notes": NOT.format(video=(
                   f"SCREEN RECORDING: attached below ({os.path.basename(o.video)}) - recorded on a physical iPhone with "
                   "the TestFlight build, starting from launching the app from the Home Screen.\n\n") if o.video else "")}
        d = a.get(f"/v1/appStoreVersions/{vid}/appStoreReviewDetail").get("data")
        if d:
            a.patch("appStoreReviewDetails", d["id"], nit); rid = d["id"]
        else:
            rid = a.post("appStoreReviewDetails", nit, {"appStoreVersion": {"data": {"type": "appStoreVersions", "id": vid}}})["data"]["id"]
        if o.video:
            for ek in a.get(f"/v1/appStoreReviewDetails/{rid}/appStoreReviewAttachments")["data"]:
                a.istek("DELETE", f"/v1/appStoreReviewAttachments/{ek['id']}")
            a.dosya_yukle("appStoreReviewAttachments", "appStoreReviewDetail", "appStoreReviewDetails", rid, o.video)
    adim("inceleme iletişimi + notu" + (" + video" if o.video else ""), inceleme)

    if o.ekran:
        def ekran():
            setler = a.get(f"/v1/appStoreVersionLocalizations/{vloc}/appScreenshotSets")["data"]
            s = next((x for x in setler if x["attributes"]["screenshotDisplayType"] == "APP_IPHONE_67"), None)
            if s:
                for e in a.get(f"/v1/appScreenshotSets/{s['id']}/appScreenshots")["data"]:
                    a.istek("DELETE", f"/v1/appScreenshots/{e['id']}")
            else:
                s = a.post("appScreenshotSets", {"screenshotDisplayType": "APP_IPHONE_67"},
                           {"appStoreVersionLocalization": {"data": {"type": "appStoreVersionLocalizations", "id": vloc}}})["data"]
            for f in sorted(glob.glob(os.path.join(KOK, "magaza", "ios_ham", "*.png"))):
                a.dosya_yukle("appScreenshots", "appScreenshotSet", "appScreenshotSets", s["id"], f)
                print("       yüklendi", os.path.basename(f))
        adim("ekran görüntüleri (6,9\")", ekran)


if __name__ == "__main__":
    main()
