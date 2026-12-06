package com.celikgames.hesapdefteri

/** Örnek veri: yalnız ekran görüntüsü / simülatör gösterimi için (normal açılışta kullanılmaz) */
object Ornek {
    fun veri(mod: Mod, tema: String = ""): Veri {
        val b = Tarih.bugun()
        var id = 200
        val kat = varsayilanKategoriler(mod)
        fun k(ad: String, gelir: Boolean) = kat.first { it.ad == ad && it.gelir == gelir }.id
        return if (mod == Mod.EV) {
            val kisiler = listOf(Kisi(150, "Ahmet Yılmaz", "0532 111 22 33"), Kisi(151, "Ayşe Teyze"), Kisi(152, "Mehmet (iş)"))
            val i = mutableListOf<Islem>()
            fun e(t: Tur, tl: Long, gun: Int, h: Int? = 1, kt: Int? = null, ki: Int? = null, not: String = "", planli: Boolean = false, hd: Int? = null) {
                i += Islem(++id, t, tl * 100, b - gun, 600 + id, h, hd, kt, ki, not, planli)
            }
            e(Tur.GELIR, 42_500, 4, 2, k("Maaş", true), not = "Aralık maaşı")
            e(Tur.GIDER, 1_845, 0, 1, k("Market", false), not = "Haftalık alışveriş")
            e(Tur.GIDER, 320, 0, 1, k("Ulaşım", false))
            e(Tur.GIDER, 890, 1, 2, k("Fatura", false), not = "Elektrik")
            e(Tur.GIDER, 14_000, 3, 2, k("Kira", false))
            e(Tur.GIDER, 640, 2, 1, k("Yemek", false))
            e(Tur.GIDER, 1_250, 5, 2, k("Giyim", false))
            e(Tur.GIDER, 450, 6, 2, k("Telefon/İnternet", false))
            e(Tur.TRANSFER, 3_000, 2, 2, hd = 1)
            e(Tur.VERDIM, 2_000, 8, 1, ki = 150, not = "Borç verdim")
            e(Tur.ALDIM, 500, 3, 1, ki = 150, not = "Bir kısmını geri verdi")
            e(Tur.ALDIM, 1_200, 10, null, ki = 152, not = "Bilet parası")
            e(Tur.GIDER, 980, -5, 2, k("Fatura", false), not = "Doğalgaz", planli = true)
            e(Tur.GIDER, 2_400, -12, 2, k("Eğitim", false), not = "Kurs taksiti", planli = true)
            for (ay in 1..5) {
                e(Tur.GELIR, 41_000 + ay * 300L, 30 * ay + 4, 2, k("Maaş", true))
                e(Tur.GIDER, 14_000, 30 * ay + 3, 2, k("Kira", false))
                e(Tur.GIDER, 6_500 + ay * 700L, 30 * ay + 10, 1, k("Market", false))
                e(Tur.GIDER, 2_100 + ay * 250L, 30 * ay + 12, 2, k("Fatura", false))
                e(Tur.GIDER, 3_000 + ay * 900L, 30 * ay + 15, 2, k("Eğlence", false))
            }
            dengele(Veri(
                ayar = Ayarlar(true, Mod.EV, "Elif", tema = tema),
                hesaplar = listOf(Hesap(1, "Cüzdan", HesapTuru.NAKIT, 1_850_00), Hesap(2, "Banka", HesapTuru.BANKA, 27_400_00), Hesap(3, "Kredi kartı", HesapTuru.KART, -4_200_00)),
                kategoriler = kat, kisiler = kisiler, islemler = i, sonId = id,
            ))
        } else {
            val kisiler = listOf(
                Kisi(150, "Hasan Usta", "0533 444 55 66", tur = KisiTuru.MUSTERI), Kisi(151, "Kardeşler Market", tur = KisiTuru.MUSTERI),
                Kisi(152, "Yıldız Toptan", "0212 555 00 11", tur = KisiTuru.TEDARIKCI), Kisi(153, "Zeynep Hanım", tur = KisiTuru.MUSTERI),
                Kisi(154, "Murat Kaya", "0535 222 33 44", "Kasiyer", KisiTuru.CALISAN, 28_000_00), Kisi(155, "Elif Demir", "", "Depo", KisiTuru.CALISAN, 17_500_00),
            )
            val urunler = listOf(
                Urun(160, "Çay (1 kg)", "paket", 180_00, 260_00, 40_000, 10_000), Urun(161, "Şeker (5 kg)", "paket", 210_00, 290_00, 25_000, 8_000),
                Urun(162, "Ayçiçek yağı 5 lt", "adet", 420_00, 540_00, 12_000, 5_000), Urun(163, "Un 10 kg", "adet", 260_00, 340_00, 6_000, 6_000),
            )
            val i = mutableListOf<Islem>()
            fun e(t: Tur, tl: Long, gun: Int, h: Int? = 1, kt: Int? = null, ki: Int? = null, not: String = "", planli: Boolean = false, kalem: List<Kalem> = emptyList(), p: Personel? = null) {
                i += Islem(++id, t, if (kalem.isNotEmpty()) kalem.sumOf { it.tutar } else tl * 100, b - gun, 540 + id, h, null, kt, ki, not, planli, kalem, personel = p)
            }
            // çalışanlar: geçen ayın maaşı yazıldı ve ödendi, bu ay avans verildi
            val gecenAy = Tarih.ayNo(b) - 1
            val gecenAySonu = b - Tarih.aySonu(gecenAy)
            e(Tur.ALDIM, 28_000, gecenAySonu, null, ki = 154, not = "${Tarih.ayAdi(gecenAy)} maaşı", p = Personel.MAAS)
            e(Tur.ALDIM, 17_500, gecenAySonu, null, ki = 155, not = "${Tarih.ayAdi(gecenAy)} maaşı", p = Personel.MAAS)
            e(Tur.VERDIM, 24_000, gecenAySonu - 1, 2, ki = 154, p = Personel.ODEME)
            e(Tur.VERDIM, 17_500, gecenAySonu - 1, 2, ki = 155, p = Personel.ODEME)
            e(Tur.VERDIM, 4_000, gecenAySonu + 12, 1, ki = 154, p = Personel.AVANS)
            e(Tur.VERDIM, 5_000, 2, 1, ki = 154, not = "Kira için", p = Personel.AVANS)
            e(Tur.ALDIM, 1_500, 1, null, ki = 154, not = "Fazla mesai", p = Personel.PRIM)
            e(Tur.VERDIM, 2_000, 0, 1, ki = 155, p = Personel.AVANS)
            e(Tur.GELIR, 0, 0, 1, k("Satış", true), kalem = listOf(Kalem(160, 3000, 260_00), Kalem(162, 2000, 540_00)))
            e(Tur.GELIR, 0, 0, 3, k("Satış", true), kalem = listOf(Kalem(161, 4000, 290_00)))
            e(Tur.VERDIM, 0, 1, null, ki = 150, kalem = listOf(Kalem(163, 3000, 340_00), Kalem(160, 2000, 260_00)))
            e(Tur.VERDIM, 4_750, 2, null, ki = 151, not = "Haftalık veresiye")
            e(Tur.ALDIM, 1_000, 0, 1, ki = 150, not = "Nakit ödedi")
            e(Tur.GELIR, 14_350, 1, 1, k("Satış", true), not = "Günlük kasa")
            e(Tur.GELIR, 11_900, 3, 3, k("Satış", true), not = "Kartlı satışlar")
            e(Tur.ALDIM, 0, 3, null, ki = 152, kalem = listOf(Kalem(160, 20000, 180_00), Kalem(161, 10000, 210_00)))
            // tedarikçiden birimli alışlar (kg fiyatı, gramla alınan peynir…): fiyat geçmişi için iki tarih
            e(Tur.ALDIM, 0, 16, null, ki = 152, kalem = listOf(Kalem(0, 50_000, 28_00, "Un", "kg", "kg"), Kalem(0, 3_000_000, 95_00, "Beyaz peynir", "g", "kg"), Kalem(0, 4_000, 85_00, "Poşet", "paket", "paket")))
            e(Tur.ALDIM, 0, 5, null, ki = 152, kalem = listOf(Kalem(0, 50_000, 30_00, "Un", "kg", "kg"), Kalem(0, 2_500_000, 102_00, "Beyaz peynir", "g", "kg")))
            e(Tur.VERDIM, 2_500, 4, 1, ki = 152, not = "Nakit")
            e(Tur.VERDIM, 3_000, 1, 2, ki = 152, not = "Havale")
            e(Tur.GIDER, 12_000, 4, 2, k("Kira", false))
            e(Tur.GIDER, 1_340, 1, 1, k("Fatura", false), not = "Elektrik")
            e(Tur.GIDER, 650, 0, 1, k("Ulaşım/Yakıt", false))
            e(Tur.GELIR, 8_900, 2, 3, k("Satış", true), not = "Kartlı satışlar")
            e(Tur.VERDIM, 1_350, 6, null, ki = 153)
            e(Tur.GIDER, 3_800, -3, 2, k("Vergi/SGK", false), not = "SGK primi", planli = true)
            e(Tur.ALDIM, 4_750, -6, 1, ki = 151, not = "Söz verdiği tahsilat", planli = true)
            for (ay in 1..5) {
                e(Tur.GELIR, 58_000 + ay * 2_500L, 30 * ay + 3, 1, k("Satış", true))
                e(Tur.GIDER, 12_000, 30 * ay + 4, 2, k("Kira", false))
                e(Tur.GIDER, 31_000 + ay * 1_500L, 30 * ay + 8, 2, k("Mal alımı", false))
                e(Tur.GIDER, 3_200, 30 * ay + 12, 1, k("Fatura", false))
            }
            dengele(Veri(
                ayar = Ayarlar(true, Mod.IS, "Çelik Bakkal", tema = tema),
                hesaplar = listOf(Hesap(1, "Kasa", HesapTuru.NAKIT, 8_640_00), Hesap(2, "Banka", HesapTuru.BANKA, 64_300_00), Hesap(3, "POS / Kart", HesapTuru.BANKA, 12_150_00)),
                kategoriler = kat, kisiler = kisiler, urunler = urunler, islemler = i, sonId = id,
            ))
        }
    }

    /** Hesapların "baslangic" alanına istenen SON bakiye yazılır; burada işlemlerin etkisi düşülerek gerçek açılış bakiyesine çevrilir */
    private fun dengele(v: Veri): Veri {
        val etki = mutableMapOf<Int, Long>()
        for (i in v.islemler.filter { !it.planli }) {
            val h = i.hesapId; val hd = i.hedefHesapId
            when (i.tur) {
                Tur.GELIR, Tur.ALDIM -> if (h != null) etki[h] = (etki[h] ?: 0) + i.tutar
                Tur.GIDER, Tur.VERDIM -> if (h != null) etki[h] = (etki[h] ?: 0) - i.tutar
                Tur.TRANSFER -> { if (h != null) etki[h] = (etki[h] ?: 0) - i.tutar; if (hd != null) etki[hd] = (etki[hd] ?: 0) + i.tutar }
            }
        }
        return v.copy(hesaplar = v.hesaplar.map { it.copy(baslangic = it.baslangic - (etki[it.id] ?: 0)) })
    }
}
