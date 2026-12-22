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

# Keep interface default-method dispatch classes (stripped by R8 when kotlin metadata parse fails)
-keep class *$DefaultImpls { *; }

# Keep Hilt EntryPoints (instantiated via reflection: EntryPointAccessors.fromApplication)
-keep @dagger.hilt.EntryPoint interface * { *; }
-keepclassmembers @dagger.hilt.EntryPoint interface * { *; }

# Keep WorkManager Workers (string-reflection instantiated by WorkManager runtime)
-keep class * extends androidx.work.Worker { *; }
-keepclassmembers class * extends androidx.work.Worker { *; }

# Keep framework-instantiated components (manifest-declared, reflection by OS)
-keep class com.tarms.app.control.TarmsAccessibilityService { *; }
-keep class com.tarms.app.control.TarmsDeviceAdminReceiver { *; }
-keep class com.tarms.app.service.TarmsAccessibilityService { *; }

# Keep Hilt-generated component classes (injection entry points)
-keep class * implements dagger.hilt.internal.GeneratedComponent { *; }
-keep class * extends dagger.hilt.Hilt_*Application { *; }

# Keep R.raw resources referenced by code (R8 may strip unused raw resources)
-keepclassmembers class **R$raw { public static final int *; }
