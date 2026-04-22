plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val swissEphJar = rootProject.file("app/libs/swisseph-2.00.00-01.jar")

android {
    namespace = "com.astro.vajra.core.model"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

tasks.register("verifySwissEphemerisJar") {
    doLast {
        check(swissEphJar.exists()) {
            "Missing Swiss Ephemeris JAR at ${swissEphJar.absolutePath}. Place swisseph-2.00.00-01.jar in app/libs before building."
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn("verifySwissEphemerisJar")
}

dependencies {
    implementation(project(":core:common"))
    implementation(files(swissEphJar))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material:material-icons-extended")
}
