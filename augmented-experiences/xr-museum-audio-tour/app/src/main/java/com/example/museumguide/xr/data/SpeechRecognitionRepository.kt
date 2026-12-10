/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide.xr.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizer
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import com.google.mlkit.genai.speechrecognition.speechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.speechRecognizerRequest
import java.io.IOException
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** The outcome of listening for a visitor's question. */
interface ListenResult {
    /** The visitor asked [text]. */
    data class Heard(val text: String) : ListenResult

    /** Nothing was understood, for example because the visitor didn't speak. */
    data object NotHeard : ListenResult

    /** This device can't recognize speech, so asking again won't help. */
    data object Unavailable : ListenResult
}

/** Listens for a visitor's spoken question. */
interface SpeechRecognitionRepository : AutoCloseable {
    /** Whether the speech model is installed and ready, so listening can start right away. */
    val isReady: Boolean

    /**
     * Gets the speech model ready, downloading it if needed. Returns false if this device can't
     * recognize speech.
     */
    suspend fun prepare(): Boolean

    /** Listens for one question. */
    suspend fun listenForQuestion(): ListenResult
}

/**
 * [SpeechRecognitionRepository] that uses on-device ML Kit GenAI Speech Recognition, with the
 * advanced model where the device supports it and the basic model otherwise.
 *
 * Records from the glasses' microphone over Bluetooth HFP when they're connected, and from the
 * phone's otherwise. [hostContext] must be the phone's context: a projected activity's context
 * belongs to the glasses, where the app has no microphone permission.
 */
class MlKitSpeechRecognitionRepository(
    val hostContext: Context,
    val locale: Locale = Locale.US,
) : SpeechRecognitionRepository {

    // Created by prepare(); null until then, or if this device can't recognize speech.
    private var recognizer: SpeechRecognizer? = null

    // Keeps prepare() at the start of the tour and a listen soon after from creating two clients.
    private val setupMutex = Mutex()

    override val isReady: Boolean
        get() = recognizer != null

    override suspend fun prepare(): Boolean = getReadyRecognizer() != null

    override suspend fun listenForQuestion(): ListenResult {
        // Recording for the recognizer needs Android 12 or later.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return ListenResult.Unavailable
        val recognizer = getReadyRecognizer() ?: return ListenResult.Unavailable
        return try {
            recognize(recognizer)?.let(ListenResult::Heard) ?: ListenResult.NotHeard
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Speech recognition failed", e)
            ListenResult.NotHeard
        }
    }

    /**
     * Returns what the visitor said, or null if nothing was understood. Listening ends after a
     * pause following the last words, an error, the end of the session, or
     * [LISTEN_TIMEOUT_MILLIS].
     */
    @RequiresApi(Build.VERSION_CODES.S)
    suspend fun recognize(recognizer: SpeechRecognizer): String? {
        val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
        return coroutineScope {
            val recording = launch(Dispatchers.IO) { recordInto(writeEnd) }
            val responses = Channel<SpeechRecognizerResponse>(Channel.UNLIMITED)
            val request = speechRecognizerRequest {
                audioSource = AudioSource.fromPfd(readEnd, AudioSource.Mode.STREAMING, AUDIO_FORMAT)
            }
            val session = launch {
                try {
                    recognizer.startRecognition(request).collect { responses.send(it) }
                } finally {
                    responses.close()
                }
            }
            // A question can span several final results if the visitor pauses mid-sentence.
            val finalTexts = mutableListOf<String>()
            var partialText: String? = null
            try {
                val deadline = SystemClock.elapsedRealtime() + LISTEN_TIMEOUT_MILLIS
                var pauseDeadline: Long? = null
                while (true) {
                    val waitMillis =
                        minOf(deadline, pauseDeadline ?: deadline) - SystemClock.elapsedRealtime()
                    if (waitMillis <= 0) break
                    // Null when the wait runs out; a closed channel means the session ended.
                    val result =
                        withTimeoutOrNull(waitMillis.milliseconds) { responses.receiveCatching() }
                            ?: break
                    when (val response = result.getOrNull() ?: break) {
                        is SpeechRecognizerResponse.PartialTextResponse -> {
                            partialText = response.text
                            // Still speaking, so don't end on a pause yet.
                            pauseDeadline = null
                        }

                        is SpeechRecognizerResponse.FinalTextResponse -> {
                            if (response.text.isNotBlank()) finalTexts += response.text
                            partialText = null
                            pauseDeadline =
                                SystemClock.elapsedRealtime() + PAUSE_AFTER_SPEECH_MILLIS
                        }

                        is SpeechRecognizerResponse.ErrorResponse -> {
                            Log.w(TAG, "Speech recognition failed", response.e)
                            break
                        }

                        is SpeechRecognizerResponse.CompletedResponse -> break

                        else -> Unit
                    }
                }
            } finally {
                recording.cancel()
                // Tells the service to stop reading, so it closes its copy of the pipe and the
                // recording can't block on a full pipe.
                withContext(NonCancellable) {
                    withTimeoutOrNull(STOP_TIMEOUT_MILLIS.milliseconds) {
                        runCatching { recognizer.stopRecognition() }
                            .onFailure { Log.w(TAG, "Couldn't stop speech recognition", it) }
                    }
                }
                session.cancel()
                readEnd.close()
            }
            (finalTexts + listOfNotNull(partialText))
                .joinToString(" ") { it.trim() }
                .trim()
                .takeIf { it.isNotEmpty() }
        }
    }

    /**
     * Records into [writeEnd] until canceled, then releases the microphone and closes the pipe.
     */
    @RequiresApi(Build.VERSION_CODES.S)
    suspend fun recordInto(writeEnd: ParcelFileDescriptor) {
        val audioManager = hostContext.getSystemService(AudioManager::class.java)
        var audioRecord: AudioRecord? = null
        var isUsingHfp = false
        try {
            if (ContextCompat.checkSelfPermission(hostContext, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            // A small multiple of the minimum buffer size keeps chunks short for low latency.
            val bufferSize =
                AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_MASK, ENCODING).coerceAtLeast(1) *
                    2
            val record =
                AudioRecord.Builder()
                    // Attributes the recording to the phone, where the permission was granted.
                    .setContext(hostContext)
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                    .setAudioFormat(AUDIO_FORMAT)
                    .setBufferSizeInBytes(bufferSize)
                    .build()
            audioRecord = record
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                Log.w(TAG, "Couldn't open the microphone")
                return
            }
            // Routes voice communication audio through the glasses' microphone, if they're
            // connected over Bluetooth HFP; otherwise, the phone's microphone is used.
            val hasBluetoothConnect =
                ContextCompat.checkSelfPermission(
                    hostContext,
                    Manifest.permission.BLUETOOTH_CONNECT,
                ) ==
                    PackageManager.PERMISSION_GRANTED
            val hfpDevice =
                if (hasBluetoothConnect) {
                    audioManager?.availableCommunicationDevices?.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                    }
                } else {
                    null
                }
            if (hfpDevice != null) {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                isUsingHfp = audioManager.setCommunicationDevice(hfpDevice)
            }
            Log.d(TAG, if (isUsingHfp) "Recording from the glasses" else "Recording from the phone")
            record.startRecording()
            val buffer = ByteArray(bufferSize)
            ParcelFileDescriptor.AutoCloseOutputStream(writeEnd).use { output ->
                while (currentCoroutineContext().isActive) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read < 0) break
                    if (read > 0) output.write(buffer, 0, read)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // The recognizer closed its end of the pipe; recording is no longer needed.
        } catch (e: RuntimeException) {
            Log.w(TAG, "Recording failed", e)
        } finally {
            audioRecord?.let { record ->
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
                record.release()
            }
            if (isUsingHfp) {
                audioManager?.clearCommunicationDevice()
                audioManager?.mode = AudioManager.MODE_NORMAL
            }
            writeEnd.close()
        }
    }

    // Returns the ready recognizer, installing the advanced model if this device supports it and
    // the basic one otherwise, or null if neither works.
    private suspend fun getReadyRecognizer(): SpeechRecognizer? = setupMutex.withLock {
        recognizer
            ?: (
                installModel(SpeechRecognizerOptions.Mode.MODE_ADVANCED)
                    ?: installModel(SpeechRecognizerOptions.Mode.MODE_BASIC)
                )
                .also { recognizer = it }
    }

    // Returns a client for [mode] once its model is installed, or null (closing the client) if this
    // device doesn't support it or its download fails.
    suspend fun installModel(mode: Int): SpeechRecognizer? {
        val client =
            SpeechRecognition.getClient(
                speechRecognizerOptions {
                    locale = this@MlKitSpeechRecognitionRepository.locale
                    preferredMode = mode
                },
            )
        try {
            var status = client.checkStatus()
            if (status == FeatureStatus.DOWNLOADABLE || status == FeatureStatus.DOWNLOADING) {
                client.download().collect { downloadStatus ->
                    when (downloadStatus) {
                        is DownloadStatus.DownloadCompleted -> status = FeatureStatus.AVAILABLE

                        is DownloadStatus.DownloadFailed ->
                            Log.w(
                                TAG,
                                "Speech model download failed (mode $mode)",
                                downloadStatus.e,
                            )

                        else -> Unit
                    }
                }
            }
            if (status == FeatureStatus.AVAILABLE) return client
            Log.w(TAG, "Speech recognition is unavailable (mode $mode, status $status)")
        } catch (e: CancellationException) {
            client.close()
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Speech model setup failed (mode $mode)", e)
        }
        client.close()
        return null
    }

    override fun close() {
        recognizer?.close()
        recognizer = null
    }

    companion object {
        const val TAG = "SpeechRecognition"

        // Longest time to listen for a question before giving up.
        const val LISTEN_TIMEOUT_MILLIS = 10_000L

        // How long a pause after the visitor's last words ends the question.
        const val PAUSE_AFTER_SPEECH_MILLIS = 1_500L

        // Longest time to wait for the service to stop listening.
        const val STOP_TIMEOUT_MILLIS = 1_000L

        // Bluetooth HFP input is limited to 16 kHz; mono 16-bit PCM is what the recognizer reads.
        const val SAMPLE_RATE = 16_000
        const val CHANNEL_MASK = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        val AUDIO_FORMAT: AudioFormat =
            AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(CHANNEL_MASK)
                .setEncoding(ENCODING)
                .build()
    }
}
