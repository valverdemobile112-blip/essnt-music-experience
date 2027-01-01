plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.secrets)
    alias(libs.plugins.google.services)
}

// El sitio de reCAPTCHA Enterprise de Firebase App Check vive en un único lugar:
// firebase-applet-config.json. Esta tarea lo convierte en el recurso string que lee la app,
// de modo que la validación de seguridad de VIBE AI funcione sin tocar el código de Kotlin.
val appCheckResDir = layout.buildDirectory.dir("generated/res/appcheck")

val syncAppCheckSiteKey = tasks.register("syncAppCheckSiteKey") {
    description = "Genera el recurso string recaptcha_site_key desde firebase-applet-config.json"
    val configFile = rootProject.file("firebase-applet-config.json")
    inputs.file(configFile).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(appCheckResDir)
    doLast {
        val raw = if (configFile.exists()) configFile.readText() else ""
        val siteKey = Regex("\"recaptchaSiteKey\"\\s*:\\s*\"([^\"]*)\"")
            .find(raw)?.groupValues?.get(1).orEmpty()
        val outDir = appCheckResDir.get().asFile
        outDir.mkdirs()
        File(outDir, "values.xml").writeText(
            """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="recaptcha_site_key" translatable="false">$siteKey</string>
</resources>
"""
        )
    }
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.essntmusic.xqkwmr"
        minSdk = 24
        targetSdk = 36
        versionCode = 2000
        versionName = "20.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debugConfig")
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

    sourceSets {
        getByName("main") {
            res.srcDir(appCheckResDir)
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.named("preBuild") { dependsOn(syncAppCheckSiteKey) }

secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("SUPABASE_.*")
    ignoreList.add("VITE_.*")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.appcheck.recaptcha)
    implementation(libs.firebase.appcheck.debug)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation("androidx.media:media:1.7.0")

    testImplementation("junit:junit:4.13.2")
    debugImplementation(libs.androidx.compose.ui.tooling)
}
