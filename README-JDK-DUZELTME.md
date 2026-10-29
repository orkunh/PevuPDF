# Pevu PDF — derleme ortamı

Gradle 9.6.1, AGP 9.4.1, Kotlin/Compose 2.4.21 ve Android SDK 36 kullanılır. Java/Kotlin bytecode hedefi 17; Android Studio JBR 25 ile debug ve imzalı release doğrulanmıştır.

Android Studio > Settings > Build Tools > Gradle bölümünde güncel gömülü JBR seçilebilir. SDK yolu yerel local.properties dosyasında tutulur ve GitHub'a aktarılmaz.

Release için .signing/pevu-upload.properties ile upload anahtarı gerekir; anahtar kaynak koduna dahil değildir.
