package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Actividad;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.Inscripcion;
import com.example.backendcursos.models.Sesion;
import com.example.backendcursos.repositories.ActividadRepository;
import com.example.backendcursos.repositories.CronogramaRepository;
import com.example.backendcursos.repositories.CursoRepository;
import com.example.backendcursos.repositories.InscripcionRepository;
import com.example.backendcursos.utils.FechaUtils;
import com.example.backendcursos.utils.SessionManager;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Calendario/cronograma para estudiante y docente.
 * Junta las actividades (fecha límite) y las sesiones del cronograma de cada curso.
 * Extras opcionales: "cursoId" y "nombreCurso" para ver un solo curso.
 */
public class CalendarioActivity extends AppCompatActivity {

    private static class Evento {
        boolean esSesion;
        int cursoId;
        String cursoNombre;
        String titulo;
        String fechaTexto;
        String detalle;
        Date fecha;
        Sesion sesion;
    }

    private int cursoIdFiltro;
    private int usuarioId;
    private boolean esDocente;

    private LinearLayout layoutEventos;
    private SessionManager sessionManager;
    private ActividadRepository actividadRepository;
    private CronogramaRepository cronogramaRepository;
    private CursoRepository cursoRepository;
    private InscripcionRepository inscripcionRepository;

    private final List<Evento> eventos = new ArrayList<>();
    private int pendientes;

    // Estado del diálogo de sesión
    private Calendar inicioSel, finSel;
    private TextView tvInicio, tvFin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendario);

        sessionManager = new SessionManager(this);
        actividadRepository = new ActividadRepository();
        cronogramaRepository = new CronogramaRepository();
        cursoRepository = new CursoRepository();
        inscripcionRepository = new InscripcionRepository();

        usuarioId = sessionManager.getUsuarioId();
        esDocente = "docente".equals(sessionManager.getRol());

        cursoIdFiltro = getIntent().getIntExtra("cursoId", -1);
        String nombreCurso = getIntent().getStringExtra("nombreCurso");

        layoutEventos = findViewById(R.id.layoutEventos);
        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());

        TextView titulo = findViewById(R.id.tvTituloCalendario);
        titulo.setText(cursoIdFiltro != -1 && nombreCurso != null
                ? "Calendario: " + nombreCurso : "Mi calendario");

        Button btnAgregar = findViewById(R.id.btnAgregarSesion);
        if (esDocente && cursoIdFiltro != -1) {
            btnAgregar.setVisibility(View.VISIBLE);
            btnAgregar.setOnClickListener(v -> mostrarDialogoSesion(null));
        }

        cargarCalendario();
    }

    // =====================================================================
    // Carga de datos (reutiliza los endpoints y repositorios existentes)
    // =====================================================================

    private void cargarCalendario() {
        layoutEventos.removeAllViews();
        eventos.clear();

        if (cursoIdFiltro != -1) {
            Curso c = new Curso();
            c.setId(cursoIdFiltro);
            c.setNombre(getIntent().getStringExtra("nombreCurso"));
            List<Curso> uno = new ArrayList<>();
            uno.add(c);
            cargarEventosDeCursos(uno);
        } else if (esDocente) {
            cursoRepository.listarCursos().enqueue(new Callback<List<Curso>>() {
                @Override
                public void onResponse(Call<List<Curso>> call, Response<List<Curso>> response) {
                    List<Curso> propios = new ArrayList<>();
                    if (response.isSuccessful() && response.body() != null) {
                        for (Curso c : response.body()) {
                            if (c.getDocenteId() == usuarioId) propios.add(c);
                        }
                    }
                    cargarEventosDeCursos(propios);
                }

                @Override
                public void onFailure(Call<List<Curso>> call, Throwable t) { errorConexion(t); }
            });
        } else {
            inscripcionRepository.listarInscripciones(usuarioId).enqueue(new Callback<List<Inscripcion>>() {
                @Override
                public void onResponse(Call<List<Inscripcion>> call, Response<List<Inscripcion>> response) {
                    List<Curso> inscritos = new ArrayList<>();
                    if (response.isSuccessful() && response.body() != null) {
                        for (Inscripcion i : response.body()) {
                            Curso c = new Curso();
                            c.setId(i.getCursoId());
                            c.setNombre(i.getNombre());
                            inscritos.add(c);
                        }
                    }
                    cargarEventosDeCursos(inscritos);
                }

                @Override
                public void onFailure(Call<List<Inscripcion>> call, Throwable t) { errorConexion(t); }
            });
        }
    }

    private void cargarEventosDeCursos(List<Curso> cursos) {
        if (cursos.isEmpty()) {
            mostrarEventos();
            return;
        }

        pendientes = cursos.size() * 2; // actividades + sesiones por curso

        for (Curso curso : cursos) {
            final int cursoId = curso.getId();
            final String cursoNombre = curso.getNombre();

            actividadRepository.listarActividades(cursoId, usuarioId).enqueue(new Callback<List<Actividad>>() {
                @Override
                public void onResponse(Call<List<Actividad>> call, Response<List<Actividad>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        for (Actividad a : response.body()) agregarActividad(a, cursoId, cursoNombre);
                    }
                    terminarUna();
                }

                @Override
                public void onFailure(Call<List<Actividad>> call, Throwable t) { terminarUna(); }
            });

            cronogramaRepository.listarSesiones(cursoId).enqueue(new Callback<List<Sesion>>() {
                @Override
                public void onResponse(Call<List<Sesion>> call, Response<List<Sesion>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        for (Sesion s : response.body()) agregarSesion(s, cursoId, cursoNombre);
                    }
                    terminarUna();
                }

                @Override
                public void onFailure(Call<List<Sesion>> call, Throwable t) { terminarUna(); }
            });
        }
    }

    private void terminarUna() {
        pendientes--;
        if (pendientes <= 0) mostrarEventos();
    }

    private void agregarActividad(Actividad a, int cursoId, String cursoNombre) {
        Evento e = new Evento();
        e.esSesion = false;
        e.cursoId = cursoId;
        e.cursoNombre = cursoNombre;
        e.titulo = a.getTitulo();
        e.fecha = FechaUtils.parsear(a.getFechaLimite());
        e.fechaTexto = "Fecha límite: " + FechaUtils.formatearLocal(a.getFechaLimite());
        if (esDocente) {
            int total = a.getTotalEntregas() != null ? a.getTotalEntregas() : 0;
            e.detalle = "Entregas recibidas: " + total;
        } else {
            e.detalle = textoEstadoEntrega(a.getEstadoEntrega());
        }
        eventos.add(e);
    }

    private void agregarSesion(Sesion s, int cursoId, String cursoNombre) {
        Evento e = new Evento();
        e.esSesion = true;
        e.cursoId = cursoId;
        e.cursoNombre = cursoNombre;
        e.titulo = s.getTitulo();
        e.fecha = FechaUtils.parsear(s.getFechaInicio());
        String texto = "Inicio: " + FechaUtils.formatearLocal(s.getFechaInicio());
        if (s.getFechaFin() != null && !s.getFechaFin().isEmpty()) {
            texto += "  |  Fin: " + FechaUtils.formatearLocal(s.getFechaFin());
        }
        e.fechaTexto = texto;
        e.detalle = s.getDescripcion();
        e.sesion = s;
        eventos.add(e);
    }

    private String textoEstadoEntrega(String estado) {
        if (estado == null) estado = "pendiente";
        switch (estado) {
            case "entregada": return "Entregada";
            case "calificada": return "Entregada y calificada";
            case "vencida": return "No entregada (vencida)";
            default: return "No entregada (pendiente)";
        }
    }

    // =====================================================================
    // Pintado
    // =====================================================================

    private void mostrarEventos() {
        layoutEventos.removeAllViews();

        if (eventos.isEmpty()) {
            layoutEventos.addView(crearTexto("No hay actividades ni sesiones programadas.", 14, false));
            return;
        }

        Collections.sort(eventos, (a, b) -> {
            if (a.fecha == null && b.fecha == null) return 0;
            if (a.fecha == null) return 1;
            if (b.fecha == null) return -1;
            return a.fecha.compareTo(b.fecha);
        });

        for (Evento e : eventos) {
            LinearLayout card = crearCard();
            card.addView(crearTexto((e.esSesion ? "Sesión" : "Actividad") + " · " + e.cursoNombre, 12, false));
            card.addView(crearTexto(e.titulo, 17, true));
            card.addView(crearTexto(e.fechaTexto, 14, false));
            if (e.detalle != null && !e.detalle.isEmpty()) {
                card.addView(crearTexto(e.detalle, 13, false));
            }

            // El docente gestiona las sesiones (las actividades se gestionan desde el curso)
            if (esDocente && e.esSesion && cursoIdFiltro != -1) {
                Button editar = new Button(this);
                editar.setText("Editar sesión");
                editar.setOnClickListener(v -> mostrarDialogoSesion(e.sesion));
                card.addView(editar);

                Button eliminar = new Button(this);
                eliminar.setText("Eliminar sesión");
                eliminar.setOnClickListener(v -> confirmarEliminarSesion(e.sesion));
                card.addView(eliminar);
            }

            layoutEventos.addView(card);
        }
    }

    // =====================================================================
    // Gestión de sesiones (solo docente)
    // =====================================================================

    private void mostrarDialogoSesion(final Sesion existente) {
        inicioSel = null;
        finSel = null;
        if (existente != null) {
            inicioSel = aCalendar(FechaUtils.parsear(existente.getFechaInicio()));
            finSel = aCalendar(FechaUtils.parsear(existente.getFechaFin()));
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 0);
        scroll.addView(layout);

        EditText etTitulo = new EditText(this);
        etTitulo.setHint("Título de la sesión");
        if (existente != null && existente.getTitulo() != null) etTitulo.setText(existente.getTitulo());
        layout.addView(etTitulo);

        EditText etDescripcion = new EditText(this);
        etDescripcion.setHint("Descripción (opcional)");
        etDescripcion.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etDescripcion.setMinLines(2);
        etDescripcion.setGravity(Gravity.TOP);
        if (existente != null && existente.getDescripcion() != null) etDescripcion.setText(existente.getDescripcion());
        layout.addView(etDescripcion);

        Button btnInicio = new Button(this);
        btnInicio.setText("Elegir fecha y hora de inicio");
        layout.addView(btnInicio);

        tvInicio = new TextView(this);
        tvInicio.setText(inicioSel != null
                ? "Inicio: " + FechaUtils.formatearLocal(inicioSel.getTime()) : "Sin fecha de inicio");
        layout.addView(tvInicio);

        Button btnFin = new Button(this);
        btnFin.setText("Elegir fecha y hora de fin");
        layout.addView(btnFin);

        tvFin = new TextView(this);
        tvFin.setText(finSel != null
                ? "Fin: " + FechaUtils.formatearLocal(finSel.getTime()) : "Sin fecha de fin");
        layout.addView(tvFin);

        btnInicio.setOnClickListener(v -> elegirFechaHora(true));
        btnFin.setOnClickListener(v -> elegirFechaHora(false));

        new AlertDialog.Builder(this)
                .setTitle(existente == null ? "Nueva sesión" : "Editar sesión")
                .setView(scroll)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String titulo = etTitulo.getText().toString().trim();
                    if (titulo.isEmpty()) {
                        Toast.makeText(this, "El título es obligatorio", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (inicioSel != null && finSel != null && inicioSel.after(finSel)) {
                        Toast.makeText(this, "El inicio no puede ser posterior al fin", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Sesion s = new Sesion();
                    s.setDocenteId(usuarioId);
                    s.setTitulo(titulo);
                    s.setDescripcion(etDescripcion.getText().toString().trim());
                    if (inicioSel != null) s.setFechaInicio(FechaUtils.aIsoUtc(inicioSel.getTime()));
                    if (finSel != null) s.setFechaFin(FechaUtils.aIsoUtc(finSel.getTime()));

                    Call<Sesion> call = existente == null
                            ? cronogramaRepository.crearSesion(cursoIdFiltro, s)
                            : cronogramaRepository.actualizarSesion(existente.getId(), s);

                    call.enqueue(new Callback<Sesion>() {
                        @Override
                        public void onResponse(Call<Sesion> c, Response<Sesion> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(CalendarioActivity.this, "Sesión guardada", Toast.LENGTH_SHORT).show();
                                cargarCalendario();
                            } else {
                                Toast.makeText(CalendarioActivity.this, mensajeError(response), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Sesion> c, Throwable t) { errorConexion(t); }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .setOnDismissListener(d -> { tvInicio = null; tvFin = null; })
                .show();
    }

    private void elegirFechaHora(final boolean esInicio) {
        Calendar base = (esInicio ? inicioSel : finSel) != null
                ? (esInicio ? inicioSel : finSel) : Calendar.getInstance();

        new DatePickerDialog(this, (view, year, month, day) ->
                new TimePickerDialog(this, (tv, hour, minute) -> {
                    Calendar elegida = Calendar.getInstance();
                    elegida.set(year, month, day, hour, minute, 0);
                    elegida.set(Calendar.MILLISECOND, 0);
                    if (esInicio) {
                        inicioSel = elegida;
                        if (tvInicio != null) tvInicio.setText("Inicio: " + FechaUtils.formatearLocal(elegida.getTime()));
                    } else {
                        finSel = elegida;
                        if (tvFin != null) tvFin.setText("Fin: " + FechaUtils.formatearLocal(elegida.getTime()));
                    }
                }, base.get(Calendar.HOUR_OF_DAY), base.get(Calendar.MINUTE), false).show(),
                base.get(Calendar.YEAR), base.get(Calendar.MONTH), base.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void confirmarEliminarSesion(Sesion sesion) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar sesión")
                .setMessage("¿Eliminar \"" + sesion.getTitulo() + "\" del cronograma?")
                .setPositiveButton("Eliminar", (d, w) -> {
                    Map<String, Integer> body = new HashMap<>();
                    body.put("docenteId", usuarioId);
                    cronogramaRepository.eliminarSesion(sesion.getId(), body).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(Call<Void> call, Response<Void> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(CalendarioActivity.this, "Sesión eliminada", Toast.LENGTH_SHORT).show();
                                cargarCalendario();
                            } else {
                                Toast.makeText(CalendarioActivity.this, mensajeError(response), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Void> call, Throwable t) { errorConexion(t); }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // =====================================================================
    // Utilidades
    // =====================================================================

    private Calendar aCalendar(Date date) {
        if (date == null) return null;
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        return c;
    }

    private LinearLayout crearCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(12);
        card.setPadding(p, p, p, p);
        card.setBackgroundColor(0xFFF2F2F2);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(params);
        return card;
    }

    private TextView crearTexto(String texto, float tamano, boolean negrita) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(tamano);
        if (negrita) tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    private void errorConexion(Throwable t) {
        Toast.makeText(this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
    }

    private String mensajeError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String mensaje = new JSONObject(response.errorBody().string()).optString("error", "");
                if (!mensaje.isEmpty()) return mensaje;
            }
        } catch (Exception ignorada) {
            // se usa el mensaje por defecto
        }
        return "Error (" + response.code() + ")";
    }
}