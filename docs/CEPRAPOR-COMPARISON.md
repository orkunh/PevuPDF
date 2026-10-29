# CepRapor karşılaştırması — 0.10.1

CepRapor kaynakları ve son inceleme notları okunarak Pevu PDF için uygun davranışlar uyarlandı.

| Alan | CepRapor | Pevu PDF 0.10.1 |
|---|---|---|
| Dil kaynakları | 14 dil kaynağı ve yerleşim yardımcıları | 282 metin için eksiksiz Türkçe ve İngilizce kaynaklar; diğer cihaz dillerinde İngilizce fallback |
| Dil seçimi | Cihaz diline göre kaynak seçimi | Cihaz dilini otomatik izler; uygulamada veya Android uygulama dili listesinde seçim sunulmaz; eski tercihler temizlenir |
| Tarih ve sıralama | Locale uyarlamaları | Tarihler cihaz diline göre biçimlenir; dosya adı sıralaması locale Collator kullanır |
| Büyük yazı ve tablet | LocaleLayoutTuner ve cihaz profilleri | Izgara sütunları genişlik/yazı boyutuna uyar; ayarlar ve uzun düzenleme araçları kaydırılabilir |
| Rehber | OnboardingActivity / kullanım rehberi | Açma, düzenleme, kaydetme, parola ve OCR için çevrimdışı rehber |
| Destek ve hakkında | Ayarlar üzerinden erişim | E-posta taslağı, sürüm bilgisi, geliştirici ve kullanılan kütüphane bilgisi |
| Mağaza | Değerlendirme ve güncelleme akışları | Kullanıcının dokunmasıyla Google Play sayfasına yönlendirme; mağaza uygulaması yoksa web |
| Paylaşma | Rapor paylaşımı | PDF kabul eden Paylaş hedefi; birden fazla PDF paylaşımında birleştirme |
| Yayın | SDK 36 ve native paket kontrolleri | SDK 36, imzalı APK/AAB, aynı 16 KB/64 bit kontrolleri |

CepRapor araçları körlemesine kopyalanmadı: reklam rızası, donanım testi izinleri ve cihaz tanılama ekranları PDF uygulamasının işlevi değildir. Play Core ile otomatik mağaza güncellemesi veya otomatik değerlendirme istemi eklenmedi; mağaza sayfasını kullanıcı açar.

Pevu PDF bu sürümde 14 dilde çevrilmiş olarak sunulmaz. Türkçe ve İngilizce dışındaki 12 dil için tam çeviri ve cihaz üzerinde yerleşim incelemesi ayrı bir yerelleştirme çalışması gerektirir. OCR modeli Latin yazısını destekler; arayüz dili değiştirmek başka OCR modelleri eklemez.

Doğrulama komutu: `python tools/check_localization.py`. Kanonik statik çeviriler `tools/translations.tsv`, ek ayar/rehber metinleri `res/values*/features.xml` altındadır.
