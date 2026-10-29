# Play Console yayını

Paket: `com.pevuPDF` — sürüm 0.11.0 (12), min Android 8, hedef SDK 36.
Geliştirici: Orkun Hoş — destek: orkunhos@gmail.com.
Gizlilik: https://pevu-pdf-privacy.calm-boar-0256.chatgpt.site

## Yükleme
1. Play Console'da yeni uygulamayı Pevu PDF adıyla oluştur; varsayılan dili seç.
2. Play App Signing etkinleştir. İmzalı `release-final/Pevu-PDF-0.11.0-12.aab` dosyasını önce dahili teste yükle.
3. `LISTING.md` metinlerini, 512 px ikon, 1024 × 500 tanıtım görseli ve telefon ekran görüntülerini kullan.
4. Gizlilik URL'sini ve gerçek destek bilgilerini gir. Reklam: yok. Uygulama erişimi: tüm işlevler girişsiz kullanılabilir. Hesap oluşturma yoktur.
5. İçerik derecelendirme anketini geliştirici olarak tamamla. Belge aracı kategorisi: Verimlilik. Çocuklara yönelik pazarlama yapılmıyor; hedef yaş gruplarını kendi dağıtım kararına göre seç.
6. Veri güvenliği bölümünü aşağıdaki SDK notuyla karşılaştırarak tamamla. Ülke/fiyat ve geliştirici kimlik doğrulamasını tamamla.
7. Console'daki ön lansman raporunu ve cihaz uyumluluğunu kontrol et. Hesap için kapalı test/üretim erişimi koşulu gösteriliyorsa Console'un istediği gerçek test sürecini tamamla.
8. `ALL-FILES-ACCESS.md` doğrultusunda geniş dosya erişimi beyanını ve gerekli işlev videosunu tamamla. Google onayı gerekir.
9. İncelemeye gönder. Mağaza yayını Google incelemesi ve hesap gereksinimleri tamamlanınca gerçekleşir.

## Veri güvenliği için teknik envanter
Uygulama hesabı, reklam SDK'sı, analiz SDK'sı veya belge yükleme sunucusu yoktur. Belge, not, görsel imza ve OCR içeriği yerel işlenir. Kaydetme, paylaşma ve yazdırma kullanıcı tarafından seçilen hedefe gider. Yerel son dosyalar ve kurtarma kopyası vardır; Android yedekleme kapalıdır. INTERNET izni yoktur.

**ML Kit 16.0.1:** Google'ın ML Kit Android veri açıklaması; tanılama/performans verileri, uygulama-cihaz bilgisi ve kurulum tanımlayıcıları dahil SDK verilerini tarif eder. Uygulamada INTERNET izni olmaması tek başına tüm SDK/sistem bileşenleri için “hiç veri toplanmaz” beyanını doğrulamaz. Veri güvenliği formunda App info and performance / Diagnostics ve Device or other IDs kategorilerini Google'ın güncel SDK açıklamasına göre değerlendir; hizmet sağlayıcıya aktarımın paylaşım istisnasını ve amacı form tanımlarıyla eşleştir. Belge içeriğini toplanıyor olarak işaretleme: OCR yereldir. Zorunlu/isteğe bağlı, geçici işleme, şifreleme ve silme yanıtlarını doğrulamadan tahmin ederek doldurma.

Resmi açıklama: https://developers.google.com/ml-kit/android-data-disclosure

## Anahtar ve kaynak güvenliği
`.signing/pevu-upload.p12` ve `.signing/pevu-upload.properties` yalnızca yereldedir. Bu iki dosyayı parola yöneticisi veya şifreli harici yedekte birlikte sakla. GitHub'a, mağaza görsellerine veya açık depoya yükleme. Anahtar kaybında Play Console upload-key reset süreci gerekir. `release-final/pevu-upload-certificate.pem` yalnızca açık sertifikadır.

## Doğrulananlar
Güncel sürümün test ve derleme sonuçları `VALIDATION.md` dosyasındadır. 301 Türkçe/İngilizce metin ve format parametreleri eşleşti. Android testleri dil kaynaklarını ve gerçek PDF paylaşımını da kapsar. Release derleme, lint (0 hata), imzalar, 64 bit ve 16 KB native hizalama kontrol sonuçları `VALIDATION.md` dosyasındadır. Lint uyarıları bağımlılık güncellemeleri, KTX önerileri, çoğul metin önerileri ve ağ izni olmayan uygulamada kullanılmayan Bouncy Castle TLS sınıflarını içerir.

Bu dosya Console'da tamamlanmış bir beyan veya Google onayı değildir.
