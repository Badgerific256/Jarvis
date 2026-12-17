package com.badgerific.jarvisainext.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/** One-shot recognizer. Prefers Android on-device speech when available; microphone is not held while idle. */
class SpeechInputController(
    context: Context,
    private val onStatus: (String) -> Unit,
    private val onText: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var released = false
    val usingOnDeviceRecognition: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)

    fun startListening() {
        if (released) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onStatus("Speech recognition is unavailable on this device.")
            return
        }
        try {
            if (recognizer == null) {
                recognizer = if (usingOnDeviceRecognition && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                }.also { it.setRecognitionListener(listener) }
            }
            onStatus(if (usingOnDeviceRecognition) "Listening · on-device" else "Listening · system service")
            recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        } catch (error: RuntimeException) {
            onStatus("Could not start speech recognition: ${error.message ?: "service error"}")
        }
    }

    fun stopListening() { recognizer?.stopListening() }

    fun release() {
        released = true
        recognizer?.destroy()
        recognizer = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { onStatus("Listening…") }
        override fun onBeginningOfSpeech() { onStatus("Hearing you…") }
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() { onStatus("Processing speech…") }
        override fun onError(error: Int) { onStatus("Speech recognition stopped (code $error). Tap the microphone to retry.") }
        override fun onResults(results: Bundle?) {
            val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) onText(spoken) else onStatus("I didn't catch that. Please try again.")
        }
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
