package com.example.data.meeting

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/**
 * Transcripción en vivo de la reunión (spec 080, RF-865, RF-902 y RF-903).
 *
 * Prefiere el reconocedor **on-device** cuando el dispositivo lo ofrece; si no, usa el del
 * sistema, y quien decide si eso se acepta es la UI con su aviso previo. Escucha en continuo:
 * cada resultado final se emite y se vuelve a escuchar hasta que se pare.
 *
 * No graba audio en paralelo: `SpeechRecognizer` y `MediaRecorder` comparten micrófono.
 */
class MeetingSpeechTranscriber(private val context: Context) {

    interface Listener {
        fun onPartial(text: String)
        fun onFinal(text: String)
        fun onError(errorCode: Int)
        /** Nivel del micrófono normalizado 0..1, para el ecualizador. */
        fun onRms(level: Float) = Unit
    }

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listener: Listener? = null
    private var locale: Locale = Locale.getDefault()
    private var keepListening = false
    private var restartScheduled = false
    private var consecutiveClientErrors = 0

    val isRecognitionAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)
    val isOnDeviceAvailable: Boolean get() = SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun start(locale: Locale, listener: Listener) {
        if (!isRecognitionAvailable) {
            listener.onError(SpeechRecognizer.ERROR_CLIENT)
            return
        }
        this.locale = locale
        this.listener = listener
        this.keepListening = true
        this.consecutiveClientErrors = 0
        ensureRecognizer()
        listen()
    }

    /** Deja de escuchar conservando lo que ya se emitió. */
    fun stop() {
        keepListening = false
        clearScheduledRestarts()
        runCatching { recognizer?.stopListening() }
    }

    /** Corta sin esperar resultados. */
    fun cancel() {
        keepListening = false
        clearScheduledRestarts()
        runCatching { recognizer?.cancel() }
    }

    fun release() {
        keepListening = false
        clearScheduledRestarts()
        runCatching { recognizer?.destroy() }
        recognizer = null
        listener = null
    }

    private fun clearScheduledRestarts() {
        restartScheduled = false
        main.removeCallbacksAndMessages(null)
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = try {
            if (isOnDeviceAvailable) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }.also { it.setRecognitionListener(recognitionListener) }
        } catch (e: Exception) {
            Log.e("MeetingSpeech", "create recognizer failed", e)
            listener?.onError(SpeechRecognizer.ERROR_CLIENT)
            null
        }
    }

    private fun listen() {
        val rec = recognizer ?: return
        if (!keepListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        try {
            rec.startListening(intent)
        } catch (e: Exception) {
            Log.e("MeetingSpeech", "start listening failed", e)
            listener?.onError(SpeechRecognizer.ERROR_CLIENT)
        }
    }

    private fun restart() {
        if (!keepListening || restartScheduled) return
        restartScheduled = true
        main.postDelayed({
            restartScheduled = false
            listen()
        }, RESTART_DELAY_MS)
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) {
            listener?.onRms((rmsdB / RMS_FULL_SCALE).coerceIn(0f, 1f))
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onPartialResults(partialResults: Bundle?) {
            bestResult(partialResults)?.takeIf { it.isNotBlank() }?.let { listener?.onPartial(it) }
        }

        override fun onResults(results: Bundle?) {
            bestResult(results)?.takeIf { it.isNotBlank() }?.let {
                consecutiveClientErrors = 0
                listener?.onFinal(it)
            }
            restart()
        }

        override fun onError(error: Int) {
            Log.w("MeetingSpeech", "recognition error $error (onDevice=$isOnDeviceAvailable)")
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> restart()
                SpeechRecognizer.ERROR_CLIENT -> {
                    consecutiveClientErrors++
                    if (consecutiveClientErrors > MAX_CLIENT_ERRORS) {
                        stop()
                        listener?.onError(error)
                    } else {
                        restart()
                    }
                }
                else -> {
                    stop()
                    listener?.onError(error)
                }
            }
        }
    }

    private fun bestResult(bundle: Bundle?): String? =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

    private companion object {
        const val RESTART_DELAY_MS = 250L
        const val MAX_CLIENT_ERRORS = 3
        const val RMS_FULL_SCALE = 10f
    }
}
