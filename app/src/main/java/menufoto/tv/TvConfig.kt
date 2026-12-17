package menufoto.tv

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.edit

/**
 * Guarda y valida la dirección de la pantalla de TV.
 * SharedPreferences = pequeño almacén clave/valor que Android conserva aunque se apague el aparato
 * (se borra solo al desinstalar la app o al "Borrar datos").
 */
object TvConfig {

    private const val PREFS = "menufoto_tv"
    private const val KEY_URL = "tv_url"

    // Mismo patrón con el que la app web valida el token al leerlo: ^[A-Za-z0-9_-]{1,64}$
    private val TV_PATH = Regex("^/tv/[A-Za-z0-9_-]{1,64}$")

    fun getUrl(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_URL, null)

    fun saveUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_URL, url) }
    }

    /** Quita espacios y la barra final, para guardar siempre la dirección igual. */
    fun normalize(raw: String): String = raw.trim().trimEnd('/')

    /**
     * Devuelve null si la dirección es válida; si no, el texto de error (id de recurso) a mostrar.
     * Recibe la dirección ya normalizada.
     */
    @StringRes
    fun validate(url: String): Int? {
        if (url.isEmpty() || url == "https:") return R.string.error_empty
        val uri = Uri.parse(url)
        if (uri.scheme?.lowercase() != "https") return R.string.error_https
        val host = uri.host
        if (host.isNullOrEmpty() || !host.contains('.')) return R.string.error_host
        val path = uri.path ?: ""
        if (!TV_PATH.matches(path)) return R.string.error_path
        return null
    }
}
