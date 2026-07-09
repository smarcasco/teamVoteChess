plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.android)
    id("kotlin-parcelize")
}

android {
    namespace = "org.sergiomc.chess"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.sergiomc.votechess"
        minSdk = 28
        targetSdk = 35
        versionCode = 116
        versionName = "0.2.8"
        buildConfigField(
            "String",
            "PLAY_STORE_UPDATE_URL",
            "\"https://play.google.com/apps/internaltest/4701043832845544718\""
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storeFilePath = project.findProperty("VOTECHESS_STORE_FILE") as? String
            val storePass = project.findProperty("VOTECHESS_STORE_PASSWORD") as? String
            val keyAl = project.findProperty("VOTECHESS_KEY_ALIAS") as? String
            val keyPass = project.findProperty("VOTECHESS_KEY_PASSWORD") as? String

            if (!storeFilePath.isNullOrEmpty() && !storePass.isNullOrEmpty() && !keyAl.isNullOrEmpty() && !keyPass.isNullOrEmpty()) {
                storeFile = file(storeFilePath)
                storePassword = storePass
                keyAlias = keyAl
                keyPassword = keyPass
            } else {
                // Si no hay firma, deshabilitamos la firma para evitar errores
                // Al quitar la línea 'signingConfig = ...' en el buildTypes, 
                // el sistema usará la firma de debug por defecto, lo cual NO es apto para Play Store.
                println("WARNING: Signing configuration missing! Bundle will NOT be signed correctly for Play Store.")
            }
        }
    }

    buildTypes {
        release {
            // Solo asignar si hay configuración de firma
            val storeFilePath = project.findProperty("VOTECHESS_STORE_FILE") as? String
            if (!storeFilePath.isNullOrEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Allow Robolectric-based JVM unit tests to access Android resources (required for
        // Compose UI tests running on the JVM)
        unitTests.isIncludeAndroidResources = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("src/main/jniLibs")
        }
    }
}

dependencies {
    implementation(libs.billing)
    implementation(libs.play.services.ads)
    implementation(libs.play.services.auth)
    implementation(libs.firebase.ui.auth)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.firebase.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    // Firebase Cloud Messaging for push notifications
    implementation("com.google.firebase:firebase-messaging-ktx")
    implementation(libs.firebase.functions)
    implementation(libs.firebase.firestore)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlinx.coroutines.test)
    // AndroidX test core provides ApplicationProvider and other helpers for Robolectric tests
    testImplementation("androidx.test:core:1.5.0")
    // Robolectric + Compose UI test on the JVM (allows running Compose tests without device)
    testImplementation("org.robolectric:robolectric:4.10.3")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// JaCoCo coverage report for unit tests
apply(plugin = "jacoco")

// Configure Jacoco tool version via extension (centralized in version catalog)
extensions.configure<org.gradle.testing.jacoco.plugins.JacocoPluginExtension> {
    // Use the version from the version catalog to keep it centralized
    toolVersion = libs.versions.jacoco.get()
}

tasks.register<org.gradle.testing.jacoco.tasks.JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    val debugTree = fileTree("${buildDir}/intermediates/javac/debug/classes")
    val kotlinDebugTree = fileTree("${buildDir}/tmp/kotlin-classes/debug")

    classDirectories.setFrom(files(listOf(debugTree, kotlinDebugTree)))
    sourceDirectories.setFrom(files(listOf("src/main/kotlin", "src/main/java")))
    executionData.setFrom(fileTree(buildDir).include("**/jacoco/*.exec", "**/jacoco/*.ec", "**/testDebugUnitTest.exec", "**/testDebugUnitTest.exec.exec"))

    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco"))
    }
}

