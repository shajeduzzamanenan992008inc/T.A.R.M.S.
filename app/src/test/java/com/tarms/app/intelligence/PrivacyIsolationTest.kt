package com.tarms.app.intelligence

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.security.vault.TelegramCredentialVault
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyIsolationTest {

    private val forbiddenTypes = setOf(
        Context::class.java,
        DeviceDiagnosticsProvider::class.java,
        AppInventoryProvider::class.java,
        FileManagementController::class.java,
        TarmsPreferencesDataSource::class.java,
        TelegramCredentialVault::class.java,
        AccessibilityNodeInfo::class.java,
    )

    private val intelligenceClasses = listOf(
        OnDeviceAiCommandTranslator::class.java,
        CommandNormalizer::class.java,
        CommandTranslationInput::class.java,
        ActionSchema::class.java,
        ActionParameterSpec::class.java,
        StructuredCommand::class.java,
    )

    @Test
    fun `intelligence package classes hold zero references to device, vault, file, or accessibility data`() {
        intelligenceClasses.forEach { clazz ->
            clazz.declaredFields.forEach { field ->
                assertFalse(
                    "Forbidden field type ${field.type.name} found on ${clazz.name}.${field.name}",
                    forbiddenTypes.any { it.isAssignableFrom(field.type) },
                )
            }
            clazz.declaredConstructors.forEach { ctor ->
                ctor.parameterTypes.forEach { paramType ->
                    assertFalse(
                        "Forbidden constructor parameter ${paramType.name} on ${clazz.name}",
                        forbiddenTypes.any { it.isAssignableFrom(paramType) },
                    )
                }
            }
            clazz.declaredMethods.forEach { method ->
                method.parameterTypes.forEach { paramType ->
                    assertFalse(
                        "Forbidden method parameter ${paramType.name} on ${clazz.name}.${method.name}",
                        forbiddenTypes.any { it.isAssignableFrom(paramType) },
                    )
                }
            }
        }
    }

    @Test
    fun `CommandTranslationInput exposes only commandText, supportedActions, and languageHint`() {
        val fieldNames = CommandTranslationInput::class.java.declaredFields
            .map { it.name }
            .filterNot { it.startsWith("$") }
            .toSet()
        assertTrue(fieldNames == setOf("commandText", "supportedActions", "languageHint"))
    }

    @Test
    fun `AndroidActionRegistry allSchemas exposes only static public action definitions`() {
        val schemas = AndroidActionRegistry().allSchemas()
        assertTrue(schemas.size >= 30)
        val joined = schemas.joinToString("\n") { "${it.actionId} ${it.category} ${it.description}" }
        assertFalse(joined.contains("/storage/emulated"))
        assertFalse(joined.contains("content://"))
        assertFalse(joined.contains("123456:ABC"))
    }
}
