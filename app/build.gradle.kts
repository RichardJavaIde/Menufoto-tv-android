import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Datos de la llave de firma: se leen de keystore.properties (raíz del proyecto).
// Ese archivo NO va a git (.gitignore); la plantilla es keystore.properties.example.
// Si no existe, todo compila igual, pero la APK release sale SIN firmar.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKey = !keystoreProps.isEmpty

android {
    namespace = "menufoto.tv"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "menufoto.tv"
        minSdk = 23
        targetSdk = 37
        // versionCode: número interno; SUBIRLO en cada APK nueva (2, 3…) o Android no la instala encima.
        // versionName: la versión que ve la gente (aparece en la pantalla de configuración).
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Firma con la llave de MenuFoto (llaves/menufoto-tv.jks), nunca con la de depuración
            if (hasReleaseKey) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}