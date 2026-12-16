import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    jacoco
}

val swissEphJar = file("libs/swisseph-2.00.00-01.jar")

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:model"))
    api(files(swissEphJar))
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.2.10")
    implementation("javax.inject:javax.inject:1")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.junit.jupiter:junit-jupiter-params")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    systemProperty(
        "ephemeris.assets.dir",
        rootProject.file("app/src/main/assets/ephe").absolutePath
    )
    finalizedBy(tasks.jacocoTestReport)
}

jacoco {
    toolVersion = "0.8.12"
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.35".toBigDecimal()
            }
        }
        rule {
            element = "CLASS"
            includes = listOf(
                "com.jyotish.sakha.ephemeris.SwissEphemerisEngine",
                "com.jyotish.sakha.ephemeris.DashaCalculator",
                "com.jyotish.sakha.ephemeris.DivisionalChartCalculator",
                "com.jyotish.sakha.ephemeris.AshtakavargaCalculator",
                "com.jyotish.sakha.ephemeris.PanchangaCalculator",
                "com.jyotish.sakha.ephemeris.ShadbalaCalculator"
            )
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.70".toBigDecimal()
            }
        }
    }
}
