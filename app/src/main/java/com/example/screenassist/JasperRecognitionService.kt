package com.example.screenassist

import android.content.Intent
import android.speech.RecognitionService
import android.speech.RecognitionListener

class JasperRecognitionService : RecognitionService() {

    override fun onStartListening(intent: Intent?, listener: Callback?) {
        try {
            listener?.error(SPEECH_CLIENT)
        } catch (_: Exception) {
        }
    }

    override fun onCancel(listener: Callback?) {
    }

    override fun onStopListening(listener: Callback?) {
    }
}
