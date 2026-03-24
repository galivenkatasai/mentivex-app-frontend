import java.util.Properties
import java.io.FileInputStream
import java.util.Locale

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.simats.mentivex"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.simats.mentivex"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation(libs.androidx.exifinterface)
    implementation(libs.ucrop)
    
    // Jitsi Video Calling SDK
    implementation("org.jitsi.react:jitsi-meet-sdk:10.2.1") { 
        isTransitive = true 
    }
    
    // Google Play Billing Library
    implementation("com.android.billingclient:billing-ktx:6.2.0")
}

tasks.register("adbReverse") {
    doLast {
        try {
            val localPropertiesFile = rootProject.file("local.properties")
            val localProperties = Properties()
            if (localPropertiesFile.exists()) {
                localProperties.load(FileInputStream(localPropertiesFile))
            }
            val sdkDir = localProperties.getProperty("sdk.dir")
            
            val isWin = System.getProperty("os.name").lowercase(Locale.getDefault()).contains("win")
            val adbExe = if (isWin) "adb.exe" else "adb"
            val adbPath = if (sdkDir != null) "$sdkDir/platform-tools/$adbExe" else adbExe
            
            val process = ProcessBuilder(adbPath, "reverse", "tcp:5000", "tcp:5000")
                .redirectErrorStream(true)
                .start()
            process.waitFor()
            println("Successfully ran adb reverse tcp:5000 tcp:5000")
        } catch (e: Exception) {
            println("Warning: Could not automatically run adb reverse: ${e.message}")
        }
    }
}

tasks.configureEach {
    if (name == "installDebug" || name == "assembleDebug") {
        dependsOn("adbReverse")
    }
}