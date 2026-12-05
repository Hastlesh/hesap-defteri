# -*- coding: utf-8 -*-
"""Hesap Defteri simgesi: zümrüt-lacivert geçişli zemin + beyaz spiralli defter (gelir/gider çizgileri) + altın ₺ madeni para rozeti.
Çıktı: tasarim/ikon-1024.png, iOS AppIcon, Android mipmap'leri, Play 512 simgesi, uygulama içi logo."""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

KOK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S = 4096  # 4 kat büyük çiz, sonra küçült


def renk_gecis(boy, renkler):
    kucuk = 256
    im = Image.new("RGB", (kucuk, kucuk))
    p = im.load()
    n = len(renkler) - 1
    for y in range(kucuk):
        for x in range(kucuk):
            t = (x + y) / (2 * (kucuk - 1))
            i = min(int(t * n), n - 1)
            f = t * n - i
            a, b = renkler[i], renkler[i + 1]
            p[x, y] = tuple(int(a[k] + (b[k] - a[k]) * f) for k in range(3))
    return im.resize((boy, boy), Image.BICUBIC)


def golge(im, kutu, yaricap, u, renk=(0, 40, 40, 110), kay=(16, 26), bulanik=24):
    g = Image.new("RGBA", im.size, (0, 0, 0, 0))
    x0, y0, x1, y1 = kutu
    ImageDraw.Draw(g).rounded_rectangle((x0 + kay[0] * u, y0 + kay[1] * u, x1 + kay[0] * u, y1 + kay[1] * u), yaricap, fill=renk)
    im.alpha_composite(g.filter(ImageFilter.GaussianBlur(bulanik * u)))


def ciz():
    im = renk_gecis(S, [(22, 196, 132), (11, 122, 106), (19, 78, 111)]).convert("RGBA")
    u = S / 1024

    # Defter (beyaz kâğıt, sol kenarda koyu cilt şeridi)
    x0, y0, x1, y1 = 215 * u, 165 * u, 735 * u, 835 * u
    golge(im, (x0, y0, x1, y1), 52 * u, u)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((x0, y0, x1, y1), 52 * u, fill=(255, 255, 255, 255))
    d.rounded_rectangle((x0, y0, x0 + 110 * u, y1), 52 * u, fill=(226, 244, 237, 255))
    d.rectangle((x0 + 60 * u, y0, x0 + 110 * u, y1), fill=(226, 244, 237, 255))

    # Spiral halkalar
    for i in range(6):
        cy = y0 + 95 * u + i * 100 * u
        d.rounded_rectangle((x0 - 40 * u, cy - 16 * u, x0 + 70 * u, cy + 16 * u), 16 * u, fill=(42, 72, 88, 255))
        d.ellipse((x0 + 50 * u, cy - 14 * u, x0 + 78 * u, cy + 14 * u), fill=(180, 200, 205, 255))

    # Başlık çizgisi
    d.rounded_rectangle((x0 + 160 * u, y0 + 80 * u, x0 + 420 * u, y0 + 118 * u), 19 * u, fill=(11, 122, 106, 255))
    # Satırlar: solda gri yazı çizgisi, sağda yeşil (gelir) / kırmızı (gider) tutar çubuğu
    satirlar = [(1, 150), (0, 110), (1, 190), (0, 90), (1, 130)]
    for i, (gelir, uz) in enumerate(satirlar):
        cy = y0 + 215 * u + i * 92 * u
        d.rounded_rectangle((x0 + 160 * u, cy - 13 * u, x0 + 330 * u, cy + 13 * u), 13 * u, fill=(214, 222, 226, 255))
        renk = (18, 161, 80, 255) if gelir else (229, 72, 77, 255)
        d.rounded_rectangle((x1 - 50 * u - uz * u, cy - 15 * u, x1 - 50 * u, cy + 15 * u), 15 * u, fill=renk)

    # Altın ₺ madeni para rozeti (sağ alt)
    cx, cy, R = 715 * u, 735 * u, 175 * u
    g = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(g).ellipse((cx - R + 10 * u, cy - R + 22 * u, cx + R + 10 * u, cy + R + 22 * u), fill=(0, 30, 30, 120))
    im.alpha_composite(g.filter(ImageFilter.GaussianBlur(20 * u)))
    d = ImageDraw.Draw(im)
    d.ellipse((cx - R, cy - R, cx + R, cy + R), fill=(255, 255, 255, 255))
    R2 = 148 * u
    para = renk_gecis(int(2 * R2), [(255, 214, 92), (247, 170, 34), (214, 128, 10)]).convert("RGBA")
    maske = Image.new("L", para.size, 0)
    ImageDraw.Draw(maske).ellipse((0, 0, para.size[0] - 1, para.size[1] - 1), fill=255)
    im.paste(para, (int(cx - R2), int(cy - R2)), maske)
    d = ImageDraw.Draw(im)
    R3 = 122 * u
    d.ellipse((cx - R3, cy - R3, cx + R3, cy + R3), outline=(255, 236, 170, 255), width=int(9 * u))
    yazi = None
    for f in ("seguibl.ttf", "segoeuib.ttf", "arialbd.ttf"):
        yol = os.path.join(os.environ.get("WINDIR", r"C:\Windows"), "Fonts", f)
        if os.path.exists(yol):
            yazi = ImageFont.truetype(yol, int(190 * u)); break
    kutu = d.textbbox((0, 0), "₺", font=yazi)
    w, h = kutu[2] - kutu[0], kutu[3] - kutu[1]
    d.text((cx - w / 2 - kutu[0], cy - h / 2 - kutu[1]), "₺", font=yazi, fill=(255, 255, 255, 255), stroke_width=int(3 * u), stroke_fill=(190, 110, 0, 255))
    return im


def yaz(im, boy, yol):
    os.makedirs(os.path.dirname(yol), exist_ok=True)
    im.resize((boy, boy), Image.LANCZOS).convert("RGB").save(yol, optimize=True)
    print(yol)


if __name__ == "__main__":
    im = ciz()
    yaz(im, 1024, os.path.join(KOK, "tasarim", "ikon-1024.png"))
    yaz(im, 1024, os.path.join(KOK, "iosApp", "Sources", "Assets.xcassets", "AppIcon.appiconset", "ikon-1024.png"))
    yaz(im, 512, os.path.join(KOK, "magaza", "play", "simge_512.png"))
    yaz(im, 256, os.path.join(KOK, "composeApp", "src", "commonMain", "composeResources", "drawable", "logo.png"))
    res = os.path.join(KOK, "composeApp", "src", "androidMain", "res")
    for ad, boy in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        yaz(im, boy, os.path.join(res, "mipmap-" + ad, "ic_launcher.png"))
