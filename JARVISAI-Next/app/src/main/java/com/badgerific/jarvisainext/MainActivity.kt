package com.badgerific.jarvisainext

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.badgerific.jarvisainext.commands.OfflineCommandRouter
import com.badgerific.jarvisainext.reliability.CrashReporter
import com.badgerific.jarvisainext.voice.SpeechInputController
import com.badgerific.jarvisainext.voice.SpeechOutput

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var speechInput: SpeechInputController
    private lateinit var speechOutput: SpeechOutput
    private val commandRouter = OfflineCommandRouter()

    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) speechInput.startListening() else status.text = "Microphone permission was not granted."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReporter.install(applicationContext)
        speechOutput = SpeechOutput(this)
        speechInput = SpeechInputController(
            context = this,
            onStatus = { message -> runOnUiThread { status.text = message } },
            onText = { text -> runOnUiThread { handleUtterance(text) } }
        )
        buildInterface()
        status.text = if (speechInput.usingOnDeviceRecognition) {
            "Ready · on-device speech recognition available"
        } else {
            "Ready · system speech service (offline support depends on installed service)"
        }
        transcript.text = "Tap the microphone and speak. The microphone is only used while listening."
    }

    private fun buildInterface() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
        }
        val heading = TextView(this).apply { text = "JARVISAI Next"; textSize = 28f; gravity = Gravity.CENTER }
        val subtitle = TextView(this).apply {
            text = "VOICE INTERFACE · OFFLINE-FIRST"; textSize = 12f; gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        status = TextView(this).apply { textSize = 14f; setPadding(12, 12, 12, 12) }
        transcript = TextView(this).apply { textSize = 17f; setPadding(12, 20, 12, 20) }
        val micButton = Button(this).apply {
            text = "TAP TO SPEAK"
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    speechInput.startListening()
                } else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        val input = EditText(this).apply { hint = "Or type a command…"; setSingleLine(true) }
        val send = Button(this).apply { text = "Send"; setOnClickListener { handleUtterance(input.text.toString()) } }
        val scroll = ScrollView(this).apply { addView(transcript) }
        content.addView(heading)
        content.addView(subtitle)
        content.addView(status)
        content.addView(micButton, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        content.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(input)
        content.addView(send)
        setContentView(content)
    }

    private fun handleUtterance(raw: String) {
        val utterance = raw.trim()
        if (utterance.isEmpty()) return
        transcript.text = "You: $utterance"
        when (commandRouter.parse(utterance)?.id) {
            "navigation.home" -> { speak("Certainly. Returning to the home screen."); moveTaskToBack(true) }
            "navigation.back" -> { speak("Going back."); onBackPressedDispatcher.onBackPressed() }
            "settings.open" -> { speak("Opening Android settings."); startActivity(Intent(Settings.ACTION_SETTINGS)) }
            "files.delete" -> speak("That operation is classified as critical. File deletion is not enabled in this build.")
            else -> speak("I heard you. This build currently supports a small set of offline commands. Conversational AI is the next integration.")
        }
    }

    private fun speak(message: String) {
        transcript.text = transcript.text.toString() + "\n\nJARVIS: $message"
        speechOutput.speak(message)
        status.text = "Ready"
    }

    override fun onDestroy() {
        if (::speechInput.isInitialized) speechInput.release()
        if (::speechOutput.isInitialized) speechOutput.shutdown()
        super.onDestroy()
    }
}
