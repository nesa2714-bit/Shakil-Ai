
package com.shakilai.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    private var statusCallback: ((String) -> Unit)? = null
    private var resultCallback: ((String) -> Unit)? = null

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it) startListening()
            else statusCallback?.invoke("মাইক্রোফোন অনুমতি প্রয়োজন")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }

        setContent {
            var status by remember { mutableStateOf("আমি প্রস্তুত") }
            var heard by remember { mutableStateOf("শুনতে বাটনে চাপ দাও") }

            statusCallback = { status = it }

            resultCallback = { phrase ->
                heard = phrase

                val text = phrase.lowercase()

                if (text.contains("hey shakil") ||
                    text.contains("হেই শাকিল") ||
                    text.contains("হে শাকিল")) {

                    status = "Shakil AI জেগে উঠেছে"
                    speak("জি, বলুন। আমি শুনছি।")

                } else {
                    handleCommand(phrase)
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB69CFF),
                    background = Color(0xFF090914),
                    surface = Color(0xFF17172A)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090914)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {

                        Text(
                            "SHAKIL AI",
                            color = Color(0xFFD9CCFF),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Your Personal Voice Assistant",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        Spacer(Modifier.height(45.dp))

                        Box(
                            modifier = Modifier
                                .size(185.dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFF9B75FF),
                                            Color(0xFF39246D),
                                            Color(0xFF11111F)
                                        )
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "S",
                                color = Color.White,
                                fontSize = 85.sp,
                                fontWeight = FontWeight.Light
                            )
                        }

                        Spacer(Modifier.height(35.dp))

                        Text(
                            status,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            heard,
                            color = Color(0xFFBDB7D0),
                            fontSize = 15.sp
                        )

                        Spacer(Modifier.height(35.dp))

                        Button(
                            onClick = { requestPermission() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("🎙 কথা বলুন", fontSize = 18.sp)
                        }

                        Spacer(Modifier.height(18.dp))

                        Text(
                            "Say Hey Shakil to wake up",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "BD"))

            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
        }
    }

    private fun requestPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        val speech = recognizer ?: run {
            statusCallback?.invoke("Speech Recognition পাওয়া যায়নি")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন Hey Shakil")
        }

        speech.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                statusCallback?.invoke("আমি শুনছি...")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                statusCallback?.invoke("আবার চেষ্টা করুন")
            }

            override fun onResults(results: Bundle?) {
                val words = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()

                if (words != null) {
                    resultCallback?.invoke(words)
                } else {
                    statusCallback?.invoke("কথা বুঝতে পারিনি")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speech.startListening(intent)
    }

    private fun speak(message: String) {
        tts?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "shakil_voice"
        )
    }

    private fun handleCommand(command: String) {
        val c = command.lowercase()

        when {
            c.contains("ক্যামেরা") || c.contains("camera") -> {
                speak("ক্যামেরা খুলছি")
                runCatching {
                    startActivity(
                        Intent("android.media.action.IMAGE_CAPTURE")
                    )
                }
            }

            c.contains("সেটিংস") || c.contains("settings") -> {
                speak("সেটিংস খুলছি")
                startActivity(
                    Intent(android.provider.Settings.ACTION_SETTINGS)
                )
            }

            c.contains("facebook") || c.contains("ফেসবুক") -> {
                speak("ফেসবুক খুলছি")
                val app = packageManager.getLaunchIntentForPackage(
                    "com.facebook.katana"
                )
                if (app != null) startActivity(app)
                else speak("ফেসবুক পাওয়া যায়নি")
            }

            else -> speak("দুঃখিত, এই কমান্ডটি এখনো শেখানো হয়নি")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
