# Keep serialization metadata for kotlinx.serialization DTOs and routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.tarms.app.networking.dto.**$$serializer { *; }
-keepclassmembers class com.tarms.app.networking.dto.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.presentation.navigation.**$$serializer { *; }
-keepclassmembers class com.tarms.app.presentation.navigation.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.intelligence.**$$serializer { *; }
-keepclassmembers class com.tarms.app.intelligence.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.control.**$$serializer { *; }
-keepclassmembers class com.tarms.app.control.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.tarms.app.domain.model.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.command.**$$serializer { *; }
-keepclassmembers class com.tarms.app.command.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.security.**$$serializer { *; }
-keepclassmembers class com.tarms.app.security.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.tarms.app.temporal.**$$serializer { *; }
-keepclassmembers class com.tarms.app.temporal.** {
    *** Companion;
}
