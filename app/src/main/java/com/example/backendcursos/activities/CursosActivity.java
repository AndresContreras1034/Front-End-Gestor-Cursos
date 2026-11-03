package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.database.DatabaseHelper;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.Recurso;
import com.example.backendcursos.repositories.CursoGestionRepository;
import com.example.backendcursos.repositories.CursoRepository;
import com.example.backendcursos.repositories.RecursoRepository;
import com.example.backendcursos.utils.ArchivoUtils;
import com.example.backendcursos.utils.SessionManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CursosActivity extends AppCompatActivity {

    public static final String EXTRA_MODO = "modo";
    public static final String MODO_ADMINISTRAR = "administrar";
    public static final String MODO_CREAR = "crear";
    public static final String MODO_MIS_CURSOS = "mis_cursos";

    private String modo;
    private View layoutFormularioCurso, layoutListaCursos;
    private TextView tvTituloCursos;

    private EditText etNombreCurso, etDescripcionCurso;
    private Button btnGuardarCurso, btnCancelarEdicion, btnAtras, btnNuevoCurso;
    private LinearLayout layoutMisCursos;
    private CursoRepository cursoRepository;
    private SessionManager sessionManager;
    private int cursoEditandoId = -1;

    // ---- SQLite local (laboratorio) ----
    private DatabaseHelper dbHelper;
    private Button btnGuardarSqlite, btnConsultarSqlite;

    // ---- Imagen del curso ----
    private ImageView ivImagenCurso;
    private Button btnSeleccionarImagenCurso;
    private String imagenCursoBase64;
    private ActivityResultLauncher<String[]> imagePickerLauncher;

    // ---- Estado para el picker de archivo del diálogo "Publicar recurso" ----
    private Uri archivoSeleccionadoUri;
    private TextView tvArchivoSeleccionado;
    private ActivityResultLauncher<String[]> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cursos);

        etNombreCurso = findViewById(R.id.etNombreCurso);
        etDescripcionCurso = findViewById(R.id.etDescripcionCurso);
        btnGuardarCurso = findViewById(R.id.btnCrearCurso);
        btnCancelarEdicion = findViewById(R.id.btnCancelarEdicion);
        btnAtras = findViewById(R.id.btnAtras);
        btnNuevoCurso = findViewById(R.id.btnNuevoCurso);
        layoutMisCursos = findViewById(R.id.layoutMisCursos);

        ivImagenCurso = findViewById(R.id.ivImagenCurso);
        btnSeleccionarImagenCurso = findViewById(R.id.btnSeleccionarImagenCurso);

        layoutFormularioCurso = findViewById(R.id.layoutFormularioCurso);
        layoutListaCursos = findViewById(R.id.layoutListaCursos);
        tvTituloCursos = findViewById(R.id.tvTituloCursos);
        modo = getIntent().getStringExtra(EXTRA_MODO);
        aplicarModo();

        cursoRepository = new CursoRepository();
        sessionManager = new SessionManager(this);

        dbHelper = new DatabaseHelper(this);
        btnGuardarSqlite = findViewById(R.id.btnGuardarSqlite);
        btnConsultarSqlite = findViewById(R.id.btnConsultarSqlite);
        guardarEnSqlite();
        consultarSqlite();

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) {
                        return;
                    }

                    String b64 = imagenABase64(uri);

                    if (b64 == null) {
                        Toast.makeText(this, "No se pudo leer la imagen", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    imagenCursoBase64 = b64;

                    Bitmap bmp = ArchivoUtils.base64ToBitmap(b64, 800);

                    if (bmp != null) {
                        ivImagenCurso.setImageBitmap(bmp);
                    }
                }
        );

        btnSeleccionarImagenCurso.setOnClickListener(v ->
                imagePickerLauncher.launch(new String[]{"image/*"})
        );

        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        archivoSeleccionadoUri = uri;

                        if (tvArchivoSeleccionado != null) {
                            tvArchivoSeleccionado.setText("Archivo: "
                                    + ArchivoUtils.obtenerNombreArchivo(getContentResolver(), uri));
                        }
                    }
                }
        );

        btnGuardarCurso.setOnClickListener(v -> guardarCurso());
        btnNuevoCurso.setOnClickListener(v ->
                startActivity(new Intent(this, CursoFormActivity.class)));
        btnCancelarEdicion.setOnClickListener(v -> cancelarEdicion());

        // Vuelve siempre al panel del docente, aunque esta pantalla sea la primera de la pila
        btnAtras.setOnClickListener(v -> volverAlPanel());

        // El botón/gesto "atrás" del sistema se comporta igual
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                volverAlPanel();
            }
        });

    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarMisCursos();
    }

    private void volverAlPanel() {
        Intent intent = new Intent(this, DocenteActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void aplicarModo() {
        layoutFormularioCurso.setVisibility(View.GONE);

        if (MODO_CREAR.equals(modo)) {
            tvTituloCursos.setText("Crear curso");
            layoutListaCursos.setVisibility(View.GONE);
            btnNuevoCurso.setVisibility(View.VISIBLE);
            findViewById(R.id.tvAyudaNuevoCurso).setVisibility(View.VISIBLE);

        } else if (MODO_MIS_CURSOS.equals(modo)) {
            tvTituloCursos.setText("Mis cursos");

        } else {
            tvTituloCursos.setText("Administrar cursos");
            btnNuevoCurso.setVisibility(View.VISIBLE);
            findViewById(R.id.tvAyudaNuevoCurso).setVisibility(View.VISIBLE);
        }
    }

    private void guardarCurso() {
        if (cursoEditandoId == -1) {
            startActivity(new Intent(this, CursoFormActivity.class));
            return;
        }

        String nombre = etNombreCurso.getText().toString().trim();
        String descripcion = etDescripcionCurso.getText().toString().trim();

        if (nombre.isEmpty() || descripcion.isEmpty()) {
            Toast.makeText(this, "Nombre y descripción son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        int docenteId = sessionManager.getUsuarioId();

        if (cursoEditandoId == -1) {

            Curso nuevoCurso = new Curso(nombre, descripcion, docenteId);

            if (imagenCursoBase64 != null) {
                nuevoCurso.setImagenCurso(imagenCursoBase64);
            }

            cursoRepository.crearCurso(nuevoCurso).enqueue(new Callback<Curso>() {

                @Override
                public void onResponse(Call<Curso> call, Response<Curso> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(CursosActivity.this, "Curso creado exitosamente", Toast.LENGTH_SHORT).show();
                        limpiarFormulario();
                        cargarMisCursos();
                    } else {
                        mostrarError(response, "crear");
                    }
                }

                @Override
                public void onFailure(Call<Curso> call, Throwable t) {
                    errorConexion(t);
                }
            });

        } else {

            Curso actualizado = new Curso();

            actualizado.setNombre(nombre);
            actualizado.setDescripcion(descripcion);
            actualizado.setDocenteId(docenteId);

            if (imagenCursoBase64 != null) {
                actualizado.setImagenCurso(imagenCursoBase64);
            }

            cursoRepository.actualizarCurso(cursoEditandoId, actualizado).enqueue(new Callback<Curso>() {

                @Override
                public void onResponse(Call<Curso> call, Response<Curso> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(CursosActivity.this, "Curso actualizado", Toast.LENGTH_SHORT).show();
                        limpiarFormulario();
                        cargarMisCursos();
                    } else {
                        mostrarError(response, "actualizar");
                    }
                }

                @Override
                public void onFailure(Call<Curso> call, Throwable t) {
                    errorConexion(t);
                }
            });
        }
    }

    private void cargarMisCursos() {
        new CursoGestionRepository().listarCursosDocente(sessionManager.getUsuarioId())
                .enqueue(new Callback<List<Curso>>() {

            @Override
            public void onResponse(Call<List<Curso>> call, Response<List<Curso>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(CursosActivity.this, "No se pudieron consultar los cursos", Toast.LENGTH_SHORT).show();
                    return;
                }

                layoutMisCursos.removeAllViews();

                int docenteId = sessionManager.getUsuarioId();

                for (Curso curso : response.body()) {

                    if (curso.getDocenteId() != docenteId) {
                        continue;
                    }

                    View card = getLayoutInflater().inflate(
                            R.layout.item_curso_docente, layoutMisCursos, false);
                    TextView nombre = card.findViewById(R.id.tvNombreCursoDocente);
                    TextView descripcion = card.findViewById(R.id.tvDescripcionCursoDocente);
                    nombre.setText(curso.getNombre());
                    descripcion.setText(curso.getDescripcion());

                    Button verCurso = card.findViewById(R.id.btnVerCursoDocente);
                    verCurso.setOnClickListener(v -> {
                        Intent intent = new Intent(CursosActivity.this, CursoDetalleActivity.class);
                        intent.putExtra("cursoId", curso.getId());
                        intent.putExtra("nombreCurso", curso.getNombre());
                        startActivity(intent);
                    });

                    Button editar = card.findViewById(R.id.btnEditarCursoDocente);
                    editar.setOnClickListener(v -> iniciarEdicion(curso));

                    Button publicarRecurso = card.findViewById(R.id.btnPublicarRecursoDocente);
                    publicarRecurso.setOnClickListener(v -> mostrarDialogoPublicarRecurso(curso));

                    Button publicarTarea = card.findViewById(R.id.btnPublicarTareaDocente);
                    publicarTarea.setOnClickListener(v -> {
                        Intent intent = new Intent(CursosActivity.this, CursoDetalleActivity.class);
                        intent.putExtra("cursoId", curso.getId());
                        intent.putExtra("nombreCurso", curso.getNombre());
                        intent.putExtra("accion", "crear_actividad");
                        startActivity(intent);
                    });

                    Button calendario = card.findViewById(R.id.btnCalendarioCursoDocente);
                    calendario.setOnClickListener(v -> {
                        Intent intent = new Intent(CursosActivity.this, CalendarioActivity.class);
                        intent.putExtra("cursoId", curso.getId());
                        intent.putExtra("nombreCurso", curso.getNombre());
                        startActivity(intent);
                    });

                    Button evaluaciones = card.findViewById(R.id.btnEvaluacionesCursoDocente);
                    evaluaciones.setOnClickListener(v -> {
                        Intent intent = new Intent(CursosActivity.this, ComplementosCursoActivity.class);
                        intent.putExtra(ComplementosCursoActivity.EXTRA_CURSO_ID, curso.getId());
                        intent.putExtra(ComplementosCursoActivity.EXTRA_NOMBRE_CURSO, curso.getNombre());
                        intent.putExtra(ComplementosCursoActivity.EXTRA_ABRIR_EVALUACIONES, true);
                        startActivity(intent);
                    });

                    layoutMisCursos.addView(card);
                }

                if (layoutMisCursos.getChildCount() == 0) {
                    TextView vacio = new TextView(CursosActivity.this);
                    vacio.setText("No tienes cursos creados todavía.");
                    layoutMisCursos.addView(vacio);
                }
            }

            @Override
            public void onFailure(Call<List<Curso>> call, Throwable t) {
                errorConexion(t);
            }
        });
    }

    private void mostrarDialogoPublicarRecurso(Curso curso) {
        archivoSeleccionadoUri = null;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 0);

        EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del recurso");
        layout.addView(etNombre);

        EditText etDescripcion = new EditText(this);
        etDescripcion.setHint("Descripción (opcional)");
        layout.addView(etDescripcion);

        EditText etEnlace = new EditText(this);
        etEnlace.setHint("Enlace (Drive, YouTube, etc.) — opcional si adjuntas archivo");
        layout.addView(etEnlace);

        Button btnAdjuntar = new Button(this);
        btnAdjuntar.setText("Adjuntar archivo (imagen, PDF o ZIP)");
        layout.addView(btnAdjuntar);

        tvArchivoSeleccionado = new TextView(this);
        tvArchivoSeleccionado.setText("Ningún archivo seleccionado");
        tvArchivoSeleccionado.setPadding(0, 8, 0, 0);
        layout.addView(tvArchivoSeleccionado);

        btnAdjuntar.setOnClickListener(v ->
                filePickerLauncher.launch(new String[]{
                        "image/*",
                        "application/pdf",
                        "application/zip",
                        "application/x-zip-compressed"
                })
        );

        new AlertDialog.Builder(this)
                .setTitle("Publicar recurso en \"" + curso.getNombre() + "\"")
                .setView(layout)
                .setPositiveButton("Publicar", (dialog, which) -> {

                    String nombre = etNombre.getText().toString().trim();
                    String descripcion = etDescripcion.getText().toString().trim();
                    String enlace = etEnlace.getText().toString().trim();

                    if (nombre.isEmpty()) {
                        Toast.makeText(this, "El nombre es obligatorio", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (enlace.isEmpty() && archivoSeleccionadoUri == null) {
                        Toast.makeText(this, "Debes indicar un enlace o adjuntar un archivo", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int docenteId = sessionManager.getUsuarioId();

                    Recurso recurso;

                    if (archivoSeleccionadoUri != null) {

                        String archivoBase64;
                        String nombreArchivo;

                        try {
                            archivoBase64 = ArchivoUtils.uriToBase64(getContentResolver(), archivoSeleccionadoUri);
                            nombreArchivo = ArchivoUtils.obtenerNombreArchivo(getContentResolver(), archivoSeleccionadoUri);
                        } catch (IOException e) {
                            Toast.makeText(this, "No se pudo leer el archivo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            return;
                        }

                        recurso = new Recurso(curso.getId(), docenteId, nombre, descripcion,
                                archivoBase64, nombreArchivo);

                    } else {
                        recurso = new Recurso(curso.getId(), docenteId, nombre, descripcion, enlace);
                    }

                    new RecursoRepository().publicarRecurso(recurso).enqueue(new Callback<Recurso>() {

                        @Override
                        public void onResponse(Call<Recurso> call, Response<Recurso> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(CursosActivity.this, "Recurso publicado", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(CursosActivity.this,
                                        "Error al publicar (" + response.code() + ")",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Recurso> call, Throwable t) {
                            Toast.makeText(CursosActivity.this,
                                    "Error de conexión: " + t.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .setOnDismissListener(d -> tvArchivoSeleccionado = null)
                .show();
    }

    private void iniciarEdicion(Curso curso) {
        Intent intent = new Intent(this, CursoFormActivity.class);
        intent.putExtra(CursoFormActivity.EXTRA_CURSO_ID, curso.getId());
        startActivity(intent);
    }

    private void cancelarEdicion() {
        cursoEditandoId = -1;
        limpiarFormulario();
    }

    private void limpiarFormulario() {
        etNombreCurso.setText("");
        etDescripcionCurso.setText("");

        cursoEditandoId = -1;

        btnGuardarCurso.setText("Crear curso");
        btnCancelarEdicion.setVisibility(View.GONE);

        imagenCursoBase64 = null;
        ivImagenCurso.setImageDrawable(null);

        if (MODO_MIS_CURSOS.equals(modo)) {
            layoutFormularioCurso.setVisibility(View.GONE);
        }
    }

    // Botón "Guardar en SQLite local"
    private void guardarEnSqlite() {
        btnGuardarSqlite.setOnClickListener(v -> {
            String nombre = etNombreCurso.getText().toString().trim();
            String descripcion = etDescripcionCurso.getText().toString().trim();

            if (nombre.isEmpty() || descripcion.isEmpty()) {
                Toast.makeText(this, "Nombre y descripción son obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            Curso curso = new Curso(nombre, descripcion, sessionManager.getUsuarioId());
            boolean isInserted = dbHelper.insertarCurso(curso);

            if (isInserted) {
                Toast.makeText(this, "Data Inserted", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Data not Inserted", Toast.LENGTH_LONG).show();
            }
        });
    }

    // Botón "Consultar SQLite local"
    private void consultarSqlite() {
        btnConsultarSqlite.setOnClickListener(v -> {
            Cursor res = dbHelper.obtenerCursos();

            if (res.getCount() == 0) {
                res.close();
                mostrarMensaje("Error", "Nothing found");
                return;
            }

            StringBuffer buffer = new StringBuffer();
            while (res.moveToNext()) {
                buffer.append("Id: " + res.getString(0) + "\n");
                buffer.append("Nombre: " + res.getString(1) + "\n");
                buffer.append("Descripción: " + res.getString(2) + "\n");
                buffer.append("Docente ID: " + res.getString(3) + "\n\n");
            }
            res.close();

            mostrarMensaje("Cursos en SQLite local", buffer.toString());
        });
    }

    private void mostrarMensaje(String titulo, String mensaje) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        builder.setTitle(titulo);
        builder.setMessage(mensaje);
        builder.show();
    }

    // Reduce y comprime la imagen; devuelve "data:image/jpeg;base64,..." para el backend.
    private String imagenABase64(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;

            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }

            int lado = Math.max(bounds.outWidth, bounds.outHeight);

            int muestra = 1;

            while (lado / muestra > 1600) {
                muestra *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = muestra;

            Bitmap bmp;

            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }

            if (bmp == null) {
                return null;
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, out);

            return "data:image/jpeg;base64,"
                    + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);

        } catch (Exception e) {
            return null;
        }
    }

    private void mostrarError(Response<?> response, String accion) {
        Toast.makeText(this,
                "Error al " + accion + " el curso (" + response.code() + ")",
                Toast.LENGTH_SHORT).show();
    }

    private void errorConexion(Throwable t) {
        Toast.makeText(this,
                "Error de conexión: " + t.getMessage(),
                Toast.LENGTH_SHORT).show();
    }
}