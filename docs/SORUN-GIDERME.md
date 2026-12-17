# Qtide Sorun Giderme

## Sunucu ve bağlantı

### "8765 portu başka bir uygulama tarafından kullanılıyor" (PortBusy)
- Başka bir uygulama 8765 portunu tutuyor. O uygulamayı kapatın (veya telefonu yeniden
  başlatın) ve Qtide'da sunucuyu yeniden başlatın.
- Port değiştirilemez; Mochy/BitChord linkleri bu porta göredir.

### Sunucu kapalı / "Sunucu durduruldu"
- Ana ekranda **Başlat**'a dokunun. Bildirimde "Qtide çalışıyor" görünmeli.
- Ayarlar → **Uygulama açılınca başlat** açık olsun. Telefonu yeniden başlattıktan sonra
  sunucu kendiliğinden başlamazsa (deneysel özellik), Qtide'yi bir kez açmanız yeterlidir.
- Pil optimizasyonu Qtide'yi kısıtlıyorsa: Onboarding'deki **Pil ayarlarını aç** adımını
  yineleyin veya Sistem Ayarları → Pil → Qtide → Kısıtlanmamış.
- Uzun arka plan oynatmasında bağlantı koparsa: Qtide'yi açıp sunucunun **Running**
  olduğunu kontrol edin; parçayı yeniden başlatın.

### Mochy modülü açılmıyor / "bağlanamadı"
1. Qtide açık ve sunucu **Running** mi?
2. Mochy → **Settings → Security & privacy → Allow HTTP** açık mı? (Kapalıysa Mochy
   `http://127.0.0.1:8765/...` adresine bağlanamaz.)
3. Link doğru mu? `http://127.0.0.1:8765/<K>/deezer` biçiminde, sonunda `/deezer`, `/qobuz`
   veya `/tidal` olmalı. Eski zip modülünün linki değil, Qtide'daki **Mochy linki**
   kopyalanmalı.
4. Eski **Qtide Deezer/Qobuz/Tidal** zip modülleri hâlâ kuruluysa kaldırın; aynı adla iki
   modül karışabilir.
5. Tanılama → ilgili servis testleri (arama/akış/Range) ve **Son hatalar** listesine bakın.

### Bilinmeyen `pathKey` / 404
- Link kopyalanırken `<K>` değişmiş ya da uygulama verileri temizlenmiş olabilir
  (yeniden yükleme sonrası `pathKey` yeniden üretilir). Qtide'dan linki yeniden kopyalayıp
  Mochy/BitChord'da modülü güncelleyin.

## Hesaplar

### Deezer girişi başarısız
- E-posta/şifreyi kontrol edin. 2FA veya captcha varsa uygulama birkaç denemeden sonra
  **Gelişmiş: ARL ile giriş** bölümünü önerir: bilgisayarda `deezer.com` → F12 →
  Application → Cookies → `arl` değerini kopyalayıp yapıştırın.
- "Yeniden giriş gerekli" yazıyorsa: Hesap → **Giriş yap** (veya yeni ARL).
- Plan HiFi değilse FLAC yerine MP3 döner; bu bir hata değildir.
- 30 saniyelik önizleme hiçbir zaman kullanılmaz; önizleme yanıtı gelirse hata olarak
  raporlanır.

### Qobuz: "en az 1024 piksel genişlik" uyarısı / gömülü giriş açılmıyor
- **Tarayıcı yöntemi**ni kullanın: **Tarayıcıda aç** → `https://ggottes.github.io/qtide/qobuz.html`
  → Qobuz'a giriş yapın → sayfanın gösterdiği token'ı kopyalayıp Qtide'da **Qobuz user
  token** alanına yapıştırın → **Kaydet**.
- "Qobuz bu token'ı kabul etmedi" derse token'ı yeniden kopyalayın (eksik/satır sonu olmasın).

### Tidal kod süresi doldu / onay sayfası açılmadı
- **Yeni kod al**'a dokunun. Kodu `link.tidal.com` adresine girip onaylayın; Qtide onayı
  kendisi kontrol eder. Kod birkaç dakika içinde kullanılmalıdır.
- Onaydan sonra birkaç saniye bekleyin; "Onay bekleniyor…" yazısı kaybolur ve "Bağlı" olur.
- Alternatif: gelişmiş bölümden refresh token yapıştırın.

### Hesap "Bağlı" değil / "Yeniden giriş gerekli"
- **Çıkış yap / hesabı kaldır** → yeniden giriş yapın.
- Tanılama → ilgili servis testleri ve **Son hatalar** listesine bakın (sır içermez).

## BitChord

### "Outdated addon"
- BitChord, addon manifestini (veya doğrulama biçimini) eski bulduğunda bu notu gösterir.
  Qtide'yi güncel sürüme yükseltin, addonu kaldırıp Qtide'daki güncel link/paylaşım koduyla
  yeniden ekleyin.
- Manifest önbelleği 10 dakikaya kadar tutulabilir; addonu yeniden eklemek önbelleği atlatır.
- Ayarlar → **BitChord doğrulaması (deneysel)** yalnızca BitChord sürümünüz imza başlıkları
  gönderiyorsa açılmalıdır. Tanılama → **BitChord auth testi** satırı ne olduğunu gösterir:
  manifest `bitchordAuth` alanı ve başlıksız arama isteğinin 200 (bayrak kapalı) veya 401
  `missing` (bayrak açık) dönmesi beklenir.

### BitChord arama bulmuyor / oynatmıyor
- BitChord linki `.../<K>/bc/deezer` biçiminde mi? (Mochy linki `.../<K>/deezer`'dir; `/bc`
  olmadan BitChord addonu çalışmaz.)
- Sunucu **Running** mi? Eski `.../bc/...` linki `pathKey` değişince çalışmaz; yeniden ekleyin.

### İndirme başarısız
- İnternet bağlantısını kontrol edin; işlem bir kez otomatik yeniden denenir. Disk alanı
  yetersizse boşaltın; Ayarlar → **Önbelleği temizle** yer açar.
- Deezer indirmeleri büyük FLAC'larda da düşük bellekle çalışır; işlem 120 saniyede
  tamamlanamazsa "meşgul" (503) döner ve sonra tekrar denenebilir.

## Oynatma ve performans

### Parça takılıyor / ortada duruyor
- Tidal DASH akışında segment adresleri Tidal CDN'ine aittir ve süreli olabilir; uzun
  parçalarda takılma görülürse parçayı yeniden başlatın.
- Sunucu meşgulse (ör. aynı anda birkaç indirme + oynatma) istek 503 `busy` dönebilir; birkaç
  saniye sonra kendiliğinden düzelir.
- Ekran kilidindeyken oynatma kesiliyorsa pil optimizasyonu muafiyetini ve bildirim iznini
  kontrol edin.

### Önbellek şişti / yer açmak istiyorum
- Ayarlar → **Önbellek**: sınır MB, dosya sayısı ve kullanılan alanı gösterir. Sınır aşılırsa
  en eski kullanılmayan dosyalar silinir.
- **Önbelleği temizle** tüm indirilmiş sesleri siler; sonraki oynatmada parça yeniden indirilir.

### Tidal "Hi-Res" parça CD'ye düşüyor
- Hesabınız Hi-Res desteklemiyorsa veya parça Hi-Res değilse sunucu desteklenen en yüksek
  basamağı (FLAC CD veya AAC) kullanır. Bu bir hata değildir.

## Genel

### İnternet yok
- Arama ve yeni parça çözümü çalışmaz; önbellekteki (daha önce indirilmiş) parçaların
  oynatılması çoğunlukla sürer. Hata 502/504 olarak hızlıca döner.

### Log / destek raporu
- Tanılama → **Raporu kopyala** (veya Ayarlar → **Logları panoya kopyala**) sırları
  maskeler; raporu güvenle paylaşabilirsiniz. Yine de hesap adlarınızı paylaşmak istemezseniz
  satırları gözden geçirin.
