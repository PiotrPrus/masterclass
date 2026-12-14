import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    jvmToolchain(21)
    jvm()

    sourceSets {
        jvmMain {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.material3)
                implementation(libs.compose.icons.extended)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "app.masterclass.MainKt"
        nativeDistributions {
            // Courses are not bundled: the app imports .mcourse files built from /courses (tools/pack_course.py).
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "Masterclass"
            // MSI needs a numeric MAJOR.MINOR.BUILD version; CI passes -PappVersion from the git tag
            packageVersion = (findProperty("appVersion") as String?) ?: "1.0.0"
            description = "Gamified zero-to-hero courses"
            vendor = "Masterclass"
            macOS {
                bundleID = "app.masterclass.ai"
            }
            windows {
                menuGroup = "Masterclass"
                shortcut = true
                perUserInstall = true
                dirChooser = true
                // keep constant so new versions upgrade the installed one
                upgradeUuid = "6f1d3c2e-8b4a-4f7e-9c51-2a7d0e9b4c13"
            }
        }
    }
}
