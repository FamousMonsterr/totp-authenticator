import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val appVersionName: String = providers.gradleProperty("appVersionName").get()
val appVersionCode: String = providers.gradleProperty("appVersionCode").get()
val keystoreFile: String? = System.getenv("TOTP_KEYSTORE_FILE")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.activity.compose)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.jna)
                implementation(libs.jna.platform)
            }
        }
    }
}

android {
    namespace = "io.github.famousmonsterr.totpauthenticator"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.famousmonsterr.totpauthenticator"
        minSdk = 24
        targetSdk = 34
        versionCode = appVersionCode.toInt()
        versionName = appVersionName
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        checkReleaseBuilds = false
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")

    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("TOTP_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TOTP_KEY_ALIAS")
                keyPassword = System.getenv("TOTP_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keystoreFile != null) "release" else "debug")
        }
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/AL2.0",
            "META-INF/LGPL2.1",
            "META-INF/DEPENDENCIES",
            "META-INF/INDEX.LIST",
        )
    }
}

compose.desktop {
    application {
        mainClass = "io.github.famousmonsterr.totpauthenticator.MainKt"

        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "TOTP Authenticator"
            packageVersion = appVersionName
            description = "Two-factor authentication codes for macOS, Windows, Linux and Android"
            vendor = "FamousMonsterr"
            license = "MIT"

            macOS {
                bundleID = "io.github.famousmonsterr.totpauthenticator"
                dockName = "TOTP Authenticator"
                iconFile.set(project.file("src/desktopMain/resources/icon/app.icns"))
                infoPlist {
                    extraKeys["NSHumanReadableCopyright"] = "Copyright (c) 2026 FamousMonsterr. MIT License."
                }
            }
            windows {
                iconFile.set(project.file("src/desktopMain/resources/icon/app.ico"))
                upgradeUuid = "7a5c355f-ecd3-49cb-80e7-c44000e19631"
                perUserInstall = true
                dirChooser = true
            }
            linux {
                iconFile.set(project.file("src/desktopMain/resources/icon/app.png"))
                packageName = "totp-authenticator"
                debMaintainer = "FamousMonsterr <FamousMonsterr@users.noreply.github.com>"
                menuGroup = "Utility"
            }
        }
    }
}
