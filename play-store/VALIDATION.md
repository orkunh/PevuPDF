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
