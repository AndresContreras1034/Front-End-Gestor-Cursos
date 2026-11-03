package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;
import com.example.backendcursos.repositories.MatriculaRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.FormatoCursos;
import com.example.backendcursos.utils.JsonLeniente;
import com.example.backendcursos.utils.SessionManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Docente: inscritos, lista de espera, matrícula individual, en lote y retiro. */
public class MatriculasActivity extends AppCompatActivity {

    public static final String EXTRA_CURSO_ID = "cursoId";
    public static final String EXTRA_NOMBRE_CURSO = "nombreCurso";
    private static final int MAX_LOTE = 200;

    private int cursoId;
    private int docenteId;
    private boolean editable = true;
    private MatriculaRepository repo;

    private ProgressBar progreso;
    private View layoutError, layoutContenido, layoutForm, tvAvisoFinalizado;
    private TextView tvError, tvResumen, tvInscritosVacio, tvEsperaVacia;
    private LinearLayout layoutInscritos, layoutEspera;
    private RadioGroup rgTipo;
    private EditText etReferencia, etLote;
    private Button btnMatricular, btnLote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_matriculas);

        SessionManager session = new SessionManager(this);
        docenteId = session.getUsuarioId();
        cursoId = getIntent().getIntExtra(EXTRA_CURSO_ID, -1);

        if (cursoId == -1 || docenteId == -1 || !"docente".equals(session.getRol())) {
            finish();
            return;
        }

        repo = new MatriculaRepository();

        progreso = findViewById(R.id.progresoMatriculas);
        layoutError = findViewById(R.id.layoutErrorMatriculas);
        layoutContenido = findViewById(R.id.layoutContenidoMatriculas);
        layoutForm = findViewById(R.id.layoutFormMatricula);
        tvAvisoFinalizado = findViewById(R.id.tvAvisoFinalizado);
        tvError = findViewById(R.id.tvErrorMatriculas);
        tvResumen = findViewById(R.id.tvResumenMatriculas);
        tvInscritosVacio = findViewById(R.id.tvInscritosVacio);
        tvEsperaVacia = findViewById(R.id.tvEsperaVacia);
        layoutInscritos = findViewById(R.id.layoutInscritos);
        layoutEspera = findViewById(R.id.layoutEspera);
        rgTipo = findViewById(R.id.rgTipoReferencia);
        etReferencia = findViewById(R.id.etReferencia);
        etLote = findViewById(R.id.etLote);
        btnMatricular = findViewById(R.id.btnMatricular);
        btnLote = findViewById(R.id.btnMatricularLote);

        String nombreCurso = getIntent().getStringExtra(EXTRA_NOMBRE_CURSO);
        TextView subtitulo = findViewById(R.id.tvSubtituloMatriculas);
        if (nombreCurso != null) {
            subtitulo.setText(nombreCurso);
            subtitulo.setVisibility(View.VISIBLE);
        }

        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());
        findViewById(R.id.btnReintentarMatriculas).setOnClickListener(v -> cargar());
        btnMatricular.setOnClickListener(v -> matricularUno());
        btnLote.setOnClickListener(v -> matricularLote());

        rgTipo.setOnCheckedChangeListener((group, id) -> {
            etReferencia.setText("");
            if (id == R.id.rbRefEmail) {
                etReferencia.setHint(R.string.matr_hint_email);
                etReferencia.setInputType(InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            } else if (id == R.id.rbRefCedula) {
                etReferencia.setHint(R.string.matr_hint_cedula);
                etReferencia.setInputType(InputType.TYPE_CLASS_TEXT);
            } else {
                etReferencia.setHint(R.string.matr_hint_id);
                etReferencia.setInputType(InputType.TYPE_CLASS_NUMBER);
            }
        });

        cargar();
    }

    private boolean activa() {
        return !isFinishing() && !isDestroyed();
    }

    // =====================================================================
    // CARGA
    // =====================================================================

    private void cargar() {
        progreso.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);

        repo.consultarMatriculas(cursoId, docenteId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (!activa()) return;
                progreso.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    pintar(response.body());
                } else {
                    mostrarError(ApiError.mensaje(MatriculasActivity.this, response));
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!activa()) return;
                progreso.setVisibility(View.GONE);
                mostrarError(ApiError.fallo(MatriculasActivity.this, t));
            }
        });
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        layoutError.setVisibility(View.VISIBLE);
        layoutContenido.setVisibility(View.GONE);
    }

    private void pintar(JsonObject o) {
        layoutContenido.setVisibility(View.VISIBLE);

        String estado = JsonLeniente.str(JsonLeniente.obj(o, "curso"), "estado");
        editable = !"finalizado".equals(estado);
        layoutForm.setVisibility(editable ? View.VISIBLE : View.GONE);
        tvAvisoFinalizado.setVisibility(editable ? View.GONE : View.VISIBLE);

        // Resumen de inscritos y cupos
        JsonArray inscritos = JsonLeniente.arr(o, "inscritos");
        Integer total = JsonLeniente.entero(o, "totalInscritos");
        Integer maximo = JsonLeniente.entero(o, "cupoMaximo");
        Integer disponibles = JsonLeniente.entero(o, "cuposDisponibles");
        String cupos = maximo == null
                ? getString(R.string.matr_cupos_sin_limite)
                : getString(R.string.matr_cupos_fmt,
                disponibles == null ? "—" : String.valueOf(disponibles),
                String.valueOf(maximo));
        tvResumen.setText(getString(R.string.matr_resumen_fmt,
                total != null ? total : inscritos.size(), cupos));

        pintarInscritos(inscritos);
        pintarEspera(JsonLeniente.arr(o, "listaEspera"));
    }

    private void pintarInscritos(JsonArray inscritos) {
        layoutInscritos.removeAllViews();
        tvInscritosVacio.setVisibility(inscritos.size() == 0 ? View.VISIBLE : View.GONE);

        for (JsonElement el : inscritos) {
            if (!el.isJsonObject()) continue;
            JsonObject r = el.getAsJsonObject();

            // Alias tolerantes: matricula.repository.js no pudo verificarse
            Integer inscripcionId = JsonLeniente.entero(r, "inscripcionId", "inscripcion_id", "id");
            String email = JsonLeniente.str(r, "email");
            String nombre = FormatoCursos.nombreCompleto(
                    JsonLeniente.str(r, "nombre"), JsonLeniente.str(r, "apellido"));
            if (nombre.isEmpty()) {
                nombre = email != null ? email : getString(R.string.matr_estudiante_generico);
            }

            StringBuilder detalle = new StringBuilder();
            if (email != null && !email.equals(nombre)) detalle.append(email);
            String fecha = JsonLeniente.str(r, "fechaInscripcion", "fecha_inscripcion");
            if (fecha != null) {
                if (detalle.length() > 0) detalle.append('\n');
                detalle.append(FormatoCursos.fechaHoraLocal(fecha));
            }

            final String nombreFinal = nombre;
            final Integer idFinal = inscripcionId;
            boolean puedeRetirar = editable && inscripcionId != null;

            layoutInscritos.addView(crearFila(
                    nombre,
                    detalle.length() > 0 ? detalle.toString() : null,
                    puedeRetirar ? getString(R.string.matr_retirar) : null,
                    v -> confirmarRetiro(idFinal, nombreFinal)));
        }
    }

    private void pintarEspera(JsonArray espera) {
        layoutEspera.removeAllViews();
        tvEsperaVacia.setVisibility(espera.size() == 0 ? View.VISIBLE : View.GONE);

        int indice = 0;
        for (JsonElement el : espera) {
            indice++;
            if (!el.isJsonObject()) continue;
            JsonObject r = el.getAsJsonObject();

            Integer posicion = JsonLeniente.entero(r, "posicion");
            String email = JsonLeniente.str(r, "email");
            String nombre = FormatoCursos.nombreCompleto(
                    JsonLeniente.str(r, "nombre"), JsonLeniente.str(r, "apellido"));
            if (nombre.isEmpty()) {
                nombre = email != null ? email : getString(R.string.matr_estudiante_generico);
            }

            layoutEspera.addView(crearFila(
                    getString(R.string.matr_espera_item_fmt,
                            posicion != null ? posicion : indice, nombre),
                    email != null && !email.equals(nombre) ? email : null,
                    null, null));
        }
    }

    // =====================================================================
    // MATRICULAR (uno)
    // =====================================================================

    private void matricularUno() {
        String valor = etReferencia.getText().toString().trim();
        if (valor.isEmpty()) {
            Toast.makeText(this, R.string.matr_error_referencia_vacia, Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> referencia = new HashMap<>();
        int tipo = rgTipo.getCheckedRadioButtonId();
        if (tipo == R.id.rbRefEmail) {
            referencia.put("email", valor);
        } else if (tipo == R.id.rbRefCedula) {
            referencia.put("cedula", valor);
        } else {
            try {
                referencia.put("estudianteId", Integer.parseInt(valor));
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.matr_error_id, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        btnMatricular.setEnabled(false);
        repo.matricular(cursoId, docenteId, referencia).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (!activa()) return;
                btnMatricular.setEnabled(true);

                if (response.isSuccessful()) {
                    // La respuesta viene en snake_case: no se usa para la UI, se recarga la lista.
                    Toast.makeText(MatriculasActivity.this,
                            R.string.matr_matriculado, Toast.LENGTH_SHORT).show();
                    etReferencia.setText("");
                    cargar();
                } else {
                    Toast.makeText(MatriculasActivity.this,
                            ApiError.mensaje(MatriculasActivity.this, response),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!activa()) return;
                btnMatricular.setEnabled(true);
                Toast.makeText(MatriculasActivity.this,
                        ApiError.fallo(MatriculasActivity.this, t), Toast.LENGTH_LONG).show();
            }
        });
    }

    // =====================================================================
    // MATRICULAR (lote)
    // =====================================================================

    private void matricularLote() {
        String texto = etLote.getText().toString();
        Set<String> unicos = new LinkedHashSet<>();
        for (String parte : texto.split("[,;\\s]+")) {
            String correo = parte.trim();
            if (!correo.isEmpty()) unicos.add(correo);
        }

        if (unicos.isEmpty()) {
            Toast.makeText(this, R.string.matr_lote_vacio, Toast.LENGTH_SHORT).show();
            return;
        }
        if (unicos.size() > MAX_LOTE) {
            Toast.makeText(this, getString(R.string.matr_lote_max_fmt, MAX_LOTE),
                    Toast.LENGTH_LONG).show();
            return;
        }

        List<Map<String, Object>> estudiantes = new ArrayList<>();
        for (String correo : unicos) {
            Map<String, Object> ref = new HashMap<>();
            ref.put("email", correo);
            estudiantes.add(ref);
        }

        btnLote.setEnabled(false);
        repo.matricularLote(cursoId, docenteId, estudiantes).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (!activa()) return;
                btnLote.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    mostrarResultadoLote(response.body());
                    etLote.setText("");
                    cargar();
                } else {
                    Toast.makeText(MatriculasActivity.this,
                            ApiError.mensaje(MatriculasActivity.this, response),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!activa()) return;
                btnLote.setEnabled(true);
                Toast.makeText(MatriculasActivity.this,
                        ApiError.fallo(MatriculasActivity.this, t), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void mostrarResultadoLote(JsonObject o) {
        JsonArray omitidos = JsonLeniente.arr(o, "omitidos");
        Integer matriculados = JsonLeniente.entero(o, "totalMatriculados");
        Integer totalOmitidos = JsonLeniente.entero(o, "totalOmitidos");

        StringBuilder mensaje = new StringBuilder(getString(R.string.matr_lote_totales_fmt,
                matriculados != null ? matriculados : 0,
                totalOmitidos != null ? totalOmitidos : omitidos.size()));

        if (omitidos.size() > 0) {
            mensaje.append("\n\n").append(getString(R.string.matr_lote_omitidos_titulo));
            for (JsonElement el : omitidos) {
                if (!el.isJsonObject()) continue;
                JsonObject om = el.getAsJsonObject();
                JsonObject ref = JsonLeniente.obj(om, "referencia");
                String referencia = JsonLeniente.str(ref, "email", "cedula", "estudianteId", "id");
                String motivo = JsonLeniente.str(om, "motivo");
                mensaje.append('\n').append(getString(R.string.matr_lote_omitido_fmt,
                        referencia != null ? referencia : "?", motivo != null ? motivo : "—"));
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.matr_lote_resultado_titulo)
                .setMessage(mensaje.toString())
                .setPositiveButton(R.string.matr_cerrar, null)
                .show();
    }

    // =====================================================================
    // RETIRAR
    // =====================================================================

    private void confirmarRetiro(Integer inscripcionId, String nombre) {
        if (inscripcionId == null) return;

        new AlertDialog.Builder(this)
                .setTitle(R.string.matr_retirar_titulo)
                .setMessage(getString(R.string.matr_retirar_msg_fmt, nombre))
                .setPositiveButton(R.string.matr_retirar, (d, w) -> retirar(inscripcionId))
                .setNegativeButton(R.string.matr_cancelar, null)
                .show();
    }

    private void retirar(int inscripcionId) {
        repo.retirar(cursoId, inscripcionId, docenteId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (!activa()) return;

                if (!response.isSuccessful()) {
                    Toast.makeText(MatriculasActivity.this,
                            ApiError.mensaje(MatriculasActivity.this, response),
                            Toast.LENGTH_LONG).show();
                    return;
                }

                // promovidos: [{id, nombre, apellido, email}] desde la lista de espera
                JsonArray promovidos = JsonLeniente.arr(response.body(), "promovidos");
                List<String> nombres = new ArrayList<>();
                for (JsonElement el : promovidos) {
                    if (!el.isJsonObject()) continue;
                    JsonObject p = el.getAsJsonObject();
                    String n = FormatoCursos.nombreCompleto(
                            JsonLeniente.str(p, "nombre"), JsonLeniente.str(p, "apellido"));
                    if (n.isEmpty()) n = JsonLeniente.str(p, "email");
                    if (n != null) nombres.add(n);
                }

                if (nombres.isEmpty()) {
                    Toast.makeText(MatriculasActivity.this,
                            R.string.matr_retirado, Toast.LENGTH_SHORT).show();
                } else {
                    new AlertDialog.Builder(MatriculasActivity.this)
                            .setTitle(R.string.matr_retirar_titulo)
                            .setMessage(getString(R.string.matr_promovidos_fmt,
                                    String.join(", ", nombres)))
                            .setPositiveButton(R.string.matr_cerrar, null)
                            .show();
                }
                cargar();
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!activa()) return;
                Toast.makeText(MatriculasActivity.this,
                        ApiError.fallo(MatriculasActivity.this, t), Toast.LENGTH_LONG).show();
            }
        });
    }

    // =====================================================================
    // UI
    // =====================================================================

    private View crearFila(String titulo, String detalle, String textoBoton,
                           View.OnClickListener accion) {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(dp(12), dp(10), dp(12), dp(10));
        fila.setBackgroundColor(ContextCompat.getColor(this, R.color.detalle_card_bg));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        fila.setLayoutParams(lp);

        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        textos.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        textos.addView(texto(titulo, 16, true, R.color.detalle_texto));
        if (detalle != null) {
            textos.addView(texto(detalle, 13, false, R.color.detalle_texto_sec));
        }
        fila.addView(textos);

        if (textoBoton != null) {
            Button boton = new Button(this);
            boton.setText(textoBoton);
            boton.setAllCaps(false);
            boton.setTextColor(0xFFFFFFFF);
            boton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.detalle_acento)));
            boton.setOnClickListener(accion);
            fila.addView(boton);
        }
        return fila;
    }

    private TextView texto(String texto, float sp, boolean negrita, int colorRes) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(ContextCompat.getColor(this, colorRes));
        if (negrita) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        return tv;
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }
}
