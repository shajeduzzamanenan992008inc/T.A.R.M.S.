# T.A.R.M.S. Release ProGuard / R8 Rules
# Note: AGP 9.0.1's bundled R8 emits Kotlin 2.4 metadata parse warnings, so we explicitly
# preserve attributes, Retrofit service contracts, kotlinx.serialization DTOs/serializers,
# enums, Coroutine/ListenableWorkers, Hilt entry points, and manifest components.

# Disable R8 bytecode optimization passes while AGP 9.0.1's bundled R8 cannot parse
# Kotlin 2.4.21 metadata; shrinking and resource shrinking remain active.
-dontoptimize

# Preserve reflection, generic signature, annotation, and line-number attributes
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, RuntimeInvisibleAnnotations, RuntimeInvisibleParameterAnnotations, AnnotationDefault, SourceFile, LineNumberTable
-keep class kotlin.Metadata { *; }

# Keep kotlinx.serialization core, runtime JSON, and generated serializers intact (no obfuscation
# because AGP 9.0.1 R8 cannot parse Kotlin 2.4.21 @Metadata for Companion/enum/sealed lookups).
-dontnote kotlinx.serialization.**
-dontwarn kotlinx.serialization.internal.ClassValueReferences
-keep class kotlinx.serialization.Serializable { *; }
-keep class kotlinx.serialization.KSerializer { *; }
-keep class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class kotlinx.serialization.internal.SerializationConstructorMarker { *; }
-keep,includedescriptorclasses class com.tarms.app.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.tarms.app.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.tarms.app.** { *; }
-keep class com.tarms.app.**$Companion { *; }
-keepclassmembers class com.tarms.app.**$Companion { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    static ** INSTANCE;
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
    private ** descriptor;
}

# Keep all app DTOs and API interfaces intact for Retrofit + kotlinx.serialization
-keep class com.tarms.app.networking.dto.** { *; }
-keep interface com.tarms.app.networking.api.** { *; }

# Keep Retrofit 2 service methods, Continuation, Response, and kotlinx.serialization converter un-obfuscated
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*
-keep interface retrofit2.** { *; }
-keep class retrofit2.Response { *; }
-keep class retrofit2.converter.kotlinx.serialization.** { *; }
-keep class kotlin.coroutines.Continuation { *; }
-keepclassmembers interface * {
    @retrofit2.http.* <methods>;
}
-if interface * { @retrofit2.http.* <methods>; }
-keep interface <1>
-if interface * { @retrofit2.http.* <methods>; }
-keep interface * extends <1>

# Keep OkHttp multipart/request body classes used by @Multipart sendPhoto & setMyProfilePhoto
-keep class okhttp3.MultipartBody { *; }
-keep class okhttp3.MultipartBody$* { *; }
-keep class okhttp3.RequestBody { *; }
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Kotlin coroutines ServiceLoader providers intact in META-INF/services
-keep class kotlinx.coroutines.CoroutineExceptionHandler { *; }
-keep class kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keep class kotlinx.coroutines.android.AndroidExceptionPreHandler { *; }
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }

# Keep all app enums (used reflectively by Enum.valueOf and kotlinx.serialization)
-keepclassmembers enum com.tarms.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep interface default-method dispatch classes (protects suspend/default args when Kotlin metadata parse fails)
-keep class *$DefaultImpls { *; }

# Keep Hilt EntryPoints and generated components
-keep @dagger.hilt.EntryPoint interface * { *; }
-keepclassmembers @dagger.hilt.EntryPoint interface * { *; }
-keep class * implements dagger.hilt.internal.GeneratedComponent { *; }
-keep class * extends dagger.hilt.Hilt_*Application { *; }

# Keep WorkManager Workers and CoroutineWorkers (string-reflection instantiated by WorkManager)
-keep class * extends androidx.work.ListenableWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker { *; }
-keep class * extends androidx.work.Worker { *; }
-keepclassmembers class * extends androidx.work.Worker { *; }

# AGP 9 enables strict full-mode keep rules: a class-only -keep rule no longer keeps
# constructors. WorkManager/Room create these classes by reflection at app startup, so
# their no-arg constructors must be kept explicitly or release builds crash on launch.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class androidx.work.WorkManagerInitializer { *; }

# Keep ML Kit / Firebase component registrars and language-id internals.
# MlKitInitProvider discovers registrars by name and creates them by reflection.
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.mlkit.nl.languageid.internal.ThickLanguageIdentifier { *; }
-keep class com.google.mlkit.nl.languageid.internal.LanguageIdentificationJni { *; }

# Keep Hilt ViewModel constructors (HiltViewModelFactory creates them by reflection).
-keepclassmembers @dagger.hilt.android.lifecycle.HiltViewModel class * { <init>(...); }

# Keep framework-instantiated components declared in AndroidManifest.xml
-keep class com.tarms.app.TarmsApplication { *; }
-keep class com.tarms.app.presentation.MainActivity { *; }
-keep class com.tarms.app.control.TarmsAccessibilityService { *; }
-keep class com.tarms.app.control.TarmsDeviceAdminReceiver { *; }
-keep class com.tarms.app.service.TarmsAccessibilityService { *; }
-keep class com.tarms.app.service.ScreenShareForegroundService { *; }
-keep class com.tarms.app.temporal.TemporalSystemEventReceiver { *; }

# Keep R.raw and R.drawable resource IDs referenced by code
-keepclassmembers class com.tarms.app.R$raw { public static final int *; }
-keepclassmembers class com.tarms.app.R$drawable { public static final int *; }
-keepclassmembers class **R$raw { public static final int *; }

# Keep command / branding entry contracts intact across R8 passes
-keep class com.tarms.app.presentation.brand.TARMSBrandSystem { *; }
-keep class com.tarms.app.command.CommandAction** { *; }
