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

Sihirbaz 6 adımdır; üstte adım sayacı ve ilerleme çizgisi, altta **Geri** / ileri düğmesi
bulunur. Adımlar **Şimdilik atla** ile geçilebilir; hesap girişi yapmadan da bitirilebilir.

1. **Hoş geldin** → gizlilik notunu okuyabilir (uygulama içi özet) → **Başla**.
2. **Uygulamalar**: yüklü **Mochy** ve **BitChord** gerçek ikonlarıyla "Yüklü" bölümünde
   önceden seçilidir; istersen yalnız birini seç ya da seçimi kaldır. Kurulu olmayanlar
   "Yüklü değil" altında görünür. Uygulamayı sonradan kurduysan **Yeniden tara** (ekrana
   dönünce de otomatik taranır). → **İleri** (veya **Şimdilik atla**).
3. **Servisler**: Deezer, Qobuz, Tidal'dan kullanacaklarını çoklu seç; daha önce bağlanmış
   hesaplar "Bağlı" işaretiyle seçili gelir. → **İleri**.
4. **Giriş**: seçtiğin servisler sırayla açılır; her giriş ekranında "Giriş 1/2 · Deezer"
   satırı ve **Şimdilik atla** bulunur. Giriş başarılıysa hesabın kaydedildiği doğrulanır
   ve sıradaki servise geçilir; hepsi bitince izin adımına geçer.
5. **İzinler**: **Bildirim izni ver** (Android 13+, sunucu çalışırken bildirimde "Qtide
   çalışıyor" görünür) ve **Pil ayarlarını aç** → Qtide'yi "Kısıtlanmamış" / "Pil
   optimizasyonundan muaf" yap (uzun arka plan oynatması için önerilir). Durumlar canlı
   gösterilir; ikisi de isteğe bağlıdır. → **Devam**.
6. **Özet**: seçimlerin özeti görünür. **Sunucuyu başlat ve bitir** sunucuyu başlatır ve en
   fazla 3 saniye **Running** olmasını bekler. Port 8765 doluysa, hata olursa ya da zaman
   aşımında **Tekrar dene** veya **Yine de bitir** seçenekleri sunulur.
7. Ana ekranda **Running · 127.0.0.1:8765** yazmalı. Bildirimde "Qtide çalışıyor · Mochy ve
   BitChord'a hizmet veriyor" görünür.
8. Sunucu kapalıysa ana ekrandaki **Sunucuyu başlat** düğmesiyle başlatın; çalışırken
   **Durdur** ve menüden **Yeniden başlat / Tanılama / Sunucu ayarları** açılır. Ayarlar →
   **Uygulama açılınca başlat** (varsayılan açık) ve deneysel **Cihaz açılışında başlat**
   seçenekleri vardır.

Onboarding'i sonradan tekrar açmak için: **Ayarlar → Gelişmiş → Onboarding'i yeniden
göster**. Mevcut seçimler önceden dolu gelir; **Kaydet ve bitir** çalışan sunucuyu yeniden
başlatmaz ve hesaplar hiçbir zaman silinmez.

## 3. Hesap girişleri

**Ana Sayfa**'daki servis satırından (giriş yoksa **Giriş yap**) ya da ilgili servis
detayından giriş ekranına gidin. Giriş ekranları `FLAG_SECURE` ile ekran görüntüsüne ve
kayıt almaya kapalıdır.

### 3.1 Deezer

1. Ana Sayfa'daki servis satırı → **Giriş yap**.
2. E-posta ve şifrenizi girin → **Giriş yap**. Şifre hiçbir yerde saklanmaz; yalnızca oturum
   anahtarı (ARL) cihazda şifreli saklanır.
3. "Bağlı · <hesap> · <plan> · <ülke>" satırı görünmeli.
4. İki–üç deneme başarısız olursa (ör. 2FA/captcha) uygulama **Gelişmiş: ARL ile giriş**
   bölümünü önerir: bilgisayarda `deezer.com` → F12 → Application → Cookies → `arl`
   değerini kopyalayıp yapıştırın → **ARL ile kaydet**.
5. Planınız HiFi değilse sunucu MP3 kalitesine düşer. 30 saniyelik önizlemeler hiçbir zaman
   kullanılmaz.

### 3.2 Qobuz

1. Ana Sayfa'daki servis satırı → **Giriş yap**.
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

1. Ana Sayfa'daki servis satırı → **Giriş yap**.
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
3. Qtide'da **Bağlantılar** sekmesini açın; hedef **Mochy** seçiliyken ilgili servisin
   **Mochy linkini** kopyalayın (`http://127.0.0.1:8765/<K>/deezer`, `.../qobuz`,
   `.../tidal`).
4. Mochy → **Settings → Modules → Add a module** → linki yapıştırın. Mochy `manifest.json`
   dosyasını kendisi çeker; modül **Qtide Deezer**, **Qtide Qobuz** veya **Qtide Tidal**
   adıyla eklenir.
5. Modülü açın, kalite çipini seçin (ör. `Lossless`, `Hi-Res`, `High`, `Data saver`),
   parça arayın → oynatın. İlk FLAC birkaç saniyede hazırlanır; ileri/geri sarma çalışır.
6. Qobuz ve Tidal için 3–5. adımları tekrarlayın.

## 5. BitChord kurulumu

1. Qtide'da **Bağlantılar** sekmesinde hedef **BitChord**'ı seçin; ilgili servisin
   **BitChord linkini** (`http://127.0.0.1:8765/<K>/bc/deezer`, `.../bc/qobuz`,
   `.../bc/tidal`) ya da **Paylaşım kodu**nu kopyalayın.
2. BitChord → **Settings → Sources → Add an addon** → kopyaladığınız linki/kodu yapıştırın.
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
