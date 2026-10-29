-keep class com.pevuPDF.PdfCraftNative { native <methods>; }
-keep class com.tom_roush.pdfbox.** { *; }
-dontwarn com.gemalto.jp2.**
-dontwarn org.bouncycastle.**
-dontwarn javax.xml.**

# Ads transitively brings WorkManager 2.7 / Room 2.2.5. Room constructs the
# generated database by name and its no-arg constructor must survive R8 full mode.
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
