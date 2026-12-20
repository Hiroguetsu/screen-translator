package com.galaxy.airviewdictionary

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository
import com.galaxy.airviewdictionary.data.local.vision.kit.paddle.PaddleModelFiles
import com.galaxy.airviewdictionary.data.remote.translation.TranslationKitType
import com.galaxy.airviewdictionary.data.remote.translation.claude.ClaudeKit
import com.galaxy.airviewdictionary.data.remote.translation.deepl.DeepLKit
import com.galaxy.airviewdictionary.data.remote.translation.gemini.GeminiKit
import com.galaxy.airviewdictionary.data.remote.translation.openai.OpenAiKit
import com.galaxy.airviewdictionary.ui.screen.ads.AdGateActivity
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var preferenceRepository: PreferenceRepository

    override fun onCreate() {
        super.onCreate()

        // timber
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // OCR 모델 프리페치도 클라이언트 생성(바인더 IPC)이 있어 메인스레드 밖에서 돌린다.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                prefetchOcrModels()
            } catch (e: Exception) {
                Timber.tag("MLKit").w(e, "OCR 모델 프리페치 생략")
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                resetKitWithoutKey()
            } catch (e: Exception) {
                Timber.tag("TranslationKit").w(e, "엔진 점검 생략")
            }
        }

        registerAdGateBackgroundCleanup()
    }

    private suspend fun resetKitWithoutKey() {
        val kitType = preferenceRepository.translationKitTypeFlow.first()
        val hasKey = when (kitType) {
            TranslationKitType.GOOGLE -> true
            TranslationKitType.DEEPL -> DeepLKit.getStoredApiKey(this) != null
            TranslationKitType.OPENAI -> OpenAiKit.getStoredApiKey(this) != null
            TranslationKitType.GEMINI -> GeminiKit.getStoredApiKey(this) != null
            TranslationKitType.CLAUDE -> ClaudeKit.getStoredApiKey(this) != null
        }
        if (!hasKey) {
            Timber.tag("TranslationKit").w("$kitType 의 API 키가 없어 Google 로 되돌림")
            preferenceRepository.update(PreferenceRepository.TRANSLATION_KIT_TYPE, TranslationKitType.GOOGLE.name)
        }
    }

    private fun registerAdGateBackgroundCleanup() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var startedCount = 0

            override fun onActivityStarted(activity: Activity) {
                startedCount++
                if (AdGateActivity.coversOverlays(activity)) {
                    AdGateActivity.coverOverlays()
                }
            }

            override fun onActivityStopped(activity: Activity) {
                startedCount--
                if (AdGateActivity.isAdScreen(activity)) {
                    AdGateActivity.onAdScreenStopped()
                }
                if (startedCount > 0) return
                startedCount = 0
                if (activity.isChangingConfigurations) return
                AdGateActivity.finishIfAppBackgrounded()
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun prefetchOcrModels() {
        PaddleModelFiles(this).requestIfMissing()
        val recognizers: List<TextRecognizer> = listOf(
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
            TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()),
            TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build()),
            TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build()),
            TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()),
        )
        val moduleInstall = ModuleInstall.getClient(this)

        moduleInstall.areModulesAvailable(*recognizers.toTypedArray())
            .addOnSuccessListener { response ->
                if (response.areModulesAvailable()) {
                    recognizers.forEach { it.close() }
                    return@addOnSuccessListener
                }
                val listener = object : InstallStatusListener {
                    private var announced = false
                    override fun onInstallStatusUpdated(update: ModuleInstallStatusUpdate) {
                        when (update.installState) {
                            InstallState.STATE_PENDING,
                            InstallState.STATE_DOWNLOADING,
                            InstallState.STATE_INSTALLING -> {
                                if (!announced) {
                                    announced = true
                                    showToast(getString(R.string.ocr_model_preparing))
                                }
                            }
                            InstallState.STATE_COMPLETED,
                            InstallState.STATE_FAILED,
                            InstallState.STATE_CANCELED -> {
                                Timber.tag("MLKit").d("OCR 모델 설치 종료: state=${update.installState}")
                                moduleInstall.unregisterListener(this)
                                recognizers.forEach { it.close() }
                            }
                        }
                    }
                }
                val request = ModuleInstallRequest.newBuilder()
                    .apply { recognizers.forEach { addApi(it) } }
                    .setListener(listener)
                    .build()
                moduleInstall.installModules(request)
                    .addOnFailureListener { e ->
                        Timber.tag("MLKit").w(e, "OCR 모델 다운로드 요청 실패 — 첫 사용 시 재시도")
                        moduleInstall.unregisterListener(listener)
                        recognizers.forEach { it.close() }
                    }
            }
            .addOnFailureListener {
                val request = ModuleInstallRequest.newBuilder()
                    .apply { recognizers.forEach { addApi(it) } }
                    .build()
                moduleInstall.installModules(request)
                    .addOnCompleteListener { recognizers.forEach { it.close() } }
            }
    }

    private fun showToast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }
}
