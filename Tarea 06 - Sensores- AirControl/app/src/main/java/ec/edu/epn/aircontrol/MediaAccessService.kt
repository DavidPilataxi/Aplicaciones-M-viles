package ec.edu.epn.aircontrol

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

class MediaAccessService : NotificationListenerService()

object MediaActions {
    fun authorized(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(
            ComponentName(context, MediaAccessService::class.java)) == true
    fun sessions(context: Context): List<MediaController> {
        if (!authorized(context)) return emptyList()
        return runCatching {
            context.getSystemService(MediaSessionManager::class.java)
                ?.getActiveSessions(ComponentName(context, MediaAccessService::class.java)).orEmpty()
        }.getOrDefault(emptyList())
    }
    fun selected(context: Context, pkg: String): MediaController? {
        val list = sessions(context)
        return if (pkg.isBlank()) list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull() else list.firstOrNull { it.packageName == pkg }
    }
    fun execute(context: Context, action: String, pkg: String = ""): String {
        if (!authorized(context)) return "Concede acceso a notificaciones en Multimedia"
        val c = selected(context, pkg) ?: return "No hay sesión activa. Abre tu reproductor e inicia una canción."
        val state = c.playbackState
        val controls = c.transportControls
        return runCatching {
            when (action) {
                "restart" -> {
                    if (((state?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) == 0L)
                        return "El reproductor no permite volver al inicio de esta pista."
                    controls.seekTo(0L)
                    return "Se solicitó volver al inicio de la pista."
                }
                "toggle" -> if (state?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
                "play" -> controls.play()
                "pause" -> controls.pause()
                "next" -> controls.skipToNext()
                "previous" -> controls.skipToPrevious()
                else -> return "Acción no disponible"
            }
            "Comando enviado: " + when(action) {"toggle" -> "Reproducir / pausar"; "play" -> "Reproducir"; "pause" -> "Pausar"; "next" -> "Siguiente"; else -> "Anterior"}
        }.getOrElse { "No se pudo enviar el comando multimedia" }
    }
}
