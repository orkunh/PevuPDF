# 29 Ekim 2026 doğrulaması

- Paket kimliği: `com.pevuPDF`; görünür ad: Pevu PDF.
- Sürüm 0.9.0 / 9; targetSdk 36, minSdk 26.
- Birim testleri: 11 başarılı.
- Android enstrümantasyon testleri: 8 başarılı (API 37 test emülatörü).
- Release APK ve AAB derlemeleri başarılı; upload anahtarıyla imzalı.
- APK v2 ve AAB JAR imza doğrulaması başarılı.
- Her pakette 6 native kütüphane; 64 bit karşılıklar ve 16 KB ELF/ZIP hizalama başarılı.
- Release APK test emülatörüne kuruldu; soğuk açılış başarılı, AndroidRuntime çökme kaydı yok.
- Lint: 0 hata, 26 uyarı. Güncel bağımlılık ve KTX önerileri ağırlıklıdır. Bouncy Castle içindeki kullanılmayan TLS sınıfları için uyarı vardır; uygulamada INTERNET izni yoktur.
- Gizlilik politikası herkese açık yayımlandı; uygulama içinde çevrimdışı kopyası da bulunur.

Google Play ön lansman cihaz testi ve mağaza incelemesi Console'a AAB yüklendikten sonra tamamlanır.
