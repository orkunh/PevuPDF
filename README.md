# Pevu PDF v0.12.0

Cihaz dilini otomatik izleyen Türkçe ve İngilizce arayüz, çevrimdışı rehber ve destek/mağaza kısayolları vardır. Başka uygulamalardan PDF paylaşarak açabilir veya birden fazla PDF birleştirebilirsiniz. [CepRapor karşılaştırması](docs/CEPRAPOR-COMPARISON.md) uygulanan geliştirmeleri ve dil kapsamını açıklar.

> İnceleme bulguları, doğrulama durumu ve geliştirme sırası için [INCELEME.md](INCELEME.md) dosyasına bakın.

## Derleme
1. Güncel Android Studio, JDK 17 veya üstü, Android SDK 36.
2. Gradle 9.6.1 wrapper projeye dahildir. Windows'ta `gradlew.bat`, macOS/Linux'ta `./gradlew` kullanın. Android Studio JBR 25 ile doğrulanmıştır.
3. `Run` ile debug derleyin: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
4. İmzalı release: `./gradlew assembleRelease`, Play için `./gradlew bundleRelease`. Yerel `.signing/pevu-upload.properties` gereklidir; anahtar GitHub'a dahil edilmez.
5. İsteğe bağlı Rust: `ANDROID_NDK_HOME` ayarlayıp `rust-bridge/build-android.sh`. Kütüphane yoksa uygulama PDFBox ile çalışır.
6. Birim testleri: `./gradlew testDebugUnitTest`

## Mimari
`ui/` (Compose ekranlar, `AppViewModel`) → `data/PdfRepository` (PDFBox + JNI) → `PdfCraftNative` → `rust-bridge` (lopdf).
Çalışma kopyaları `cacheDir/work` içindedir. Son tamamlanan belge sürümü ve açık sayfa, uygulamanın özel `filesDir/session` alanında atomik olarak saklanır; açılışta devam etme veya bırakma seçeneği sunulur. Geri al/ileri al geçmişi yalnızca aktif oturum içindedir.

## Cihaz dosyaları ve içerik düzenleme

Ana Sayfa ve Dosyalar, isteğe bağlı cihaz dosya erişimi verildiğinde paylaşılan depolamadaki PDF’leri listeler. İzin verilmeden sistem seçicisiyle belge açma çalışır. Özel uygulama klasörleri taranmaz. Liste yenileme ve uygulamaya dönüşte yeniden tarama vardır; dosya içerikleri sunucuya gönderilmez.

Düzenle → İçeriği düzenle ile metin satırına veya görsel kutusuna dokunun. PDF içinde ayrı yazılmış bitişik harfler aynı satırda birleştirilir. Yeni yazılan karakterlerin font alt kümesi PDF içine gömülür; metin yalnızca aranabilir olmakla kalmaz, görüntüleyicide de çizilir. Mevcut metni değiştirin veya seçili görseli yenileyin/silin. İşlem orijinal PDF içerik operatörünü değiştirir; beyaz kaplama kullanmaz. Yeni metin gömülü sistem fontuyla, orijinal alanı aşmamak için gerekirse küçültülerek yazılır. Diğer metinlerin konumu korunur. Aynı görsel kaynağının diğer kullanımları değişmez. Geri al/ileri al ve Farklı kaydet desteklenir. Gruplanmış Form XObject içeriği, dikey yazı ve tarama görseli içindeki yazılar doğrudan metin olarak düzenlenmez; tarama için OCR metin çıkarımı kullanılabilir. Acrobat Pro’nun tüm özellikleriyle eşdeğer değildir.

Play yüklemeden önce [geniş dosya erişimi beyanını](play-store/ALL-FILES-ACCESS.md) tamamlayın.

## Arayüz ve araçlar

- Ana Sayfa / Dosyalar / Araçlar gezinmesi; üstten ayarlar, arama, favoriler, liste/ızgara ve dosya sıralaması.
- PDF ekranında Düzenle / Yorum / İmzala / Sayfalar araçları; üstte arama, paylaşma ve dosya menüsü.
- Sayfa küçük resimlerinde basılı tutup sürükleyerek sıralama; çoklu seçim, toplu döndürme/silme/ayırma; sayfa konumu girerek taşıma.
- Oturum içinde 20 adıma kadar geri al/ileri al. Başarılı kayıttan sonra geri alınan sürümlerin değişiklik durumu takip edilir.
- PDF metninde arama, sayfa başına sonuç özeti ve ilgili sayfaya gitme.
- Sayfaya çizim, elle vurgulama, altını çizme ve Türkçe metin notu. Görsel imza çizme, boyutlandırma ve dokunarak yerleştirme.
- Görsellerden PDF: sayfa sırası, A4 yönü, kenar boşluğu ve JPEG kalitesi; EXIF yön bilgisi ve saydam görseller desteklenir.
- Üç seviyeli görsel sıkıştırma; metin ve sayfa yapısı korunur, çıktı büyürse orijinal boyut korunur. Büyük, maskeli ve saydam PDF görselleri değiştirilmez.
- AES-256 ile parolalı kopya kaydetme ve doğru parola ile korumalı PDF açma. Parolalar kalıcı kaydedilmez; özel çalışma/kurtarma kopyası parolasızdır ve yedeklemeye kapalıdır.
- Sayfayı PNG, tüm sayfaları PNG içeren ZIP, belge metnini UTF-8 TXT olarak dışa aktarma.
- Uygulamaya gömülü Latin metin modeliyle cihazda OCR; sonuç seçilebilir, kopyalanabilir ve TXT kaydedilebilir. Modeli sonradan indirme gerekmez. İnternet reklam ve rıza mesajları için kullanılır; PDF içeriği reklam isteğine eklenmez.
- Yazdırmada sayfa aralıkları, arka planda çıktı üretimi ve iptal desteği; aşırı uzun/geniş PDF sayfalarında bitmap bellek sınırı.

İşaretler ve görsel imza PDF sayfa içeriğine eklenir; başka okuyucularda görüntülenir. Uygulamadan çıkmadan önce geri alınabilir; kaydedilen PDF yeniden açıldığında bağımsız düzenlenebilir yorum nesneleri olarak sunulmaz. Mevcut PDF metnini değiştirme ve otomatik metin seçimine bağlı vurgulama bu sürümde yoktur. OCR çıktısının doğruluğu sayfa kalitesine bağlıdır; sonuç kullanıcı tarafından kontrol edilmelidir.

## Kontroller

`gradlew.bat testDebugUnitTest lintDebug assembleDebug` ile birim testleri, lint ve debug APK; açık Android emülatörü/cihazı ile `gradlew.bat connectedDebugAndroidTest` üzerinden gerçek PDF iş akışı testleri çalıştırılır.

## Önemli sınır
Bu pakette **PdfCraft'ın `pdfcraft-engine` / `pdfcraft-organize` API'leri henüz JNI'ye bağlanmış değildir**. Mevcut Rust modülü `lopdf` kullanır. PdfCraft upstream kaynaklarına bu ortamdan ağ erişimi sağlanamadığı için doğrulanmamış API çağrıları eklenmedi. Gerçek PdfCraft entegrasyonu tamamlandı olarak sunulmaz.

## Kurulum
1. Proje klasörünü Android Studio'da açın; proje adı `PevuPdf` olarak görünür.
2. Android SDK 36 ve JDK 17 veya üstü kullanın; Gradle senkronizasyonu yapın.
3. Android cihaz veya emülatörde çalıştırın.
4. İsteğe bağlı Rust JNI için `rust-bridge/build-android.sh` betiğini ve Android NDK'yı kullanın.

## Lisans
PdfCraft upstream: MIT OR Apache-2.0; kendi marka/logoları ayrı koşullara tabidir. Bu pakette upstream kaynak kodu veya Adobe varlıkları dağıtılmaz.

## Teknik kaynaklar

- [ML Kit: cihazda metin tanıma ve gömülü model](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- [PDFBox şifreleme API'si](https://pdfbox.apache.org/2.0/cookbook/encryption.html)

## Ana Sayfa reklamı

Google Mobile Ads 25.5.0 ve UMP 4.0.0 kullanılır. Pevu PDF’nin herkese açık uygulama ve reklam birimi kimlikleri `play-store/release.properties` dosyasında bulunur. Gerekirse `admob.properties.example` dosyasını `admob.properties` olarak kopyalayarak yerel olarak geçersiz kılın; yerel dosya Git’e eklenmez. Debug her zaman Google’ın resmi Native test birimini kullanır; release gerçek birimi kullanır. Kimlikler olmadan Play bundle üretimi engellenir.

Yalnızca Ana Sayfa’da, hızlı araçlar ile dosya listesi arasında Reklam etiketli kart vardır. Kart yüklenmezse boş alan bırakılmaz. UMP uygun reklam isteğine izin vermeden SDK başlatılmaz. Gerekli rıza mesajlarını AdMob Gizlilik ve mesajlaşma bölümünde yayımlayın; gerektiğinde Ayarlar’dan reklam gizlilik tercihleri yeniden açılabilir. Dosya adları veya PDF içeriği hedefleme verisi olarak gönderilmez.
