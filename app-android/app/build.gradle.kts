plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// L'APK precedente (il sito a schermo intero) usava numeri bassi: si parte da 1000 per installarsi sopra.
val numero = 1000 + (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    testOptions { unitTests.isIncludeAndroidResources = true }
    namespace = "app.atelier.wardrobe"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "app.atelier.wardrobe"
        minSdk = 28
        targetSdk = 37
        versionCode = numero
        versionName = "2.0.$numero"
    }

    // Chiave fissa e non segreta, la stessa dell'APK precedente: fuori dagli store serve solo ad aggiornare sopra.
    signingConfigs {
        create("fissa") {
            storeFile = rootProject.file("atelier-personal.keystore")
            storePassword = "atelier-personal"
            keyAlias = "atelier"
            keyPassword = "atelier-personal"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("fissa") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("fissa")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
    androidResources { localeFilters += listOf("it") }
    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }
}

// Le foto delle schermate si fanno solo su richiesta: -Pfoto=cartella
tasks.withType<Test>().configureEach { providers.gradleProperty("foto").orNull?.let { systemProperty("foto", it) } }

dependencies {
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.core.ktx)
    implementation(libs.glance.appwidget)
    implementation(libs.mlkit.scontorno)
    implementation(libs.play.services.base)
    // Glance porta una versione vecchia, che nell'APK ridotto fa chiudere l'app all'avvio.
    implementation(libs.work.runtime)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
