# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.petalo.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.petalo.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.petalo.core.**$$serializer { *; }
