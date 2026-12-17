package menufoto.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * Arranque automático: Android avisa a esta clase cuando el aparato termina de encender
 * (BOOT_COMPLETED) y ella abre MainActivity.
 *
 * Requisitos:
 *  - La app tiene que haberse abierto al menos una vez después de instalarla
 *    (hasta entonces Android no le entrega este aviso).
 *  - Android 10+ no deja abrir pantallas desde segundo plano, salvo que la app tenga el
 *    permiso "Mostrar sobre otras apps" (SYSTEM_ALERT_WINDOW). Ver [canAutoStart].
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in BOOT_ACTIONS) return
        // Sin dirección configurada no hay nada que mostrar
        if (TvConfig.getUrl(context) == null) return

        val launch = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) // obligatorio al abrir desde fuera de una pantalla
        try {
            context.startActivity(launch)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo abrir la app al encender", e)
        }
    }

    companion object {
        private const val TAG = "MenuFotoTV"

        // QUICKBOOT_POWERON: algunas cajas y móviles envían este aviso en lugar de BOOT_COMPLETED
        private val BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
        )

        /** true si el arranque automático puede funcionar en este aparato. */
        fun canAutoStart(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)
    }
}
