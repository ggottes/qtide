## Sunucu ve bağlantı

### "8765 portu başka bir uygulama tarafından kullanılıyor"
- 8765 portunu başka bir uygulama tutuyor. O uygulamayı kapat (ya da telefonu yeniden başlat) ve sunucuyu Qtide'da yeniden başlat.
- Port değiştirilemez; Mochy, BitChord ve LastWave bağlantıları bu porta bağlıdır.

### Sunucu sürekli duruyor
- Ana Sayfa'da **Sunucuyu başlat**'a dokun. Bildirimde "Qtide çalışıyor" yazmalı.
- **Ayarlar → Sunucu → Uygulama açılınca başlat** seçeneğinin açık olduğundan emin ol.
- Pil optimizasyonu Qtide'ı kısıtlıyorsa: **Ayarlar → Hakkında → Kurulum sihirbazını yeniden göster** → İzinler adımında **Pil ayarlarını aç** adımını yinele ya da Sistem Ayarları → Pil → Qtide → Kısıtlanmamış seç.
- Uzun arka plan oynatımında bağlantı kopuyorsa Qtide'ı açıp sunucunun **Çalışıyor** olduğunu kontrol et ve parçayı yeniden başlat.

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

## Uygulamalar ve bağlantılar

### Mochy bağlanmıyor
- Mochy → **Settings → Security & privacy → Allow HTTP** açık olmalı.
- Qtide'ın **Eklentiler** sekmesinde **Mochy**'yi seç ve bağlantıyı kopyala: `http://127.0.0.1:8765/<K>/deezer` (`/qobuz` ve `/tidal` için de aynı).
- Mochy → **Settings → Modules → Add a module** bölümüne ekle.

### BitChord bağlanmıyor
- **Eklentiler** sekmesinde **BitChord**'u seç ve **BitChord linki**ni (`.../<K>/bc/deezer`) ya da **Paylaşım kodu**nu kopyala.
- BitChord → **Settings → Sources → Add an addon** bölümüne ekle. Bağlantı `/bc` olmadan çalışmaz.

### LastWave bağlanmıyor
- LastWave `/lw/` önekini kullanır: `http://127.0.0.1:8765/<K>/lw/deezer` (`qobuz` ve `tidal` için de aynı). Mochy ve BitChord bağlantıları LastWave'de çalışmaz.
- **Eklentiler** sekmesinde **LastWave**'i seç ve servis bağlantısını kopyala.
- **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → bağlantıyı yapıştır.
- **Masaüstü:** LastWave → **Settings → Sources → Add addon** → bağlantıyı yapıştır.
- LastWave loopback HTTP kabul eder; bağlantı yine de olmuyorsa Qtide sunucusunun **Çalışıyor** olduğunu kontrol et ve bağlantıyı yeniden kopyala.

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
