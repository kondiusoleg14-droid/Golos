package app.golos

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import com.k2fsa.sherpa.onnx.*
import java.util.concurrent.Executors
import kotlin.concurrent.thread

private const val RATE = 16000
private const val MAX_SECONDS = 25

class VoiceIme : InputMethodService() {
    private val worker = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private var recognizer: OfflineRecognizer? = null
    private var mic: Button? = null
    @Volatile private var recording = false
    @Volatile private var cancelled = false
    private var busy = false

    override fun onCreate() {
        super.onCreate()
        worker.execute {
            val model = OfflineModelConfig(
                nemo = OfflineNemoEncDecCtcModelConfig(model = "model/model.int8.onnx"),
                tokens = "model/tokens.txt",
                numThreads = 4,
            )
            recognizer = OfflineRecognizer(assets, OfflineRecognizerConfig(modelConfig = model))
        }
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 16, 16, 48) }
        mic = Button(this).apply {
            text = "🎤 Говорить"
            textSize = 22f
            setOnClickListener { if (recording) recording = false else start() }
        }
        root.addView(mic, LinearLayout.LayoutParams(-1, (140 * resources.displayMetrics.density).toInt()))
        val row = LinearLayout(this)
        fun key(title: String, action: () -> Unit) = row.addView(
            Button(this).apply { text = title; setOnClickListener { action() } },
            LinearLayout.LayoutParams(0, -2, 1f))
        key("⌨") { switchToPreviousInputMethod() }
        key("Пробел") { currentInputConnection?.commitText(" ", 1) }
        key("⌫") { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
        key("⏎") { sendKeyChar('\n') }
        root.addView(row)
        return root
    }

    @SuppressLint("MissingPermission")
    private fun start() {
        if (busy) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            mic?.text = "Откройте приложение «Голос» и дайте микрофон"
            return
        }
        busy = true; recording = true; cancelled = false
        mic?.text = "⏹ Стоп (до $MAX_SECONDS с)"
        thread {
            val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, RATE * 2)
            val audio = FloatArray(RATE * MAX_SECONDS)
            val chunk = ShortArray(1600)
            var size = 0
            try {
                rec.startRecording()
                while (recording && size < audio.size) {
                    val n = rec.read(chunk, 0, minOf(chunk.size, audio.size - size))
                    if (n <= 0) break
                    for (i in 0 until n) audio[size++] = chunk[i] / 32768f
                }
                rec.stop()
            } catch (e: IllegalStateException) {
                size = 0
            } finally {
                rec.release()
                recording = false
            }
            ui.post { mic?.text = "Распознаю…" }
            worker.execute {
                val result = runCatching {
                    val r = recognizer!!
                    val stream = r.createStream()
                    try {
                        stream.acceptWaveform(audio.copyOf(size), RATE)
                        r.decode(stream)
                        r.getResult(stream).text.trim()
                    } finally { stream.release() }
                }
                ui.post {
                    busy = false
                    mic?.text = if (result.isSuccess) "🎤 Говорить" else "Ошибка, нажмите ещё раз"
                    val text = result.getOrNull().orEmpty()
                    if (!cancelled && text.isNotEmpty()) currentInputConnection?.commitText("$text ", 1)
                }
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        if (busy) cancelled = true
        recording = false
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        recording = false
        worker.execute { recognizer?.release() }
        super.onDestroy()
    }
}
