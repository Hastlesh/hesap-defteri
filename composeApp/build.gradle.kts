import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    // iPhone: derleme yalnız Mac'te (bulut Mac / GitHub Actions macOS) yapılır
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework { baseName = "ComposeApp"; isStatic = true }
    }
    // Yalnız bilgisayarda ekran görüntüsü almak için (test): ./gradlew :composeApp:ekranlar
    jvm("masaustu")
    sourceSets {
        val masaustuMain by getting {
            dependencies { implementation(compose.desktop.currentOs) }
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
            // Reklam: AdMob (ana sekmelerde alt şerit; tam ekran yalnız deneme sonunda, 10 dk'da bir)
            implementation("com.google.android.gms:play-services-ads:23.6.0")
        }
    }
}

compose.resources { packageOfResClass = "com.celikgames.hesapdefteri.kaynak" }

// Ekran görüntüsü üretici (masaüstü, başsız): çıktı ekran/ klasörü
tasks.register<JavaExec>("ekranlar") {
    val derleme = kotlin.targets.getByName("masaustu").compilations.getByName("main")
    dependsOn(derleme.compileTaskProvider, "masaustuProcessResources")
    classpath = files(derleme.output.allOutputs, configurations.getByName("masaustuRuntimeClasspath"))
    mainClass.set("com.celikgames.hesapdefteri.EkranlarKt")
    workingDir = rootProject.projectDir
    args = listOf(project.findProperty("senaryo")?.toString() ?: "hepsi")
}

// İmza anahtarı yalnız bu bilgisayarda (depoya girmez); yoksa yayın derlemesi imzasız kalır
val sifreDosya = rootProject.file("imza/imza_sifre.txt")
val sifre = if (sifreDosya.exists()) sifreDosya.readText().trim() else ""

android {
    namespace = "com.celikgames.hesapdefteri"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.celikgames.hesapdefteri"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        // AdMob "Hesap Defteri" (Android, Celik Games, 2026-12-05): yalnız şerit "Ana ekran serit" (tam ekran reklam yok).
        // Deneme (debug) derlemesinde Google'ın TEST birimleri — kendi reklamına tıklamak hesabı kapattırır.
        buildConfigField("boolean", "REKLAM_TEST", "false")
        buildConfigField("String", "SERIT_BIRIMI", "\"ca-app-pub-6396011409934303/1047899800\"")
        buildConfigField("String", "GECIS_BIRIMI", "\"\"")
        manifestPlaceholders["admobUygulama"] = "ca-app-pub-6396011409934303~3246862743"
    }
    buildFeatures { buildConfig = true }
    signingConfigs {
        create("yayin") {
            storeFile = rootProject.file("imza/imza.jks")
            storePassword = sifre
            keyAlias = "hesapdefteri"
            keyPassword = sifre
        }
    }
    buildTypes {
        getByName("release") {
            if (sifre.isNotEmpty()) signingConfig = signingConfigs.getByName("yayin")
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["uygAd"] = "Hesap Defteri"
        }
        getByName("debug") {
            applicationIdSuffix = ".deneme"; versionNameSuffix = "-deneme"; manifestPlaceholders["uygAd"] = "Hesap Defteri K"
            buildConfigField("boolean", "REKLAM_TEST", "true")
            manifestPlaceholders["admobUygulama"] = "ca-app-pub-3940256099942544~3347511713"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = false; checkReleaseBuilds = false }
}
