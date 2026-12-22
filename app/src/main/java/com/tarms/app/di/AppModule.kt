package com.tarms.app.di

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.CommandTranslator
import com.tarms.app.command.DefaultAndroidActionExecutor
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AndroidAccessibilityController
import com.tarms.app.control.controllers.AndroidAppManagementController
import com.tarms.app.control.controllers.AndroidDiagnosticsActionController
import com.tarms.app.control.controllers.AndroidFileManagementController
import com.tarms.app.control.controllers.AndroidScreenSessionController
import com.tarms.app.control.controllers.AndroidSystemSettingsController
import com.tarms.app.control.controllers.AppManagementController
import com.tarms.app.control.controllers.DiagnosticsActionController
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.intelligence.AiCommandTranslator
import com.tarms.app.intelligence.HybridLexicalSemanticScorer
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import com.tarms.app.intelligence.cloud.CloudCommandIntelligenceProvider
import com.tarms.app.intelligence.cloud.CloudIntelligenceConfig
import com.tarms.app.intelligence.cloud.OkHttpCloudIntelligenceProvider
import com.tarms.app.intelligence.lid.CharNgramBanglishClassifier
import com.tarms.app.intelligence.lid.CloudLanguageFallback
import com.tarms.app.intelligence.lid.MlKitLanguageIdentifier
import com.tarms.app.intelligence.lid.NativeScriptLanguageIdentifier
import com.tarms.app.intelligence.lid.NoOpCloudLanguageFallback
import com.tarms.app.core.common.SystemTimeProvider
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.core.diagnostics.AndroidAppInventoryProvider
import com.tarms.app.core.diagnostics.AndroidDeviceDiagnosticsProvider
import com.tarms.app.core.diagnostics.AndroidNetworkDiagnosticsProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.diagnostics.NetworkDiagnosticsProvider
import com.tarms.app.core.permissions.AndroidPermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.data.repository.DefaultAdvancedManagementRepository
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.data.repository.DefaultConnectionRepository
import com.tarms.app.data.repository.DefaultConsentRepository
import com.tarms.app.data.repository.DefaultDiagnosticsRepository
import com.tarms.app.data.repository.DefaultPairingRepository
import com.tarms.app.data.repository.DefaultSettingsRepository
import com.tarms.app.data.repository.DefaultTelegramConnectionRepository
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.DiagnosticsRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.networking.DefaultTelegramGateway
import com.tarms.app.networking.DefaultTelegramVerificationService
import com.tarms.app.networking.TelegramGatewayContract
import com.tarms.app.networking.TelegramVerificationService
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.interceptor.HttpsEnforcementInterceptor
import com.tarms.app.networking.interceptor.RedactingHttpLogger
import com.tarms.app.networking.webrtc.AndroidWebRtcMediaBackend
import com.tarms.app.networking.webrtc.WebRtcMediaBackend
import com.tarms.app.security.identity.AndroidKeyStoreDeviceIdentityManager
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.pairing.PairingCodeGenerator
import com.tarms.app.security.pairing.SecurePairingCodeGenerator
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.AndroidKeyStoreCryptoEngine
import com.tarms.app.security.vault.DeviceAuthCrypto
import com.tarms.app.security.vault.DeviceAuthKeyStoreCryptoEngine
import com.tarms.app.security.vault.DeviceAuthVault
import com.tarms.app.security.vault.KeystoreDeviceAuthVault
import com.tarms.app.security.vault.KeystoreTelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.VaultCryptoEngine
import com.tarms.app.service.AndroidScreenShareController
import com.tarms.app.service.ScreenShareController
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkAndConfigModule {

    @Provides
    @Singleton
    fun provideAppConfig(): AppConfig = AppConfig()

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider()

    @Provides
    @Singleton
    fun provideAiCommandTranslator(): AiCommandTranslator =
        OnDeviceAiCommandTranslator(HybridLexicalSemanticScorer())

    @Provides
    @Singleton
    fun provideTemporalInterpreter(): com.tarms.app.temporal.TemporalInterpreter =
        com.tarms.app.temporal.TemporalInterpreter()

    @Provides
    @Singleton
    fun provideBanglishClassifier(): CharNgramBanglishClassifier = CharNgramBanglishClassifier.Default

    @Provides
    @Singleton
    fun provideCloudLanguageFallback(): CloudLanguageFallback = NoOpCloudLanguageFallback

    @Provides
    @Singleton
    fun provideCloudIntelligenceConfig(): CloudIntelligenceConfig = CloudIntelligenceConfig(
        enabled = false,
    )

    @Provides
    @Singleton
    fun provideTelegramVoiceTranscriberConfig(): com.tarms.app.command.TelegramVoiceTranscriberConfig =
        com.tarms.app.command.TelegramVoiceTranscriberConfig(
            enabled = false,
        )

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        validator: SecurityValidator,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor(RedactingHttpLogger(validator)).apply {
            level = if (com.tarms.app.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(HttpsEnforcementInterceptor())
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideTarmsBackendApi(
        okHttpClient: OkHttpClient,
        json: Json,
    ): TarmsBackendApi {
        return Retrofit.Builder()
            .baseUrl("https://placeholder.invalid/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TarmsBackendApi::class.java)
    }

    @Provides
    @Singleton
    fun provideTelegramBotApi(
        okHttpClient: OkHttpClient,
        json: Json,
    ): TelegramBotApi {
        return Retrofit.Builder()
            .baseUrl("https://api.telegram.org/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TelegramBotApi::class.java)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindDiagnosticsProvider(
        impl: AndroidDeviceDiagnosticsProvider,
    ): DeviceDiagnosticsProvider

    @Binds
    @Singleton
    abstract fun bindPairingCodeGenerator(
        impl: SecurePairingCodeGenerator,
    ): PairingCodeGenerator

    @Binds
    @Singleton
    abstract fun bindDeviceIdentityManager(
        impl: AndroidKeyStoreDeviceIdentityManager,
    ): DeviceIdentityManager

    @Binds
    @Singleton
    abstract fun bindVaultCryptoEngine(
        impl: AndroidKeyStoreCryptoEngine,
    ): VaultCryptoEngine

    @Binds
    @Singleton
    @DeviceAuthCrypto
    abstract fun bindDeviceAuthVaultCryptoEngine(
        impl: DeviceAuthKeyStoreCryptoEngine,
    ): VaultCryptoEngine

    @Binds
    @Singleton
    abstract fun bindTelegramCredentialVault(
        impl: KeystoreTelegramCredentialVault,
    ): TelegramCredentialVault

    @Binds
    @Singleton
    abstract fun bindDeviceAuthVault(
        impl: KeystoreDeviceAuthVault,
    ): DeviceAuthVault

    @Binds
    @Singleton
    abstract fun bindTelegramVerificationService(
        impl: DefaultTelegramVerificationService,
    ): TelegramVerificationService

    @Binds
    @Singleton
    abstract fun bindTelegramGatewayContract(
        impl: DefaultTelegramGateway,
    ): TelegramGatewayContract

    @Binds
    @Singleton
    abstract fun bindAuditLogRepository(
        impl: DefaultAuditLogRepository,
    ): AuditLogRepository

    @Binds
    @Singleton
    abstract fun bindConsentRepository(
        impl: DefaultConsentRepository,
    ): ConsentRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: DefaultSettingsRepository,
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPairingRepository(
        impl: DefaultPairingRepository,
    ): PairingRepository

    @Binds
    @Singleton
    abstract fun bindTelegramConnectionRepository(
        impl: DefaultTelegramConnectionRepository,
    ): TelegramConnectionRepository

    @Binds
    @Singleton
    abstract fun bindDiagnosticsRepository(
        impl: DefaultDiagnosticsRepository,
    ): DiagnosticsRepository

    @Binds
    @Singleton
    abstract fun bindConnectionRepository(
        impl: DefaultConnectionRepository,
    ): ConnectionRepository

    @Binds
    @Singleton
    abstract fun bindScreenShareController(
        impl: AndroidScreenShareController,
    ): ScreenShareController

    @Binds
    @Singleton
    abstract fun bindAppInventoryProvider(
        impl: AndroidAppInventoryProvider,
    ): AppInventoryProvider

    @Binds
    @Singleton
    abstract fun bindNetworkDiagnosticsProvider(
        impl: AndroidNetworkDiagnosticsProvider,
    ): NetworkDiagnosticsProvider

    @Binds
    @Singleton
    abstract fun bindAdvancedManagementRepository(
        impl: DefaultAdvancedManagementRepository,
    ): AdvancedManagementRepository

    @Binds
    @Singleton
    abstract fun bindPermissionReadinessChecker(
        impl: AndroidPermissionReadinessChecker,
    ): PermissionReadinessChecker

    @Binds
    @Singleton
    abstract fun bindCommandTranslator(
        impl: LocalNaturalLanguageCommandTranslator,
    ): CommandTranslator

    @Binds
    @Singleton
    abstract fun bindAndroidActionExecutor(
        impl: DefaultAndroidActionExecutor,
    ): AndroidActionExecutor

    @Binds
    @Singleton
    abstract fun bindSystemSettingsController(
        impl: AndroidSystemSettingsController,
    ): SystemSettingsController

    @Binds
    @Singleton
    abstract fun bindAppManagementController(
        impl: AndroidAppManagementController,
    ): AppManagementController

    @Binds
    @Singleton
    abstract fun bindAccessibilityController(
        impl: AndroidAccessibilityController,
    ): AccessibilityController

    @Binds
    @Singleton
    abstract fun bindScreenSessionController(
        impl: AndroidScreenSessionController,
    ): ScreenSessionController

    @Binds
    @Singleton
    abstract fun bindFileManagementController(
        impl: AndroidFileManagementController,
    ): FileManagementController

    @Binds
    @Singleton
    abstract fun bindDiagnosticsActionController(
        impl: AndroidDiagnosticsActionController,
    ): DiagnosticsActionController

    @Binds
    @Singleton
    abstract fun bindNativeScriptLanguageIdentifier(
        impl: MlKitLanguageIdentifier,
    ): NativeScriptLanguageIdentifier

    @Binds
    @Singleton
    abstract fun bindCloudCommandIntelligenceProvider(
        impl: OkHttpCloudIntelligenceProvider,
    ): CloudCommandIntelligenceProvider

    @Binds
    @Singleton
    abstract fun bindTelegramVoiceTranscriber(
        impl: com.tarms.app.command.OkHttpTelegramVoiceTranscriber,
    ): com.tarms.app.command.TelegramVoiceTranscriber

    @Binds
    @Singleton
    abstract fun bindWebRtcMediaBackend(
        impl: AndroidWebRtcMediaBackend,
    ): WebRtcMediaBackend

    @Binds
    @Singleton
    abstract fun bindSpeechRecognitionEngine(
        impl: com.tarms.app.voice.AndroidSpeechRecognitionEngine,
    ): com.tarms.app.voice.SpeechRecognitionEngine

    @Binds
    @Singleton
    abstract fun bindTextToSpeechEngine(
        impl: com.tarms.app.voice.AndroidTextToSpeechEngine,
    ): com.tarms.app.voice.TextToSpeechEngine

    @Binds
    @Singleton
    abstract fun bindTemporalAlarmAndCalendarLauncher(
        impl: com.tarms.app.temporal.AndroidTemporalAlarmAndCalendarLauncher,
    ): com.tarms.app.temporal.TemporalAlarmAndCalendarLauncher

    @Binds
    @Singleton
    abstract fun bindTemporalScheduler(
        impl: com.tarms.app.temporal.WorkManagerTemporalScheduler,
    ): com.tarms.app.temporal.TemporalScheduler

    @Binds
    @Singleton
    abstract fun bindTemporalActionController(
        impl: com.tarms.app.temporal.AndroidTemporalActionController,
    ): com.tarms.app.temporal.TemporalActionController
}
