# R8 keep rules — release minify (arm64-v8a only in release; debug stays multi-ABI for x86_64 emulator).
# Room: entities/DAOs are accessed through generated code + reflection on schema.
-keep class com.mohammad.sport.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.**
# kotlinx.serialization: serializers are looked up reflectively.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mohammad.sport.**$$serializer { *; }
-keepclassmembers class com.mohammad.sport.** {
    *** Companion;
}
# ML Kit bundled model: keep JNI/native entry points.
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
