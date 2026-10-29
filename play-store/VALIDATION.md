# 29 Ekim 2026 doğrulaması

- Paket kimliği: `com.pevuPDF`; görünür ad: Pevu PDF.
- Sürüm 0.10.1 / 11; targetSdk 36, minSdk 26.
- Birim testleri: 11 başarılı.
- Android enstrümantasyon testleri: 14 başarılı (API 37 test emülatörü). Dil kaynakları, format parametreleri ve gerçek tekli/çoklu PDF paylaşımı dahil.
- 282 Türkçe/İngilizce kaynağın anahtarları ve format parametreleri eşleşti. Eski uygulama dili tercihlerinin temizlenmesi ve cihaz diline dönüşü test edildi.
- İmzalı 0.10.0 sürümünden 0.10.1 sürümüne yükseltildi; eski uygulama dili geçersiz kılması temizlendi. Test cihazı dili tr-TR yapılınca arayüz Türkçe oldu ve uygulama dili listesi boş kaldı. Cihaz dili test sonunda en-US olarak geri alındı.
- İngilizce yüzde 150 yazı boyutu görsel kontrolü tamamlandı. Ekran görüntüleri `docs/screenshots` altındadır.
- Release APK ve AAB derlemeleri başarılı; upload anahtarıyla imzalı.
- APK v2 ve AAB JAR imza doğrulaması başarılı.
- Her pakette 6 native kütüphane; 64 bit karşılıklar ve 16 KB ELF/ZIP hizalama başarılı.
- Bundletool doğrulaması başarılı. Bundle config içinde LANGUAGE split devre dışı (`negate: true`): iki dilin kaynakları çevrimdışı cihaz dili takibi için birlikte dağıtılır.
- Release APK test emülatörüne kuruldu; soğuk açılış başarılı, AndroidRuntime çökme kaydı yok.
- Lint: 0 hata, 37 uyarı. Güncel bağımlılık, KTX ve çoğul metin önerileri ağırlıklıdır. Bouncy Castle içindeki kullanılmayan TLS sınıfları için uyarı vardır; uygulamada INTERNET izni yoktur.
- Gizlilik politikası herkese açık yayımlandı; uygulama içinde çevrimdışı kopyası da bulunur.

Google Play ön lansman cihaz testi ve mağaza incelemesi Console'a AAB yüklendikten sonra tamamlanır.

