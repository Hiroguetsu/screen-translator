package com.galaxy.airviewdictionary.data.remote.firebase

import android.content.Context
import com.galaxy.airviewdictionary.data.local.vision.TextDetectMode
import com.galaxy.airviewdictionary.data.remote.translation.Transaction
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

object Event {
    const val SECURE = "secure"
    const val TRANSLATE = "translate"
    const val TIME_TAKEN = "time_taken"
    const val AD_GATE = "ad_gate"
}

object Param {
    const val SECURE_DETAIL = "detail"

    const val TEXT_DETECT_MODE = "detectMode"
    const val SOURCE_LANGUAGE_CODE = "sourceCode"
    const val TARGET_LANGUAGE_CODE = "targetCode"
    const val DETECTED_LANGUAGE_CODE = "detectedCode"
    const val TRANSLATION_KIT_TYPE = "kit"

    const val DOCKING_DELAY = "dockDelay"
    const val DRAG_HANDLE_HAPTIC = "haptic"
    const val MENU_BAR_TRANSPARENCY = "menuTransparency"
    const val MENU_BAR_COMPOSITION = "menuComposition"
    const val TRANSLATION_TRANSPARENCY = "transTransparency"
    const val TRANSLATION_CLOSE_DELAY = "closeDelay"
    const val REPLY_TRANSPARENCY = "replyTransparency"
    const val AUTOMATIC_TRANSLATION_PLAYBACK = "autoTTS"
    const val TTS_VOICE = "TTSVoice"
    const val TTS_SPEECH_RATE = "TTSRate"

    const val AD_STAGE = "stage"
    const val AD_REASON = "reason"
    const val AD_FREE_MINUTES = "free_min"
    const val AD_FAILURE_STREAK = "streak"

    const val INSTALL_COUNT = "install_count"
    const val TRIAL_COUNT = "trial_count"

    const val HOURS_TAKEN = "hours_"
    const val DAYS_TAKEN = "days_"
}

@Singleton
class AnalyticsRepository @Inject constructor(
    @ApplicationContext val context: Context,
) {
    fun secureReport(eventDetail: String) = Unit

    fun screenViewReport(className: String) = Unit

    fun settingsReport(
        dockDelay: String,
        haptic: String,
        menuTransparency: String,
        menuComposition: String,
        transTransparency: String,
        closeDelay: String,
        replyTransparency: String,
        autoTTS: String,
        TTSVoice: String,
        TTSRate: String,
    ) = Unit

    fun translationReport(
        transaction: Transaction,
        textDetectMode: TextDetectMode?,
    ) = Unit

    fun replyReport(transaction: Transaction) = Unit

    fun adGateReport(
        stage: String,
        reason: String? = null,
        freeMinutes: Int? = null,
        failureStreak: Int? = null,
    ) = Unit

    fun hoursTakenReport(trialCount: Int, hour: Int) = Unit

    fun daysTakenReport(trialCount: Int, day: Int) = Unit

    object AdGateStage {
        const val OPEN = "open"
        const val READY = "ready"
        const val SHOWN = "shown"
        const val REWARD = "reward"
        const val SKIP = "skip"
        const val LOAD_FAIL = "load_fail"
        const val FAIL_OK = "fail_ok"
        const val SUPPRESSED = "suppressed"
    }

    companion object {
        const val REPLY_DETECT_MODE = "REPLY"
    }
}
