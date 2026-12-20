package com.celikgames.hesapdefteri

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Sekme(val ad: String) { Ozet("Özet"), Islemler("İşlemler"), Kisiler("Kişiler"), Rapor("Rapor"), Daha("Daha") }

sealed class Ekran {
    data object Karsilama : Ekran()
    data object Ana : Ekran()
    /** yeni işlem (on: hazır değerler) ya da düzenleme */
    data class IslemDuzen(val islem: Islem?, val on: Islem? = null) : Ekran() {
        /** formun yazılmış hâli (başka ekrana gidip dönünce kaybolmasın) */
        val bellek = mutableMapOf<String, Any>()
    }
    /** gonder: gönderme penceresi açık başlasın (yalnız ekran görüntüsü) */
    data class KisiE(val kisiId: Int, val gonder: Boolean = false) : Ekran()
    data object Hesaplar : Ekran()
    data object Stok : Ekran()
    data object Kategoriler : Ekran()
    data object Ayarlar : Ekran()
    data object Yaklasan : Ekran()
    data object Calisanlar : Ekran()
    data object Tekrarlar : Ekran()
    data object Butce : Ekran()
}

/** Hatırlatmalı tekrar kaç gün önceden "Yaklaşan ödemeler"e düşsün */
private const val ONCEDEN = 5

/** Bütçe satırı: kategori, bu ay harcanan, sınır */
data class ButceSatir(val kategori: Kategori, val harcanan: Long, val sinir: Long) {
    val oran: Float get() = if (sinir <= 0) 0f else harcanan.toFloat() / sinir
    val kalan: Long get() = sinir - harcanan
}

/** Rapor dönemi */
enum class Donem(val ad: String) { BuAy("Bu ay"), GecenAy("Geçen ay"), Son3Ay("Son 3 ay"), BuYil("Bu yıl") }

class UygulamaDurum(private val kapsam: CoroutineScope) {
    var v by mutableStateOf(Veri())
        private set
    var sekme by mutableStateOf(Sekme.Ozet)
    val yigin = mutableStateListOf<Ekran>()
    val ekran: Ekran get() = yigin.lastOrNull() ?: Ekran.Ana
    var mesaj by mutableStateOf<String?>(null)
    /** İşlemler sekmesinde gösterilen ay */
    var ay by mutableStateOf(Tarih.ayNo(Tarih.bugun()))
    var donem by mutableStateOf(Donem.BuAy)

    init {
        Depo.oku("veri")?.let { s -> runCatching { v = JSON.decodeFromString(Veri.serializer(), s) } }
        Para.simge = v.ayar.para
        if (!v.ayar.karsilamaGoruldu) yigin += Ekran.Karsilama
        // Kaydedilmeden bırakılan formlardan kalan fiş fotoğraflarını temizle (açılışta hiçbir form açık değil)
        runCatching {
            val kullanilan = v.islemler.flatMap { it.fotolar }.toSet()
            Cihaz.dosyalar("fisler").filter { it !in kullanilan }.forEach { Cihaz.dosyaSil(it) }
        }
        tekrarlariIsle()
    }

    /** Açılışta bir kez (ekran görüntüsü/örnek veride çağrılmaz) */
    fun acilisBildirimleri() { if (izinIstendi) bildirimleriKur() }

    /* ---------------- uygulama kilidi (PIN) ---------------- */

    /** PIN konmuşsa açılışta kilitli başlar */
    var kilitli by mutableStateOf(v.ayar.pinOzet.isNotEmpty())
    private var arkaMs = 0L

    /** Uygulama arka plana geçti (Android onStop / iPhone arka plan) */
    fun arkaPlan() { arkaMs = simdiMs(); hemenKaydet() }

    /** Öne geldi: 1 dakikadan uzun arkada kaldıysa kilitle (kamera/paylaşım dönüşünde kilitlemesin); tarih değiştiyse tekrarları işle */
    fun onPlan() {
        if (v.ayar.pinOzet.isNotEmpty() && arkaMs > 0 && simdiMs() - arkaMs > 60_000) kilitli = true
        arkaMs = 0
        tekrarlariIsle()
    }

    fun pinDene(pin: String): Boolean { val ok = pinOzeti(pin) == v.ayar.pinOzet; if (ok) kilitli = false; return ok }

    /** null = kilidi kaldır */
    fun pinKoy(pin: String?) {
        degistir { it.copy(ayar = it.ayar.copy(pinOzet = pin?.let { p -> pinOzeti(p) } ?: "")) }
        mesaj = if (pin == null) "PIN kilidi kaldırıldı" else "PIN kilidi kuruldu: açılışta sorulacak"
    }

    /* ---------------- tekrarlayan işlemler ---------------- */

    /**
     * Günü gelen tekrarları üretir: otomatik olanlar bugüne kadar işlenir, hatırlatmalılar ONCEDEN gün önce planlı olarak eklenir.
     * Uzun süre açılmazsa bile bir tekrar en fazla 24 kayıt üretir (taşma olmasın).
     */
    fun tekrarlariIsle() {
        val bugun = Tarih.bugun()
        var id = v.sonId
        val yeniIslem = mutableListOf<Islem>()
        val tekrarlar = v.tekrarlar.map { t ->
            if (t.durdu) return@map t
            var s = t.sonraki; var n = 0
            val sinir = if (t.otomatik) bugun else bugun + ONCEDEN
            while (s <= sinir && n < 24) {
                yeniIslem += t.sablon.copy(id = ++id, gun = s, dakika = 0, planli = !t.otomatik, tekrarId = t.id, fotolar = emptyList())
                s = sonrakiTarih(s, t.siklik, t.gun); n++
            }
            if (s == t.sonraki) t else t.copy(sonraki = s)
        }
        if (yeniIslem.isEmpty()) return
        degistir { it.copy(islemler = it.islemler + yeniIslem, tekrarlar = tekrarlar, sonId = id) }
        val oto = yeniIslem.count { !it.planli }
        mesaj = listOfNotNull(if (oto > 0) "$oto tekrarlayan işlem kaydedildi" else null, (yeniIslem.size - oto).takeIf { it > 0 }?.let { "$it ödeme yaklaşanlara eklendi" }).joinToString(" · ")
    }

    /** Kaydedilen işlemden tekrar kurar; ilk sonraki tarih işlemin tarihinden bir dönem sonra */
    fun tekrarKur(i: Islem, s: Siklik, otomatik: Boolean): Int {
        val tid = yeniId()
        val t = Tekrar(tid, i.copy(id = 0, planli = false, fotolar = emptyList(), tekrarId = null), s, sonrakiTarih(i.gun, s), otomatik, Tarih.ymd(i.gun)[2])
        degistir { it.copy(tekrarlar = it.tekrarlar + t) }
        tekrarlariIsle()
        if (!otomatik) bildirimIzniSor()
        return tid
    }

    fun tekrar(id: Int?) = v.tekrarlar.firstOrNull { it.id == id }

    fun tekrarDurdur(id: Int, durdu: Boolean) {
        degistir { veri -> veri.copy(tekrarlar = veri.tekrarlar.map { if (it.id == id) it.copy(durdu = durdu) else it }) }
        if (!durdu) {
            // yeniden başlarken geçmiş dönemleri toplu üretmesin: sonraki tarihi bugünden sonraya al
            val t = tekrar(id) ?: return
            var s = t.sonraki; while (s < Tarih.bugun()) s = sonrakiTarih(s, t.siklik, t.gun)
            degistir { veri -> veri.copy(tekrarlar = veri.tekrarlar.map { if (it.id == id) it.copy(sonraki = s) else it }) }
            tekrarlariIsle()
        }
        mesaj = if (durdu) "Tekrar durduruldu" else "Tekrar yeniden başladı"
    }

    /** Tekrarı siler; henüz ödenmemiş (planlı) kopyaları da kalkar, işlenmiş olanlar kalır */
    fun tekrarSil(id: Int) {
        degistir { veri -> veri.copy(tekrarlar = veri.tekrarlar.filter { it.id != id }, islemler = veri.islemler.filter { !(it.tekrarId == id && it.planli) }) }
        mesaj = "Tekrar silindi"
    }

    /** Tekrarın tutarını/notunu güncelle (sonraki kayıtlar yeni tutarla gelir) */
    fun tekrarTutar(id: Int, tutar: Long) {
        degistir { veri -> veri.copy(tekrarlar = veri.tekrarlar.map { if (it.id == id) it.copy(sablon = it.sablon.copy(tutar = tutar)) else it },
            islemler = veri.islemler.map { if (it.tekrarId == id && it.planli) it.copy(tutar = tutar) else it }) }
        mesaj = "Tutar güncellendi"
    }

    /* ---------------- bütçe ---------------- */

    fun butceKoy(kategoriId: Int, sinir: Long) {
        degistir { veri -> veri.copy(kategoriler = veri.kategoriler.map { if (it.id == kategoriId) it.copy(butce = sinir.coerceAtLeast(0)) else it }) }
    }

    /** Bu ayın (ya da verilen ayın) bütçe durumu: yalnız sınırı konmuş gider kategorileri, en dolu önce */
    fun butceler(ay: Int = Tarih.ayNo(Tarih.bugun())): List<ButceSatir> {
        val liste = ayIslemleri(ay).filter { it.tur == Tur.GIDER }
        return v.kategoriler.filter { !it.gelir && it.butce > 0 }
            .map { k -> ButceSatir(k, liste.filter { it.kategoriId == k.id }.sumOf { it.tutar }, k.butce) }
            .sortedByDescending { it.oran }
    }

    fun kategoriHarcama(kategoriId: Int, ay: Int = Tarih.ayNo(Tarih.bugun())): Long =
        ayIslemleri(ay).filter { it.tur == Tur.GIDER && it.kategoriId == kategoriId }.sumOf { it.tutar }

    /* ---------------- Excel (CSV) ---------------- */

    /**
     * İşlemleri Excel'in açtığı CSV olarak yazar (UTF-8 BOM, ";" ayraç, Türkçe ondalık virgül).
     * Planlı (ödenmemiş) kayıtlar "Durum" sütununda ayrılır.
     */
    fun csvMetni(aralik: IntRange? = null): String {
        fun h(s: String) = "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""
        fun tl(k: Long) = (if (k < 0) "-" else "") + "${kotlin.math.abs(k) / 100},${(kotlin.math.abs(k) % 100).toString().padStart(2, '0')}"
        val sb = StringBuilder("﻿")
        sb.append(listOf("Tarih", "Tür", "Başlık", "Kategori", "Hesap", "Kişi", "Tutar", "Hesaba etkisi", "Kalemler", "Not", "Durum").joinToString(";") { h(it) }).append("\r\n")
        v.islemler.filter { aralik == null || it.gun in aralik }
            .sortedWith(compareBy<Islem> { it.gun }.thenBy { it.dakika }.thenBy { it.id })
            .forEach { i ->
                val tur = when (i.tur) {
                    Tur.GIDER -> "Gider"; Tur.GELIR -> if (isModu) "Satış/Gelir" else "Gelir"; Tur.TRANSFER -> "Transfer"
                    Tur.VERDIM -> i.personel?.ad ?: if (i.hesapId == null) (if (isModu) "Veresiye satış" else "Verdim") else "Ödeme / borç verme"
                    Tur.ALDIM -> i.personel?.ad ?: if (i.hesapId == null) (if (isModu) "Veresiye alış" else "Aldım") else "Tahsilat / borç alma"
                }
                val hesap = if (i.tur == Tur.TRANSFER) "${hesap(i.hesapId)?.ad ?: ""} → ${hesap(i.hedefHesapId)?.ad ?: ""}" else hesap(i.hesapId)?.ad ?: ""
                sb.append(listOf(
                    Tarih.noktali(i.gun), h(tur), h(islemBaslik(i)), h(kategori(i.kategoriId)?.ad ?: ""), h(hesap), h(kisi(i.kisiId)?.ad ?: ""),
                    tl(i.tutar), tl(isaretliTutar(i)), h(i.kalemler.joinToString(", ") { kalemKisa(it) }), h(i.not), h(if (i.planli) "Ödenmedi (planlı)" else "İşlendi"),
                ).joinToString(";")).append("\r\n")
            }
        return sb.toString()
    }

    /** CSV'yi yazıp paylaşım menüsünü açar */
    fun excelPaylas(aralik: IntRange? = null, ek: String = "tum") {
        val ad = "pdf/HesapDefteri_${ek}_${Tarih.noktali(Tarih.bugun()).replace(".", "-")}.csv"
        if (Cihaz.dosyaYaz(ad, csvMetni(aralik).encodeToByteArray())) Cihaz.dosyaGonder(ad, "text/csv", null, null)
        else mesaj = "Dosya yazılamadı"
    }

    val mod get() = v.ayar.mod
    val isModu get() = v.ayar.mod == Mod.IS
    val kolay get() = v.ayar.kolay

    /* ---------------- gezinme ---------------- */

    fun git(e: Ekran) { yigin += e }
    fun kapat() { if (yigin.isNotEmpty()) yigin.removeAt(yigin.lastIndex) }

    fun geri(): Boolean {
        val e = ekran
        if (e is Ekran.Karsilama) return false
        if (yigin.isNotEmpty()) { yigin.removeAt(yigin.lastIndex); return true }
        if (sekme != Sekme.Ozet) { sekme = Sekme.Ozet; return true }
        return false
    }

    /* ---------------- kayıt ---------------- */

    private var kayitIsi: Job? = null
    private fun degistir(f: (Veri) -> Veri) {
        v = f(v)
        kayitIsi?.cancel()
        kayitIsi = kapsam.launch { delay(400); hemenKaydet(); bildirimleriKur() }
    }

    /* ---------------- ödeme günü bildirimleri ---------------- */

    private var sonPlanImza: String? = null
    private var izinIstendi = Depo.oku("bildirimIzni") != null

    /** Henüz ödenmemiş (planlı) her işlem için: bir gün önce 20.00'de ve günü gelince 10.00'da bildirim */
    fun bildirimPlani(): List<Planli> {
        val bugun = Tarih.bugun()
        val liste = mutableListOf<Planli>()
        for (i in v.islemler.filter { it.planli && it.gun >= bugun }.sortedBy { it.gun }) {
            val alacak = i.tur == Tur.GELIR || i.tur == Tur.VERDIM
            val ne = if (alacak) "tahsilat" else "ödeme"
            val metin = "${islemBaslik(i)}: ${Para.yaz(i.tutar)}" + (if (i.not.isNotBlank()) " · ${i.not.take(60)}" else "")
            val dun = Tarih.ymd(i.gun - 1); val gun = Tarih.ymd(i.gun)
            if (i.gun - 1 >= bugun) liste += Planli(liste.size, dun[0], dun[1], dun[2], 20 * 60, "Yarın $ne günü", metin)
            liste += Planli(liste.size, gun[0], gun[1], gun[2], 10 * 60, "Bugün $ne günü", "$metin · Ödendiyse uygulamada işaretle")
            if (liste.size >= 60) break
        }
        return liste.take(60)
    }

    /** Plan değiştiyse telefondaki bildirimleri yeniden kurar */
    fun bildirimleriKur() {
        val p = bildirimPlani()
        val imza = p.joinToString("|") { "${it.yil}-${it.ay}-${it.gun}-${it.dakika}-${it.baslik}-${it.metin}" } + "@" + Tarih.bugun()
        if (imza == sonPlanImza) return
        sonPlanImza = imza
        runCatching { Bildirim.kur(p) }
    }

    /** İlk yaklaşan ödeme kaydedilince bir kez bildirim izni sorulur */
    private fun bildirimIzniSor() {
        if (izinIstendi) return
        izinIstendi = true; Depo.yaz("bildirimIzni", "1")
        Bildirim.izinIste { ok ->
            if (ok) { sonPlanImza = null; bildirimleriKur(); mesaj = "🔔 Ödeme günü gelince bildirim gelecek" }
            else mesaj = "Bildirim izni kapalı: yaklaşan ödemeler yalnız uygulamada görünür"
        }
    }

    fun hemenKaydet() { Depo.yaz("veri", JSON.encodeToString(Veri.serializer(), v)) }

    private fun yeniId(): Int { val id = v.sonId + 1; v = v.copy(sonId = id); return id }

    /* ---------------- karşılama / ayarlar ---------------- */

    fun basla(mod: Mod, ad: String) {
        val hesaplar = if (mod == Mod.EV) listOf(Hesap(1, "Cüzdan", HesapTuru.NAKIT), Hesap(2, "Banka", HesapTuru.BANKA))
        else listOf(Hesap(1, "Kasa", HesapTuru.NAKIT), Hesap(2, "Banka", HesapTuru.BANKA), Hesap(3, "POS / Kart", HesapTuru.BANKA))
        val kat = varsayilanKategoriler(mod)
        degistir {
            it.copy(
                ayar = it.ayar.copy(karsilamaGoruldu = true, mod = mod, ad = ad.trim()),
                hesaplar = it.hesaplar.ifEmpty { hesaplar },
                kategoriler = it.kategoriler.ifEmpty { kat },
                sonId = maxOf(it.sonId, 100),
            )
        }
        yigin.removeAll { it is Ekran.Karsilama }
        sekme = Sekme.Ozet
    }

    fun modDegistir(mod: Mod) {
        if (mod == v.ayar.mod) return
        // Yeni modun eksik kategorilerini ekle (eskiler silinmez; işlemler kaybolmaz)
        val mevcut = v.kategoriler.map { it.ad to it.gelir }.toSet()
        var id = v.sonId
        val ek = varsayilanKategoriler(mod).filter { (it.ad to it.gelir) !in mevcut }.map { it.copy(id = ++id) }
        degistir { it.copy(ayar = it.ayar.copy(mod = mod), kategoriler = it.kategoriler + ek, sonId = id) }
        mesaj = if (mod == Mod.IS) "İş Yönetimi açıldı: stok ve cari takibi" else "Ev Bütçesi açıldı"
    }

    fun ayar(f: (Ayarlar) -> Ayarlar) { degistir { it.copy(ayar = f(it.ayar)) }; Para.simge = v.ayar.para }

    /* ---------------- işlemler ---------------- */

    fun islemKaydet(i: Islem) {
        val yeni = if (i.id == 0) i.copy(id = yeniId()) else i
        // düzenlemede çıkarılan fotoğrafların dosyası da silinir
        v.islemler.firstOrNull { it.id == yeni.id }?.fotolar?.filter { it !in yeni.fotolar }?.forEach { Cihaz.dosyaSil(it) }
        degistir { veri -> veri.copy(islemler = veri.islemler.filter { it.id != yeni.id } + yeni) }
        mesaj = if (i.id == 0) "Kaydedildi" else "Güncellendi"
        if (yeni.planli) bildirimIzniSor()
    }

    /** Ödenmiş ama ileri tarihli kayıtlar (ay yanlış seçilmiş olabilir) */
    fun ileriTarihliler(kisiId: Int? = null): List<Islem> {
        val b = Tarih.bugun()
        return v.islemler.filter { !it.planli && it.gun > b && (kisiId == null || it.kisiId == kisiId) }.sortedBy { it.gun }
    }

    /** Aynı gün numarasıyla bir önceki aya taşır (31 → ayın son günü) */
    fun birAyGeri(g: Int): Int {
        val ay = Tarih.ayNo(g) - 1
        val gun = Tarih.ymd(g)[2]
        return minOf(Tarih.ayBasi(ay) + gun - 1, Tarih.aySonu(ay))
    }

    fun tarihleriBirAyGeriAl(idler: Set<Int>) {
        degistir { veri -> veri.copy(islemler = veri.islemler.map { if (it.id in idler) it.copy(gun = birAyGeri(it.gun)) else it }) }
        mesaj = "${idler.size} kaydın tarihi düzeltildi"
    }

    fun islemSil(id: Int) {
        v.islemler.firstOrNull { it.id == id }?.fotolar?.forEach { Cihaz.dosyaSil(it) }
        degistir { veri -> veri.copy(islemler = veri.islemler.filter { it.id != id }) }; mesaj = "Silindi"
    }

    /** Planlı ödeme gerçekleşti: bugünün tarihiyle bakiyeye işlenir */
    fun odendi(i: Islem) { islemKaydet(i.copy(planli = false, gun = Tarih.bugun(), dakika = Tarih.simdiDakika())); mesaj = "Ödendi olarak işaretlendi" }

    /* ---------------- hesap / kişi / kategori / ürün ---------------- */

    fun hesapKaydet(h: Hesap) { val y = if (h.id == 0) h.copy(id = yeniId()) else h; degistir { veri -> veri.copy(hesaplar = veri.hesaplar.filter { it.id != y.id } + y) } }
    fun hesapSil(id: Int): Boolean {
        if (v.islemler.any { it.hesapId == id || it.hedefHesapId == id }) { degistir { veri -> veri.copy(hesaplar = veri.hesaplar.map { if (it.id == id) it.copy(arsiv = true) else it }) }; mesaj = "Hesapta işlem var: arşive kaldırıldı"; return false }
        degistir { veri -> veri.copy(hesaplar = veri.hesaplar.filter { it.id != id }) }; return true
    }

    fun kisiKaydet(k: Kisi): Int { val y = if (k.id == 0) k.copy(id = yeniId()) else k; degistir { veri -> veri.copy(kisiler = veri.kisiler.filter { it.id != y.id } + y) }; return y.id }
    fun kisiSil(id: Int) {
        v.islemler.filter { it.kisiId == id && (it.tur == Tur.VERDIM || it.tur == Tur.ALDIM) }.flatMap { it.fotolar }.forEach { Cihaz.dosyaSil(it) }
        degistir { veri -> veri.copy(kisiler = veri.kisiler.filter { it.id != id }, islemler = veri.islemler.filter { it.kisiId != id || (it.tur != Tur.VERDIM && it.tur != Tur.ALDIM) }.map { if (it.kisiId == id) it.copy(kisiId = null) else it }) }
        mesaj = "Kişi ve hesap hareketleri silindi"
    }

    fun kategoriKaydet(k: Kategori) { val y = if (k.id == 0) k.copy(id = yeniId(), renk = (v.sonId) % 8) else k; degistir { veri -> veri.copy(kategoriler = veri.kategoriler.filter { it.id != y.id } + y) } }
    fun kategoriSil(id: Int) { degistir { veri -> veri.copy(kategoriler = veri.kategoriler.filter { it.id != id }, islemler = veri.islemler.map { if (it.kategoriId == id) it.copy(kategoriId = null) else it }) } }

    fun urunKaydet(u: Urun) { val y = if (u.id == 0) u.copy(id = yeniId()) else u; degistir { veri -> veri.copy(urunler = veri.urunler.filter { it.id != y.id } + y) } }
    fun urunSil(id: Int) { degistir { veri -> veri.copy(urunler = veri.urunler.filter { it.id != id }) } }

    /* ---------------- yedek ---------------- */

    fun yedekMetni(): String = JSON.encodeToString(Veri.serializer(), v)
    fun yedektenYukle(metin: String): Boolean {
        val y = runCatching { JSON.decodeFromString(Veri.serializer(), metin.trim()) }.getOrNull() ?: return false
        if (!y.ayar.karsilamaGoruldu) return false
        degistir { y }; Para.simge = v.ayar.para; mesaj = "Yedek yüklendi: ${y.islemler.size} işlem"; return true
    }

    /* ---------------- çalışanlar ---------------- */

    val calisanlar: List<Kisi> get() = v.kisiler.filter { it.calisan }.sortedBy { trKucuk(it.ad) }

    /** Bu ay maaşı yazılmamış (maaşı girilmiş) aylıkçılar */
    fun maasiYazilmamislar(ay: Int = Tarih.ayNo(Tarih.bugun())): List<Kisi> = calisanlar.filter { k ->
        k.ucretTipi == UcretTipi.AYLIK && k.maas > 0 && v.islemler.none { it.kisiId == k.id && it.personel == Personel.MAAS && Tarih.ayNo(it.gun) == ay }
    }

    /* ---- haftalıkçı ---- */

    /** Haftanın pazartesisi */
    fun haftaBasi(g: Int = Tarih.bugun()): Int = g - (Tarih.haftaGunu(g) - 1)

    /** Bu hafta ücreti yazılmamış haftalıkçılar */
    fun haftaligiYazilmamislar(g: Int = Tarih.bugun()): List<Kisi> {
        val b = haftaBasi(g)
        return calisanlar.filter { k ->
            k.ucretTipi == UcretTipi.HAFTALIK && k.maas > 0 && v.islemler.none { it.kisiId == k.id && it.personel == Personel.MAAS && it.gun in b..b + 6 }
        }
    }

    fun haftaAdi(g: Int = Tarih.bugun()): String { val b = haftaBasi(g); return "${Tarih.kisa(b)} – ${Tarih.kisa(b + 6)} haftası" }

    /** Bu haftanın ücretlerini haftalıkçıların hesabına yazar */
    fun haftaliklariYaz(): Int {
        val liste = haftaligiYazilmamislar()
        val yeni = liste.map { k -> Islem(yeniId(), Tur.ALDIM, k.maas, Tarih.bugun(), Tarih.simdiDakika(), kisiId = k.id, not = "${haftaAdi()} ücreti", personel = Personel.MAAS) }
        if (yeni.isNotEmpty()) degistir { it.copy(islemler = it.islemler + yeni) }
        mesaj = if (yeni.isEmpty()) "Bu haftanın ücretleri zaten yazılmış" else "${yeni.size} haftalıkçının ücreti yazıldı"
        return yeni.size
    }

    /* ---- günlükçü (yevmiye, puantaj) ---- */

    /** Günlükçünün o güne yevmiyesi yazılmış mı */
    fun yevmiyeVar(kisiId: Int, gun: Int): Boolean = v.islemler.any { it.kisiId == kisiId && it.personel == Personel.MAAS && it.gun == gun }

    val gunlukculer: List<Kisi> get() = calisanlar.filter { it.ucretTipi == UcretTipi.GUNLUK }

    /**
     * Yevmiye yazar: gunSayisi ×1000 (1 gün = 1000, yarım gün = 500). Kalem olarak "gün × yevmiye" tutulur (ekstre ve puantaj için).
     * Aynı güne ikinci kez yazılmaz.
     */
    fun yevmiyeYaz(liste: List<Pair<Kisi, Long>>, gun: Int, tekGun: Boolean = true): Int {
        val yeni = liste.filter { (k, g) -> g > 0 && k.maas > 0 && !(tekGun && yevmiyeVar(k.id, gun)) }.map { (k, g) ->
            val kalem = Kalem(0, g, k.maas, "Yevmiye", "gün", "gün")
            // gün sayısı kalemde ("1 gün × 1.200 ₺"); not yalnız yarım gün / birden çok gün için
            val not = if (g == 500L) "Yarım gün" else ""
            Islem(yeniId(), Tur.ALDIM, kalem.tutar, gun, Tarih.simdiDakika(), kisiId = k.id, not = not, personel = Personel.MAAS, kalemler = listOf(kalem))
        }
        if (yeni.isNotEmpty()) degistir { it.copy(islemler = it.islemler + yeni) }
        mesaj = if (yeni.isEmpty()) "Yazılacak yevmiye yok (zaten yazılmış)" else "${yeni.size} kişiye yevmiye yazıldı · ${Para.yaz(yeni.sumOf { it.tutar })}"
        return yeni.size
    }

    /** Ayda çalışılan gün (×1000): yevmiye kalemlerindeki gün toplamı; kalemsiz yevmiye kaydı 1 gün sayılır */
    fun calisilanGun(kisiId: Int, ay: Int = Tarih.ayNo(Tarih.bugun())): Long =
        v.islemler.filter { it.kisiId == kisiId && it.personel == Personel.MAAS && Tarih.ayNo(it.gun) == ay }
            .sumOf { i -> i.kalemler.filter { it.birim == "gün" }.sumOf { it.miktar }.takeIf { it > 0 } ?: 1000L }

    /** Bu ay yazılan hak ediş (maaş/yevmiye/haftalık + prim) */
    fun buAyHakEdis(kisiId: Int): Long {
        val ay = Tarih.ayNo(Tarih.bugun())
        return v.islemler.filter { it.kisiId == kisiId && (it.personel == Personel.MAAS || it.personel == Personel.PRIM) && Tarih.ayNo(it.gun) == ay }.sumOf { it.tutar }
    }

    /** Çalışan için kısa ücret açıklaması: "Günlükçü · yevmiye 800 ₺ · bu ay 12 gün" */
    fun ucretOzet(k: Kisi): String = listOf(
        k.ucretTipi.ad,
        if (k.maas > 0) "${k.ucretTipi.kisa} ${Para.yaz(k.maas)}" else "",
        if (k.ucretTipi == UcretTipi.GUNLUK) calisilanGun(k.id).let { if (it > 0) "bu ay ${miktarYaz(it)} gün" else "" } else "",
    ).filter { it.isNotBlank() }.joinToString(" · ")

    /** Seçilen ayın maaşlarını çalışan hesaplarına borç olarak yazar (avanslar kendiliğinden düşülür) */
    fun maaslariYaz(ay: Int = Tarih.ayNo(Tarih.bugun())): Int {
        val liste = maasiYazilmamislar(ay)
        val gun = minOf(Tarih.aySonu(ay), Tarih.bugun())
        val yeni = liste.map { k -> Islem(yeniId(), Tur.ALDIM, k.maas, gun, Tarih.simdiDakika(), kisiId = k.id, not = "${Tarih.ayAdi(ay)} maaşı", personel = Personel.MAAS) }
        if (yeni.isNotEmpty()) degistir { it.copy(islemler = it.islemler + yeni) }
        mesaj = if (yeni.isEmpty()) "Bu ayın maaşları zaten yazılmış" else "${yeni.size} çalışanın maaşı yazıldı"
        return yeni.size
    }

    /** Bu ay verilen avans toplamı */
    fun buAyAvans(kisiId: Int): Long {
        val ay = Tarih.ayNo(Tarih.bugun())
        return gercek.filter { it.kisiId == kisiId && it.personel == Personel.AVANS && Tarih.ayNo(it.gun) == ay }.sumOf { it.tutar }
    }

    fun sifirla() {
        v.islemler.flatMap { it.fotolar }.forEach { Cihaz.dosyaSil(it) }
        v = Veri(); hemenKaydet(); yigin.clear(); yigin += Ekran.Karsilama; sekme = Sekme.Ozet }

    /* ================================================================ hesaplamalar */

    fun hesap(id: Int?) = v.hesaplar.firstOrNull { it.id == id }
    fun kategori(id: Int?) = v.kategoriler.firstOrNull { it.id == id }
    fun kisi(id: Int?) = v.kisiler.firstOrNull { it.id == id }
    fun urun(id: Int?) = v.urunler.firstOrNull { it.id == id }

    private val gercek get() = v.islemler.filter { !it.planli }

    /** Hesap bakiyesi (kuruş) */
    fun bakiye(h: Hesap): Long {
        var b = h.baslangic
        for (i in gercek) {
            when (i.tur) {
                Tur.GELIR, Tur.ALDIM -> if (i.hesapId == h.id) b += i.tutar
                Tur.GIDER, Tur.VERDIM -> if (i.hesapId == h.id) b -= i.tutar
                Tur.TRANSFER -> { if (i.hesapId == h.id) b -= i.tutar; if (i.hedefHesapId == h.id) b += i.tutar }
            }
        }
        return b
    }

    fun toplamBakiye(): Long = v.hesaplar.filter { !it.arsiv }.sumOf { bakiye(it) }

    /** Kişi bakiyesi: + = bana borçlu (alacağım), - = ben borçluyum */
    fun kisiBakiye(id: Int): Long = gercek.filter { it.kisiId == id }.sumOf {
        when (it.tur) { Tur.VERDIM -> it.tutar; Tur.ALDIM -> -it.tutar; else -> 0L }
    }

    fun toplamAlacak(): Long = v.kisiler.sumOf { kisiBakiye(it.id).coerceAtLeast(0) }
    fun toplamBorc(): Long = v.kisiler.sumOf { (-kisiBakiye(it.id)).coerceAtLeast(0) }

    /** Ürün stok miktarı (×1000): satış (GELIR/VERDIM) düşer, alış (GIDER/ALDIM) artırır */
    fun stok(u: Urun): Long {
        var m = u.baslangic
        for (i in gercek) for (k in i.kalemler) if (k.urunId == u.id) {
            when (i.tur) { Tur.GELIR, Tur.VERDIM -> m -= k.olcuMiktar; Tur.GIDER, Tur.ALDIM -> m += k.olcuMiktar; else -> {} }
        }
        return m
    }

    /** Kalemin adı: serbest kalemde yazılan, stoktakinde ürün adı */
    fun kalemAdi(k: Kalem): String = k.ad.ifBlank { urun(k.urunId)?.ad ?: "Malzeme" }
    /** Fiyatın birimi (kg, adet…) */
    fun fiyatBirimi(k: Kalem): String = k.fiyatBirim.ifBlank { urun(k.urunId)?.birim ?: k.birim.ifBlank { "adet" } }
    /** Miktarın birimi */
    fun miktarBirimi(k: Kalem): String = k.birim.ifBlank { fiyatBirimi(k) }
    /** "2,5 kg Un" */
    fun kalemKisa(k: Kalem): String = "${miktarYaz(k.miktar)} ${miktarBirimi(k)} ${kalemAdi(k)}"
    /** "750 g × 120 ₺/kg = 90 ₺" */
    fun kalemHesap(k: Kalem): String {
        val mb = miktarBirimi(k); val fb = fiyatBirimi(k)
        return "${miktarYaz(k.miktar)} $mb × ${Para.yaz(k.fiyat, kurusGoster = k.fiyat % 100 != 0L)}/$fb = ${Para.yaz(k.tutar, kurusGoster = k.tutar % 100 != 0L)}"
    }

    /** Alış mı satış mı: GIDER/ALDIM alış, GELIR/VERDIM satış */
    private fun alisMi(t: Tur) = t == Tur.GIDER || t == Tur.ALDIM

    /** Daha önce yazılan kalemler (en yeni önce): (işlem, kalem) — yalnız aynı yön (alış/satış) */
    fun kalemGecmisi(alis: Boolean, kisiId: Int? = null): List<Pair<Islem, Kalem>> =
        v.islemler.filter { it.personel == null && it.kalemler.isNotEmpty() && alisMi(it.tur) == alis && (kisiId == null || it.kisiId == kisiId) }
            .sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }.thenByDescending { it.id })
            .flatMap { i -> i.kalemler.map { i to it } }

    /** Yazarken öneri: önce bu kişiden, sonra herkesten; ada göre tekil, en yeni fiyatla */
    fun kalemOnerileri(metin: String, alis: Boolean, kisiId: Int?, haric: Int? = null): List<Pair<Islem, Kalem>> {
        val q = trKucuk(metin.trim())
        val gorulen = mutableSetOf<String>()
        return (kalemGecmisi(alis, kisiId).takeIf { kisiId != null }.orEmpty() + kalemGecmisi(alis))
            .filter { (i, k) -> i.id != haric && k.urunId == 0 && k.ad.isNotBlank() && (q.isEmpty() || trKucuk(k.ad).contains(q)) }
            .filter { gorulen.add(trKucuk(it.second.ad)) }
            .take(6)
    }

    /** Bir kalemin son fiyatı (aynı ad + aynı fiyat birimi), bu işlem hariç */
    fun sonFiyat(ad: String, fiyatBirim: String, alis: Boolean, kisiId: Int?, haric: Int?): Pair<Islem, Kalem>? {
        val q = trKucuk(ad.trim()); if (q.isEmpty()) return null
        val esit = { p: Pair<Islem, Kalem> -> p.first.id != haric && trKucuk(kalemAdi(p.second)) == q && fiyatBirimi(p.second) == fiyatBirim }
        return kalemGecmisi(alis, kisiId).firstOrNull(esit) ?: kalemGecmisi(alis).firstOrNull(esit)
    }

    /** Kişiyle alınıp verilen ürünler: ad+birim başına toplam miktar, tutar, son ve önceki fiyat */
    data class UrunOzet(val ad: String, val birim: String, val miktar: Long, val tutar: Long, val son: Pair<Islem, Kalem>, val onceki: Long?, val sayi: Int)

    fun kisiUrunleri(kisiId: Int, alis: Boolean): List<UrunOzet> =
        kalemGecmisi(alis, kisiId).filter { !it.first.planli }.groupBy { trKucuk(kalemAdi(it.second)) + "|" + fiyatBirimi(it.second) }.map { (_, l) ->
            val son = l.first()
            UrunOzet(kalemAdi(son.second), fiyatBirimi(son.second), l.sumOf { it.second.olcuMiktar }, l.sumOf { it.second.tutar }, son,
                l.drop(1).firstOrNull { it.second.fiyat != son.second.fiyat }?.second?.fiyat, l.size)
        }.sortedByDescending { it.son.first.gun }

    fun ayIslemleri(ay: Int): List<Islem> {
        val b = Tarih.ayBasi(ay); val s = Tarih.aySonu(ay)
        return v.islemler.filter { !it.planli && it.gun in b..s }.sortedWith(compareByDescending<Islem> { it.gun }.thenByDescending { it.dakika }.thenByDescending { it.id })
    }

    fun donemAraligi(d: Donem): IntRange {
        val bugun = Tarih.bugun(); val ay = Tarih.ayNo(bugun)
        return when (d) {
            Donem.BuAy -> Tarih.ayBasi(ay)..Tarih.aySonu(ay)
            Donem.GecenAy -> Tarih.ayBasi(ay - 1)..Tarih.aySonu(ay - 1)
            Donem.Son3Ay -> Tarih.ayBasi(ay - 2)..Tarih.aySonu(ay)
            Donem.BuYil -> Tarih.ayBasi(ay - ay % 12)..Tarih.aySonu(ay - ay % 12 + 11)
        }
    }

    fun aralikIslemleri(r: IntRange) = gercek.filter { it.gun in r }

    /** Gelir/gider toplamı. İş modunda veresiye satış (VERDIM, hesapsız) satış sayılır, veresiye alış (ALDIM, hesapsız) gider sayılır. */
    fun gelirGider(liste: List<Islem>): Pair<Long, Long> {
        var g = 0L; var c = 0L
        for (i in liste) when (i.tur) {
            Tur.GELIR -> g += i.tutar
            Tur.GIDER -> c += i.tutar
            Tur.VERDIM -> if (isModu && i.hesapId == null && i.personel == null) g += i.tutar
            // çalışan maaşı/primi yazıldığında gider sayılır (ödemesi ve avans yalnız kasadan çıkıştır)
            Tur.ALDIM -> if (i.personel == Personel.MAAS || i.personel == Personel.PRIM || (isModu && i.hesapId == null && i.personel == null)) c += i.tutar
            Tur.TRANSFER -> {}
        }
        return g to c
    }

    /** Yaklaşan ödemeler/tahsilatlar (planlı), tarihe göre */
    fun yaklasanlar(): List<Islem> = v.islemler.filter { it.planli }.sortedBy { it.gun }

    /** İşlemin ekranda görünen başlığı */
    fun islemBaslik(i: Islem): String = when (i.tur) {
        Tur.TRANSFER -> "${hesap(i.hesapId)?.ad ?: "?"} → ${hesap(i.hedefHesapId)?.ad ?: "?"}"
        Tur.VERDIM, Tur.ALDIM -> kisi(i.kisiId)?.ad ?: "Kişi"
        else -> kategori(i.kategoriId)?.ad ?: if (i.tur == Tur.GELIR) "Gelir" else "Gider"
    }

    fun islemEmoji(i: Islem): String = if (i.personel == Personel.MAAS) (kisi(i.kisiId)?.ucretTipi ?: UcretTipi.AYLIK).emoji
    else if (i.personel != null) i.personel.emoji else when (i.tur) {
        Tur.TRANSFER -> "🔁"
        Tur.VERDIM -> "📤"
        Tur.ALDIM -> "📥"
        else -> kategori(i.kategoriId)?.emoji ?: if (i.tur == Tur.GELIR) "➕" else "➖"
    }

    /** Alt satır: tür açıklaması + not */
    fun islemAlt(i: Islem, kalemsiz: Boolean = false): String {
        val tur = if (i.personel != null) personelAdi(i) +(if (i.personel == Personel.AVANS || i.personel == Personel.ODEME) hesap(i.hesapId)?.let { " (${it.ad})" } ?: "" else "") else if (kolay) when (i.tur) {
            Tur.VERDIM -> if (i.hesapId == null) (if (isModu) "Veresiye verdim" else "Verdim, geri alacağım") else (if (isModu) "Ödeme yaptım" else "Para verdim")
            Tur.ALDIM -> if (i.hesapId == null) (if (isModu) "Veresiye aldım" else "Aldım, ödeyeceğim") else "Para aldım"
            Tur.TRANSFER -> "Hesaptan hesaba"
            else -> hesap(i.hesapId)?.ad ?: ""
        } else when (i.tur) {
            Tur.VERDIM -> if (i.hesapId == null) (if (isModu) "Veresiye satış" else "Verdim") else (if (isModu) "Ödeme yaptım" else "Borç verdim")
            Tur.ALDIM -> if (i.hesapId == null) (if (isModu) "Veresiye alış" else "Aldım") else (if (isModu) "Tahsilat" else "Borç aldım / geri aldım")
            Tur.TRANSFER -> "Transfer"
            else -> hesap(i.hesapId)?.ad ?: ""
        }
        val urun = when {
            // yevmiye: "3 gün × 1.200 ₺"
            i.personel != null && i.kalemler.isNotEmpty() -> i.kalemler.joinToString(", ") { "${miktarYaz(it.miktar)} ${it.birim} × ${Para.yaz(it.fiyat)}" }
            kalemsiz && i.kalemler.isNotEmpty() -> "${i.kalemler.size} kalem"
            i.kalemler.isNotEmpty() -> i.kalemler.joinToString(", ") { kalemKisa(it) }
            else -> ""
        }
        return listOf(tur, urun, i.not).filter { it.isNotBlank() }.joinToString(" · ")
    }

    /** Çalışan hareketinin adı: günlükçüde "Yevmiye", haftalıkçıda "Haftalık ücret", ödeme "Ücret ödemesi" */
    fun personelAdi(i: Islem): String {
        val t = kisi(i.kisiId)?.ucretTipi ?: UcretTipi.AYLIK
        return when (i.personel) {
            Personel.MAAS -> when (t) { UcretTipi.GUNLUK -> "Yevmiye"; UcretTipi.HAFTALIK -> "Haftalık ücret"; UcretTipi.AYLIK -> "Maaş" }
            Personel.ODEME -> if (t == UcretTipi.AYLIK) "Maaş ödemesi" else "Ücret ödemesi"
            null -> ""
            else -> i.personel.ad
        }
    }

    /** Hesaba etkisi: + giriş, - çıkış, 0 = yalnız kişi hesabı (veresiye) */
    fun isaretliTutar(i: Islem): Long = when (i.tur) {
        Tur.GELIR -> i.tutar
        Tur.GIDER -> -i.tutar
        Tur.ALDIM -> if (i.hesapId != null) i.tutar else -i.tutar
        Tur.VERDIM -> if (i.hesapId != null) -i.tutar else i.tutar
        Tur.TRANSFER -> 0
    }
}
