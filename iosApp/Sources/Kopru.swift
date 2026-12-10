import UIKit
import StoreKit
import AppTrackingTransparency
import GoogleMobileAds
import PhotosUI
import ContactsUI
import ComposeApp

/// Kotlin'in IosKopru arayüzünün iPhone karşılığı: Google Mobile Ads + mağaza puanı.
final class Kopru: NSObject, IosKopru {
    static let paylasilan = Kopru()

    // Reklam birimi (AdMob "Hesap Defteri iOS" ~2807704033): yalnız şerit; tam ekran reklam yok. Debug'da Google'ın test birimi.
    #if DEBUG
    private let seritBirimi = "ca-app-pub-3940256099942544/2435281174"
    #else
    private let seritBirimi = "ca-app-pub-6396011409934303/5681454393"
    #endif
    private let gecisBirimi = ""
    private var gecis: GADInterstitialAd?
    private var reklamBasladi = false

    /// Gösterim modu (yalnız simülatör testi, CI ortam değişkeni): reklam ve takip izni penceresi yok — mağaza ekran görüntüleri için
    static let gosterim = ProcessInfo.processInfo.environment["HESAP_GOSTERIM"] == "1"

    /// Önce Apple'ın takip izni sorulur (iOS 14.5+ zorunlu), cevap ne olursa olsun reklamlar başlar (izin yoksa kişiselleştirilmemiş).
    private var izinSoruluyor = false
    private var bekleyenSeritler: [GADBannerView] = []

    /// İzin penceresi yalnız uygulama etkinken ve 1 sn sonra istenir (Apple 2.1); cevapsız dönerse sonraki öne gelişte tekrar.
    /// Hiçbir reklam isteği cevaptan önce yapılmaz.
    func reklamlariBaslat() {
        guard !reklamBasladi, !izinSoruluyor, !Kopru.gosterim else { return }
        izinSoruluyor = true
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) {
            guard UIApplication.shared.applicationState == .active else { self.izinSoruluyor = false; return }
            ATTrackingManager.requestTrackingAuthorization { durum in
                DispatchQueue.main.async {
                    self.izinSoruluyor = false
                    if durum == .notDetermined { return }
                    guard !self.reklamBasladi else { return }
                    self.reklamBasladi = true
                    GADMobileAds.sharedInstance().start { _ in
                        self.gecisYukle()
                        self.bekleyenSeritler.forEach { $0.load(GADRequest()) }
                        self.bekleyenSeritler.removeAll()
                    }
                }
            }
        }
    }
    private func gecisYukle() {
        guard !gecisBirimi.isEmpty else { return }
        GADInterstitialAd.load(withAdUnitID: gecisBirimi, request: GADRequest()) { ad, _ in self.gecis = ad }
    }
    func seritGorunum() -> UIView {
        if Kopru.gosterim { return UIView() }
        let b = GADBannerView(adSize: GADCurrentOrientationAnchoredAdaptiveBannerAdSizeWithWidth(UIScreen.main.bounds.width))
        b.adUnitID = seritBirimi
        b.rootViewController = Kopru.ustDenetleyici()
        if reklamBasladi { b.load(GADRequest()) } else { bekleyenSeritler.append(b) }
        return b
    }
    func gecisGoster() -> Bool {
        guard let ad = gecis, let kok = Kopru.ustDenetleyici() else { gecisYukle(); return false }
        gecis = nil
        ad.present(fromRootViewController: kok)
        DispatchQueue.main.asyncAfter(deadline: .now() + 2) { self.gecisYukle() }
        return true
    }
    /// Apple'ın kendi puan penceresi (Apple yılda en fazla 3 kez gösterir)
    func puanIste() {
        if let sahne = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).first {
            SKStoreReviewController.requestReview(in: sahne)
        }
    }
    static func ustDenetleyici() -> UIViewController? {
        let sahne = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var v = sahne?.windows.first(where: { $0.isKeyWindow })?.rootViewController
        while let p = v?.presentedViewController { v = p }
        return v
    }

    // MARK: - Fiş fotoğrafı (kamera: Info.plist NSCameraUsageDescription · galeri: PHPicker, izin gerekmez)

    private var fotoSonuc: ((String?) -> Void)?
    private var fotoHedef = ""

    func kameraVar() -> Bool { UIImagePickerController.isSourceTypeAvailable(.camera) }

    func fotoAl(kamera: Bool, hedef: String, sonuc: @escaping (String?) -> Void) {
        guard let ust = Kopru.ustDenetleyici() else { sonuc(nil); return }
        fotoSonuc = sonuc
        fotoHedef = hedef
        if kamera {
            guard UIImagePickerController.isSourceTypeAvailable(.camera) else { fotoBitir(nil); return }
            let p = UIImagePickerController()
            p.sourceType = .camera
            p.delegate = self
            ust.present(p, animated: true)
        } else {
            var ayar = PHPickerConfiguration()
            ayar.filter = .images
            ayar.selectionLimit = 1
            let p = PHPickerViewController(configuration: ayar)
            p.delegate = self
            ust.present(p, animated: true)
        }
    }

    fileprivate func fotoBitir(_ yol: String?) {
        let s = fotoSonuc
        fotoSonuc = nil
        DispatchQueue.main.async { s?(yol) }
    }

    /// En fazla 1600 px JPEG (yön düzeltilmiş) olarak hedefe yazar
    fileprivate func kaydet(_ resim: UIImage) -> String? {
        let en = max(resim.size.width, resim.size.height)
        guard en > 0 else { return nil }
        let olcek = min(1, 1600 / en)
        let boyut = CGSize(width: resim.size.width * olcek, height: resim.size.height * olcek)
        let bicim = UIGraphicsImageRendererFormat()
        bicim.scale = 1
        bicim.opaque = true
        let kucuk = UIGraphicsImageRenderer(size: boyut, format: bicim).image { _ in resim.draw(in: CGRect(origin: .zero, size: boyut)) }
        guard let veri = kucuk.jpegData(compressionQuality: 0.78) else { return nil }
        do { try veri.write(to: URL(fileURLWithPath: fotoHedef)); return fotoHedef } catch { return nil }
    }

    // MARK: - PDF (Kotlin'deki PdfBelge JSON'u: sayfalar → çizim listesi)

    func pdfCiz(json: String, hedef: String, kok: String) -> Bool {
        guard let veri = json.data(using: .utf8),
              let belge = (try? JSONSerialization.jsonObject(with: veri)) as? [String: Any],
              let sayfalar = belge["sayfalar"] as? [[[String: Any]]] else { return false }
        let gen = (belge["gen"] as? NSNumber)?.doubleValue ?? 595
        let yuk = (belge["yuk"] as? NSNumber)?.doubleValue ?? 842
        let r = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: gen, height: yuk))
        do {
            try r.writePDF(to: URL(fileURLWithPath: hedef)) { ctx in
                for ops in sayfalar {
                    ctx.beginPage()
                    for o in ops { Kopru.ciz(o, kok: kok) }
                }
            }
            return true
        } catch { return false }
    }

    private static func ciz(_ o: [String: Any], kok: String) {
        func s(_ k: String, _ v: Double = 0) -> CGFloat { CGFloat((o[k] as? NSNumber)?.doubleValue ?? v) }
        let argb = (o["renk"] as? NSNumber)?.int64Value ?? 0xFF1F2937
        let renk = UIColor(red: CGFloat((argb >> 16) & 0xFF) / 255, green: CGFloat((argb >> 8) & 0xFF) / 255,
                           blue: CGFloat(argb & 0xFF) / 255, alpha: CGFloat((argb >> 24) & 0xFF) / 255)
        let x = s("x"), y = s("y"), g = s("g"), h = s("h")
        switch o["t"] as? String ?? "" {
        case "k":
            renk.setFill()
            UIBezierPath(roundedRect: CGRect(x: x, y: y, width: g, height: h), cornerRadius: s("yaricap")).fill()
        case "c":
            renk.setStroke()
            let p = UIBezierPath()
            p.move(to: CGPoint(x: x, y: y))
            p.addLine(to: CGPoint(x: g, y: h))
            p.lineWidth = s("boyut", 1)
            p.stroke()
        case "r":
            guard let ad = o["s"] as? String, let resim = UIImage(contentsOfFile: kok + "/" + ad),
                  resim.size.width > 0, resim.size.height > 0 else { return }
            let o2 = min(g / resim.size.width, h / resim.size.height)
            let w = resim.size.width * o2, hh = resim.size.height * o2
            resim.draw(in: CGRect(x: x + (g - w) / 2, y: y + (h - hh) / 2, width: w, height: hh))
        case "y":
            let boyut = s("boyut", 10)
            let kalin = (o["kalin"] as? NSNumber)?.boolValue ?? false
            let stil = NSMutableParagraphStyle()
            stil.lineBreakMode = .byTruncatingTail
            let yazi = NSAttributedString(string: o["s"] as? String ?? "", attributes: [
                .font: kalin ? UIFont.boldSystemFont(ofSize: boyut) : UIFont.systemFont(ofSize: boyut),
                .foregroundColor: renk, .paragraphStyle: stil,
            ])
            let olcu = yazi.size()
            let w = g > 0 ? min(ceil(olcu.width) + 1, g) : ceil(olcu.width) + 1
            let hiza = (o["hiza"] as? NSNumber)?.intValue ?? 0
            let sx = hiza == 1 ? x - w / 2 : (hiza == 2 ? x - w : x)
            yazi.draw(with: CGRect(x: sx, y: y, width: w, height: ceil(olcu.height) + 2),
                      options: [.usesLineFragmentOrigin, .truncatesLastVisibleLine], context: nil)
        default:
            break
        }
    }

    // MARK: - Rehber (CNContactPicker: izin gerekmez, yalnız seçilen numara gelir)

    private var rehberSonuc: ((String?, String?) -> Void)?

    func rehberdenSec(sonuc: @escaping (String?, String?) -> Void) {
        guard let ust = Kopru.ustDenetleyici() else { sonuc(nil, nil); return }
        rehberSonuc = sonuc
        let p = CNContactPickerViewController()
        p.delegate = self
        p.displayedPropertyKeys = [CNContactPhoneNumbersKey]
        p.predicateForEnablingContact = NSPredicate(format: "phoneNumbers.@count > 0")
        ust.present(p, animated: true)
    }

    fileprivate func rehberBitir(_ ad: String?, _ tel: String?) {
        let s = rehberSonuc
        rehberSonuc = nil
        DispatchQueue.main.async { s?(ad, tel) }
    }
}

extension Kopru: UIImagePickerControllerDelegate, UINavigationControllerDelegate {
    func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
        picker.dismiss(animated: true)
        let resim = info[.originalImage] as? UIImage
        DispatchQueue.global(qos: .userInitiated).async { self.fotoBitir(resim.flatMap { self.kaydet($0) }) }
    }
    func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
        picker.dismiss(animated: true)
        fotoBitir(nil)
    }
}

extension Kopru: PHPickerViewControllerDelegate {
    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        picker.dismiss(animated: true)
        guard let saglayici = results.first?.itemProvider, saglayici.canLoadObject(ofClass: UIImage.self) else { fotoBitir(nil); return }
        saglayici.loadObject(ofClass: UIImage.self) { nesne, _ in
            self.fotoBitir((nesne as? UIImage).flatMap { self.kaydet($0) })
        }
    }
}

extension Kopru: CNContactPickerDelegate {
    func contactPicker(_ picker: CNContactPickerViewController, didSelect contactProperty: CNContactProperty) {
        let ad = CNContactFormatter.string(from: contactProperty.contact, style: .fullName)
        let tel = (contactProperty.value as? CNPhoneNumber)?.stringValue
        rehberBitir(ad, tel)
    }
    func contactPickerDidCancel(_ picker: CNContactPickerViewController) {
        rehberBitir(nil, nil)
    }
}
