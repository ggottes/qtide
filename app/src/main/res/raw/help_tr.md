## Sunucu ve bağlantı

### "8765 portu başka bir uygulama tarafından kullanılıyor"
- 8765 portunu başka bir uygulama tutuyor. O uygulamayı kapat (ya da telefonu yeniden başlat) ve sunucuyu Qtide'da yeniden başlat.
- Port değiştirilemez; Mochy, BitChord ve LastWave bağlantıları bu porta bağlıdır.

### Sunucu sürekli duruyor
- Ana Sayfa'da **Sunucuyu başlat**'a dokun. Bildirimde "Qtide çalışıyor" yazmalı.
- **Ayarlar → Sunucu → Uygulama açılınca başlat** seçeneğinin açık olduğundan emin ol.
- **LAN paylaşımı** açık ya da kapalıyken sunucu **Boşta kalınca sunucuyu durdur** süresi dolunca (varsayılan 30 dakika) kendini durdurur ve bildirim kaldırılır; Ana Sayfa'dan yeniden başlat ya da yeni bir istek gelmesini bekle. Hep açık kalmasını istiyorsan süreyi **Asla** yap. Aktif istekler, aktarımlar, indirmeler ve wake lock sunucuyu çalışır tutar.
- Pil optimizasyonu Qtide'ı kısıtlıyorsa: **Ayarlar → Hakkında → Kurulum sihirbazını yeniden göster** → İzinler adımında **Pil ayarlarını aç** adımını yinele ya da Sistem Ayarları → Pil → Qtide → Kısıtlanmamış seç.
- Uzun arka plan oynatımında bağlantı kopuyorsa Qtide'ı açıp sunucunun **Çalışıyor** olduğunu kontrol et ve parçayı yeniden başlat.

### LAN paylaşımı: masaüstü BitChord / LastWave bağlanamıyor
- **Ayarlar → Sunucu → Gelişmiş → LAN paylaşımı** seçeneğini aç. Sunucu `0.0.0.0` üzerinde yeniden başlar ve Ana Sayfa bu cihazın LAN adresini gösterir (ör. `192.168.1.20:8765`). Kapalıyken kopyalanan linkler `127.0.0.1:8765` kullanır ve yalnızca telefonda çalışır.
- **Bağlantı sayfası:** diğer cihazın tarayıcısında `http://<lan-ip>:8765/` adresini aç (ör. `http://192.168.1.20:8765/`). Bu sayfa tüm Mochy, BitChord ve LastWave bağlantılarını (ve BitChord paylaşım kodlarını) açtığın adresle oluşturup her biri için **Kopyala** düğmesi gösterir.
- LAN paylaşımı açıkken linkleri yeniden kopyala ya da `127.0.0.1:8765` yerine Ana Sayfa'daki adresi yaz; `/<K>/`, `/bc/` ve `/lw/` kısımları değişmez. İki cihaz da aynı Wi‑Fi/Ethernet ağında olmalı; telefon ağa yeniden bağlanınca linki yeniden kopyala.
- Başka bir `Host` başlığıyla gelen istekler `400 bad_host` alır. Bağlantı sayfası ve linkler `pathKey` içerir: aynı ağda sayfayı açan ya da bir bağlantıyı bilen herkes bu cihaz üzerinden yayın yapabilir. Herkese açık Wi‑Fi'da LAN paylaşımını kapalı tut.

### Bilinmeyen path key / 404
- Bağlantıyı kopyalarken path key değişmiş olabilir ya da uygulama verileri silinmiş olabilir (`pathKey`, yeniden yüklemeden sonra yeniden üretilir).
- Bağlantıyı Qtide'ın **Eklentiler** sekmesinden yeniden kopyala ve Mochy, BitChord veya LastWave'deki modülü ya da eklentiyi güncelle.

### Parça ortada takılıyor ya da duruyor
- Tidal DASH akışlarında segment adresleri Tidal CDN'e aittir ve süresi dolabilir; parçayı yeniden başlat.
- Sunucu yoğunsa (ör. aynı anda birkaç indirme ve oynatma) bir istek 503 `busy` dönebilir; birkaç saniye içinde kendiliğinden düzelir.
- Ekran kilitliyken oynatma duruyorsa pil optimizasyonu muafiyetini ve bildirim iznini kontrol et.

### Tidal "Hi-Res" parça CD'ye düşüyor
- Hesabın Hi-Res desteklemiyorsa ya da parça Hi-Res değilse sunucu desteklenen en yüksek basamağı (CD FLAC ya da AAC) kullanır. Bu bir hata değildir.

## Hesaplar

### Deezer girişi başarısız
- Deezer giriş ekranında **Deezer ile giriş yap**'a dokun: Deezer'ın kendi sayfası açılır ve girişi tamamlayınca oturum kendiliğinden yakalanır.
- O sayfada Google/Apple/Facebook girişi çalışmazsa ya da giriş reddedilirse **Diğer yöntemler** bölümünü kullan: e-posta ve parolayla giriş yap ya da bir ARL yapıştır. ARL için bilgisayarda `deezer.com` → F12 → Application → Cookies → `arl` değerini kopyala ve yapıştır.
- 30 saniyelik önizlemeler asla kullanılmaz; planın HiFi değilse FLAC yerine MP3 döner.

### Qobuz: token ya da app id/secret
- Ana yol **Qobuz ile giriş yap**'tır; Qobuz'un kendi sayfasını açar ve bitirince oturumu yakalar.
- Alternatif: tarayıcıdan `qobuz.com` adresine giriş yap, web oynatıcının geliştirici araçlarını aç → Network, `X-User-Auth-Token` istek başlığının değerini kopyala ve **Diğer yöntemler → Token yapıştır** alanına yapıştır.

### Tidal kodu süresi doldu / onay sayfası açılmadı
- **Yeni kod al**'a dokun. Kodu tarayıcıda `link.tidal.com` adresine gir ve onayla; Qtide onayı kendisi kontrol eder. Kod birkaç dakika içinde kullanılmalıdır.
- Alternatif: **Diğer yöntemler** altından bir yenileme token'ı yapıştır.

### Hesap "Bağlı" görünmüyor / "Yeniden giriş gerekli"
- Servis sayfasında yeniden **Giriş yap**'ı seç ya da **Çıkış yap**'ıp girişi yinele.
- Servis sayfasında **Hesabı doğrula**'yı çalıştır; **Tanılama**'dan ilgili servis testlerini ve **Son hatalar** bölümünü kontrol et (gizli bilgi içermez).

## Uygulamalar ve eklentiler

### Mochy bağlanmıyor
- Mochy → **Settings → Security & privacy → Allow HTTP** açık olmalı.
- Qtide'ın **Eklentiler** sekmesinde **Mochy**'yi seç ve bağlantıyı kopyala: `http://127.0.0.1:8765/<K>/deezer` (`/qobuz`, `/tidal` ve `/apple` için de aynı). LAN paylaşımı açıkken Ana Sayfa'da gösterilen LAN adresi de aynı şekilde çalışır.
- Mochy → **Settings → Modules → Add a module** bölümüne ekle.

### BitChord bağlanmıyor
- **Eklentiler** sekmesinde **BitChord**'u seç ve **BitChord linki**ni (`.../<K>/bc/deezer`) ya da **Paylaşım kodu**nu kopyala.
- BitChord → **Settings → Sources → Add an addon** bölümüne ekle. Bağlantı `/bc` olmadan çalışmaz.

### LastWave bağlanmıyor
- LastWave `/lw/` önekini kullanır: `http://127.0.0.1:8765/<K>/lw/deezer` (`qobuz`, `tidal` ve `apple` için de aynı). Mochy ve BitChord bağlantıları LastWave'de çalışmaz.
- **Eklentiler** sekmesinde **LastWave**'i seç ve servis bağlantısını kopyala.
- **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → bağlantıyı yapıştır.
- **Masaüstü:** LastWave → **Settings → Sources → Add addon** → bağlantıyı yapıştır; önce LAN paylaşımını aç ve Ana Sayfa'da gösterilen LAN adresini kullan.
- LastWave loopback HTTP kabul eder; bağlantı yine de olmuyorsa Qtide sunucusunun **Çalışıyor** olduğunu kontrol et ve bağlantıyı yeniden kopyala.

### İndirilen dosyanın uzantısı ya da biçimi yanlış
- Önbellekteki her dosya gerçek uzantısı ve `Content-Type` değeriyle sunulur: Deezer/Qobuz/Tidal FLAC ve Hi-Res için `.flac` (Tidal DASH tek native FLAC olur), Tidal ve LastWave indirmelerindeki Apple Dolby Atmos için `.eac3`, LastWave indirmelerindeki Apple ALAC için `.alac`, AAC / Apple oynatma için `.m4a`, MP3 için `.mp3`.
- Apple Music oynatma ve BitChord/Mochy indirmeleri aranabilir MP4/fMP4 `.m4a` zarfını alır; yalnızca açık LastWave indirmesi (`X-LW-Intent: download` veya `LastWave-Downloader` user agent) native `.eac3` / `.alac` alır.
- Deezer FLAC yerine MP3 verirse dosya `.mp3` olarak etiketlenir ve kaydedilir, bozuk `.flac` olarak asla.

### Kalite düşük kalıyor / "Kalite yükseltiliyor" yükseltmeden kayboluyor
- **Loglar**'ı aç ve `cache <service> track=<id> quality=…` dolum satırını bul: `file codec=flac … label=CD · FLAC bytes=…` Qtide'ın FLAC verdiği anlamına gelir; `mp3` satırı ya da `the licence granted FLAC but the file is MP3 320` gibi bir not, servisin kendisinin daha düşük biçim verdiğini gösterir (plan, bölge ya da haklar); Qtide sonucu dürüstçe etiketler.
- Dolum satırı FLAC diyorsa ama BitChord yine yükseltmiyorsa, BitChord'ın kendi logu (`upgrade dropped before it was heard` / `upgrade timeout`) hangi denetimin takıldığını söyler (süre toleransı, decoder MIME ya da tampon kapsaması).
- Yaklaşık 12 saniyeden kısa parçalar 12 saniyelik yükseltme ön tamponunu dolduramaz.

### Explicit ya da clean sürüm önce listeleniyor (ya da eksik)
- **Ayarlar → Genel → Explicit / clean sürümler** sırayı belirler: **Explicit önce** (varsayılan), **Clean önce** ya da **Fark etmez**. İki sürüm de sonuçlarda kalır.
- Arama sorgusuna `explicit`, `clean`, `sansürsüz`, `sansürlü` ya da `uncensored` yazmak o arama için ayarı geçersiz kılar. `(Explicit)`, `(Clean)`, `(Edited)`, `(Censored)`, `(Radio Edit)`, `- Explicit` ve `- Clean Version` gibi işaretler tanınır.

### Bir uygulama "Yüklü değil" görünüyor
- **Yeniden tara**'ya dokun; sistem ayarlarından dönünce liste kendiliğinden de taranır. Qtide yalnızca Mochy, BitChord ve LastWave paket adlarını kontrol eder.
- Uygulamayı yine de elle seçebilirsin; Eklentiler sekmesindeki bağlantılar her durumda çalışır.

### Kurulum sihirbazını yeniden açma / ayarları değiştirme
- **Ayarlar → Hakkında → Kurulum sihirbazını yeniden göster**: hedef uygulamalar, servisler ve hesaplar önceden dolu gelir; hesaplar silinmez ve çalışan sunucu yeniden başlatılmaz.
- Eklentiler sekmesinde Mochy | BitChord | LastWave arasında geçiş yaparak yalnızca istediğin hedefin bağlantılarını görebilirsin.

## BitChord

### "Outdated addon"
- Qtide'ı güncel sürüme yükselt, BitChord'daki eklentiyi kaldır ve Qtide'daki güncel bağlantı ya da paylaşım koduyla yeniden ekle.
- **Ayarlar → Sunucu → Gelişmiş → BitChord doğrulaması (deneysel)** yalnızca BitChord sürümün imza başlıkları gönderiyorsa açılmalıdır. Tanılama'daki **BitChord auth** testi manifest bayrağını ve imzasız aramanın ne döndürdüğünü gösterir (kapalıyken 200, açıkken 401 `missing`).

### Arama sonuç bulmuyor / çalmıyor
- BitChord bağlantısı `.../<K>/bc/deezer` biçiminde mi? Sunucu **Çalışıyor** mu? `pathKey` değişince eski bağlantı çalışmaz; yeniden ekle.

## Gizlilik ve veriler

### Bu cihazda neler saklanıyor?
- Ayarlar, hesaplar ve oturumlar yalnızca bu telefonda tutulur; oturum anahtarları ve bağlantı anahtarı şifreli saklanır. Qtide'da analitik, reklam veya izleme yoktur.
- **Loglar** son etkinliği gizli bilgiler her zaman maskelenmiş olarak gösterir; **Ayarlar → Sunucu → Log dosyasına yaz** sorun giderme için bir log dosyası tutar.

### Önbellek doldu / yer açmak istiyorum
- **Ayarlar → Veri → Depolama** önbellek kullanımını ve sınırlarını gösterir. Sınır aşıldığında en eski kullanılmayan dosyalar silinir.
- **Ayarlar → Veri → Önbelleği temizle** indirilen tüm sesleri siler; parça bir sonraki oynatmada yeniden indirilir.

### Yedekler
- **Ayarlar → Veri → Yedekleme ve geri yükleme** ayarları, hesapları, oturumları ve bağlantı anahtarını parola korumalı bir `.qtidebak` dosyasına aktarır. Önbellek ve loglar dahil değildir.
- Yedek parolası kurtarılamaz; parola olmadan dosya açılamaz. Yedek içe aktarmak mevcut ayarları ve hesapları değiştirir.

### Loglar / destek raporu
- **Tanılama** (Ana Sayfa üst çubuğu ya da **Ayarlar → Sunucu**) manifest, arama, stream ve auth testlerini çalıştırır; **Sonuçlar** başlığındaki simgeler raporu kopyalar, kaydeder, paylaşır ya da temizler.
- **Loglar** her satırı seviye filtresi ve aramayla listeler; gizli bilgiler her zaman maskelenir.
- **Yardım → Tanılama raporunu kopyala** uygulama sürümünü, cihazı, sunucu durumunu ve son maskelenmiş hataları kopyalar; bir GitHub sorununa ekleyebilirsin.
