// Top-level build file where you can add configuration options common to all sub-projects/modules.
//
// AGP 9 provides built-in Kotlin: org.jetbrains.kotlin.android must NOT be
// applied (it conflicts). jvmTarget defaults to compileOptions compatibility.
plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.jvm") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.5" apply false
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}
