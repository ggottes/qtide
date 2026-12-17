# Qtide Gizlilik ve Güvenlik Notu

## Veriler nerede?

- **Tüm hesap bilgileri ve oturum anahtarları yalnızca bu telefonda** kalır.
- Sunucu yalnızca loopback arayüzünde (`127.0.0.1:8765`) dinler; başka cihazlardan veya
  internetten erişilemez. Host başlığı `127.0.0.1:<port>` ya da `localhost:<port>` değilse
  istek reddedilir (400).
- Uygulamada hesap oluşturma, analitik, reklam veya üçüncü taraf izleme yoktur. Hiçbir veri
  geliştiriciye veya başka bir sunucuya gönderilmez.

## Saklanan sırlar

| Sır | Nerede | Nasıl korunur |
| --- | --- | --- |
| Deezer oturum anahtarı (ARL) | Cihaz içi özel depolama | Android Keystore anahtarıyla AES-GCM şifreli |
| Qobuz user token | Cihaz içi özel depolama | Android Keystore anahtarıyla AES-GCM şifreli |
| Tidal refresh token / access token | Cihaz içi özel depolama | Android Keystore anahtarıyla AES-GCM şifreli |
| Deezer şifresi | **Hiçbir yerde saklanmaz** | Yalnız giriş anında Deezer'a gönderilir, loglanmaz |
| `pathKey` (link anahtarı) | Ayarlar | Rastgele 32 karakter; bilinmeyen anahtarla gelen istek 404 alır |
| Ses önbelleği | Uygulamanın özel önbellek klasörü | Yalnız bu cihazda; uygulama kaldırılınca/önbellek temizlenince silinir |

- Android yedekleme ve cihaz aktarımı kapalıdır: `allowBackup=false`,
  `dataExtractionRules` ve `fullBackupContent` tüm uygulama verilerini dışlar. Sırlar bulut
  yedeğine veya yeni cihaza taşınmaz.
- Hesap kartındaki **Çıkış yap / hesabı kaldır** kayıtlı token'ları ve hesap etiketlerini
  siler; ilgili uçlar giriş yokmuş gibi davranır (`/search` boş, `/stream` 404 `signed_out`).
- **Önbelleği temizle** tüm indirilmiş ses dosyalarını diskten siler.

## Ağ trafiği

- Cihaz içi ağ güvenlik yapılandırması yalnızca `127.0.0.1` ve `localhost` için düz HTTP'ye
  izin verir; diğer tüm bağlantılar HTTPS zorunludur. Sertifika doğrulaması sistem
  varsayılanındadır, kullanıcı sertifikası kabul edilmez.
- Sunucu dışarıya yalnızca gerekli servis API'leri için bağlanır:
  - Deezer API ve medya CDN'i (giriş doğrulama, arama, parça bilgisi, lisans, ses dosyası)
  - Qobuz API'si (giriş token değişimi/doğrulama, arama, parça bilgisi, imzalı dosya adresi, ses dosyası)
  - Tidal API'si ve medya CDN'i (cihaz kodu girişi, arama, çalma bilgisi, DASH/BTS akışı)
  - BitChord addon doğrulaması açıksa BitChord'un JWKS uç noktası (yalnız açık anahtarlar)
- Qobuz girişi gömülü WebView'de yapılır: yalnızca `https` ve `qobuz.com` / `*.qobuz.com`
  adreslerine izin verilir; dosya/ içerik erişimi kapalıdır, form verisi kaydedilmez,
  görünüm ekrandan ayrılınca yok edilir. Qobuz parolanız Qtide tarafından görülmez.

## Loglar ve tanılama

- Loglar ve Tanılama raporları parola, token, ARL, refresh token, `pathKey` ve medya
  token'larını maskeler (`LogMasker` / `RequestLogMasker`).
- Sunucu hata yanıtları ve tanılama satırları sır değerlerini geri yansıtmaz; BitChord
  doğrulayıcı istekteki token/proof'u yanıtına yazmaz.
- Log dosyasına yazma seçeneği varsayılan kapalıdır ve dosya uygulamanın özel klasöründedir.
- Hata kayıtları ("Son hatalar") en fazla birkaç kısa satır tutar; hesap bilgisi içermez.

## Uygulama kimlik bilgileri hakkında

Deezer, Qobuz ve Tidal istemcilerinin kullandığı istemci kimlikleri/sabitleri (ör. Deezer
uygulama anahtarı, Qobuz uygulama çifti, Tidal istemci çifti) **uygulamanın servislerle
konuşması için gereken uygulama kimlik bilgileridir**, kullanıcıya ait sırlar değildir.
Kullanıcı hesaplarına ait hiçbir bilgi kodda, depoda, dokümanda veya logda yer almaz.

## İzinler

| İzin | Neden |
| --- | --- |
| `INTERNET` | Servis API'lerine ve medya CDN'lerine erişim |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Sunucuyu ön plan servisi olarak ayakta tutmak |
| `POST_NOTIFICATIONS` | Sunucu çalışırken kalıcı bildirimi göstermek (Android 13+) |
| `WAKE_LOCK` | İstek sürerken işlemcinin uyumaması |
| `RECEIVE_BOOT_COMPLETED` | Yalnız deneysel "Cihaz açılışında başlat" seçeneği açıksa |

## Kullanıcı sorumluluğu

Qtide içerik sağlamaz; yalnızca kendi hesaplarınızla oturum açtığınız servislerin akışını
kendi cihazınızdaki Mochy/BitChord'a köprüler. Servislerin kullanım koşullarına uymak
kullanıcının sorumluluğundadır. Uygulamayı yalnızca yasal olarak hakkınız olan içerikler
için kullanın.
