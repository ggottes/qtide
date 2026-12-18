# Qtide

Qtide, Deezer / Qobuz / Tidal hesaplarınızı **telefonunuzun kendi içindeki local sunucu**
(`127.0.0.1:8765`) üzerinden **Mochy** ve **BitChord**'a sunan bağımsız bir Android
uygulamasıdır. Mochy'ye hiçbir kod değişikliği yapılmaz; tüm hesaplar ve girişler Qtide'ın
içindedir. Sunucu yalnızca cihazın loopback arayüzünde dinler, internete açık değildir.

> Web siteleri / uygulamalar sesi kendi altyapısından akıtır. Qtide bir içerik kaynağı
> değildir; yalnızca kendi hesaplarınızla oturum açtığınız servislerin akışını, sizin
> cihazınızda çalışan Mochy/BitChord'a köprüler. Hesaplarınızın ve servislerin kullanım
> koşullarına uymak kullanıcının sorumluluğundadır.

## Gereksinimler

- Android 8.0 (API 26) veya üzeri telefon
- Mochy kullanacaksanız: **Settings → Security & privacy → Allow HTTP** açık olmalı
- BitChord kullanacaksanız: BitChord Android uygulaması (Settings → Sources → Add an addon)
- Etkin bir Deezer, Qobuz veya Tidal hesabı (her servis isteğe bağlı)

## Kurulum

1. `app-release.apk` dosyasını telefona kopyalayın (USB, sürücü, e-posta vb.).
2. Dosyalar → APK'ya dokunun → "Bilinmeyen kaynaklara izin ver" → Kur.
3. Uygulamayı açın ve 6 adımlı onboarding sihirbazını izleyin: Hoş geldin → hedef
   uygulamalar (yüklü **Mochy** / **BitChord** önceden seçili) → servisler (Deezer, Qobuz,
   Tidal) → giriş kuyruğu → izinler (bildirim + pil) → özet ve **Sunucuyu başlat ve bitir**.
   Adımları **Şimdilik atla** ile geçebilirsiniz; onboarding'i sonra **Ayarlar → Onboarding'i
   yeniden göster** ile tekrar açabilirsiniz (hesaplar silinmez).
4. Ana ekranda **Running · 127.0.0.1:8765** yazısını görün.
5. Hesaplarınıza **Ana Sayfa**'daki servis satırlarından ya da Ayarlar → servislerden giriş yapın.
6. Mochy'de eski Qtide zip modülleri varsa kaldırın; **Settings → Modules → Add a module**
   ile **Bağlantılar** sekmesinden kopyaladığınız **Mochy linkini** ekleyin.
7. BitChord'da **Settings → Sources → Add an addon** ile **Bağlantılar** sekmesinden
   kopyaladığınız **BitChord linkini** (veya paylaşım kodunu) ekleyin.

Ayrıntılı adımlar: [docs/KURULUM.md](docs/KURULUM.md)

## Link şeması

Ana ekranda her servis için üç şey kopyalanabilir:

| Tür | Biçim | Kullanım |
| --- | --- | --- |
| Mochy linki | `http://127.0.0.1:8765/<K>/<servis>` | Mochy → Add a module (`deezer`, `qobuz`, `tidal`) |
| BitChord linki | `http://127.0.0.1:8765/<K>/bc/<servis>` | BitChord → Add an addon |
| Paylaşım kodu | `bitchord-addon://...` / base64url blob | BitChord'da link yerine yapıştırılabilir |

- `<K>` uygulamanın ilk açılışta ürettiği kalıcı `pathKey`'dir (32 karakter). Bilinmeyen
  `<K>` ile gelen istekler 404 döner; böylece diğer uygulamalar arama/akış uçlarını tahmin edemez.
- Modüllerin adı **Qtide Deezer**, **Qtide Qobuz**, **Qtide Tidal**'dir.
- `/health` uç noktası `<K>` gerektirmez; yalnız sunucunun çalıştığını bildirir.

## Neler yapılabilir?

- **Arama + oynatma**: Mochy ve BitChord'da parça arayın, kalite çipini/seçeneğini seçin,
  oynatın; ileri/geri sarma (HTTP Range) desteklenir.
- **İndirme (BitChord)**: parça menüsü → Download; dosya BitChord'un indirme klasörüne gelir.
  Deezer indirmeleri 8 MB'lık parçalarla indirilir, gerekirse akış sırasında şifresi çözülür.
- **Kalite**: istek, uygulama tarafından belirlenir; sunucu desteklediği en yüksek basamağa
  indirir (ör. Deezer HiFi değilse MP3; Tidal'da FLAC öncelikli, yoksa AAC).
- **Tanılama**: her servis için arama/akış/Range testleri, son hatalar, loglar (maskeli).
- **Arayüz**: alt sekme çubuğuyla **Ana Sayfa** (sunucu hero kartı + servis satırları),
  **Bağlantılar** (Mochy | BitChord hedef seçici, linkler, paylaşım kodu, kopyalama
  kılavuzu) ve **Ayarlar**; Material 3 Expressive tasarım, Sistem/Açık/Koyu tema ve Android
  12+ dinamik renk.
- **Ayarlar**: tema ve dinamik renk, otomatik başlatma, deneysel cihaz açılışı başlatma,
  önbellek sınırı ve "Önbelleği temizle", log dosyası, deneysel BitChord doğrulaması,
  onboarding'i yeniden gösterme.

## Mimari özet

```
Mochy ──┐                                              ┌─► Deezer API / CDN
        ├─► http://127.0.0.1:8765/<K>/...  ─► :core ──┼─► Qobuz API
BitChord┘      (sadece bu telefonda)         server    ├─► Tidal API / CDN
                                             sources   └─► BitChord JWKS
```

- `:core` (saf Kotlin/JVM): protokol (`protocol/`), loopback HTTP sunucusu ve yönlendirme
  (`server/`), servis istemcileri (`sources/deezer`, `sources/qobuz`, `sources/tidal`),
  BitChord doğrulayıcı (`auth/`), ortak yardımcılar (`util/`, `net/`).
- `:app` (Android): Compose arayüz (`ui/`), ön plan servisi ve bildirim (`service/`),
  şifreli sır deposu (`data/`), Qobuz WebView girişi (`web/`), bağlantı üretimi (`util/`).
- `/stream/<id>` isteği backend'den bir çözüm döner: `Cached` (diskteki dosya),
  `Proxy` (upstream adresine akıtma) veya `Dash` (Tidal MPD). Büyük dosyalar önce
  `AudioCache`'e `.part` dosyası olarak yazılır, sonra atomik olarak yeniden adlandırılır.
- Ön plan servisi (`LocalServerService`) sunucuyu ayakta tutar; istek sürdükçe kısmi
  wake lock yenilenir. Uygulama kapatılıp açıldığında sunucu otomatik kurtarılır.

## Güvenlik ve gizlilik

- Sırlar (ARL, Qobuz user token, Tidal refresh token) yalnızca cihazda, Android
  Keystore anahtarıyla AES-GCM şifreli olarak saklanır; yedekleme ve cihaz aktarımı dışıdır.
- Sunucu yalnız `127.0.0.1` üzerinde dinler; ağ güvenlik yapılandırması yalnızca
  `127.0.0.1` ve `localhost` için cleartext'e izin verir, diğer tüm trafik HTTPS'tir.
- Loglar ve Tanılama çıktıları parola/token/ARL/`pathKey` değerlerini maskeler.
- Giriş ekranları `FLAG_SECURE` ile ekran görüntüsünü engeller; Deezer şifresi hiçbir yerde
  saklanmaz ve loglanmaz.
- Uygulama kimliği için kodda bulunan Deezer/Qobuz/Tidal istemci sabitleri **uygulama
  kimlik bilgileridir**, kullanıcı sırrı değildir; kullanıcıya ait hiçbir bilgi kodda,
  dokümanda veya logda yer almaz.

Ayrıntılar: [docs/GIZLILIK.md](docs/GIZLILIK.md)

## Sorun giderme

Sık karşılaşılan durumlar (port 8765 dolu, "Outdated addon", sunucu kapalı, Allow HTTP,
eski zip modül, Qobuz "1024 piksel" uyarısı, Tidal kod süresi vb.):
[docs/SORUN-GIDERME.md](docs/SORUN-GIDERME.md)

## Geliştirme

Proje kökü: `qtide-app`.

```powershell
# JVM testleri (sunucu, protokoller, servis istemcileri)
.\gradlew.bat :core:test

# Android birim testleri
.\gradlew.bat :app:testDebugUnitTest

# Debug APK → app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:assembleDebug

# Release APK → app\build\outputs\apk\release\app-release.apk (keystore.properties gerekir)
.\gradlew.bat :app:assembleRelease

# Lint
.\gradlew.bat :app:lintDebug
```

- Release imzası repoya girmez: `keystore.properties` (gitignored) `storeFile`,
  `storePassword`, `keyAlias`, `keyPassword` alanlarını taşır; dosya yoksa release APK
  imzasız üretilir.
- Sürüm: `app/build.gradle.kts` `versionName`/`versionCode` ile
  `core/.../util/Version.kt` `QtideVersion.MANIFEST` ve `HttpClient.USER_AGENT` birlikte artırılır.
- Değişiklik geçmişi: [CHANGELOG.md](CHANGELOG.md)
- Eski `qtide` deposundaki `docs/` klasörü eski kod modülüne aittir; yeni uygulama bu
  depodadır (`qtide-app`).
