# Pevu PDF incelemesi — 29 Ekim 2026

## 0.10.1 son durum

Dil seçicisi kaldırıldı. Arayüz doğrudan Android cihaz dilini izler; desteklenmeyen dillerde İngilizce kaynaklar kullanılır. Önceki uygulama dili tercihi temizlenir. Android uygulama dili listesinde de ayrı seçim sunulmaz. Güncel kaynak sayısı iki dilde 282 metindir.

## 0.10.0 son durum

CepRapor karşılaştırmasıyla 285 metin için Türkçe/İngilizce kaynaklar, sistemle eşleşen dil seçimi, rehber, destek ve hakkında ekranları eklendi. Tarih ve dosya adı sıralaması seçilen dile uyar. Tekli/çoklu PDF paylaşımı kabul edilir. Büyük yazı ve tablet için kaydırma/ızgara düzenlemeleri yapıldı. 11 birim ve 13 Android testi başarılı. Dil eşitliği kontrolü ve yüzde 150 yazı boyutu incelemesi tamamlandı. Dil kapsamı ve farklılıklar [karşılaştırma raporundadır](docs/CEPRAPOR-COMPARISON.md).

## 0.9.0 son durum

Yeni marka Pevu PDF, paket kimliği `com.pevuPDF`. OCR, parolalı açma/kaydetme, sıkıştırma, görsel dönüştürme ve oturum kurtarma eklendi. Hedef SDK 36; imzalı APK/AAB üretildi. 11 birim ve 8 Android testi başarılı; release emülatörde açıldı, lint 0 hata verdi. 64 bit ve 16 KB hizalama kontrolleri başarılı. Gizlilik politikası yayımlandı; mağaza görselleri ve metinleri `play-store/` altında hazır.

Güncel yayın adımları ve kalan Console beyanları için [RELEASE-CHECKLIST.md](play-store/RELEASE-CHECKLIST.md), doğrulama için [VALIDATION.md](play-store/VALIDATION.md) geçerlidir. Aşağıdaki bölümler önceki sürümlerin tarihsel incelemesidir.

## 0.8.0 güncellemesi

Acrobat tarzı belge odaklı ana sayfa, dosya listesi, araç kataloğu ve PDF ekranı uygulandı. Önceki önerilerden geri al/ileri al, sürükleyerek sayfa sıralama ve çoklu işlemler, belge içi arama, çizim/vurgulama/altını çizme/metin notu ve görsel imza artık mevcut. Açık/koyu tema ve ayarlar paneli yeni arayüze uyarlandı. “Yakında” araçları ana ekrandan ayrı alana taşındı.

Doğrulama: debug APK, lint (0 hata / 11 uyarı), 7 birim testi ve API 37 emülatöründe 3 PDF iş akışı testi başarılı. Android testleri sıralama/ayırma sonrası metnin korunmasını, Türkçe not ve dört farklı dönüşte işaret konumunu, ViewModel geri al/ileri al davranışını doğrular. Emülatörde ayrıca gerçek ekranlar, sayfa sürükleme ve imza çizip yerleştirme kontrol edildi.

İşaretler PDF içeriğine işlenir; bağımsız düzenlenebilir yorum nesneleri değildir. Vurgulama elle yapılır. Geçmiş oturum içinde tutulur; süreç sonlandırma sonrası kurtarma, OCR, parola, sıkıştırma ve görsel dönüştürme henüz eklenmedi. Release/R8 ve gerçek fiziksel cihaz doğrulaması ayrıca yapılmalıdır.

Aşağıdaki bölümler ilk incelemenin tarihsel kaydıdır; tamamlanan öneriler için yukarıdaki güncel durum geçerlidir.

## Düzeltilen sorunlar

- Gradle wrapper başlatıcıları ve JAR eksikti. Standart Gradle 8.9 wrapper dosyaları eklendi.
- Görüntüleyicide sayfa numarası hesaplaması ilk belgenin sayfa sayısını tutuyordu. Belge değişiminde hesaplama yenileniyor; döndürme/silme sonrası hedef sayfaya, PDF ekleme sonrası ilk eklenen sayfaya gidiliyor.
- İşlem sırasında geri tuşu belgeyi kapatabiliyordu. İşlem boyunca geri tuşu ve arkadaki kontrollere dokunma engellendi; ViewModel'e kapatma koruması eklendi.
- Snackbar beklenirken kaydetme isteğinin işlenmesi gecikebiliyordu. Bildirim gösterimi olay akışını bekletmiyor.
- Birleştirme dosya seçicisini iptal etmek gereksiz hata gösteriyordu. Boş seçim sessizce sonlandırılıyor.
- Kaydedilen dosya son kullanılanlara eklenmiyordu. Başarılı tam belge kaydından sonra hedef URI ve dosya bilgisi listeye ekleniyor.
- Dosya meta verisi ana iş parçacığında okunuyordu. Açma/kaydetme akışında arka plana taşındı.
- Yeni paylaşım önceki paylaşım dosyasını hemen siliyordu. Her paylaşım ayrı dizinde hazırlanıyor; bir günden eski paylaşım dosyaları başlangıçta temizleniyor.
- Lint küçük resimlerin `produceState` kullanımını hata olarak raporlayıp kontrolü durduruyordu. Aynı yükleme akışı `remember(uri)` ve `LaunchedEffect(uri)` ile ifade edildi; URI değiştiğinde eski önizleme sıfırlanıyor.

## Sonraki geliştirmeler

1. **Geri al / ileri al ve oturum kurtarma:** sayfa silme/döndürme işlemlerini geri alabilme; Android işlemi sonlandırdığında kaydedilmemiş çalışmayı kurtarma. Mevcut çalışma kopyalarını sürümlü tutarak uygulanabilir.
2. **Sayfa sıralama ve çoklu seçim:** küçük resimleri sürükleyerek sıralama, seçili sayfaları topluca silme/döndürme ve aralıkları ayrı PDF olarak kaydetme. Mevcut PDFBox katmanını genişletir.
3. **Belge içi metin arama:** mevcut dosya adına göre aramadan ayrı olarak PDF metnini arama ve bulunan sayfaya gitme. Taranmış belgeler için ayrıca OCR gerekir.
4. **Görsellerden PDF:** galeriden çoklu görsel seçimi, sıralama, sayfa boyutu ve kenar boşluğu seçenekleri.
5. **Parolalı PDF açma:** parola isteme, yanlış parola durumunda tekrar deneme ve parolayı kalıcı saklamama.
6. **Görsel imza ve not ekleme:** parmakla çizim, konumlandırma ve PDF'ye işleme; kriptografik dijital imzadan ayrı bir özellik olarak sunulmalı.

Sıkıştırma ve OCR daha sonra ele alınmalı: sıkıştırmada kalite/boyut ölçümü, OCR'da Türkçe doğruluk ve cihaz kaynakları için ayrıca çalışma gerekir. Arayüzde “Yakında” görünen araçlar henüz uygulanmış değil. Rust köprüsü lopdf kullanıyor; upstream PdfCraft entegrasyonu mevcut değil.

## Otomatik doğrulama sonucu

JDK 21 ve projedeki Gradle 8.9 wrapper ile `gradlew.bat --offline assembleDebug testDebugUnitTest lintDebug` başarılı tamamlandı. Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Mevcut iki test geçti; bunlar native kütüphane bulunmadığında köprünün çökmeden davranmasını kontrol ediyor, PDF düzenleme veya arayüz testleri değiller.

Lint: sıfır hata, 11 uyarı. Uyarılar hedef SDK/bağımlılık güncelliği, PDFBox'ın dolaylı Bouncy Castle bağımlılığındaki TLS sınıfları, yedekleme kuralları ve uygulama simgesi kaynaklarıyla ilgili. Uygulama INTERNET izni istemiyor; bağımlılık uyarıları ayrıca değerlendirilmelidir. Bu incelemede SDK/bağımlılık sürümleri topluca değiştirilmedi.

Bağlı cihaz/emülatör bulunmadığından etkileşimli cihaz testi yapılmadı. Release/R8 derlemesi ve Rust/NDK derlemesi bu doğrulamanın kapsamında çalıştırılmadı.

## Cihazda yapılacak doğrulama

- En az üç sayfalı PDF'de son sayfaya git, döndür, sil; gösterge ve işlem yapılan sayfa eşleşmeli.
- PDF ekle; ilk eklenen sayfaya gitmeli. Birleştirme seçimini iptal et; hata çıkmamalı.
- Büyük PDF açılırken/düzenlenirken geri tuşuna bas; belge işlem ortasında kapanmamalı.
- Tam belgeyi farklı kaydet; son kullanılanlardan hedef dosyayı yeniden aç.
- Sayfayı ayır, kaydetmeyi iptal et, sonra tam belgeyi kaydet; doğru içerik yazılmalı.
- Arka arkaya iki paylaşım başlat; ilk paylaşımın dosyası okunabilir kalmalı.
- Bozuk/parolalı PDF, geçersiz dosya erişimi, yazma hatası ve kaydetme iptalini dene.

Yazdırma sayfa aralıkları, çok büyük/alışılmadık boyutlu sayfalarda bellek kullanımı ve süreç sonlandırma davranışı ayrıca cihaz üzerinde doğrulanmalı.
