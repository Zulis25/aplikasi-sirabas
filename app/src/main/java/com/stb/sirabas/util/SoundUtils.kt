package com.stb.sirabas.util

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager

object SoundUtils {
    fun playSound(context: Context, soundName: String) {
        try {
            val resId = context.resources.getIdentifier(soundName, "raw", context.packageName)
            if (resId != 0) {
                val mp = MediaPlayer.create(context, resId)
                mp?.setOnCompletionListener { it.release() }
                mp?.start()
                return
            }
        } catch (e: Exception) {
            // Fallback to system notification
        }

        try {
            val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, notification)?.play()
        } catch (e: Exception) {
            // Ignore
        }
    }
}
