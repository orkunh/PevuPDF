import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseMetadata = Properties().apply {
    rootProject.file("play-store/release.properties").reader(Charsets.UTF_8).use { load(it) }
}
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
        versionCode = 13
        versionName = "0.11.1"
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
        release {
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

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
