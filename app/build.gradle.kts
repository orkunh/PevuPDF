import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseMetadata = Properties().apply {
    rootProject.file("play-store/release.properties").reader(Charsets.UTF_8).use { load(it) }
}
// AdMob identifiers are public, but kept in a local configuration to avoid mixing apps.
val adsProperties = Properties().apply {
    val config = rootProject.file("admob.properties")
    if (config.isFile) config.reader(Charsets.UTF_8).use { load(it) }
}
val adsAppId = adsProperties.getProperty("appId", releaseMetadata.getProperty("admobAppId", "")).trim()
val adsNativeId = adsProperties.getProperty("homeNativeAdUnitId", releaseMetadata.getProperty("homeNativeAdUnitId", "")).trim()
val hasLiveAds = adsAppId.matches(Regex("ca-app-pub-[0-9]{16}~[0-9]{10}")) &&
    adsNativeId.matches(Regex("ca-app-pub-[0-9]{16}/[0-9]{10}")) &&
    adsAppId.substringBefore('~') == adsNativeId.substringBefore('/') &&
    !adsAppId.contains("3940256099942544")
val sampleAppId = "ca-app-pub-3940256099942544~3347511713"
val sampleNativeId = "ca-app-pub-3940256099942544/2247696110"

val uploadPropertiesFile = rootProject.file(".signing/pevu-upload.properties")
val uploadProperties = Properties().apply {
    if (uploadPropertiesFile.isFile) uploadPropertiesFile.inputStream().use { load(it) }
}
val hasUploadSigning = listOf("storeFile", "storePassword", "keyAlias", "keyPassword").all { !uploadProperties.getProperty(it).isNullOrBlank() }
fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.pevuPDF"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pevuPDF"
        minSdk = 26
        targetSdk = 36
        versionCode = 14
        versionName = "0.12.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "DEVELOPER_NAME", quoted(releaseMetadata.getProperty("developerName")))
        buildConfigField("String", "SUPPORT_EMAIL", quoted(releaseMetadata.getProperty("supportEmail")))
        buildConfigField("String", "PRIVACY_POLICY_URL", quoted(releaseMetadata.getProperty("privacyUrl")))
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    if (hasUploadSigning) signingConfigs.create("playUpload") {
        storeFile = rootProject.file(".signing/" + uploadProperties.getProperty("storeFile"))
        storePassword = uploadProperties.getProperty("storePassword")
        keyAlias = uploadProperties.getProperty("keyAlias")
        keyPassword = uploadProperties.getProperty("keyPassword")
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = if (hasLiveAds) adsAppId else sampleAppId
            buildConfigField("boolean", "ADS_ENABLED", "true")
            buildConfigField("String", "HOME_NATIVE_AD_UNIT_ID", quoted(sampleNativeId))
        }
        release {
            manifestPlaceholders["admobAppId"] = if (hasLiveAds) adsAppId else sampleAppId
            buildConfigField("boolean", "ADS_ENABLED", hasLiveAds.toString())
            buildConfigField("String", "HOME_NATIVE_AD_UNIT_ID", quoted(if (hasLiveAds) adsNativeId else ""))
            if (hasUploadSigning) signingConfig = signingConfigs.getByName("playUpload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    // Both supported languages must be available offline after a Play install.
    bundle { language { enableSplit = false } }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    sourceSets.getByName("main").assets.srcDir(rootProject.file("play-store/site/dist"))
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst { check(hasUploadSigning) { "Play release requires the local .signing/pevu-upload.properties upload key configuration." } }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}

// Never accidentally submit a monetization build using sample or missing identifiers.
tasks.matching { it.name == "bundleRelease" }.configureEach {
    doFirst { check(hasLiveAds) { "Set appId and homeNativeAdUnitId in admob.properties before building the Play bundle." } }
}
