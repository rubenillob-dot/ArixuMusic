# Reglas de R8/ProGuard para builds release de ArixuMusic

# Mantener el servicio Media3 declarado en AndroidManifest.xml
-keep class com.imarixu.arixumusic.player.ArixuPlaybackService { *; }

# Mantener serializers generados por kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.imarixu.arixumusic.domain.model.**$$serializer { *; }
-keep,includedescriptorclasses class com.imarixu.arixumusic.domain.mood.**$$serializer { *; }
-keep,includedescriptorclasses class com.imarixu.arixumusic.domain.settings.**$$serializer { *; }
-keep,includedescriptorclasses class com.imarixu.arixumusic.data.local.**$$serializer { *; }
-keepclassmembers class com.imarixu.arixumusic.domain.model.** {
    *** Companion;
}
-keepclassmembers class com.imarixu.arixumusic.domain.mood.** {
    *** Companion;
}
-keepclassmembers class com.imarixu.arixumusic.domain.settings.** {
    *** Companion;
}
-keepclassmembers class com.imarixu.arixumusic.data.local.** {
    *** Companion;
}
