package com.example.backendcursos.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewParent;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;

import com.example.backendcursos.R;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Mapa Leaflet (OpenStreetMap) dentro de un WebView.
 *  - Editable: el usuario toca el mapa, se coloca un marcador y se notifica (lat, lng).
 *  - Solo lectura: muestra el marcador sin permitir moverlo.
 * El WebView solo puede cargar Leaflet (unpkg) y los tiles de OSM; cualquier otro recurso
 * se bloquea y la navegacion queda deshabilitada.
 */
public class MapaUbicacionView extends FrameLayout {

    public interface Listener {
        void onUbicacionSeleccionada(double latitud, double longitud);
    }

    public static final double LAT_DEFECTO = 4.65;    // Bogota
    public static final double LNG_DEFECTO = -74.08;

    // Origen "falso" https: OSM exige un Referer valido en las peticiones de tiles.
    private static final String BASE_URL = "https://mapa.backendcursos.app/";
    private static final Set<String> HOSTS_PERMITIDOS = new HashSet<>(Arrays.asList(
            "mapa.backendcursos.app", "unpkg.com",
            "a.tile.openstreetmap.org", "b.tile.openstreetmap.org", "c.tile.openstreetmap.org"));

    private final WebView webView;
    private final TextView tvMensaje;

    private Listener listener;
    private boolean soloLectura;
    private boolean cargado;
    private boolean listo;
    private Double latitud;
    private Double longitud;

    public MapaUbicacionView(Context context) {
        this(context, null);
    }

    public MapaUbicacionView(Context context, AttributeSet attrs) {
        super(context, attrs);

        webView = new WebView(context);
        addView(webView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        tvMensaje = new TextView(context);
        tvMensaje.setGravity(Gravity.CENTER);
        tvMensaje.setPadding(dp(16), dp(16), dp(16), dp(16));
        tvMensaje.setTextColor(Color.parseColor("#8E0000"));
        tvMensaje.setBackgroundColor(Color.parseColor("#FFEBEE"));
        tvMensaje.setVisibility(GONE);
        tvMensaje.setOnClickListener(v -> recargar());
        addView(tvMensaje, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        configurarWebView();
    }

    // ------------------------------------------------------------------ API publica

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setSoloLectura(boolean soloLectura) {
        this.soloLectura = soloLectura;
        if (listo) evaluar("setSoloLectura(" + soloLectura + ")");
    }

    /** Muestra (y centra) el marcador. Si todavia no esta listo se aplica al terminar de cargar. */
    public void setUbicacion(Double latitud, Double longitud) {
        this.latitud = latitud;
        this.longitud = longitud;
        if (listo) aplicarEstado();
    }

    /** Carga el mapa la primera vez que se necesita (no hace nada si ya esta cargado). */
    public void cargar() {
        if (cargado) return;
        cargado = true;
        listo = false;
        ocultarMensaje();
        try {
            webView.loadDataWithBaseURL(BASE_URL, leerHtml(), "text/html", "UTF-8", null);
        } catch (IOException e) {
            mostrarMensaje(R.string.mapa_error_carga);
        }
    }

    public void recargar() {
        cargado = false;
        cargar();
    }

    /** Llamar desde onDestroy() de la Activity. */
    public void destruir() {
        removeView(webView);
        webView.stopLoading();
        webView.destroy();
    }

    // ------------------------------------------------------------------ Internos

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    private void configurarWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);      // necesario para Leaflet (solo en este WebView)
        s.setDomStorageEnabled(true);      // Leaflet lo usa para cache de tiles
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setGeolocationEnabled(false);
        s.setUserAgentString(s.getUserAgentString() + " BackendCursos/1.0");

        webView.addJavascriptInterface(new Puente(), "AndroidMapa");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String esquema = uri.getScheme();
                boolean local = "data".equals(esquema) || "about".equals(esquema) || "blob".equals(esquema);
                boolean permitido = local
                        || ("https".equals(esquema) && HOSTS_PERMITIDOS.contains(uri.getHost()));
                if (permitido) return null;   // dejar que el WebView lo cargue
                return new WebResourceResponse("text/plain", "UTF-8", 403, "Bloqueado",
                        null, new ByteArrayInputStream(new byte[0]));
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Sin navegacion dentro del WebView. Solo los enlaces de atribucion se abren afuera.
                String host = request.getUrl().getHost();
                if (host != null && (host.endsWith("openstreetmap.org") || host.endsWith("leafletjs.com"))) {
                    try {
                        getContext().startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (Exception ignorada) {
                        // Sin navegador disponible.
                    }
                }
                return true;
            }
        });

        // El mapa vive dentro de un ScrollView: que el gesto sobre el mapa no mueva la pagina.
        webView.setOnTouchListener((v, event) -> {
            ViewParent padre = getParent();
            if (padre != null) {
                int accion = event.getActionMasked();
                padre.requestDisallowInterceptTouchEvent(
                        accion != MotionEvent.ACTION_UP && accion != MotionEvent.ACTION_CANCEL);
            }
            return false;
        });
    }

    private void aplicarEstado() {
        evaluar("setSoloLectura(" + soloLectura + ")");
        if (latitud != null && longitud != null) {
            evaluar(String.format(Locale.US, "colocar(%f,%f,true)", latitud, longitud));
        } else {
            evaluar("quitarMarcador()");
        }
    }

    private void evaluar(String js) {
        webView.evaluateJavascript(js, null);
    }

    private String leerHtml() throws IOException {
        try (InputStream in = getContext().getAssets().open("mapa_ubicacion.html");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return out.toString("UTF-8");
        }
    }

    private void mostrarMensaje(@StringRes int texto) {
        tvMensaje.setText(texto);
        tvMensaje.setVisibility(VISIBLE);
    }

    private void ocultarMensaje() {
        tvMensaje.setVisibility(GONE);
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    /** Puente JS -> Android. Los metodos llegan en un hilo del WebView: se pasa al principal. */
    private class Puente {
        @JavascriptInterface
        public void onMapaListo() {
            post(() -> {
                listo = true;
                ocultarMensaje();
                aplicarEstado();
            });
        }

        @JavascriptInterface
        public void onUbicacionSeleccionada(double lat, double lng) {
            post(() -> {
                latitud = lat;
                longitud = lng;
                if (listener != null) listener.onUbicacionSeleccionada(lat, lng);
            });
        }

        @JavascriptInterface
        public void onErrorCarga() {
            post(() -> mostrarMensaje(R.string.mapa_error_carga));
        }

        @JavascriptInterface
        public void onSinConexion() {
            post(() -> mostrarMensaje(R.string.mapa_sin_conexion));
        }
    }
}
