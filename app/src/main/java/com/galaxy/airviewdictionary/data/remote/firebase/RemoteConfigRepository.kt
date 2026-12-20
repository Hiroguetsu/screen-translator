package com.galaxy.airviewdictionary.data.remote.firebase

import android.content.Context
import com.galaxy.airviewdictionary.data.local.ads.AdGatePolicy
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteConfigRepository @Inject constructor(
    @ApplicationContext val context: Context,
) {
    companion object PreferencesKeys {
        const val SERVICE_AVAILABLE_KEY = "service_available"
        const val LATEST_VERSION_CODE_KEY = "latest_version_code"
        const val FORCE_UPDATE_VERSION_CODE_KEY = "force_update_version_code"
        const val AD_UNIT_ID = "ad_unit_id"

        const val TRANSLATE_MODELS = "translate_models"

        const val AD_FAILURE_THRESHOLD = "ad_failure_threshold"
        const val AD_BACKOFF_HOURS = "ad_backoff_hours"
        const val AD_SKIP_COOLDOWN_SECONDS = "ad_skip_cooldown_seconds"
        const val AD_FREE_MINUTES = "ad_free_minutes"

        const val PADDLE_OCR_ENABLED = "paddle_ocr_enabled"
        const val PADDLE_OCR_AUTO_ENABLED = "paddle_ocr_auto_enabled"

        const val CLAUDE_IMAGE_ENABLED = "claude_image_enabled"

        fun switchOn(key: String): Boolean = true

        fun serviceAvailable(raw: String?, country: String): Boolean = try {
            val json = raw?.takeIf { it.isNotBlank() }
                ?.let { JsonParser.parseString(it) }
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
            fun flag(name: String): Boolean? {
                val value = json?.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive ?: return null
                return when {
                    value.isBoolean -> value.asBoolean
                    value.isString && value.asString.equals("true", ignoreCase = true) -> true
                    value.isString && value.asString.equals("false", ignoreCase = true) -> false
                    else -> null
                }
            }
            flag(country) ?: flag("default") ?: true
        } catch (e: Exception) {
            Timber.tag("RemoteConfigRepository").w(e, "$SERVICE_AVAILABLE_KEY JSON 파싱 실패: '$raw'")
            true
        }
    }

    fun getAdGatePolicy(): AdGatePolicy = AdGatePolicy.DEFAULT

    fun adUnitId(): String = ""

    fun getOpenAiTranslateModels(): List<String> = emptyList()

    fun getGeminiTranslateModels(): List<String> = emptyList()

    fun getClaudeTranslateModels(): List<String> = emptyList()

    private val _remoteConfigFlow = MutableStateFlow>(emptyMap())
    val remoteConfigFlow: StateFlow> get() = _remoteConfigFlow
}
