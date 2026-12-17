package menufoto.tv

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Pantalla de entrada de la app. Decide qué mostrar:
 *  - si no hay dirección guardada → abre la configuración (SetupActivity);
 *  - si el WebView es demasiado viejo → aviso;
 *  - si todo está bien → WebView a pantalla completa con /tv/<token>.
 * Toda la lógica del reproductor vive en la app web de MenuFoto.
 */
class MainActivity : AppCompatActivity() {

    // Puede quedar en null si se redirige a la configuración o el WebView se cae
    private var webView: WebView? = null
    private lateinit var statusText: TextView
    private var tvUrl = ""

    private val handler = Handler(Looper.getMainLooper())

    // Fase 3: reintento cuando la página principal no carga
    private var pageError = false
    private val retryRunnable = Runnable { webView?.loadUrl(tvUrl) }

    // Acceso oculto 1: mantener pulsado Menú durante MENU_HOLD_MS
    private val openSettingsRunnable = Runnable { openSettings() }

    // Acceso oculto 2: pulsar OK OK_PRESSES veces en menos de OK_WINDOW_MS
    private var okPresses = 0
    private var firstOkTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = TvConfig.getUrl(this)
        if (url == null) {
            // Primer arranque: todavía no hay dirección
            startActivity(Intent(this, SetupActivity::class.java))
            finish()
            return
        }
        tvUrl = url

        enableEdgeToEdge() // dibujar detrás de las barras del sistema
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.text_status)

        // La pantalla nunca se apaga ni entra el protector mientras la app está abierta
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Atrás (y Esc en un teclado) no cierra la app; para salir queda el botón Inicio
        onBackPressedDispatcher.addCallback(this) { /* no hacer nada */ }

        val web = findViewById<WebView>(R.id.webview)
        webView = web

        // WebView demasiado viejo: la página de Next.js 16 no funcionaría (se vería en blanco)
        val version = webViewMajorVersion()
        if (version in 1 until MIN_WEBVIEW_VERSION) {
            showStatus(getString(R.string.status_old_webview, version, MIN_WEBVIEW_VERSION))
            return
        }

        setupWebView(web)
        web.loadUrl(tvUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(web: WebView) {
        web.setBackgroundColor(Color.BLACK) // sin destello blanco mientras carga
        with(web.settings) {
            javaScriptEnabled = true                 // Next.js necesita JavaScript
            domStorageEnabled = true                 // localStorage / sessionStorage
            mediaPlaybackRequiresUserGesture = false // videos/sonido sin tocar la pantalla
            useWideViewPort = true                   // respetar la etiqueta viewport de la página
            loadWithOverviewMode = true
        }
        web.webViewClient = TvWebViewClient()
        web.webChromeClient = WebChromeClient()
    }

    /**
     * Versión principal del WebView, leída del identificador del navegador ("... Chrome/120.0 ...").
     * Funciona en todas las versiones de Android. Devuelve -1 si no se puede saber.
     */
    private fun webViewMajorVersion(): Int = try {
        val userAgent = WebSettings.getDefaultUserAgent(this)
        Regex("Chrome/(\\d+)").find(userAgent)?.groupValues?.get(1)?.toInt() ?: -1
    } catch (e: Exception) {
        -1
    }

    private fun showStatus(text: String) {
        statusText.text = text
        statusText.visibility = View.VISIBLE
    }

    private fun hideStatus() {
        statusText.visibility = View.GONE
    }

    /** La página principal no cargó: aviso y nuevo intento en RETRY_MS. */
    private fun onMainFrameError() {
        pageError = true
        showStatus(getString(R.string.status_offline))
        handler.removeCallbacks(retryRunnable)
        handler.postDelayed(retryRunnable, RETRY_MS)
    }

    /**
     * Vigila la carga de la página. Solo reacciona a errores de la PÁGINA PRINCIPAL
     * (isForMainFrame): las consultas del reproductor (/api/tv/<token>, imágenes) las
     * maneja la propia app web, que ya sabe funcionar sin conexión.
     */
    private inner class TvWebViewClient : WebViewClient() {

        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            pageError = false
        }

        // Error de red: sin internet, dominio que no existe, tiempo agotado…
        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) onMainFrameError()
        }

        // Error del servidor (5xx): p. ej. mientras se reinicia el contenedor en Coolify.
        // Los 4xx no se reintentan: la app web muestra su propio mensaje.
        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
            if (request.isForMainFrame && errorResponse.statusCode >= 500) onMainFrameError()
        }

        override fun onPageFinished(view: WebView, url: String?) {
            if (!pageError) hideStatus()
        }

        // El proceso que dibuja la página murió (poca memoria, fallo). Sin esto se cerraría la app.
        // Solo existe desde Android 8; en versiones anteriores nunca se llama.
        @RequiresApi(Build.VERSION_CODES.O)
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            (view.parent as? ViewGroup)?.removeView(view)
            view.destroy()
            webView = null
            recreate() // vuelve a crear la pantalla con un WebView nuevo
            return true // "ya me encargué": Android no cierra la app
        }
    }

    /**
     * dispatchKeyEvent recibe TODAS las teclas del control antes que el WebView,
     * así podemos detectar las combinaciones ocultas.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            KeyEvent.KEYCODE_MENU -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    // Empieza la cuenta; si se suelta antes de tiempo, se cancela
                    handler.postDelayed(openSettingsRunnable, MENU_HOLD_MS)
                } else if (event.action == KeyEvent.ACTION_UP) {
                    handler.removeCallbacks(openSettingsRunnable)
                }
                return true // el botón Menú no hace nada más en la página
            }

            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    countOkPress(event.eventTime)
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun countOkPress(now: Long) {
        if (now - firstOkTime > OK_WINDOW_MS) {
            // Pasó demasiado tiempo: empieza una serie nueva
            firstOkTime = now
            okPresses = 0
        }
        okPresses++
        if (okPresses >= OK_PRESSES) {
            okPresses = 0
            firstOkTime = 0L
            openSettings()
        }
    }

    private fun openSettings() {
        startActivity(Intent(this, SetupActivity::class.java))
    }

    // Cada vez que la app recupera el foco, se vuelven a ocultar las barras del sistema
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            // Si alguien desliza desde el borde (tablet), aparecen un momento y se van solas
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onPause() {
        handler.removeCallbacks(openSettingsRunnable)
        webView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null) // cancela reintentos y cuentas pendientes
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    companion object {
        private const val MENU_HOLD_MS = 5_000L
        private const val OK_PRESSES = 7
        private const val OK_WINDOW_MS = 3_000L
        private const val RETRY_MS = 15_000L
        // Next.js 16 necesita Chrome 111+ (y el reproductor usa container-type, Chrome 105+)
        private const val MIN_WEBVIEW_VERSION = 111
    }
}
