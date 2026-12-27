plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    applyDefaultHierarchyTemplate()
    androidLibrary {
        namespace = "io.github.brainage04.maidex.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 26
        androidResources { enable = true }
    }
    jvm("desktop")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    jvmToolchain(17)

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.animation)
            implementation(libs.compose.backhandler)
            implementation(libs.compose.icons.extended)
            implementation(libs.compose.lifecycle)
            api(libs.compose.resources)
        }
        androidMain {
            kotlin.srcDir("src/jvmMain/kotlin")
        }
        val offlineMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.sqlite.bundled)
                implementation(libs.kotlinx.json)
            }
        }
        val desktopMain by getting {
            dependsOn(offlineMain)
            kotlin.srcDir("src/jvmMain/kotlin")
            dependencies { implementation(libs.kotlinx.coroutines.swing) }
        }
        iosMain { dependsOn(offlineMain) }
        val desktopTest by getting {
            dependencies { implementation(libs.junit) }
        }
    }
}

val offlineResources = tasks.register<Sync>("offlineResources") {
    from(rootProject.layout.projectDirectory.dir("androidApp/src/main/assets")) { into("files") }
    into(layout.buildDirectory.dir("offlineResources"))
}

compose.resources {
    customDirectory(sourceSetName = "offlineMain", directoryProvider = layout.dir(offlineResources.map { it.destinationDir }))
    publicResClass = true
    packageOfResClass = "io.github.brainage04.maidex.resources"
}
