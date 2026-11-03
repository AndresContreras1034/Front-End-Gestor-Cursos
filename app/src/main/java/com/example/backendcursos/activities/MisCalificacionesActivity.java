package com.example.backendcursos.activities;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.CalificacionItem;
import com.example.backendcursos.models.CalificacionesResponse;
import com.example.backendcursos.models.Inscripcion;
import com.example.backendcursos.repositories.CalificacionRepository;
import com.example.backendcursos.repositories.InscripcionRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.FormatoUtils;
import com.example.backendcursos.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** HU-016: el estudiante elige un curso y ve sus calificaciones agrupadas por corte. */
public class MisCalificacionesActivity extends AppCompatActivity {

    private enum Estado { CARGANDO, ERROR, SELECTOR, RESULTADO }

    private ProgressBar progress;
    private View layoutError, layoutSelector;
    private ScrollView svResultado;
    private TextView tvError, tvVacioCursos, tvCursoNombre, tvTotal;
    private LinearLayout layoutLista;
    private ListView listCursos;

    private final List<Inscripcion> inscripciones = new ArrayList<>();
    private ArrayAdapter<Inscripcion> adapter;

    private InscripcionRepository inscripcionRepository;
    private CalificacionRepository calificacionRepository;
    private SessionManager sessionManager;
    private int estudianteId;

    private Call<?> llamadaActual;
    private Runnable reintentar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mis_calificaciones);

        progress = findViewById(R.id.progress);
        layoutError = findViewById(R.id.layoutError);
        layoutSelector = findViewById(R.id.layoutSelector);
        svResultado = findViewById(R.id.svResultado);
        tvError = findViewById(R.id.tvError);
        tvVacioCursos = findViewById(R.id.tvVacioCursos);
        tvCursoNombre = findViewById(R.id.tvCursoNombre);
        tvTotal = findViewById(R.id.tvTotal);
        layoutLista = findViewById(R.id.layoutLista);
        listCursos = findViewById(R.id.listCursos);

        inscripcionRepository = new InscripcionRepository();
        calificacionRepository = new CalificacionRepository();
        sessionManager = new SessionManager(this);
        estudianteId = sessionManager.getUsuarioId();

        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());
        findViewById(R.id.btnReintentar).setOnClickListener(v -> {
            if (reintentar != null) reintentar.run();
        });
        findViewById(R.id.btnCambiarCurso).setOnClickListener(v -> mostrar(Estado.SELECTOR));

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, inscripciones) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View fila = super.getView(position, convertView, parent);
                ((TextView) fila).setTextColor(0xFF212121);
                return fila;
            }
        };
        listCursos.setAdapter(adapter);
        listCursos.setOnItemClickListener((AdapterView<?> parent, View view, int pos, long id) ->
                cargarCalificaciones(inscripciones.get(pos)));

        cargarCursos();
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        super.onDestroy();
    }

    private boolean muerta() {
        return isFinishing() || isDestroyed();
    }

    private void mostrar(Estado estado) {
        progress.setVisibility(estado == Estado.CARGANDO ? View.VISIBLE : View.GONE);
        layoutError.setVisibility(estado == Estado.ERROR ? View.VISIBLE : View.GONE);
        layoutSelector.setVisibility(estado == Estado.SELECTOR ? View.VISIBLE : View.GONE);
        svResultado.setVisibility(estado == Estado.RESULTADO ? View.VISIBLE : View.GONE);
    }

    private void mostrarError(String mensaje, Runnable alReintentar) {
        reintentar = alReintentar;
        tvError.setText(mensaje);
        mostrar(Estado.ERROR);
    }

    // ---------------- Lista de cursos (inscripciones) ----------------

    private void cargarCursos() {
        mostrar(Estado.CARGANDO);
        Call<List<Inscripcion>> call = inscripcionRepository.listarInscripciones(estudianteId);
        llamadaActual = call;
        call.enqueue(new Callback<List<Inscripcion>>() {
            @Override
            public void onResponse(Call<List<Inscripcion>> c, Response<List<Inscripcion>> r) {
                if (muerta() || c.isCanceled()) return;
                if (!r.isSuccessful() || r.body() == null) {
                    mostrarError(ApiError.mensaje(MisCalificacionesActivity.this, r),
                            MisCalificacionesActivity.this::cargarCursos);
                    return;
                }
                inscripciones.clear();
                inscripciones.addAll(r.body());
                adapter.notifyDataSetChanged();
                tvVacioCursos.setVisibility(inscripciones.isEmpty() ? View.VISIBLE : View.GONE);
                listCursos.setVisibility(inscripciones.isEmpty() ? View.GONE : View.VISIBLE);
                mostrar(Estado.SELECTOR);
            }

            @Override
            public void onFailure(Call<List<Inscripcion>> c, Throwable t) {
                if (muerta() || c.isCanceled()) return;
                mostrarError(ApiError.fallo(MisCalificacionesActivity.this, t),
                        MisCalificacionesActivity.this::cargarCursos);
            }
        });
    }

    // ---------------- Calificaciones del curso elegido ----------------

    private void cargarCalificaciones(Inscripcion curso) {
        mostrar(Estado.CARGANDO);
        Call<CalificacionesResponse> call =
                calificacionRepository.calificaciones(curso.getCursoId(), estudianteId);
        llamadaActual = call;
        call.enqueue(new Callback<CalificacionesResponse>() {
            @Override
            public void onResponse(Call<CalificacionesResponse> c, Response<CalificacionesResponse> r) {
                if (muerta() || c.isCanceled()) return;
                if (!r.isSuccessful() || r.body() == null) {
                    // 403 "Debes estar inscrito..." se muestra tal cual
                    mostrarError(ApiError.mensaje(MisCalificacionesActivity.this, r),
                            () -> cargarCalificaciones(curso));
                    return;
                }
                mostrarResultado(curso, r.body());
            }

            @Override
            public void onFailure(Call<CalificacionesResponse> c, Throwable t) {
                if (muerta() || c.isCanceled()) return;
                mostrarError(ApiError.fallo(MisCalificacionesActivity.this, t),
                        () -> cargarCalificaciones(curso));
            }
        });
    }

    private void mostrarResultado(Inscripcion curso, CalificacionesResponse r) {
        String nombre = r.curso != null && r.curso.nombre != null
                ? r.curso.nombre
                : (curso.getNombre() != null ? curso.getNombre()
                        : getString(R.string.cal_curso_vacio_nombre));
        tvCursoNombre.setText(nombre);
        layoutLista.removeAllViews();

        int total = r.totalCalificadas != null ? r.totalCalificadas : 0;
        List<CalificacionItem> lista = r.calificaciones != null
                ? r.calificaciones : new ArrayList<CalificacionItem>();

        if (total == 0 || lista.isEmpty()) {
            tvTotal.setText(R.string.cal_vacio);
            mostrar(Estado.RESULTADO);
            return;
        }
        tvTotal.setText(getString(R.string.cal_total, total));

        // Agrupar por corte (1, 2, 3) y las que no tienen corte al final
        TreeMap<Integer, List<CalificacionItem>> porCorte = new TreeMap<>();
        List<CalificacionItem> sinCorte = new ArrayList<>();
        for (CalificacionItem item : lista) {
            if (item.corteNumero == null) {
                sinCorte.add(item);
            } else {
                porCorte.computeIfAbsent(item.corteNumero, k -> new ArrayList<>()).add(item);
            }
        }
        for (Map.Entry<Integer, List<CalificacionItem>> e : porCorte.entrySet()) {
            agregarGrupo(getString(R.string.cal_corte, e.getKey()), e.getValue());
        }
        if (!sinCorte.isEmpty()) {
            agregarGrupo(getString(R.string.cal_sin_corte), sinCorte);
        }
        mostrar(Estado.RESULTADO);
    }

    private void agregarGrupo(String titulo, List<CalificacionItem> items) {
        TextView encabezado = texto(titulo, 20, true, 0xFF8E0000);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(20), 0, dp(8));
        encabezado.setLayoutParams(lp);
        layoutLista.addView(encabezado);

        for (CalificacionItem item : items) {
            layoutLista.addView(crearTarjeta(item));
        }
    }

    private View crearTarjeta(CalificacionItem it) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundColor(0xFFF2F2F2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(10));
        card.setLayoutParams(lp);

        card.addView(texto(it.titulo != null ? it.titulo : "-", 17, true, 0xFF212121));

        if (it.tematicaNombre != null && !it.tematicaNombre.isEmpty()) {
            card.addView(texto(getString(R.string.cal_tematica, it.tematicaNombre),
                    14, false, 0xFF555555));
        }

        // nota / puntajeMaximo
        card.addView(texto(getString(R.string.cal_nota,
                FormatoUtils.numero(it.nota), FormatoUtils.numero(it.puntajeMaximo)),
                24, true, 0xFFC62828));

        if (Boolean.TRUE.equals(it.esTardia)) {
            TextView chip = texto(getString(R.string.cal_tardia), 12, false, Color.WHITE);
            chip.setPadding(dp(10), dp(4), dp(10), dp(4));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(14));
            bg.setColor(0xFFEF6C00);
            chip.setBackground(bg);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, dp(4), 0, dp(4));
            chip.setLayoutParams(clp);
            card.addView(chip);
        }

        // Retroalimentación completa (sin recortar)
        if (it.retroalimentacion != null && !it.retroalimentacion.trim().isEmpty()) {
            TextView t = texto(getString(R.string.cal_retro_titulo), 13, true, 0xFF8E0000);
            t.setPadding(0, dp(6), 0, 0);
            card.addView(t);
            card.addView(texto(it.retroalimentacion, 14, false, 0xFF212121));
        }

        TextView fecha = texto(getString(R.string.cal_fecha_calificacion,
                FormatoUtils.fechaHoraLocal(it.fechaCalificacion)), 12, false, 0xFF757575);
        fecha.setPadding(0, dp(6), 0, 0);
        card.addView(fecha);

        return card;
    }

    private TextView texto(String s, float size, boolean negrita, int color) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(color);
        if (negrita) tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
