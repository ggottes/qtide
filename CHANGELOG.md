# Değişiklik Günlüğü

Tüm önemli değişiklikler bu dosyada listelenir. Sürüm numarası `app/build.gradle.kts`
(`versionName`) ve `core/.../util/Version.kt` (`QtideVersion.MANIFEST`) ile senkron tutulur.

## 1.2.0 - 18.12.2026

Tidal Hi-Res oynatma düzeltmesi ve Dolby Atmos desteği. Mochy kodu, `/<K>/<svc>` ve
`/<K>/bc/<svc>` protokolü, manifest `quality` seçenekleri, hesap/token saklama, `pathKey`,
ayarlar ve önbellek değişmez; yeni protokol alanları additive'dir. Plan: `14-tidal-atmos.md`.

### Tidal Hi-Res düzeltmesi
- **Hi-Res istemci çifti:** `TidalAuth.HIRES_SECRET` kanonik 44 karakterlik public değerle
  düzeltildi (önceki 45 karakterlik değer token değişimini 400'e düşürüyor, sessizce CD token'ına
  iniyordu → Hi-Res basamağı AAC 256 dönüyordu). Token eşlemesi: `HI_RES*`/`HIGH` → Hi-Res token,
  `LOSSLESS`/`LOW` → CD token; OpenAPI `trackManifests` Hi-Res token kullanır.
- **Katalog modları:** `/v1/tracks/{id}` hem üst düzey nesne hem eski `data` dizisi olarak okunur;
  `audioModes`/`audioMode`/`audioQuality` planlamaya girer (`HIRES_LOSSLESS`+`LOSSLESS`,
  `LOSSLESS`, `STEREO`, `DOLBY_ATMOS`).
- **Codec-farkındal DASH:** `TidalDash` güvenli XML ayrıştırır (DOCTYPE/entity kapalı),
  `ContentProtection` reddeder, namespace-prefix'li etiketleri, AdaptationSet mirasını ve
  representation id desenini (`FLAC…,rate,depth`) okur; en iyi audio representation'dan
  `codec`/`sampleRate`/`bitDepth`/`channels` seçer. Etiket ve `codec` artık gerçek codec'i söyler
  (`flac`, `eac3-joc`, `aac`, `alac`); eski Hi-Res DASH'leri (codec attribute'u yok) Hi-Res grant
  ile FLAC sayılır. `<BaseURL>`/`initialization`/`media` göreli değerleri absolute URL'e çevrilir;
  DASH `/audio/<token>.mpd` üzerinden sunulur, `data:` URL asla cevaba yazılmaz.
- **OpenAPI Hi-Res yedeği:** Standart basamak Hi-Res isteğinde hiç FLAC veremezse
  `trackManifests` `FLAC_HIRES`/`FLAC` (data-URI DASH) denenir; `DOWNLOAD` → `PLAYBACK`,
  `PREREQUISITE_MISSING`/403/404/405 yeniden deneme, `PREVIEW` reddi, 401 asset-not-ready
  (`subStatus 4005` / "not ready") tekrarı ve tek seferlik oturum yenileme uygulanır.

### Dolby Atmos (Tidal)
- `/stream?atmos=auto|on|1|true` (BitChord `auto`, Mochy mix çipi) + parça `DOLBY_ATMOS`
  katalogluysa OpenAPI `trackManifests` `formats=EAC3_JOC` ile E-AC-3 JOC DASH alınır; data-URI
  sıkı base64/boyut/UTF-8 kurallarıyla çözülür. Cevap: `format: "dash"`, `codec: "eac3-joc"`,
  `container: "mp4"`, `manifest: "dash"`, `quality: "Dolby Atmos · E-AC-3 JOC"`,
  `audioQuality/audioMode: "DOLBY_ATMOS"`, `audioModes: ["DOLBY_ATMOS"]`, `atmos: true`.
- Atmos mix'i yoksa, manifest alınamazsa/DRM'liyse veya `atmos` kapalıysa normal stereo basamağa
  düşülür (hata yok). `CLIENT_NOT_ENTITLED`/4022 kalıcı red, 429 rate-limit → stereo düşüşü.
- `/search` satırlarına `audioMode`, `audioModes`, `atmos` alanları eklendi; Atmos satırı
  `format: "eac3-joc"`, `audioQuality: "DOLBY_ATMOS"`, `audioMode: "DOLBY_ATMOS"`,
  `audioModes: ["DOLBY_ATMOS"]`, `atmos: true` taşır. Stereo/Atmos twin'leri ayrı kalır; aynı
  mix'in yinelenen katalog satırları (title+sanatçı+süre+kalite+mod) tekilleştirilir.
- `/stream` cevabına additive `audioQuality`, `audioMode`, `audioModes`, `atmos` alanları eklendi
  (değer yoksa yazılmaz). Manifest'te `atmos` setting'i tanımlanmaz; BitChord `atmos=auto`'yu
  cihaz destekliyorsa kendisi ekler, `quality` option'ları (`hires,lossless,high,low`) aynıdır.
- `ServiceBackend.resolveStream(trackId, quality, atmosWanted)` varsayılanı eski 2 argümanlı
  metoda düşer; Deezer/Qobuz/Dummy etkilenmez.

### Tanılama ve sürüm
- Tanılama → Tidal Ara çıktısı satır/Atmos/Hi-Res sayıları ve ilk satırın kalite/mod/atmos
  bilgisini; Tidal Stream testi `atmos=auto` ile `audioQuality`/`audioMode`/`audioModes`/`atmos`
  ve namespace-prefix'li `BaseURL` sayımını gösterir (token/hesap değeri içermez).
- Tidal servis açıklamaları Dolby Atmos'u anar.
- **Mochy paket adı:** hedef uygulama envanteri ve `<queries>` Mochy için
  `com.mochy.mochymusic` (`.profileable`, `.debug` varyantlarıyla) kullanır; yanlış
  `com.mochyy.mochymusic` yüzünden Mochy yüklü görünmüyordu.
- Sürüm `1.2.0` / `versionCode 6` (`QtideVersion.MANIFEST`, `HttpClient.USER_AGENT`).

### Test
- Yeni: `TidalAtmosTest` (9 test), `TidalDashTest` genişletmeleri, arama twin/tekilleştirme,
  istemci çifti uzunluk/ayrıklık, JSON additive alanları, `atmos` query yönlendirmesi.
- `:core:test` 241 test (1 canlı test atlanır), `:app:testDebugUnitTest` 42 test;
  `:app:assembleDebug`, `:app:assembleRelease` (imzalı, v2, aynı sertifika), `:app:lintDebug`
  0 hata / 17 uyarı.

## 1.1.0 - 18.12.2026

Material 3 Expressive arayüz yenilemesi, yeni navigasyon ve 6 adımlı onboarding. Mochy kodu,
`/<K>/<svc>` ve `/<K>/bc/<svc>` protokolü, hesap saklama biçimi, `pathKey`, ayarlar ve önbellek
değişmez; mevcut hesaplar güncellemeden sonra korunur. Deezer hotfix (`1.0.1`) dahildir.

### Arayüz ve navigasyon (ui-1 … ui-7)
- **Sistem çubukları / edge-to-edge (ui-1):** tüm ekranlar `QtideScaffold` + Material 3 üst
  bar kullanır; başlık, içerik, Snackbar, alt eylem çubuğu ve klavye hiçbir ekranda durum
  çubuğu, çentik, gezinme çubuğu veya bildirim paneli altında kalmaz (gesture + 3 tuşlu).
- **Tasarım sistemi (ui-2):** `QtideTheme` (`MaterialExpressiveTheme`, `MotionScheme.expressive()`),
  Qtide marka paleti + Android 12+ dinamik renk (kapatılabilir), Sistem/Açık/Koyu tema modu,
  ifadeci tipografi/şekiller, ortak bileşenler (`ExpressiveTopBar`, `StatusPill`, `BrandTile`,
  `SettingRow`/`SwitchRow`, `ActionCard`, `EmptyState`, `LoadingState`, `StepProgress`,
  `StepperRow`), 5 marka glifi ve adaptive launcher ikonu, Toast yerine Snackbar.
- **Alt sekme navigasyonu (ui-3):** `ShortNavigationBar` ile **Ana Sayfa / Bağlantılar /
  Ayarlar**; alt bar yalnız kök sekmelerde görünür. `manual` rotası ve placeholder giriş
  ekranı kaldırıldı.
- **Bağlantılar sekmesi (ui-3):** Mochy | BitChord `ButtonGroup` seçici; yalnız seçili
  hedefin linkleri (Mochy linki ya da BitChord linki + paylaşım kodu), kopyalama Snackbar'ı,
  "Nasıl eklenir?" açılır kılavuzu, sunucu kapalı uyarısı ve yüklüyse "Mochy'yi aç" /
  "BitChord'ı aç" düğmesi. Linkler artık yalnız burada (ve Tanılama'da) kopyalanır.
- **Servis detayı (ui-3):** marka kabı + durum hapı, hesap kartı (bağlıysa gerçek
  `ServiceBackend.verify` ile **Hesabı doğrula**; taşma menüsünde onaylı **Çıkış yap /
  hesabı kaldır**), açılır "Kalite nasıl seçilir?" ve "Son aktivite" (son 5 istek).
- **Ayarlar (ui-3):** Görünüm (tema + dinamik renk), Sunucu, Önbellek (onaylı temizleme +
  Snackbar), Tanılama & loglar, Gelişmiş (BitChord doğrulaması, onboarding'i yeniden
  göster), Hakkında (sürüm, GitHub, uygulama içi gizlilik notu). Başlat/Durdur yalnız Ana
  Sayfa'dadır.
- **Tanılama ve Loglar (ui-3):** katlanabilir servis bölümleri, test başarısızken ilgili
  düğmede `CircularWavyProgressIndicator`, "Son hatalar" ve "Son log (50)" kartları;
  rapora son 10 WARN/ERROR satırı eklenir (maskeli).
- **Ana Sayfa (ui-4):** yalnız üç bölüm — sunucu hero kartı (Stopped: **Sunucuyu başlat**,
  Starting: `LoadingIndicator`, Running: **Durdur** + `SplitButton` menüsü [Yeniden başlat,
  Tanılama, Sunucu ayarları], PortBusy/Error: **Tekrar dene**; bildirim kapalıysa satır içi
  ipucu), üç kompakt servis satırı (giriş yoksa **Giriş yap**, bağlıysa chevron) ve bağlantı
  kısayolu. Hedef seçili değilse **Seç** hedef seçici sayfasını açar; kurulum kartı
  kopyalama yapılınca ya da **Gizle** ile kapanır.
- **Hedef uygulama envanteri (ui-5):** `TargetApps` + `<queries>` (7 paket, `QUERY_ALL_PACKAGES`
  yok): Mochy (`com.mochyy.mochymusic`, `.profileable`, `.debug`) ve BitChord
  (`com.music.bitchord`, `.benchmark`, `com.dev.bitchord`, `.benchmark`) tercih sırasıyla
  yayın > profileable > debug > benchmark. `TargetPickerSheet` yüklü uygulamaları gerçek
  ikonuyla "Yüklü", diğerlerini "Yüklü değil" altında gösterir; seçim `target_mochy` /
  `target_bitchord` olarak kalıcıdır; Bağlantılar varsayılan hedefi kayıtlı seçimden gelir,
  yüklü değilse not gösterir.
- **Onboarding sihirbazı (ui-6):** 6 adım — Hoş geldin (gizlilik notu) → Hangi uygulamalar?
  (yüklü/yüklü değil bölümleri, gerçek ikonlar, **Yeniden tara**, **Şimdilik atla**;
  yüklü olanlar önceden seçili) → Hangi servisler? (çoklu seçim, bağlı hesaplar "Bağlı") →
  Giriş kuyruğu (mevcut giriş ekranları onboarding modunda: "Giriş 1/2 · Deezer" satırı +
  **Şimdilik atla**; giriş sonrası hesabın kaydedildiği doğrulanır) → İzinler (bildirim + pil,
  canlı durum ve yenileme) → Özet & sunucuyu başlat (Running için en fazla 3 sn bekler;
  PortBusy/hata/zaman aşımında **Tekrar dene** ve **Yine de bitir**). Adım ve atlanan
  servisler `SavedStateHandle` ile döndürme/süreç ölümüne dayanıklıdır; Ayarlar'dan yeniden
  çalıştırma seçimleri önceden doldurur, çalışan sunucuyu yeniden başlatmaz ve hesapları asla
  silmez. Saf mantık `OnboardingPlan` + `OnboardingPlanTest` ile test edilir.
- **Cila (ui-7):** ölü string temizliği, font %200 / kontrast / dokunma hedefi gözden
  geçirmesi, dokümantasyon güncellemeleri, sürüm `1.1.0` / `versionCode 4`
  (`QtideVersion.MANIFEST`, `HttpClient.USER_AGENT`).

### Test
- `:core:test` 223 test (1 canlı test atlanır), `:app:testDebugUnitTest` 42 test
  (`TargetAppsTest` + `OnboardingPlanTest` dahil); `:app:lintDebug` 0 hata, 17 uyarı.

## 1.0.1 - 18.12.2026

Deezer e-posta/şifre girişi düzeltmesi (hotfix). Mochy kodu, `/<K>/<svc>` protokolü, hesap
saklama biçimi ve mevcut hesaplar değişmez.

### Deezer girişi (deezer-1 … deezer-4)
- `DeezerAuth.login` üç adıma ayrıldı (`AUTH_PAGE` → `PASSWORD_CHECK` → `ARL_FETCH`); her ret
  `DeezerLoginResult.Failed` içinde aşama, sayısal kod, tekrar denenebilirlik, captcha ve
  WebView önerisi bayraklarıyla döner. Mesajlar sabit Türkçe metindir; parola, md5, hash,
  token, `sid`, URL veya ham Deezer/IOException metni içermez.
- `DeezerCookieJar`: `auth.php`/`user_auth.php`'nin verdiği tüm çerezler (`sid`, `dzr_uniq_id`,
  `_abck`, `bm_sz`, …) büyük/küçük harf duyarsız olarak toplanır ve sonraki adımlara taşınır.
- Yönlendirmeler elle izlenir: en fazla 3 adım, yalnız HTTPS `deezer.com`/`*.deezer.com`;
  her adımın çerezi toplanır, farklı host'a `Authorization` gönderilmez. `HttpClient.get`
  geriye uyumlu `followRedirects` seçeneği kazandı.
- Hata eşleme: `error.code` 160 / `authenticate user failed` → "E-posta veya şifre hatalı.",
  150 / `wrong hash` → kod 150 + WebView önerisi, captcha, HTTP 429, ağ/TLS/zaman aşımı ve
  HTML challenge ayrı ayrı ele alınır. 3. adımda `results` okunmadan önce `error` kontrol
  edilir ve ARL biçimi doğrulanır.
- Giriş ekranı: aşama metinleri ("Deezer oturumu açılıyor…", "E-posta/şifre denetleniyor…",
  "Anahtar alınıyor…"), hata altında aşama/kod satırı, şifreyi göster/gizle, e-posta ve
  parola klavyelerinde otomatik düzeltme/büyük harf kapalı; toplam zaman aşımı 45 saniye.
  ARL önerisi yalnız gerçek şifre retlerinde sayılır (ağ/zaman aşımı/captcha sayılmaz).
- Güvenli tanılama: `account` logları yalnız `stage=… result=failed code=… exception=Sınıf`
  meta verisi içerir; Tanılama raporuna son uyarı/hatalar eklenir.
- **Deezer sayfasından giriş yap** (WebView yedeği): Deezer'ın kendi giriş sayfası uygulama
  içinde açılır (`FLAG_SECURE`, autofill kapalı, yalnız HTTPS `deezer.com` bağlantıları
  içeride, diğerleri tarayıcıda), `www.deezer.com` üzerinden alınan `arl` çerezi mevcut
  doğrulama/kayıt yoluna verilir. Çıkışta WebView yok edilir, geçmişi ve Deezer çerezleri
  temizlenir; Qobuz çerezlerine dokunulmaz.
- Sürüm `1.0.1` / `versionCode 3` (`QtideVersion.MANIFEST`, `HttpClient.USER_AGENT`).

## 1.0.0 - 18.12.2026

İlk kararlı sürüm: Deezer, Qobuz ve Tidal hesapları telefonun kendi local sunucusu
(`127.0.0.1:8765`) üzerinden Mochy ve BitChord'a sunulur. Mochy'ye hiçbir kod değişikliği
yapılmaz; tüm hesaplar ve girişler Qtide uygulamasının içindedir.

### Faz 0 — Hazırlık ve proje iskeleti
- `:core` (saf Kotlin/JVM) + `:app` (Android, Jetpack Compose Material3) iki modüllü Gradle projesi.
- `com.qtide.app`, minSdk 26, compileSdk/targetSdk 36.

### Faz 1 — Local HTTP sunucu + sahte servis
- Yalnız loopback'e (`127.0.0.1`) bağlanan HTTP/1.1 sunucusu; Host, yol ve yöntem kontrolleri.
- Protokol iskeleti: manifest, arama, stream, `/audio/<token>`, `/health`; sahte (dummy) backend ile uçtan uca test.

### Faz 2 — Uygulama kabuğu ve güvenlik
- Onboarding (bildirim izni, pil optimizasyonu, sunucuyu başlat), ana ekran, ayarlar, log ekranı.
- Ön plan servisi + kalıcı bildirim; link kopyalama; log maskeleme; `pathKey` kalıcılığı.
- Sırlar Android Keystore anahtarıyla AES-GCM şifreli saklanır; `allowBackup=false` ve yedekleme dışlama kuralları.

### Faz 3 — Ortak altyapı ve protokol katmanı
- `ServiceBackend` sözleşmesi, `SecretSource` (canlı sır okuma), kalite merdiveni yapıları.
- `UpstreamProxy`: 206 aktarım, upstream 200'ü dilimleme, 416, 401/403/404/410'da tek yeniden çözüm, 429 `Retry-After`, 504.
- `DownloadJobs`: aynı anahtar için tek iş, 2 iş parçacığı, 32 kuyruk, tek IO yeniden deneme, 120 sn zaman aşımı.
- `TokenManager` (süreli medya token'ları), `AudioCache` (LRU disk önbelleği, atomik `.part` yazımı), `Router`/`Handlers`.

### Faz 4 — Qobuz
- `QobuzAuth`: uygulama içi token değişimi, doğrulama, callback URL kontrolü.
- `QobuzClient`: arama, parça bilgisi, imzalı dosya URL'si, kalite merdiveni, FLAC meta verisi.
- Giriş ekranı: gömülü WebView (yalnız `qobuz.com` HTTPS), tarayıcı + token yapıştırma yedeği, `FLAG_SECURE`.

### Faz 5 — Deezer
- `DeezerAuth`: e-posta/şifre ile oturum (parola saklanmaz/loglanmaz), ARL yedeği.
- `Blowfish` + `DeezerDownloader`: 8 MB'lık Range parçaları, 6144 baytlık dilimlerin şifresini çözme, FLAC/MP3_320/MP3_128/MP3_MISC merdiveni, önizleme reddi.
- Giriş ekranı: e-posta/şifre, zaman aşımı ve 3 hatadan sonra ARL önerisi, `FLAG_SECURE`, autofill ve kopyalama kapalı.
- Tanılama ekranına Deezer testleri ve "Son hatalar" listesi.

### Faz 6 — Qobuz uçtan uca doğrulama
- Qobuz akışı, Mochy/BitChord linkleri ve hata durumları için testler ve tanılama butonları.

### Faz 7 — Tidal
- `TidalAuth`: cihaz kodu ile giriş (link.tidal.com onayı), refresh token değişimi, ülke bilgisi.
- `TidalClient`: arama, `audioModes` süzgeçli kalite merdiveni, DASH/BTS akışı, FLAC önceliği, AAC yedekleri.
- `TidalDash`: göreli `BaseURL`/`media`/`initialization` adreslerini mutlaklaştırma.
- Giriş ekranı: büyük kullanıcı kodu, Custom Tab ile açma, aralıklı oylama, `slow_down`, iptal, yeni kod, refresh token yapıştırma yedeği.

### Faz 8 — BitChord kimlik doğrulaması
- `BitChordAddonAuth`: JWKS önbelleği (1 saat, bilinmeyen `kid` için 5 dakikada bir yenileme), Ed25519 (EdDSA) JWT doğrulama, `v1.<ms>.<r||s>` P-256 proof doğrulama, 401 `WWW-Authenticate: BitChord ...` / 503 `unavailable` yanıtları.
- `/bc/...` arama/stream uçları `bitchord_auth_enabled` bayrağına bağlı; Mochy linkleri, manifestler ve `/audio/...` etkilenmez.
- Ayarlarda "BitChord doğrulaması (deneysel)" (varsayılan kapalı) ve Tanılama'da "BitChord auth testi".

### Faz 9 — Dayanıklılık, güvenlik ve performans
- Sunucu limitleri: 8 iş parçacığı, 32 kuyruk (doluysa 503 `busy` + `Retry-After`), 8 KiB istek satırı, 16 KiB başlık, 64 başlık (aşılırsa 431), 256 karakter arama sorgusu, 64 karakter parça kimliği.
- `DownloadJobs.shutdownNow()` bekleyen işleri iptal eder; `TokenManager` en fazla 500 token tutar (süresi dolanlar ve en eski kayıtlar temizlenir).
- Deezer indirmesi artık bellekte tek parça yerine `.part` dosyasına dilim dilim yazılır ve şifre çözme akış sırasında yapılır (25–100 MB FLAC'ta RAM tepe noktası düşük kalır).
- Ön plan servisi: istek sürdükçe yenilenen `PARTIAL_WAKE_LOCK`, `START_NOT_STICKY`; uygulama açılınca sunucu otomatik kurtarılır; "Cihaz açılışında başlat (deneysel)" seçeneği (`BOOT_COMPLETED`).
- `Range` davranışı belgelendi: tek aralık, çoklu aralıkta ilk aralık, `bytes=-N`, karşılanamayan aralıkta 416.
- Yük testleri: 200 ardışık Range isteği, 16 paralel Range isteği, 8 paralel okuyucu + eşzamanlı Deezer indirmesi.
- Güvenlik denetimi: sır/log taraması, yedekleme dışlama, yalnız loopback cleartext ağı, WebView origin kısıtları, giriş ekranlarında `FLAG_SECURE`.

### Bilinen sınırlamalar
- Sunucu yalnız bu telefonda dinler (`127.0.0.1:8765`); port değiştirilemez.
- Mochy tarafında `Settings → Security & privacy → Allow HTTP` açık olmalıdır; HTTP izni olmadan Mochy loopback adresine bağlanamaz.
- Eski Qtide zip (kod) modülleri bu mimaride kullanılmaz; Mochy'den kaldırılmalıdır.
- Tidal DASH akışında segment adresleri Tidal CDN'ine aittir ve süreli olabilir; uzun parçalarda takılma görülürse parça yeniden başlatılmalıdır (segment proxy henüz yok).
- BitChord addon doğrulaması deneyseldir: gerçek BitChord sürümü loopback isteklerine imza başlıkları eklemiyorsa bayrak kapalı kalmalıdır.
- Canlı hesap testleri (Deezer/Qobuz/Tidal/BitChord) hesap bilgisi gerektirdiğinden otomatik testlerde koşmaz; telefonda kullanıcı tarafından doğrulanır.
