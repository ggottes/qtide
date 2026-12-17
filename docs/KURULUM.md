# Qtide Kurulum Kılavuzu

Bu kılavuz temiz kurulumu baştan sona anlatır: Qtide uygulaması, hesaplar, Mochy linkleri,
BitChord addonları ve eski modüllerin temizliği.

## 1. Qtide uygulamasını kurma

1. `app-release.apk` dosyasını telefona kopyalayın (USB ile `Download` klasörüne, Google
   Drive, kendinize e-posta/WhatsApp vb.).
2. Dosyalar uygulamasında APK'ya dokunun. İlk kez kuruyorsanız **Ayarlar → Bilinmeyen
   kaynaklara izin ver** (veya "Bu kaynaktan izin ver") seçeneğini açın.
3. **Kur** → **Aç**.

Telefon bağlıysa (opsiyonel): `adb install -r app\build\outputs\apk\release\app-release.apk`

## 2. Onboarding

1. **Qtide'a hoş geldiniz** → **Başla**.
2. **Bildirim izni** (Android 13+): **Bildirim izni ver**. Sunucu çalışırken bildirimde
   "Qtide çalışıyor" görünür; bu, ön plan servisinin kesilmemesi için önemlidir. İzin
   vermeseniz de çalışır ama bildirimi görmezsiniz.
3. **Pil optimizasyonu**: **Pil ayarlarını aç** → Qtide'yi "Kısıtlanmamış" / "Pil
   optimizasyonundan muaf" yapın. Uzun arka plan oynatması için önerilir.
4. **Kullanım özeti** → **Sunucuyu başlat ve devam et**.
5. Ana ekranda **Running · 127.0.0.1:8765** yazmalı. Bildirimde "Qtide çalışıyor · Mochy ve
   BitChord'a hizmet veriyor" görünür.
6. Sunucu kapalıysa ana ekrandaki düğmeyle başlatın. Ayarlar → **Uygulama açılınca
   başlat** (varsayılan açık) ve deneysel **Cihaz açılışında başlat** seçenekleri vardır.

## 3. Hesap girişleri

Her servis kartındaki **Hesap** düğmesine dokunun. Giriş ekranları `FLAG_SECURE` ile ekran
görüntüsüne ve kayıt almaya kapalıdır.

### 3.1 Deezer

1. Servis kartı → **Hesap** → **Giriş yap**.
2. E-posta ve şifrenizi girin → **Giriş yap**. Şifre hiçbir yerde saklanmaz; yalnızca oturum
   anahtarı (ARL) cihazda şifreli saklanır.
3. "Bağlı · <hesap> · <plan> · <ülke>" satırı görünmeli.
4. İki–üç deneme başarısız olursa (ör. 2FA/captcha) uygulama **Gelişmiş: ARL ile giriş**
   bölümünü önerir: bilgisayarda `deezer.com` → F12 → Application → Cookies → `arl`
   değerini kopyalayıp yapıştırın → **ARL ile kaydet**.
5. Planınız HiFi değilse sunucu MP3 kalitesine düşer. 30 saniyelik önizlemeler hiçbir zaman
   kullanılmaz.

### 3.2 Qobuz

1. Servis kartı → **Hesap** → **Giriş yap**.
2. **Qobuz ile giriş yap** gömülü görünümü kullanın; giriş Qobuz'un kendi sayfasında yapılır.
   Yalnızca `qobuz.com` HTTPS sayfalarına izin verilir; callback adresi yakalandığında token
   otomatik alınır.
3. "En az 1024 piksel genişlik" uyarısı alırsanız ya da gömülü görünüm açılmazsa:
   **Tarayıcıda aç** → `https://ggottes.github.io/qtide/qobuz.html` → Qobuz'a giriş yapın →
   sayfanın gösterdiği token'ı kopyalayıp Qtide'da **Qobuz user token** alanına yapıştırın →
   **Kaydet**.
4. Gelişmiş bölümde isteğe bağlı kendi `app id:secret` çiftinizi girebilirsiniz; boş
   bırakılırsa sabit uygulama çifti kullanılır.

### 3.3 Tidal

1. Servis kartı → **Hesap** → **Giriş yap**.
2. **Tidal kodu al** → ekranda büyük bir kod görünür → **Tidal'ı aç** (veya tarayıcıda
   `link.tidal.com` adresine gidin) → kodu onaylayın.
3. Qtide onayı aralıklarla kontrol eder; onaydan sonra giriş kendiliğinden tamamlanır.
4. Kod süresi dolarsa **Yeni kod al**. İsterseniz gelişmiş bölümden refresh token
   yapıştırabilirsiniz.

## 4. Mochy kurulumu (Mochy değiştirilmez)

1. Mochy → **Settings → Security & privacy → Allow HTTP** → açın.
2. Eski **Qtide Deezer / Qtide Qobuz / Qtide Tidal** zip (kod) modülleri kuruluysa:
   Mochy → **Settings → Modules** → ilgili modül → kaldırın. Yeni mimaride bu zip'ler
   kullanılmaz.
3. Qtide ana ekranında ilgili servis kartındaki **Mochy linki**ni kopyalayın
   (`http://127.0.0.1:8765/<K>/deezer`, `.../qobuz`, `.../tidal`).
4. Mochy → **Settings → Modules → Add a module** → linki yapıştırın. Mochy `manifest.json`
   dosyasını kendisi çeker; modül **Qtide Deezer**, **Qtide Qobuz** veya **Qtide Tidal**
   adıyla eklenir.
5. Modülü açın, kalite çipini seçin (ör. `Lossless`, `Hi-Res`, `High`, `Data saver`),
   parça arayın → oynatın. İlk FLAC birkaç saniyede hazırlanır; ileri/geri sarma çalışır.
6. Qobuz ve Tidal için 3–5. adımları tekrarlayın.

## 5. BitChord kurulumu

1. BitChord → **Settings → Sources → Add an addon**.
2. Qtide'da ilgili karttaki **BitChord linki**ni (`http://127.0.0.1:8765/<K>/bc/deezer`,
   `.../bc/qobuz`, `.../bc/tidal`) ya da **Paylaşım kodu**nu yapıştırın.
3. BitChord kaynağı sağlık kontrolünden geçirir; `Qtide Deezer` satırı görünür.
4. Kaynağın kalite seçeneğini belirleyin: `Lossless (FLAC where available)` (önerilen),
   `High (MP3 320)`, `Data saver (MP3 128)`.
5. Arama → oynat. İndirmek için parça menüsü → **Download** (kalite seçimi) → dosya
   BitChord'un indirme klasörüne gelir.
6. Qobuz ve Tidal için aynı adımları tekrarlayın (`.../bc/qobuz`, `.../bc/tidal`).

### BitChord doğrulaması (deneysel)

Ayarlar → Gelişmiş → **BitChord doğrulaması (deneysel)** varsayılan olarak kapalıdır. Açılırsa
`/bc/...` arama/stream istekleri BitChord'un gönderdiği imza başlıklarını (Ed25519 JWT +
P-256 proof) doğrular; Mochy linkleri etkilenmez. Gerçek BitChord sürümünüz bu başlıkları
loopback isteklerinde göndermiyorsa bayrağı kapalı tutun. Tanılama ekranındaki **BitChord
auth testi** satırı manifestteki `bitchordAuth` alanını ve başlıksız isteğin 401/200 dönüşünü
kontrol eder.

## 6. Eski modüllerin temizliği ve geri dönüş

- Eski zip modülleri (`Qtide Deezer/Qobuz/Tidal` kod modülleri) Mochy'den kaldırılır; yalnızca
  linkten eklenen web modülleri kalır.
- Arşivde saklamak isterseniz dosyaları silmeniz gerekmez; Mochy'ye kurulu olmadıkça
  etkisizdir. Yeni mimari kullanılamazsa eski zip yeniden kurulabilir (ancak eski modül
  10 MB / HTTPS sınırlarıyla çalışır ve 25 MB FLAC oynatamaz).

## 7. Kurulum sonrası kontrol listesi

- [ ] Qtide açık, ana ekranda **Running · 127.0.0.1:8765**
- [ ] Bildirimde "Qtide çalışıyor" görünüyor
- [ ] Deezer / Qobuz / Tidal hesapları "Bağlı"
- [ ] Mochy'de **Allow HTTP** açık ve eski zip modüller kaldırıldı
- [ ] Mochy'de 3 modül (`Qtide Deezer`, `Qtide Qobuz`, `Qtide Tidal`) eklendi
- [ ] BitChord'da 3 addon eklendi
- [ ] Her serviste arama + oynatma + ileri/geri sarma çalışıyor
- [ ] BitChord'da indirme çalışıyor
- [ ] Tanılama → **Raporu kopyala** ile gerektiğinde destek için rapor alınabiliyor
