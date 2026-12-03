package com.example.screenassist

import android.os.Bundle
import android.service.voice.VoiceInteractionService

class JasperVoiceInteractionService : VoiceInteractionService() {

    override fun onReady() {
        super.onReady()
    }

    fun launchSession(args: Bundle? = null) {
        showSession(
            args,
            VoiceInteractionService.SHOW_WITH_SCREENSHOT or VoiceInteractionService.SHOW_WITH_ASSIST
        )
    }
}
