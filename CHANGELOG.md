## 0.12.0 (14)
- Ana Sayfa’da Reklam etiketli AdMob Native kartı; yüklenmezse boş alan gösterilmez.
- UMP ile bölgesel rıza kontrolü, gerektiğinde Ayarlar’dan gizlilik tercihlerini yeniden açma.
- Test derlemesinde resmi Google test reklam birimi; yayın sürümünde Pevu PDF birimi.
- Reklam SDK’sı veri uygulamaları ve Play beyanları için gizlilik sayfası güncellendi.

## 0.11.1 (13)
- Ayrı PDF metin operatörlerindeki bitişik harfler satır olarak birlikte seçilir ve düzenlenir.
- Yeni metnin görünmemesine yol açan eksik font gömme düzeltildi; font alt kümesi açıkça tamamlanır.
- Çizilen genişlik ve metin konumu ilerlemesi ayrıldı; tekrar düzenlemede satır tek harf boyutuna küçülmez.
- Türkçe karakterlerin gerçekten çizilmesi, dört sayfa döndürmesi, mutlak harf konumları ve komşu satırın korunması için regresyon testleri eklendi.

## 0.11.0 (12)
- İsteğe bağlı cihaz PDF taraması; paylaşılan birimler, izin gerekçesi ve Android dosya erişimi ekranı.
- Ana Sayfa/Dosyalar içinde tüm erişilebilir PDF’ler; favoriler, yenileme, gerçek açılma ve değiştirilme tarihi ayrımı.
- Metin/görsel nesnesi seçme; mevcut metni değiştirme, görsel yenileme/silme. Gerçek içerik operatörleri güncellenir; geri alma ve çalışma kopyası korunur.
- Eski PDFBox renk ve Compose yönlü ikon API uyarıları giderildi.
- Gizlilik sayfası ve Play izin beyanı güncellendi.

# 0.10.1

- Uygulama dili seçicisi kaldırıldı; dil doğrudan cihaz ayarlarından alınır.
- Önceki sürümde kaydedilen dil tercihi ve Android uygulama dili geçersiz kılması temizlenir.
- Android uygulama dili listesine özel seçim kaydı sunulmaz.

# Değişiklik Günlüğü

## 0.9.0 — 29 Ekim 2026

- Yeni marka: Pevu PDF; katlanmış sayfa/P monogramlı adaptif ve tek renk ikon; uygulama içi ad tek kaynakta.
- Oturum kurtarma: son belge sürümü, değişiklik durumu ve son açık sayfa atomik özel dosyalarla korunur.
- Görsellerden PDF, EXIF yönü, görsel sıralama ve A4/kalite/kenar boşluğu seçenekleri.
- Resim odaklı üç kademeli sıkıştırma, parolalı kopya kaydetme ve parola ile açma.
- PNG, PNG/ZIP ve UTF-8 metin dışa aktarma; cihazda gömülü modelle OCR, metin kopyalama/kaydetme.
- Yazdırma sayfa aralıkları ve iptal desteği; bitmap boyutu sınırı; açık dosyaya yazmada hedefi kısaltma.
- Android 12+ yedekleme/aktarım kapatıldı; birleşik manifestten internet izni kaldırıldı.
- 11 birim testi ve 7 Android PDF iş akışı testi başarılı.

## 0.8.0 — 29 Ekim 2026

- Acrobat tarzı belge odaklı gezinme: üç alt sekme, üstten ayarlar, kırmızı/gri palet, dosya arama ve liste/ızgara.
- PDF ekranında etiketli Düzenle, Yorum, İmzala, Sayfalar çubuğu; üstte arama/paylaşma, geri al/ileri al.
- 20 adımlı oturum geçmişi, kaydedilen sürüm takibi ve yeni düzenlemede ileri alma geçmişinin temizlenmesi.
- Basılı tutup sürükleyerek sayfa sıralama, çoklu seçim, toplu döndürme/silme/ayırma ve konum girerek taşıma.
- PDF metninde arama ve sonuçtan sayfaya gitme.
- Çizim, elle vurgulama, altını çizme, Türkçe metin notu ve boyutlandırılabilir/yerleştirilebilir görsel imza.
- Döndürülmüş ve kırpılmış sayfalara uygun işaret koordinatları; sıralamada miras alınan sayfa kaynaklarının korunması.
- Beş geometri/seçim birim testi ve üç gerçek Android PDF iş akışı testi eklendi.

## 0.7.0 — Aşama 1 (derlenmemiş kaynak; derleme kullanıcı tarafında yapılacak)
### Eklendi
- Jetpack Compose + Material 3 arayüzü, açık/koyu/sistem teması (palet: #E53935, #202124, #F5F6F8, #FFFFFF).
- MVVM + Repository mimarisi (`AppViewModel`, `PdfRepository`, `RecentStore`), StateFlow, coroutine.
- Ana Sayfa, Dosyalar (arama, favoriler), Araçlar, Ayarlar ekranları; alt gezinme.
- PDF görüntüleyici: tembel yüklenen sayfalar (LazyColumn), LRU bitmap önbelleği, çimdikle yakınlaştırma,
  yakınlaştır/uzaklaştır/sığdır, sayfa numarası, küçük resim paneli, sayfaya git, tam ekran, paylaşma, yazdırma.
- Sayfa işlemleri: döndür, sil, sayfayı ayır (yeni PDF), PDF ekle, PDF birleştirme (çoklu seçim), farklı kaydet.
- Son kullanılanlar: önizleme, boyut, tarih, favori, yeniden adlandırma, listeden kaldırma.
- FileProvider, ACTION_VIEW (application/pdf) desteği.
### Değişti
- Belge artık tamamen `ByteArray` olarak belleğe alınmıyor; akışla çalışma kopyasına yazılıyor, PDFBox temp-file modu kullanılıyor.
- Orijinal dosya hiçbir zaman değiştirilmez; yalnızca "Farklı kaydet".
- Rust: panik yakalama (`catch_unwind`), miras alınan `/Rotate` çözümü, şifreli PDF'de native yoldan çıkış.
- JNI sarmalayıcı her `Throwable`'ı yakalar; hata durumunda PDFBox'a düşülür.
- Release: R8 küçültme, imzasız APK çıktısı.
### Henüz yok (arayüzde "Yakında" olarak işaretli)
Sıkıştırma, dönüştürme, imza, parola/şifreleme, OCR, belge içi metin arama, metin/çizim/şekil/görsel ekleme,
sayfa sıralama, PDF bölme, PdfCraft upstream entegrasyonu.
# 0.10.0

- CepRapor karşılaştırmasıyla Türkçe/İngilizce kaynak sistemi ve uygulama dili seçimi eklendi.
- İşlem, hata, sayfa ve OCR mesajları dahil 285 metin yerelleştirildi; tarih ve dosya adı sıralaması seçilen dili izler.
- Kaydırılabilir ayarlar; çevrimdışı kullanım rehberi, destek e-postası, hakkında, değerlendirme ve mağaza güncelleme bağlantıları eklendi.
- Başka uygulamalardan tek veya çoklu PDF paylaşımı kabul edilir.
- Dosya ızgarası tablet genişliğine ve büyük yazıya uyarlanır; düzenleme araç çubuğu yatay kaydırılabilir.
- Dil kaynaklarının eşitliği ve format parametreleri için otomatik kontrol, Android dil ve paylaşım testleri eklendi.
