package com.detectstudio.sounddstv

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * SoundDS en la tele: cáscara mínima sobre la web de SoundDS.
 *
 * Fase 1 del proyecto grande (Android Auto + Fire TV): esta APK solo abre
 * https://soundds.duckdns.org en un WebView a pantalla completa, con
 * navegación por mando (D-pad nativo de WebView) y reenvío de las teclas
 * multimedia del mando (play/pausa, siguiente/anterior) a la página,
 * que ya las escucha como eventos de teclado.
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            /* Overscan de teles: algunas recortan los bordes de la imagen y
               la barra de la app salía cortada por arriba (Vontar, foto del
               15/12/2026). Un zoom inicial del 92 % da margen de seguridad
               sin que se note (la web sigue viéndose entera y grande). */
            setInitialScale(92)
            isFocusable = true
            isFocusableInTouchMode = true
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                // La música arranca sola al tocar en el mando (sin gesto táctil).
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                loadsImagesAutomatically = true
                // Interfaz pensada para móvil, mostrada en TV: se deja el
                // viewport de la página tal cual y se puede ampliar con el zoom del mando.
                useWideViewPort = false
                loadWithOverviewMode = false
                builtInZoomControls = true
                displayZoomControls = false
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true && error != null) {
                        val html = """
                            <html><body style="background:#0b0f0c;color:#e8f0e9;
                            font-family:sans-serif;text-align:center;padding-top:18vh">
                            <h1>SoundDS</h1>
                            <p>No se ha podido cargar la página.</p>
                            <p>Comprueba la conexión a internet de la tele<br>y vuelve a intentarlo.</p>
                            <p style="margin-top:2em;font-size:1.2em">Pulsa OK para reintentar</p>
                            </body></html>
                        """.trimIndent()
                        view?.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        pendingRetry = true
                    }
                }
            }
        }
        setContentView(webView)
        /* Horizontal SIEMPRE, sin confiar en el manifest: el AAPT dejó
           screenOrientation=7 (fullSensor) en la 0.2.3 y la tele pintaba
           como quisiera. Esto manda sobre el manifest. */
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        // Puente doble para «Sortir» (cerrar la app desde la página):
        //  1. shouldOverrideUrlLoading: la página navega a soundds://salir
        //     (funciona en CUALQUIER WebView, es la vía robusta);
        //  2. addJavascriptInterface: AndroidSalir.salir() directo.
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url != null && url.startsWith("soundds://salir")) {
                    finish()
                    return true
                }
                return false
            }
        }
        webView.addJavascriptInterface(object : Any() {
            @JavascriptInterface
            fun sortir() {
                runOnUiThread { finish() }
            }
        }, "AndroidSalir")
        webView.requestFocus()
        webView.loadUrl(INICIO)
    }

    private var pendingRetry = false

    /* Foco al siguiente (1) o anterior (-1) elemento escribible o clicable:
       campos de texto, botones, enlaces y listas. Si no lo hay en esa
       dirección, se deja como estaba. */
    private fun enfocar(direccion: Int) {
        val js = """
            (function(){
              var dir = $direccion;
              var todo = Array.prototype.slice.call(document.querySelectorAll(
                'input:not([disabled]):not([type=hidden]), textarea, select, button:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])'
              )).filter(function(e){ return e.offsetParent !== null; });
              if (!todo.length) return false;
              var i = todo.indexOf(document.activeElement);
              var sig = todo[(i + dir + todo.length) % todo.length];
              if (i < 0 && dir < 0) sig = todo[todo.length - 1];
              if (i < 0 && dir > 0) sig = todo[0];
              sig.focus();
              sig.scrollIntoView({block: 'center', behavior: 'smooth'});
              return true;
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event)
        }
        // Página de error: cualquier tecla reintenta la carga.
        if (pendingRetry) {
            pendingRetry = false
            webView.loadUrl(INICIO)
            return true
        }
        val nombre = when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "MediaPlayPause"
            KeyEvent.KEYCODE_MEDIA_PLAY -> "MediaPlay"
            KeyEvent.KEYCODE_MEDIA_PAUSE -> "MediaPause"
            KeyEvent.KEYCODE_MEDIA_NEXT -> "MediaSkipForward"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "MediaSkipBackward"
            KeyEvent.KEYCODE_MEDIA_STOP -> "MediaStop"
            else -> null
        }
        if (nombre != null) {
            val js = """
                (function(){
                  var opts = {key:'$nombre', code:'$nombre', bubbles:true, cancelable:true};
                  var t = document.activeElement || document.body;
                  t.dispatchEvent(new KeyboardEvent('keydown', opts));
                  document.dispatchEvent(new KeyboardEvent('keydown', opts));
                  return true;
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
            return true
        }
        /* Flechas del mando: el WebView nativo NO mueve el foco entre
           cuadros de texto (solo enlaces/botones) y en el login de SoundDS
           no se podía entrar en los campos (Albert, 15/12/2026). El puente
           JS mueve el foco al siguiente/anterior elemento escribible; OK
           (DPAD_CENTER) sobre un campo abre el teclado. */
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN -> { enfocar(1); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { enfocar(-1); return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                /* ¿Está el foco en un campo de texto? Abre el teclado;
                   si no, activa el enlace/botón enfocado. */
                val js = """
                    (function(){
                      var a = document.activeElement;
                      if (a && (a.tagName === 'INPUT' || a.tagName === 'TEXTAREA')) return 'campo';
                      if (a && a !== document.body) { a.click(); return 'otro'; }
                      return 'otro';
                    })();
                """.trimIndent()
                webView.evaluateJavascript(js) { v ->
                    if (v == "\"campo\"") {
                        runOnUiThread {
                            val imm = getSystemService(INPUT_METHOD_SERVICE)
                                    as android.view.inputmethod.InputMethodManager
                            imm.showSoftInput(webView, 0)
                        }
                    }
                }
                return true
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (webView.canGoBack()) {
                webView.goBack()
                return true
            }
            // Sin historial: atrás sale de la app (comportamiento de TV).
            finish()
            return true
        }
        // El resto (D-pad, OK/ENTER) lo maneja el foco nativo del WebView.
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        webView.requestFocus(View.FOCUS_DOWN)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        // Fase 2: la página LIGERA para teles (no la app completa).
        private const val INICIO = "https://soundds.duckdns.org/tv"
    }
}
