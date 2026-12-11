# Kuki-Labu R8 / ProGuard keep rules

# Keep kotlinx.serialization generated serializers and annotated classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kukilabu.**$$serializer { *; }
-keepclassmembers class com.kukilabu.** {
    *** Companion;
}
-keepclasseswithmembers class com.kukilabu.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room database implementations & SQLite bundled driver
-keep class * extends androidx.room.RoomDatabase
-keep class androidx.sqlite.driver.bundled.** { *; }
