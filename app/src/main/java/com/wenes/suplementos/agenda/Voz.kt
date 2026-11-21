package com.wenes.suplementos.agenda

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object Voz {
    /** Fala o texto e chama [fim] ao terminar (ou após 20 s, se algo travar). */
    fun falar(c: Context, texto: String, fim: () -> Unit) {
        var terminou = false
        val handler = Handler(Looper.getMainLooper())
        var tts: TextToSpeech? = null
        fun encerrar() {
            if (terminou) return
            terminou = true
            tts?.shutdown()
            fim()
        }
        handler.postDelayed({ encerrar() }, 20_000)
        tts = TextToSpeech(c.applicationContext) { status ->
            val t = tts
            if (status != TextToSpeech.SUCCESS || t == null) {
                handler.post { encerrar() }
                return@TextToSpeech
            }
            t.language = Locale.forLanguageTag("pt-BR")
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { handler.post { encerrar() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { handler.post { encerrar() } }
            })
            t.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "lembrete")
        }
    }
}
