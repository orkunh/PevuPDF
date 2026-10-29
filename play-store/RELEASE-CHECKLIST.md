# Play Console yayını

Paket: `com.pevuPDF` — sürüm 0.12.0 (14), min Android 8, hedef SDK 36.
Geliştirici: Orkun Hoş — destek: orkunhos@gmail.com.
Gizlilik: https://pevu-pdf-privacy.orkunhos.chatgpt.site

## Yükleme
1. Play Console'da yeni uygulamayı Pevu PDF adıyla oluştur; varsayılan dili seç.
2. Play App Signing etkinleştir. İmzalı `release-final/Pevu-PDF-0.12.0-14.aab` dosyasını önce dahili teste yükle.
3. `LISTING.md` metinlerini, 512 px ikon, 1024 × 500 tanıtım görseli ve telefon ekran görüntülerini kullan.
4. Gizlilik URL'sini ve gerçek destek bilgilerini gir. Reklam: var (Ana Sayfa yerel reklam kartı). Reklam kimliği kullanımını reklam/pazarlama amacıyla beyan et. Uygulama erişimi: tüm işlevler girişsiz kullanılabilir. Hesap oluşturma yoktur.
5. İçerik derecelendirme anketini geliştirici olarak tamamla. Belge aracı kategorisi: Verimlilik. Çocuklara yönelik pazarlama yapılmıyor; hedef yaş gruplarını kendi dağıtım kararına göre seç.
6. Veri güvenliği bölümünü aşağıdaki SDK notuyla karşılaştırarak tamamla. Ülke/fiyat ve geliştirici kimlik doğrulamasını tamamla.
7. Console'daki ön lansman raporunu ve cihaz uyumluluğunu kontrol et. Hesap için kapalı test/üretim erişimi koşulu gösteriliyorsa Console'un istediği gerçek test sürecini tamamla.
8. `ALL-FILES-ACCESS.md` doğrultusunda geniş dosya erişimi beyanını ve gerekli işlev videosunu tamamla. Google onayı gerekir.
9. İncelemeye gönder. Mağaza yayını Google incelemesi ve hesap gereksinimleri tamamlanınca gerçekleşir.

## Veri güvenliği için teknik envanter
Uygulama hesabı veya belge yükleme sunucusu yoktur. Google Mobile Ads 25.5.0 ve UMP 4.0.0 vardır. Belge, not, görsel imza ve OCR içeriği yerel işlenir. Kaydetme, paylaşma ve yazdırma kullanıcı tarafından seçilen hedefe gider. Yerel son dosyalar ve kurtarma kopyası vardır; Android yedekleme kapalıdır. Reklam ve rıza mesajları için INTERNET ve ACCESS_NETWORK_STATE izinleri vardır; reklam SDK’sı AD_ID iznini de içerir.

**ML Kit 16.0.1:** Google'ın ML Kit Android veri açıklaması; tanılama/performans verileri, uygulama-cihaz bilgisi ve kurulum tanımlayıcıları dahil SDK verilerini tarif eder. SDK tanılamasını ağ erişimi bulunan bu sürümde de hesaba kat. Veri güvenliği formunda App info and performance / Diagnostics ve Device or other IDs kategorilerini Google'ın güncel SDK açıklamasına göre değerlendir; hizmet sağlayıcıya aktarımın paylaşım istisnasını ve amacı form tanımlarıyla eşleştir. Belge içeriğini toplanıyor olarak işaretleme: OCR yereldir. Zorunlu/isteğe bağlı, geçici işleme, şifreleme ve silme yanıtlarını doğrulamadan tahmin ederek doldurma.

Resmi açıklama: https://developers.google.com/ml-kit/android-data-disclosure

**Google Mobile Ads / UMP:** IP’den yaklaşık konum, uygulama/reklam etkileşimleri, tanılama ve cihaz/hesap kimlikleri reklam, analiz ve sahtekârlığı önleme amacıyla SDK tarafından işlenebilir/paylaşılabilir. Reklam kimliği Android’den sıfırlanabilir/silinebilir. Google SDK’sı TLS aktarımı kullanır. Veri güvenliği formunda Approximate location, App interactions, Diagnostics ve Device or other IDs kategorilerini gerçek yapılandırma ve Google açıklamasıyla eşleştir. Reklamlar için toplanan verileri “yalnız cihazda” veya “hiç veri yok” olarak beyan etme. Belge içeriği reklam isteğine verilmez.
https://developers.google.com/admob/android/privacy/play-data-disclosure

AdMob Gizlilik ve mesajlaşma bölümünde gerekli bölgesel mesajları (Avrupa düzenlemeleri ve uygulanabilir ABD eyaletleri gibi) yayımla. UMP gerekli kararı almadan reklam SDK’sı başlatılmaz; hata varsa uygulamanın PDF işlevleri kullanılmaya devam eder. Ayarlar’da gerektiğinde reklam gizlilik tercihleri sunulur. app-ads.txt yönlendirmesi için Play mağaza kaydındaki geliştirici web sitesi alanına kontrol ettiğin alan adını gir; o alan adının kökünde AdMob hesabındaki yetkili satırı yayımla. Mevcut gizlilik URL’sinin otomatik olarak app-ads.txt doğrulaması yaptığı varsayılmamalıdır.

## Anahtar ve kaynak güvenliği
`.signing/pevu-upload.p12` ve `.signing/pevu-upload.properties` yalnızca yereldedir. Bu iki dosyayı parola yöneticisi veya şifreli harici yedekte birlikte sakla. GitHub'a, mağaza görsellerine veya açık depoya yükleme. Anahtar kaybında Play Console upload-key reset süreci gerekir. `release-final/pevu-upload-certificate.pem` yalnızca açık sertifikadır.

## Doğrulananlar
Güncel sürümün test ve derleme sonuçları `VALIDATION.md` dosyasındadır. 303 Türkçe/İngilizce metin ve format parametreleri eşleşti. Android testleri dil kaynaklarını ve gerçek PDF paylaşımını da kapsar. Release derleme, lint (0 hata), imzalar, 64 bit ve 16 KB native hizalama kontrol sonuçları `VALIDATION.md` dosyasındadır. Lint uyarıları bağımlılık güncellemeleri, KTX önerileri, çoğul metin önerileri ve kullanılmayan Bouncy Castle TLS sınıflarını içerir.

Bu dosya Console'da tamamlanmış bir beyan veya Google onayı değildir.

Yetkili satır `play-store/app-ads.txt` dosyasında hazırdır. Bu dosyanın depoda bulunması veya gizlilik sitesinin yayında olması, AdMob app-ads.txt hesabında doğrulama yapıldığı anlamına gelmez.
