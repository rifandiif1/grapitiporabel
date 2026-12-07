# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.rifandi.antigravitypocket.**$$serializer { *; }
-keepclassmembers class com.rifandi.antigravitypocket.** {
    *** Companion;
}
-keepclasseswithmembers class com.rifandi.antigravitypocket.** {
    kotlinx.serialization.KSerializer serializer(...);
}
