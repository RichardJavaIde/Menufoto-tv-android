package menufoto.tv

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Pantalla de configuración: se muestra en el primer arranque (no hay dirección guardada)
 * o cuando se entra por el acceso oculto (Menú 5 s / OK x7) desde MainActivity.
 */
class SetupActivity : AppCompatActivity() {

    private lateinit var autostartText: TextView
    private lateinit var autostartButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        val input = findViewById<EditText>(R.id.input_url)
        val error = findViewById<TextView>(R.id.text_error)
        val save = findViewById<Button>(R.id.button_save)
        val cancel = findViewById<Button>(R.id.button_cancel)
        val version = findViewById<TextView>(R.id.text_version)

        // Si ya había dirección (entrada por acceso oculto), se muestra para editarla
        val current = TvConfig.getUrl(this)
        input.setText(current ?: "https://")
        input.setSelection(input.text.length) // cursor al final
        input.requestFocus()

        // "Cancelar" solo tiene sentido si ya hay una dirección a la que volver
        cancel.visibility = if (current != null) View.VISIBLE else View.GONE
        cancel.setOnClickListener { finish() }

        version.text = getString(R.string.setup_version, appVersion())

        autostartText = findViewById(R.id.text_autostart)
        autostartButton = findViewById(R.id.button_autostart)
        autostartButton.setOnClickListener { requestOverlayPermission() }

        save.setOnClickListener {
            val url = TvConfig.normalize(input.text.toString())
            val errorRes = TvConfig.validate(url)
            if (errorRes != null) {
                error.setText(errorRes)
                error.visibility = View.VISIBLE
                input.requestFocus()
                return@setOnClickListener
            }
            TvConfig.saveUrl(this, url)
            // Reabre MainActivity desde cero para que cargue la dirección nueva
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        }

        // Botón "Listo/Ir" del teclado en pantalla = pulsar "Guardar y abrir"
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO) {
                save.performClick()
                true
            } else {
                false
            }
        }
    }

    // Al volver de los ajustes de Android, refrescar el estado del permiso
    override fun onResume() {
        super.onResume()
        refreshAutostart()
    }

    private fun refreshAutostart() {
        val enabled = BootReceiver.canAutoStart(this)
        autostartText.setText(if (enabled) R.string.autostart_on else R.string.autostart_off)
        autostartButton.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    /** Abre la pantalla de Android para conceder "Mostrar sobre otras apps". */
    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // Algunos aparatos (p. ej. Fire TV) ocultan esa pantalla: se concede por ADB
            autostartText.setText(R.string.autostart_adb)
        }
    }

    @Suppress("DEPRECATION")
    private fun appVersion(): String =
        packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
}
