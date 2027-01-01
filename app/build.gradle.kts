import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.clarity.browser"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.clarity.browser"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Clarity Phase 1
    implementation("dev.chrisbanes.haze:haze:2.2.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.compose.material:material-icons-core")

    // Clarity Phase 2 & 3
    // Clarity Phase 2 & 3
    implementation("org.mozilla.geckoview:geckoview:162.0.20261218144139")
    implementation("androidx.compose.material:material-icons-extended")
}

val generateReleaseChecksums = tasks.register("generateReleaseChecksums") {
    description = "Generates SHA-256 checksums for release APKs."
    val releaseDir = layout.projectDirectory.dir("release").asFile
    val buildApkDir = layout.buildDirectory.dir("outputs/apk/release")

    doLast {
        listOf(releaseDir, buildApkDir.get().asFile)
            .filter { it.exists() }
            .forEach { dir ->
                val apks = dir.listFiles { file ->
                    file.isFile && file.extension == "apk"
                }?.sortedBy { it.name }.orEmpty()

                if (apks.isNotEmpty()) {
                    val checksums = apks.joinToString("\n") { apk ->
                        val digest = MessageDigest.getInstance("SHA-256")
                        apk.inputStream().use { input ->
                            val buffer = ByteArray(8192)
                            var bytesRead = input.read(buffer)
                            while (bytesRead != -1) {
                                digest.update(buffer, 0, bytesRead)
                                bytesRead = input.read(buffer)
                            }
                        }
                        val hash = digest.digest().joinToString("") { "%02x".format(it) }
                        "$hash  ${apk.name}"
                    }
                    val outFile = dir.resolve("SHA256SUMS.txt")
                    outFile.writeText("$checksums\n")
                    println("Wrote checksums to ${outFile.absolutePath}")
                }
            }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "packageRelease" }.configureEach {
    finalizedBy(generateReleaseChecksums)
}