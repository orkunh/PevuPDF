# 30 Ekim 2026 — 0.12.0 (14)

- Google Mobile Ads 25.5.0 ve UMP 4.0.0 entegrasyonu; Ana Sayfa’da tek Native kartı.
- Debug daima Google’ın resmi Native test birimini kullanır. Release Pevu PDF’nin kayıtlı birimini kullanır. Eksik/test kimlikle Play bundle oluşturulması engellenir.
- 11 JVM birim testi başarılı. 22 Android testi ve ayrı izin reddi testi geçti (toplam 23 Android kontrolü). Reklam etiketi/medya yerleşimi, gerçek PDF iş akışları ve test birimi koruması dahil.
- OCR ayrıca emülatörün Wi-Fi ve mobil verisi kapalıyken çalıştırıldı ve başarılı oldu. Ağ izinleri artık reklamlara gerektiği için eski “INTERNET izni yok” test varsayımı kaldırıldı.
- 303 İngilizce/Türkçe kaynak anahtarı ve format parametresi eşleşti.
- Yayımlanan UMP mesajı SDK tarafından alındı. Emülatörün bölgesi için SDK IABTCF_gdprApplies=0 döndürdü.
- Google test reklamı isteği “Unable to obtain a JavascriptEngine” yükleme hatası verdi. Gerçek reklam yaratıcı içeriğinin dolu kart görüntüsü bu test ortamında doğrulanamadı. Hata halinde kart/boş alan görünmediği ve PDF işlevlerinin kullanılabildiği doğrulandı. Canlı reklam birimine otomatik test isteği veya tıklama gönderilmedi.
- Google SDK’sı başlatılmadan ve istek yapılmadan UMP canRequestAds kontrol edilir. Rıza formu yüklenirken PDF’ye geçilirse form belge üzerinde sonradan açılmaz. Faaliyet kapanınca reklam nesnesi yok edilir.
- Reklamlı sürümün İngilizce/Türkçe gizlilik açıklaması yayımlandı: https://pevu-pdf-privacy.orkunhos.chatgpt.site/ . Önceki adres yeni adrese yönleniyor. Herkese açık erişim HTTP 200 ve güncel reklam açıklamasıyla kontrol edildi.

## Önceki sürümlerin kontrolleri

# 29 Ekim 2026 — 0.11.1 (13)

- Debug derleme ve 11 JVM birim testi başarılı.
- 20 Android enstrümantasyon testi başarılı. Harf başına ayrı Tj işlemleri artık aynı satırda birleştiriliyor.
- Türkçe yeni metnin 0/90/180/270 derece sayfalarda gerçek piksellerinin çizildiği doğrulandı; yalnızca metin çıkarımıyla yetinilmedi.
- Yeni fontun FontFile2 programının PDF içine gömüldüğü doğrulandı. Önceki ham içerik yazımı fontun ertelenmiş alt küme kuyruğunu çalıştırmıyordu; alt küme artık açıkça tamamlanıyor.
- Mutlak harf konumları, ölçeklenmiş ve döndürülmüş metin matrisleri; komşu satırın konumu, ikinci kez düzenleme, satır silme ve paylaşılan görsellerin korunması test edildi.
- Görsel kanıt: `docs/screenshots/text-line-fixed.png` (Android PdfRenderer çıktısı).
- Çeviri denetimi: 301 İngilizce/Türkçe anahtar ve format parametresi eşleşti.

- İzin reddi kontrolü ayrıca geçti: toplam 21 Android kontrolü.
- 0.11.1 imzalı APK/AAB üretildi. APK ve AAB imzaları, bundletool validate, 64 bit ve 16 KB native uyumluluk denetimleri başarılı.
- Release lint: 0 hata, 37 uyarı.
- İmzalı release uygulaması test emülatörüne kuruldu. Arayüzde parçalı harfler tek satır olarak seçildi; “Broken letters” metni “Fixed text” olarak değiştirilip gerçekten görüntülendi. Yanındaki “Keep next line” satırı korundu. Kanıt: `docs/screenshots/text-line-release.png`.

## Önceki sürümün kontrolleri (0.11.0)

# 29 Ekim 2026 — 0.11.0 (12)

- Paket: `com.pevuPDF`; Pevu PDF; minSdk 26, targetSdk 36.
- Debug derleme ve 11 JVM birim testi başarılı.
- API 37 emülatöründe 18 Android testi başarılı; izin reddedildikten sonra ayrıca 1 erişim reddi testi başarılı.
- Yeni testler: hiç açılmamış PDF’nin cihaz taramasında bulunması; salt okunur content URI üzerinden açma; izinsiz taramanın boş dönmesi ve sağlayıcının erişimi reddetmesi; yol geçişi/özel klasör sınırları; Türkçe mevcut metin değişimi; dört sayfa döndürmesinde sonraki metin konumunun korunması; görseli değiştirme ve tek kullanımını silmenin paylaşılan diğer görselleri etkilememesi.
- Android testleri doğrudan adb instrumentation ile çalıştırıldı. Çevrimdışı Gradle UTP çalıştırıcısının `gradle-work-action:32.4.1` paketi önbellekte bulunmadığı için Gradle connectedDebugAndroidTest komutu kullanılmadı.
- 301 İngilizce/Türkçe kaynak anahtarı ve biçim parametresi eşleşti. Uygulama cihaz dilini izler; dil seçici eklenmedi.
- Gizlilik politikası v2 yayımlandı; isteğe bağlı geniş dosya erişimi ve yerel PDF dizini açıklandı. Aynı HTML uygulama içine çevrimdışı varlık olarak alındı.
- İmzalı APK/AAB üretimi başarılı. APK v2 ve AAB JAR imzası doğrulandı; Google bundletool validate başarılı. Her paketteki 6 native kitaplık için 64 bit ve 16 KB hizalama denetimi başarılı.
- Release lint: 0 hata, 37 uyarı. Uyarılar arasında kısıtlı geniş dosya erişimi beyanı, bağımlılık/modernizasyon ve çeviri çoğul önerileri bulunur. Geniş dosya erişimi için Play Console beyanı ayrıca gerekir.
- İçerik seçim kutusunun metnin üzerine yerleştiği ve seçilen metnin düzenleme alanının görünür olduğu emülatörde doğrulandı. Ekran görüntüsü: `docs/screenshots/content-editor-en.png`.
- Son imzalı release APK emülatöre kuruldu; soğuk açılış başarılı. Cihaz taramasındaki PDF açıldı, mevcut metin düzenlemesi uygulandı ve geri alma etkinleşti.

## Test çalıştırma

Test APK’larını yalnızca test emülatörüne kurun. İzinli test grubu öncesi:
`adb -s emulator-5554 shell appops set --uid com.pevuPDF MANAGE_EXTERNAL_STORAGE allow`
`adb -s emulator-5554 shell am instrument -w -e notClass com.pevuPDF.DevicePdfDeniedTest com.pevuPDF.test/androidx.test.runner.AndroidJUnitRunner`

Önceki test süreci tamamlandıktan sonra izinsiz grup:
`adb -s emulator-5554 shell appops set --uid com.pevuPDF MANAGE_EXTERNAL_STORAGE deny`
`adb -s emulator-5554 shell am instrument -w -e class com.pevuPDF.DevicePdfDeniedTest com.pevuPDF.test/androidx.test.runner.AndroidJUnitRunner`

## Sınırlar

Android uygulama özel alanları taranamaz. Form XObject gruplarının içeriği ve dikey yazılar henüz düzenlenmez. Tarama yazısı görseldir; OCR metin çıkartır, görseli otomatik düzenlenebilir paragraf yapmaz. Yeni metin sistem fontuyla gömülür ve mevcut alana sığdırılır; özgün fontun birebir korunması garanti edilmez. İşlemler çalışma kopyasında yapılır, dışa aktarmak için Farklı kaydet kullanılır.

Google Play’in geniş dosya erişimi beyanı, hesap koşulları, ön lansman testi ve mağaza incelemesi ayrıca tamamlanmalıdır.
