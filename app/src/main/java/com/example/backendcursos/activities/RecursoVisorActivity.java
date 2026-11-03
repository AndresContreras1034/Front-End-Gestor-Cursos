package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.backendcursos.repositories.EntregaRepository;
import com.example.backendcursos.repositories.RecursoRepository;
import com.example.backendcursos.utils.ArchivoUtils;
import com.example.backendcursos.utils.SessionManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import okhttp3.ResponseBody;
import retrofit2.Response;

/**
 * Visor de recursos y archivos entregados (no obliga a descargar los previsualizables):
 *  - PDF: se renderiza página por página con PdfRenderer.
 *  - Imagen y texto: se muestran directamente.
 *  - ZIP: se lista su contenido y se pueden previsualizar imágenes y textos.
 *  - Otros formatos: se ofrecen a una aplicación instalada compatible.
 *
 * Los archivos se guardan solo en la caché temporal de la app, que se borra al cerrar la pantalla.
 *
 * Extras: "recursoId" (int), "nombre" (String), "tipo" (String, archivoTipo del recurso).
 */
public class RecursoVisorActivity extends AppCompatActivity {

    private static final int MAX_PREVIEW_BYTES = 5 * 1024 * 1024;
    private static final int MAX_ENTRADAS_ZIP = 500;

    public static final String EXTRA_RECURSO_ID = "recursoId";
    public static final String EXTRA_NOMBRE = "nombre";
    public static final String EXTRA_TIPO = "tipo";
    public static final String EXTRA_CURSO_ID = "cursoId";
    public static final String EXTRA_ACTIVIDAD_ID = "actividadId";
    public static final String EXTRA_ENTREGA_ID = "entregaId";

    private int recursoId;
    private int cursoId;
    private int actividadId;
    private int entregaId;
    private int usuarioId;
    private String tipo;
    private String nombreArchivo;

    private FrameLayout contenedor;

    private File archivoTemporal;
    private PdfRenderer pdfRenderer;
    private ParcelFileDescriptor pdfFd;

    private final List<String> nombresZip = new ArrayList<>();
    private final List<Long> tamanosZip = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        recursoId = getIntent().getIntExtra(EXTRA_RECURSO_ID, -1);
        cursoId = getIntent().getIntExtra(EXTRA_CURSO_ID, -1);
        actividadId = getIntent().getIntExtra(EXTRA_ACTIVIDAD_ID, -1);
        entregaId = getIntent().getIntExtra(EXTRA_ENTREGA_ID, -1);
        nombreArchivo = getIntent().getStringExtra(EXTRA_NOMBRE);
        tipo = getIntent().getStringExtra(EXTRA_TIPO);
        usuarioId = new SessionManager(this).getUsuarioId();

        construirUI(nombreArchivo);

        boolean esEntrega = cursoId > 0 && actividadId > 0 && entregaId > 0;
        if ((!esEntrega && recursoId <= 0) || usuarioId <= 0) {
            mostrarMensaje("Recurso no válido");
            return;
        }

        descargarArchivo(esEntrega);
    }

    // ---------------------------------------------------------------------
    // UI base
    // ---------------------------------------------------------------------

    private void construirUI(String nombre) {
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(16), dp(24), dp(16), dp(16));

        Button btnAtras = new Button(this);
        btnAtras.setText("← Atrás");
        btnAtras.setOnClickListener(v -> finish());
        raiz.addView(btnAtras, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView titulo = new TextView(this);
        titulo.setText(nombre != null ? nombre : "Recurso");
        titulo.setTextSize(18);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(0, dp(8), 0, dp(8));
        raiz.addView(titulo);

        contenedor = new FrameLayout(this);
        raiz.addView(contenedor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        ProgressBar progreso = new ProgressBar(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        contenedor.addView(progreso, params);

        setContentView(raiz);
    }

    private void mostrarMensaje(String mensaje) {
        contenedor.removeAllViews();
        TextView tv = new TextView(this);
        tv.setText(mensaje);
        tv.setTextSize(15);
        tv.setGravity(Gravity.CENTER);
        contenedor.addView(tv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    // ---------------------------------------------------------------------
    // Carga del archivo (hilo aparte: la red no puede ir en el hilo principal)
    // ---------------------------------------------------------------------

    private void descargarArchivo(boolean esEntrega) {
        new Thread(() -> {
            try {
                Response<ResponseBody> response = esEntrega
                        ? new EntregaRepository().descargarArchivoEntrega(
                                cursoId, actividadId, entregaId, usuarioId, false
                        ).execute()
                        : new RecursoRepository().descargarArchivo(recursoId, usuarioId).execute();

                if (!response.isSuccessful() || response.body() == null) {
                    String mensaje = mensajeError(response);
                    runOnUiThread(() -> mostrarMensaje(mensaje));
                    return;
                }

                ResponseBody body = response.body();
                String extension = extensionArchivo(nombreArchivo);
                String claveArchivo = esEntrega ? "entrega_" + entregaId : "recurso_" + recursoId;
                File destino = new File(getCacheDir(), "visor_" + claveArchivo + extension);
                try (InputStream in = body.byteStream();
                     FileOutputStream out = new FileOutputStream(destino)) {
                    byte[] buffer = new byte[8192];
                    int leidos;
                    while ((leidos = in.read(buffer)) != -1) {
                        out.write(buffer, 0, leidos);
                    }
                }

                String tipoFinal = (tipo != null && !tipo.isEmpty())
                        ? tipo
                        : (body.contentType() != null ? body.contentType().toString() : "");
                String tipoBase = tipoFinal.split(";", 2)[0].trim();
                if (tipoBase.isEmpty()
                        || "application/octet-stream".equalsIgnoreCase(tipoBase)) {
                    tipoFinal = mimePorExtension(extension);
                } else {
                    tipoFinal = tipoBase;
                }

                String tipoParaMostrar = tipoFinal;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        destino.delete();
                        return;
                    }
                    archivoTemporal = destino;
                    mostrarSegunTipo(tipoParaMostrar);
                });
            } catch (Exception e) {
                String mensaje = "No se pudo cargar el archivo: " + e.getMessage();
                runOnUiThread(() -> mostrarMensaje(mensaje));
            }
        }).start();
    }

    private void mostrarSegunTipo(String tipoCrudo) {
        String t = tipoCrudo.toLowerCase(Locale.ROOT);
        int punto = t.indexOf(';');
        if (punto >= 0) t = t.substring(0, punto).trim();

        if (t.equals("application/pdf")) {
            mostrarPdf();
        } else if (t.startsWith("image/")) {
            mostrarImagen();
        } else if (t.equals("application/zip") || t.equals("application/x-zip-compressed")) {
            mostrarZip();
        } else if (t.equals("text/plain")) {
            mostrarTexto();
        } else {
            abrirConOtraAplicacion(tipoCrudo);
        }
    }

    private void mostrarTexto() {
        if (archivoTemporal.length() > MAX_PREVIEW_BYTES) {
            mostrarMensaje("El archivo de texto es demasiado grande para previsualizarlo");
            return;
        }

        try (InputStream input = new java.io.FileInputStream(archivoTemporal);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = input.read(buffer)) != -1) {
                output.write(buffer, 0, leidos);
            }

            TextView texto = new TextView(this);
            texto.setText(new String(output.toByteArray(), StandardCharsets.UTF_8));
            texto.setTextIsSelectable(true);
            texto.setPadding(dp(12), dp(8), dp(12), dp(8));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(texto);
            contenedor.removeAllViews();
            contenedor.addView(scroll, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
        } catch (IOException e) {
            mostrarMensaje("No se pudo leer el archivo de texto: " + e.getMessage());
        }
    }

    private void abrirConOtraAplicacion(String tipoArchivo) {
        try {
            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    archivoTemporal
            );
            Intent abrir = new Intent(Intent.ACTION_VIEW);
            abrir.setDataAndType(uri, tipoArchivo);
            abrir.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(abrir, "Abrir archivo con"));
            finish();
        } catch (ActivityNotFoundException e) {
            mostrarMensaje("No hay una aplicación instalada para abrir este archivo. "
                    + "Instala un visor compatible e inténtalo de nuevo.");
        } catch (IllegalArgumentException e) {
            mostrarMensaje("No se pudo compartir el archivo con otra aplicación: "
                    + e.getMessage());
        }
    }

    private String extensionArchivo(String nombre) {
        if (nombre == null) return "";
        int punto = nombre.lastIndexOf('.');
        if (punto < 0 || punto == nombre.length() - 1) return "";
        String extension = nombre.substring(punto).toLowerCase(Locale.ROOT);
        return extension.matches("\\.[a-z0-9]{1,10}") ? extension : "";
    }

    private String mimePorExtension(String extension) {
        switch (extension) {
            case ".pdf": return "application/pdf";
            case ".png": return "image/png";
            case ".jpg":
            case ".jpeg": return "image/jpeg";
            case ".gif": return "image/gif";
            case ".webp": return "image/webp";
            case ".zip": return "application/zip";
            case ".txt":
            case ".md":
            case ".csv": return "text/plain";
            case ".doc": return "application/msword";
            case ".docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default: return "application/octet-stream";
        }
    }

    // ---------------------------------------------------------------------
    // PDF
    // ---------------------------------------------------------------------

    private void mostrarPdf() {
        try {
            pdfFd = ParcelFileDescriptor.open(archivoTemporal, ParcelFileDescriptor.MODE_READ_ONLY);
            pdfRenderer = new PdfRenderer(pdfFd);
        } catch (IOException | SecurityException e) {
            mostrarMensaje("No se pudo abrir el PDF: " + e.getMessage());
            return;
        }

        ListView lista = new ListView(this);
        lista.setDivider(null);
        lista.setAdapter(new PaginasPdfAdapter());

        contenedor.removeAllViews();
        contenedor.addView(lista, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // Renderiza las páginas bajo demanda y guarda unas pocas en caché para no agotar memoria
    private class PaginasPdfAdapter extends BaseAdapter {

        private final LruCache<Integer, Bitmap> cache =
                new LruCache<Integer, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                    @Override
                    protected int sizeOf(Integer key, Bitmap value) {
                        return value.getByteCount() / 1024;
                    }
                };

        @Override public int getCount() { return pdfRenderer != null ? pdfRenderer.getPageCount() : 0; }
        @Override public Object getItem(int position) { return position; }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView imagen;
            if (convertView instanceof ImageView) {
                imagen = (ImageView) convertView;
            } else {
                imagen = new ImageView(RecursoVisorActivity.this);
                imagen.setLayoutParams(new AbsListView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                imagen.setAdjustViewBounds(true);
                imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
                imagen.setPadding(0, 0, 0, dp(8));
            }

            Bitmap pagina = cache.get(position);
            if (pagina == null) {
                pagina = renderizarPagina(position);
                if (pagina != null) cache.put(position, pagina);
            }
            imagen.setImageBitmap(pagina);
            return imagen;
        }
    }

    private Bitmap renderizarPagina(int indice) {
        if (pdfRenderer == null) return null;
        try (PdfRenderer.Page pagina = pdfRenderer.openPage(indice)) {
            int ancho = getResources().getDisplayMetrics().widthPixels - dp(32);
            int alto = (int) ((float) ancho * pagina.getHeight() / pagina.getWidth());
            Bitmap bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE); // PdfRenderer dibuja sobre transparente
            pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return bitmap;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // Imagen
    // ---------------------------------------------------------------------

    private void mostrarImagen() {
        Bitmap bitmap = ArchivoUtils.decodificarBitmapDesdeArchivo(archivoTemporal.getAbsolutePath(), 2048);
        if (bitmap == null) {
            mostrarMensaje("No se pudo mostrar la imagen");
            return;
        }

        ImageView imagen = new ImageView(this);
        imagen.setImageBitmap(bitmap);
        imagen.setAdjustViewBounds(true);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(imagen, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        contenedor.removeAllViews();
        contenedor.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ---------------------------------------------------------------------
    // ZIP: lista el contenido; previsualiza imágenes y textos (todo en memoria, nada se extrae a disco)
    // ---------------------------------------------------------------------

    private void mostrarZip() {
        nombresZip.clear();
        tamanosZip.clear();

        try (ZipFile zip = new ZipFile(archivoTemporal)) {
            Enumeration<? extends ZipEntry> entradas = zip.entries();
            while (entradas.hasMoreElements() && nombresZip.size() < MAX_ENTRADAS_ZIP) {
                ZipEntry entrada = entradas.nextElement();
                if (entrada.isDirectory()) continue;
                nombresZip.add(entrada.getName());
                tamanosZip.add(entrada.getSize());
            }
        } catch (IOException e) {
            mostrarMensaje("No se pudo leer el ZIP: " + e.getMessage());
            return;
        }

        if (nombresZip.isEmpty()) {
            mostrarMensaje("El ZIP está vacío");
            return;
        }

        List<String> filas = new ArrayList<>();
        for (int i = 0; i < nombresZip.size(); i++) {
            filas.add(nombresZip.get(i) + "  (" + formatearTamano(tamanosZip.get(i)) + ")");
        }

        LinearLayout envoltorio = new LinearLayout(this);
        envoltorio.setOrientation(LinearLayout.VERTICAL);

        TextView cabecera = new TextView(this);
        cabecera.setText("Contenido del ZIP (" + nombresZip.size() + " archivos). "
                + "Toca una imagen o un .txt para verlo.");
        cabecera.setPadding(0, 0, 0, dp(8));
        envoltorio.addView(cabecera);

        ListView lista = new ListView(this);
        lista.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, filas));
        lista.setOnItemClickListener((parent, view, position, id) ->
                previsualizarEntradaZip(nombresZip.get(position), tamanosZip.get(position)));
        envoltorio.addView(lista, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        contenedor.removeAllViews();
        contenedor.addView(envoltorio, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void previsualizarEntradaZip(String nombre, long tamano) {
        String minuscula = nombre.toLowerCase(Locale.ROOT);
        boolean esImagen = minuscula.endsWith(".png") || minuscula.endsWith(".jpg")
                || minuscula.endsWith(".jpeg") || minuscula.endsWith(".gif")
                || minuscula.endsWith(".webp");
        boolean esTexto = minuscula.endsWith(".txt") || minuscula.endsWith(".md")
                || minuscula.endsWith(".csv");

        if (!esImagen && !esTexto) {
            Toast.makeText(this, "Este archivo no se puede previsualizar dentro de la app", Toast.LENGTH_SHORT).show();
            return;
        }
        if (tamano > MAX_PREVIEW_BYTES) {
            Toast.makeText(this, "El archivo es demasiado grande para previsualizarlo", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try (ZipFile zip = new ZipFile(archivoTemporal)) {
                ZipEntry entrada = zip.getEntry(nombre);
                if (entrada == null) throw new IOException("Archivo no encontrado en el ZIP");

                ByteArrayOutputStream salida = new ByteArrayOutputStream();
                try (InputStream in = zip.getInputStream(entrada)) {
                    byte[] buffer = new byte[8192];
                    int leidos;
                    int total = 0;
                    while ((leidos = in.read(buffer)) != -1) {
                        total += leidos;
                        if (total > MAX_PREVIEW_BYTES) {
                            throw new IOException("El archivo es demasiado grande para previsualizarlo");
                        }
                        salida.write(buffer, 0, leidos);
                    }
                }
                byte[] datos = salida.toByteArray();

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    mostrarDialogoVistaPrevia(nombre, datos, esImagen);
                });
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void mostrarDialogoVistaPrevia(String nombre, byte[] datos, boolean esImagen) {
        View contenido;
        if (esImagen) {
            Bitmap bitmap = ArchivoUtils.decodificarBitmap(datos, 2048);
            if (bitmap == null) {
                Toast.makeText(this, "No se pudo mostrar la imagen", Toast.LENGTH_SHORT).show();
                return;
            }
            ImageView imagen = new ImageView(this);
            imagen.setImageBitmap(bitmap);
            imagen.setAdjustViewBounds(true);
            contenido = imagen;
        } else {
            TextView texto = new TextView(this);
            texto.setText(new String(datos, StandardCharsets.UTF_8));
            texto.setPadding(dp(16), dp(8), dp(16), dp(8));
            contenido = texto;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(contenido);

        new AlertDialog.Builder(this)
                .setTitle(nombre)
                .setView(scroll)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private String formatearTamano(long bytes) {
        if (bytes < 0) return "tamaño desconocido";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    // Lee el mensaje {"error": "..."} del backend; si no hay, usa el código HTTP
    private String mensajeError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String cuerpo = response.errorBody().string();
                String mensaje = new JSONObject(cuerpo).optString("error", "");
                if (!mensaje.isEmpty()) return mensaje;
            }
        } catch (Exception ignorada) {
            // se usa el mensaje por defecto
        }
        return "Error (" + response.code() + ")";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (pdfRenderer != null) pdfRenderer.close();
            if (pdfFd != null) pdfFd.close();
        } catch (IOException ignorada) {
            // nada que hacer al cerrar
        }
        if (archivoTemporal != null) archivoTemporal.delete();
    }
}