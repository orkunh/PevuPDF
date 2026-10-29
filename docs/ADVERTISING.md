# Pevu PDF reklam entegrasyonu

## Gösterim

Yalnız Ana Sayfa’da, hızlı araçlarla dosya listesi arasında bir Google Native reklam kartı bulunur. Arama ve favori filtresi açıkken kart gösterilmez. Başlık, gövde, ikon, medya ve eylem düğmesi SDK NativeAdView alanlarına kaydedilir; tıklamalar uygulamanın özel dinleyicileriyle yönetilmez. Reklam etiketi ve Google AdChoices alanı ayrıdır. Video sessiz başlar.

Rıza bilgisi ilk uygun Ana Sayfa ziyaretinde UMP ile güncellenir. Gerekli form yüklenirken kullanıcı belge açarsa form gösterimi Ana Sayfa’ya dönene kadar bekler. SDK canRequestAds izin vermeden reklam SDK’sı başlatılmaz ve reklam isteği yapılmaz. Faaliyet ön planda değilken yeni istek başlatılmaz. Tek faaliyet oturumunda yükleme denemesi sınırlandırılır; hata kullanıcıya modal olarak gösterilmez ve boş reklam alanı bırakılmaz. Reklam, faaliyet kapanınca yok edilir; beklemeden sonra gelen yükleme sonucu kapalı faaliyette tutulmaz.

## Kimlikler ve testler

Uygulama ve birim kimlikleri herkese açık değerlerdir; `play-store/release.properties` sürüm yapılandırmasıdır. İsteğe bağlı yerel `admob.properties` geçersiz kılmaları Git’e eklenmez. Debug yalnız Google’ın resmi test Native birimini kullanır; release Pevu PDF’nin birimini kullanır. Canlı reklama otomatik test tıklaması gönderilmez.

AdMob hesabında Pevu PDF için gerekli gizlilik mesajları yayımlanmalıdır. Mesaj dilinde İngilizce yanında Türkçe de seçilebilir. SDK gerekli gördüğünde Ayarlar’da reklam gizlilik tercihleri görünür.

Google’ın uygulama/hak sahipliği incelemesi, mağazaya bağlama ve reklam doluluğu kod derlemesinden bağımsızdır. `play-store/app-ads.txt` dosyası Google yetkili satırını içerir; Play kaydındaki geliştirici web sitesiyle eşleşen uygun kök alanda ayrıca yayımlanmalı ve AdMob’da doğrulama durumu kontrol edilmelidir.

## Bu sürümün gözlenen test sınırı

API 37 emülatöründe UMP mesaj yapılandırması alındı. Google test reklamı isteği `Unable to obtain a JavascriptEngine` hatası verdi. Sistemde WebView 145 kurulu ve etkindir; uygulama sistem UID’siyle çalışmaz. Google’ın yükleme hataları belgesi bu hatayı WebView/süreç veya ağ koşullarıyla ilişkilendirir. Bu ortamda reklam yaratıcı içeriğinin dolu görünümü doğrulanamadı; hata halinde kart gizlenmesi ve temel PDF işlevleri doğrulandı. Gerçek gösterim, SDK’nın ve reklam servisinin başarılı cevap vermesine bağlıdır.

Kaynaklar:
- https://developers.google.com/admob/android/native/advanced
- https://developers.google.com/admob/android/privacy
- https://developers.google.com/admob/android/ad-load-errors
- https://developers.google.com/admob/android/privacy/play-data-disclosure

## Yayın optimizasyonu

Google SDK’sının geçişli WorkManager/Room sürümü, üretilmiş WorkDatabase_Impl sınıfını yansımayla oluşturur. R8 tam modunda bu veritabanı sınıflarının ve parametresiz kurucusunun korunması için hedefli kurallar vardır. Bu yüzden debug testleri yanında optimize edilmiş APK’nın gerçek soğuk açılışı da kontrol edilir.
