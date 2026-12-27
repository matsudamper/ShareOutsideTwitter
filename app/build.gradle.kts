import com.android.build.api.dsl.ApplicationBuildType
import com.google.firebase.appdistribution.gradle.firebaseAppDistribution
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION") // TODO: Remove once KTIJ-19369 is fixed
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.appdistribution)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.playPublisher)
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "net.matsudamper.shareoutside.bluebird"
    compileSdk {
        version = release(libs.versions.androidCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
        }
    }

    signingConfigs {
        create("release") {
            val storeFilePath = System.getenv("STORE_FILE")
            if (storeFilePath != null) {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("STORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
        val isCI = System.getenv("CI")?.toBoolean() == true
        if (isCI) {
            val debugKeystoreFile = System.getenv("DEBUG_KEYSTORE_FILE")?.let { rootProject.file(it) }
            if (debugKeystoreFile == null || !debugKeystoreFile.exists()) {
                error("CI では DEBUG_KEYSTORE_FILE に共通の debug keystore を指定する必要がある")
            }
            create("ci") {
                storeFile = debugKeystoreFile
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    defaultConfig {
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        versionCode = libs.versions.versionCode.get().toInt()
        versionName = libs.versions.versionName.get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
            firebaseAppDistribution {
                artifactType = "APK"
                serviceCredentialsFile = System.getenv("FIREBASE_SERVICE_CREDENTIALS_FILE")
            }
            buildValues(
                adMobApplicationID = System.getenv("ADMOB_APPLICATION_ID").orEmpty(),
            )
        }
        debug {
            val ciSigningConfig = signingConfigs.findByName("ci")
            if (ciSigningConfig != null) {
                signingConfig = ciSigningConfig
            }
            buildValues(
                adMobApplicationID = "ca-app-pub-3940256099942544~3347511713",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

fun ApplicationBuildType.buildValues(
    adMobApplicationID: String,
) {
    addManifestPlaceholders(
        mapOf(
            "ADMOB_APPLICATION_ID" to adMobApplicationID,
        ),
    )
}

play {
    val filePath = System.getenv("PLAY_STORE_PUBLISH_CREDENTIAL_FILE")
    if (filePath != null) {
        serviceAccountCredentials.set(
            file(filePath),
        )
    }

    track.set("beta")
    defaultToAppBundles.set(true)
}

dependencies {
    implementation(project(":compose"))

    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.gms.ads)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.add("-Xexplicit-api=strict")
    }
}

tasks.register("buildAndRelease") {
    dependsOn("bundleRelease", "publishReleaseBundle")
}

tasks.register("buildAndAppDistribution") {
    dependsOn("assembleRelease", "appDistributionUploadRelease")
}
