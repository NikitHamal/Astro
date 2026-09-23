# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep Swiss Ephemeris classes.
# The library is a plain JAR with no consumer rules, and SwissEph resolves ephemeris
# helpers by name, so it genuinely needs a blanket keep.
-keep class swisseph.** { *; }
-dontwarn swisseph.**

# Keep Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Compose and the Kotlin stdlib used to carry blanket `-keep class ... { *; }` rules here.
# Both ship their own consumer ProGuard rules, so the blanket keeps added nothing except
# blocking R8 from shrinking and optimizing the two largest dependencies in the app.
# Only the genuinely reflective pieces are kept below.

# Kotlin: metadata is read reflectively by kotlinx.serialization and by Compose tooling.
-keep class kotlin.Metadata { *; }
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-dontwarn kotlin.**

# kotlinx.serialization: @Serializable types and their generated serializers are only
# reached reflectively.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep @kotlinx.serialization.Serializable class * { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
