package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.CursoRequest;
import com.example.backendcursos.models.Horario;
import com.example.backendcursos.models.Organizacion;
import com.example.backendcursos.models.Tematica;
import com.example.backendcursos.models.TematicaRequest;
import com.example.backendcursos.models.Ubicacion;
import com.example.backendcursos.repositories.CursoGestionRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.ArchivoUtils;
import com.example.backendcursos.utils.CursoValidador;
import com.example.backendcursos.utils.ImagenUtils;
import com.example.backendcursos.utils.SessionManager;
import com.example.backendcursos.views.MapaUbicacionView;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Crear / editar un curso (docente).
 *  - Crear: un solo POST /api/cursos con toda la organizacion.
 *  - Editar (EXTRA_CURSO_ID): PUT del curso + endpoints propios de cortes, tematicas y horario,
 *    ejecutados en secuencia. Si uno falla se informa que ya se guardo y que fallo.
 */
public class CursoFormActivity extends AppCompatActivity {

    public static final String EXTRA_CURSO_ID = "cursoId";

    private static final int S_DATOS = 0, S_MODALIDAD = 1, S_CORTES = 2, S_TEMATICAS = 3, S_HORARIO = 4;

    // ---------------------------------------------------------------- estado
    private int cursoId = -1;
    private boolean edicion;
    private int docenteId;

    private SessionManager sessionManager;
    private CursoGestionRepository repo;
    private final ExecutorService ejecutor = Executors.newSingleThreadExecutor();

    private String imagenBase64;                 // solo si el usuario eligio una nueva
    private Double latitud, longitud;
    private String horaInicioSel, horaFinSel;

    private final String[] fechaInicio = new String[3];
    private final String[] fechaFin = new String[3];
    private final List<Tematica> tematicas = new ArrayList<>();
    private final Map<Integer, String> firmasTematicas = new HashMap<>(); // id -> firma guardada en servidor
    private final List<Horario> horarios = new ArrayList<>();

    // ---------------------------------------------------------------- vistas
    private ScrollView scrollForm;
    private ProgressBar progreso;
    private View layoutError;
    private TextView tvError, tvTitulo, tvSuma, tvCoordenadas, tvTematicasVacio, tvHorariosVacio;
    private EditText etNombre, etDescripcion, etCodigo, etSemestre, etNotaMinima, etCupo,
            etEnlace, etLugar, etNuevaTematica, etSalon;
    private ImageView ivImagen;
    private RadioGroup rgModalidad;
    private RadioButton rbAbierto;
    private View layoutEstadoInicial, layoutUbicacion;
    private LinearLayout layoutCortes, layoutTematicas, layoutHorarios;
    private Spinner spDia;
    private Button btnGuardar, btnHoraInicio, btnHoraFin;
    private MapaUbicacionView mapa;
    private final Button[] btnFechaIni = new Button[3];
    private final Button[] btnFechaFin = new Button[3];
    private final EditText[] etPct = new EditText[3];
    private final Seccion[] secciones = new Seccion[5];

    private ActivityResultLauncher<String[]> selectorImagen;

    // ================================================================ ciclo de vida
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.haySesionActiva() || !"docente".equals(sessionManager.getRol())) {
            finish();
            return;
        }
        setContentView(R.layout.activity_curso_form);

        docenteId = sessionManager.getUsuarioId();
        repo = new CursoGestionRepository();
        cursoId = getIntent().getIntExtra(EXTRA_CURSO_ID, -1);
        edicion = cursoId != -1;

        vincularVistas();
        configurarSecciones();
        construirCortes();
        configurarListeners();

        selectorImagen = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), this::procesarImagen);

        etNotaMinima.setText("3.0");
        rellenarSemestreActual();
        actualizarModalidad();
        actualizarSuma();
        renderTematicas();
        renderHorarios();

        if (edicion) {
            tvTitulo.setText(R.string.form_editar_titulo);
            btnGuardar.setText(R.string.form_guardar_cambios);
            layoutEstadoInicial.setVisibility(View.GONE);
            cargarCurso();
        }
    }

    @Override
    protected void onDestroy() {
        ejecutor.shutdownNow();
        if (mapa != null) mapa.destruir();
        super.onDestroy();
    }

    private boolean pantallaViva() {
        return !isFinishing() && !isDestroyed();
    }

    // ================================================================ vistas y secciones
    private void vincularVistas() {
        scrollForm = findViewById(R.id.scrollForm);
        progreso = findViewById(R.id.progreso);
        layoutError = findViewById(R.id.layoutError);
        tvError = findViewById(R.id.tvError);
        tvTitulo = findViewById(R.id.tvTituloForm);
        tvSuma = findViewById(R.id.tvSumaPorcentajes);
        tvCoordenadas = findViewById(R.id.tvCoordenadas);
        tvTematicasVacio = findViewById(R.id.tvTematicasVacio);
        tvHorariosVacio = findViewById(R.id.tvHorariosVacio);

        etNombre = findViewById(R.id.etNombre);
        etDescripcion = findViewById(R.id.etDescripcion);
        etCodigo = findViewById(R.id.etCodigo);
        etSemestre = findViewById(R.id.etSemestre);
        etNotaMinima = findViewById(R.id.etNotaMinima);
        etCupo = findViewById(R.id.etCupo);
        etEnlace = findViewById(R.id.etEnlace);
        etLugar = findViewById(R.id.etLugar);
        etNuevaTematica = findViewById(R.id.etNuevaTematica);
        etSalon = findViewById(R.id.etSalon);

        ivImagen = findViewById(R.id.ivImagen);
        rgModalidad = findViewById(R.id.rgModalidad);
        rbAbierto = findViewById(R.id.rbAbierto);
        layoutEstadoInicial = findViewById(R.id.layoutEstadoInicial);
        layoutUbicacion = findViewById(R.id.layoutUbicacion);
        layoutCortes = findViewById(R.id.layoutCortes);
        layoutTematicas = findViewById(R.id.layoutTematicas);
        layoutHorarios = findViewById(R.id.layoutHorarios);
        spDia = findViewById(R.id.spDia);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnHoraInicio = findViewById(R.id.btnHoraInicio);
        btnHoraFin = findViewById(R.id.btnHoraFin);
        mapa = findViewById(R.id.mapaUbicacion);

        spDia.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.dias_semana)));
    }

    /** Seccion colapsable: el encabezado alterna la visibilidad del contenido. */
    private static class Seccion {
        final TextView header;
        final View contenido;
        final int titulo;

        Seccion(TextView header, View contenido, int titulo, boolean abierta) {
            this.header = header;
            this.contenido = contenido;
            this.titulo = titulo;
            contenido.setVisibility(abierta ? View.VISIBLE : View.GONE);
            header.setOnClickListener(v -> alternar());
            pintar();
        }

        void alternar() {
            contenido.setVisibility(contenido.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            pintar();
        }

        void abrir() {
            contenido.setVisibility(View.VISIBLE);
            pintar();
        }

        void pintar() {
            String flecha = contenido.getVisibility() == View.VISIBLE ? "  \u25BE" : "  \u25B8";
            header.setText(header.getContext().getString(titulo) + flecha);
        }
    }

    private void configurarSecciones() {
        secciones[S_DATOS] = new Seccion(findViewById(R.id.headerDatos),
                findViewById(R.id.contenidoDatos), R.string.sec_datos, true);
        secciones[S_MODALIDAD] = new Seccion(findViewById(R.id.headerModalidad),
                findViewById(R.id.contenidoModalidad), R.string.sec_modalidad, true);
        secciones[S_CORTES] = new Seccion(findViewById(R.id.headerCortes),
                findViewById(R.id.contenidoCortes), R.string.sec_cortes, true);
        secciones[S_TEMATICAS] = new Seccion(findViewById(R.id.headerTematicas),
                findViewById(R.id.contenidoTematicas), R.string.sec_tematicas, false);
        secciones[S_HORARIO] = new Seccion(findViewById(R.id.headerHorario),
                findViewById(R.id.contenidoHorario), R.string.sec_horario, false);
    }

    private void configurarListeners() {
        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());
        findViewById(R.id.btnVolverError).setOnClickListener(v -> finish());
        findViewById(R.id.btnReintentar).setOnClickListener(v -> cargarCurso());
        findViewById(R.id.btnImagen).setOnClickListener(v ->
                selectorImagen.launch(new String[]{"image/*"}));

        rgModalidad.setOnCheckedChangeListener((g, id) -> actualizarModalidad());
        mapa.setListener((lat, lng) -> {
            latitud = lat;
            longitud = lng;
            pintarCoordenadas();
        });

        findViewById(R.id.btnAgregarTematica).setOnClickListener(v -> agregarTematica());
        btnHoraInicio.setOnClickListener(v -> elegirHora(true));
        btnHoraFin.setOnClickListener(v -> elegirHora(false));
        findViewById(R.id.btnAgregarHorario).setOnClickListener(v -> agregarHorario());
        btnGuardar.setOnClickListener(v -> guardar());
    }

    private void rellenarSemestreActual() {
        Calendar c = Calendar.getInstance();
        int semestre = c.get(Calendar.MONTH) < 6 ? 1 : 2;
        etSemestre.setText(String.format(Locale.US, "%d-%d", c.get(Calendar.YEAR), semestre));
    }

    // ================================================================ modalidad y mapa
    private String modalidadSeleccionada() {
        int id = rgModalidad.getCheckedRadioButtonId();
        if (id == R.id.rbPresencial) return "presencial";
        if (id == R.id.rbHibrida) return "hibrida";
        return "virtual";
    }

    private void actualizarModalidad() {
        String m = modalidadSeleccionada();
        boolean requiereUbicacion = !"virtual".equals(m);
        boolean aceptaEnlace = !"presencial".equals(m);

        layoutUbicacion.setVisibility(requiereUbicacion ? View.VISIBLE : View.GONE);
        etEnlace.setVisibility(aceptaEnlace ? View.VISIBLE : View.GONE);

        if (requiereUbicacion) {
            mapa.cargar();                       // carga diferida: solo si se necesita
            mapa.setUbicacion(latitud, longitud);
        }
    }

    private void pintarCoordenadas() {
        if (latitud == null || longitud == null) {
            tvCoordenadas.setText(R.string.ubicacion_sin_punto);
        } else {
            tvCoordenadas.setText(getString(R.string.ubicacion_coords,
                    String.format(Locale.US, "%.6f", latitud),
                    String.format(Locale.US, "%.6f", longitud)));
        }
    }

    // ================================================================ imagen
    private void procesarImagen(android.net.Uri uri) {
        if (uri == null) return;
        setCargando(true);
        try {
            ejecutor.execute(() -> {
                String b64 = ImagenUtils.aDataUri(getContentResolver(), uri);
                Bitmap bmp = b64 != null ? ArchivoUtils.base64ToBitmap(b64, 800) : null;
                runOnUiThread(() -> {
                    if (!pantallaViva()) return;
                    setCargando(false);
                    if (b64 == null) {
                        mostrarError(getString(R.string.form_imagen_error));
                        return;
                    }
                    imagenBase64 = b64;
                    if (bmp != null) ivImagen.setImageBitmap(bmp);
                });
            });
        } catch (Exception e) {
            setCargando(false);
        }
    }

    // ================================================================ cortes
    private void construirCortes() {
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            View item = getLayoutInflater().inflate(R.layout.item_corte_form, layoutCortes, false);
            ((TextView) item.findViewById(R.id.tvTituloCorte)).setText(getString(R.string.corte_titulo, i + 1));
            btnFechaIni[i] = item.findViewById(R.id.btnFechaInicio);
            btnFechaFin[i] = item.findViewById(R.id.btnFechaFin);
            etPct[i] = item.findViewById(R.id.etPorcentaje);

            btnFechaIni[i].setOnClickListener(v -> elegirFecha(idx, true));
            btnFechaFin[i].setOnClickListener(v -> elegirFecha(idx, false));
            etPct[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) { actualizarSuma(); }
            });
            layoutCortes.addView(item);
            pintarFechas(i);
        }
        etPct[0].setText("30");
        etPct[1].setText("30");
        etPct[2].setText("40");
    }

    private void pintarFechas(int i) {
        btnFechaIni[i].setText(fechaInicio[i] == null
                ? getString(R.string.corte_elegir_inicio)
                : getString(R.string.corte_inicio_fmt, fechaInicio[i]));
        btnFechaFin[i].setText(fechaFin[i] == null
                ? getString(R.string.corte_elegir_fin)
                : getString(R.string.corte_fin_fmt, fechaFin[i]));
    }

    private void elegirFecha(int i, boolean inicio) {
        String actual = inicio ? fechaInicio[i] : fechaFin[i];
        Calendar c = Calendar.getInstance();
        if (actual != null && actual.length() == 10) {
            try {
                c.set(Integer.parseInt(actual.substring(0, 4)),
                        Integer.parseInt(actual.substring(5, 7)) - 1,
                        Integer.parseInt(actual.substring(8, 10)));
            } catch (NumberFormatException ignorada) {
                // Se queda con hoy.
            }
        }
        new DatePickerDialog(this, (v, y, m, d) -> {
            String f = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            if (inicio) fechaInicio[i] = f; else fechaFin[i] = f;
            pintarFechas(i);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void actualizarSuma() {
        double suma = 0;
        for (EditText et : etPct) {
            Double p = parseDouble(et.getText().toString());
            if (p != null) suma += p;
        }
        boolean ok = Math.abs(suma - 100) < 1e-6;
        tvSuma.setText(getString(R.string.cortes_suma, CursoValidador.fmt(suma)));
        tvSuma.setTextColor(ContextCompat.getColor(this, ok ? R.color.curso_ok : R.color.curso_error));
    }

    // ================================================================ tematicas
    private String firma(Tematica t) {
        return t.nombre + "|" + new TreeSet<>(t.cortes);
    }

    private void agregarTematica() {
        String nombre = etNuevaTematica.getText().toString().trim();
        Tematica t = new Tematica(nombre, new ArrayList<>());
        List<Tematica> prueba = new ArrayList<>(tematicas);
        prueba.add(t);
        String err = CursoValidador.tematicas(this, prueba);
        if (err != null) {
            mostrarError(err);
            return;
        }
        tematicas.add(t);
        etNuevaTematica.setText("");
        renderTematicas();
    }

    private void renderTematicas() {
        layoutTematicas.removeAllViews();
        tvTematicasVacio.setVisibility(tematicas.isEmpty() ? View.VISIBLE : View.GONE);
        int[] chipIds = {R.id.chipCorte1, R.id.chipCorte2, R.id.chipCorte3};

        for (Tematica t : new ArrayList<>(tematicas)) {
            View item = getLayoutInflater().inflate(R.layout.item_tematica_form, layoutTematicas, false);
            ((TextView) item.findViewById(R.id.tvNombreTematica)).setText(t.nombre);

            for (int k = 0; k < 3; k++) {
                final int numero = k + 1;
                Chip chip = item.findViewById(chipIds[k]);
                chip.setChecked(t.cortes.contains(numero));
                chip.setOnCheckedChangeListener((b, marcado) -> {
                    if (marcado) {
                        if (!t.cortes.contains(numero)) t.cortes.add(numero);
                    } else {
                        t.cortes.remove(Integer.valueOf(numero));
                    }
                    Collections.sort(t.cortes);
                });
            }
            item.findViewById(R.id.btnQuitarTematica).setOnClickListener(v -> {
                tematicas.remove(t);
                renderTematicas();
            });
            layoutTematicas.addView(item);
        }
    }

    // ================================================================ horario
    private void elegirHora(boolean inicio) {
        String actual = inicio ? horaInicioSel : horaFinSel;
        int h = inicio ? 8 : 10, m = 0;
        if (actual != null) {
            h = Integer.parseInt(actual.substring(0, 2));
            m = Integer.parseInt(actual.substring(3, 5));
        }
        new TimePickerDialog(this, (v, hh, mm) -> {
            String s = String.format(Locale.US, "%02d:%02d", hh, mm);
            if (inicio) {
                horaInicioSel = s;
                btnHoraInicio.setText(getString(R.string.horario_inicio_fmt, s));
            } else {
                horaFinSel = s;
                btnHoraFin.setText(getString(R.string.horario_fin_fmt, s));
            }
        }, h, m, true).show();
    }

    private void agregarHorario() {
        if (horaInicioSel == null || horaFinSel == null) {
            mostrarError(getString(R.string.val_horario_horas));
            return;
        }
        Horario h = new Horario();
        h.diaSemana = spDia.getSelectedItemPosition() + 1;
        h.horaInicio = horaInicioSel;
        h.horaFin = horaFinSel;
        String salon = etSalon.getText().toString().trim();
        if (!salon.isEmpty()) h.salon = salon;

        List<Horario> prueba = new ArrayList<>(horarios);
        prueba.add(h);
        String err = CursoValidador.horarios(this, prueba);
        if (err != null) {
            mostrarError(err);
            return;
        }
        horarios.add(h);
        ordenarHorarios();
        etSalon.setText("");
        renderHorarios();
    }

    private void ordenarHorarios() {
        Collections.sort(horarios, (a, b) -> {
            int d = a.diaSemana.compareTo(b.diaSemana);
            return d != 0 ? d : a.horaInicio.compareTo(b.horaInicio);
        });
    }

    private void renderHorarios() {
        layoutHorarios.removeAllViews();
        tvHorariosVacio.setVisibility(horarios.isEmpty() ? View.VISIBLE : View.GONE);
        String[] dias = getResources().getStringArray(R.array.dias_semana);

        for (Horario h : new ArrayList<>(horarios)) {
            View item = getLayoutInflater().inflate(R.layout.item_horario_form, layoutHorarios, false);
            String texto = getString(R.string.horario_item, dias[h.diaSemana - 1], h.horaInicio, h.horaFin);
            if (h.salon != null && !h.salon.isEmpty()) {
                texto += getString(R.string.horario_item_salon, h.salon);
            }
            ((TextView) item.findViewById(R.id.tvHorarioItem)).setText(texto);
            item.findViewById(R.id.btnQuitarHorario).setOnClickListener(v -> {
                horarios.remove(h);
                renderHorarios();
            });
            layoutHorarios.addView(item);
        }
    }

    // ================================================================ carga (edicion)
    private void cargarCurso() {
        layoutError.setVisibility(View.GONE);
        scrollForm.setVisibility(View.GONE);
        progreso.setVisibility(View.VISIBLE);

        repo.obtenerCurso(cursoId, docenteId).enqueue(new Callback<Curso>() {
            @Override
            public void onResponse(Call<Curso> call, Response<Curso> response) {
                if (!pantallaViva()) return;
                progreso.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    scrollForm.setVisibility(View.VISIBLE);
                    poblar(response.body());
                } else {
                    mostrarErrorCarga(ApiError.mensaje(CursoFormActivity.this, response));
                }
            }

            @Override
            public void onFailure(Call<Curso> call, Throwable t) {
                if (!pantallaViva()) return;
                progreso.setVisibility(View.GONE);
                mostrarErrorCarga(ApiError.fallo(CursoFormActivity.this, t));
            }
        });
    }

    private void mostrarErrorCarga(String mensaje) {
        tvError.setText(getString(R.string.form_error_carga, mensaje));
        layoutError.setVisibility(View.VISIBLE);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private void poblar(Curso c) {
        if ("finalizado".equals(c.getEstado())) {
            Toast.makeText(this, R.string.form_finalizado_bloqueado, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        etNombre.setText(nz(c.getNombre()));
        etDescripcion.setText(nz(c.getDescripcion()));
        etCodigo.setText(nz(c.getCodigo()));
        if (c.getSemestre() != null) etSemestre.setText(c.getSemestre());
        etNotaMinima.setText(c.getNotaMinima() != null ? CursoValidador.fmt(c.getNotaMinima()) : "3.0");
        etCupo.setText(c.getCupoMaximo() != null ? String.valueOf(c.getCupoMaximo()) : "");
        etEnlace.setText(nz(c.getEnlaceVirtual()));

        Bitmap bmp = ArchivoUtils.base64ToBitmap(c.getImagenCurso(), 800);
        if (bmp != null) ivImagen.setImageBitmap(bmp);

        Ubicacion u = c.getUbicacion();
        if (u != null) {
            etLugar.setText(nz(u.nombre));
            latitud = u.latitud;
            longitud = u.longitud;
            pintarCoordenadas();
        }

        String modalidad = c.getModalidad() != null ? c.getModalidad() : "virtual";
        rgModalidad.check("presencial".equals(modalidad) ? R.id.rbPresencial
                : "hibrida".equals(modalidad) ? R.id.rbHibrida : R.id.rbVirtual);
        actualizarModalidad();

        Organizacion o = c.getOrganizacion();
        if (o != null) {
            if (o.cortes != null) {
                for (Corte co : o.cortes) {
                    if (co.numero == null || co.numero < 1 || co.numero > 3) continue;
                    int i = co.numero - 1;
                    fechaInicio[i] = co.fechaInicio;
                    fechaFin[i] = co.fechaFin;
                    etPct[i].setText(co.porcentaje != null ? CursoValidador.fmt(co.porcentaje) : "");
                    pintarFechas(i);
                }
            }
            tematicas.clear();
            firmasTematicas.clear();
            if (o.tematicas != null) {
                for (Tematica t : o.tematicas) {
                    Tematica copia = new Tematica(t.nombre,
                            t.cortes != null ? new ArrayList<>(t.cortes) : new ArrayList<>());
                    copia.id = t.id;
                    Collections.sort(copia.cortes);
                    tematicas.add(copia);
                    if (copia.id != null) firmasTematicas.put(copia.id, firma(copia));
                }
            }
            horarios.clear();
            if (o.horarios != null) {
                for (Horario h : o.horarios) {
                    Horario copia = new Horario();
                    copia.diaSemana = h.diaSemana;
                    copia.horaInicio = h.horaInicio;
                    copia.horaFin = h.horaFin;
                    copia.salon = h.salon;
                    horarios.add(copia);
                }
                ordenarHorarios();
            }
        }
        actualizarSuma();
        renderTematicas();
        renderHorarios();
    }

    // ================================================================ validacion
    /** Datos del formulario ya validados. */
    private static class Datos {
        String nombre, descripcion, codigo, semestre, modalidad, enlace, estado;
        Double notaMinima;
        Integer cupo;
        Ubicacion ubicacion;
        List<Corte> cortes = new ArrayList<>();
    }

    private static String txt(EditText et) {
        return et.getText().toString().trim();
    }

    private static Double parseDouble(String s) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Datos falla(String mensaje, int seccion, View foco) {
        secciones[seccion].abrir();
        if (foco != null) {
            if (foco instanceof EditText) ((EditText) foco).setError(mensaje);
            foco.requestFocus();
        }
        mostrarError(mensaje);
        return null;
    }

    /** Lee y valida todo el formulario. Devuelve null (y avisa) si hay un error. */
    private Datos leerYValidar() {
        Datos d = new Datos();
        String err;

        d.nombre = txt(etNombre);
        if ((err = CursoValidador.nombre(this, d.nombre)) != null) return falla(err, S_DATOS, etNombre);

        d.descripcion = txt(etDescripcion);
        if ((err = CursoValidador.descripcion(this, d.descripcion)) != null) return falla(err, S_DATOS, etDescripcion);

        String codigo = txt(etCodigo);
        if ((err = CursoValidador.codigo(this, codigo)) != null) return falla(err, S_DATOS, etCodigo);
        d.codigo = codigo.isEmpty() ? null : codigo;

        d.semestre = txt(etSemestre);
        if ((err = CursoValidador.semestre(this, d.semestre)) != null) return falla(err, S_DATOS, etSemestre);

        String notaTxt = txt(etNotaMinima);
        d.notaMinima = notaTxt.isEmpty() ? Double.valueOf(3.0) : parseDouble(notaTxt);
        if ((err = CursoValidador.notaMinima(this, d.notaMinima)) != null) return falla(err, S_DATOS, etNotaMinima);

        String cupoTxt = txt(etCupo);
        if (cupoTxt.isEmpty()) {
            d.cupo = null;
        } else {
            try {
                d.cupo = Integer.parseInt(cupoTxt);
            } catch (NumberFormatException e) {
                return falla(getString(R.string.val_cupo), S_DATOS, etCupo);
            }
        }
        if ((err = CursoValidador.cupo(this, d.cupo)) != null) return falla(err, S_DATOS, etCupo);

        d.modalidad = modalidadSeleccionada();
        if (!"virtual".equals(d.modalidad)) {
            String lugar = txt(etLugar);
            if ((err = CursoValidador.ubicacion(this, lugar, latitud, longitud)) != null) {
                return falla(err, S_MODALIDAD, latitud == null ? null : etLugar);
            }
            d.ubicacion = new Ubicacion(lugar, latitud, longitud);
        }
        if (!"presencial".equals(d.modalidad)) {
            String enlace = txt(etEnlace);
            if ((err = CursoValidador.enlace(this, enlace)) != null) return falla(err, S_MODALIDAD, etEnlace);
            d.enlace = enlace.isEmpty() ? null : enlace;
        }

        for (int i = 0; i < 3; i++) {
            d.cortes.add(new Corte(i + 1, fechaInicio[i], fechaFin[i], parseDouble(etPct[i].getText().toString())));
        }
        if ((err = CursoValidador.cortes(this, d.cortes)) != null) return falla(err, S_CORTES, null);
        if ((err = CursoValidador.tematicas(this, tematicas)) != null) return falla(err, S_TEMATICAS, null);
        if ((err = CursoValidador.horarios(this, horarios)) != null) return falla(err, S_HORARIO, null);

        d.estado = rbAbierto.isChecked() ? "abierto" : "borrador";
        return d;
    }

    // ================================================================ guardar
    private void guardar() {
        Datos d = leerYValidar();
        if (d == null) return;
        if (edicion) guardarEdicion(d); else crear(d);
    }

    private void crear(Datos d) {
        CursoRequest r = new CursoRequest();
        r.docenteId = docenteId;
        r.nombre = d.nombre;
        r.descripcion = d.descripcion;
        r.imagenCurso = imagenBase64;
        r.modalidad = d.modalidad;
        r.semestre = d.semestre;
        r.codigo = d.codigo;
        r.estado = d.estado;
        r.notaMinima = d.notaMinima;
        r.cupoMaximo = d.cupo;
        r.enlaceVirtual = d.enlace;
        r.ubicacion = d.ubicacion;
        r.cortes = d.cortes;
        r.horarios = new ArrayList<>(horarios);
        r.tematicas = new ArrayList<>();
        for (Tematica t : tematicas) {
            r.tematicas.add(new Tematica(t.nombre.trim(), new ArrayList<>(t.cortes)));
        }

        setCargando(true);
        repo.crearCurso(r).enqueue(new Callback<Curso>() {
            @Override
            public void onResponse(Call<Curso> call, Response<Curso> response) {
                if (!pantallaViva()) return;
                setCargando(false);
                if (response.isSuccessful()) {
                    Toast.makeText(CursoFormActivity.this, R.string.form_creado, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    mostrarErrorServidor(ApiError.mensaje(CursoFormActivity.this, response));
                }
            }

            @Override
            public void onFailure(Call<Curso> call, Throwable t) {
                if (!pantallaViva()) return;
                setCargando(false);
                mostrarErrorServidor(ApiError.fallo(CursoFormActivity.this, t));
            }
        });
    }

    // ---- Edicion: pasos secuenciales ----
    private abstract class Paso {
        final String nombre;
        Paso(String nombre) { this.nombre = nombre; }
        abstract Call<?> crear();
        void alExito(Object cuerpo) {}
    }

    private JSONObject construirJsonCurso(Datos d) {
        try {
            JSONObject j = new JSONObject();
            j.put("docenteId", docenteId);
            j.put("nombre", d.nombre);
            j.put("descripcion", d.descripcion);
            j.put("semestre", d.semestre);
            j.put("modalidad", d.modalidad);
            j.put("notaMinima", d.notaMinima);
            // null explicito = quitar el codigo / quitar el limite de cupo
            j.put("codigo", d.codigo == null ? JSONObject.NULL : d.codigo);
            j.put("cupoMaximo", d.cupo == null ? JSONObject.NULL : d.cupo);
            j.put("enlaceVirtual", d.enlace == null ? JSONObject.NULL : d.enlace);
            if (d.ubicacion != null) {
                JSONObject u = new JSONObject();
                u.put("nombre", d.ubicacion.nombre);
                u.put("latitud", d.ubicacion.latitud);
                u.put("longitud", d.ubicacion.longitud);
                j.put("ubicacion", u);
            }
            if (imagenBase64 != null) j.put("imagenCurso", imagenBase64);
            return j;
        } catch (JSONException e) {
            return null;
        }
    }

    private void guardarEdicion(Datos d) {
        JSONObject json = construirJsonCurso(d);
        if (json == null) {
            mostrarError(getString(R.string.error_generico_http, 0));
            return;
        }

        Deque<Paso> cola = new ArrayDeque<>();
        cola.add(new Paso(getString(R.string.paso_datos)) {
            @Override Call<?> crear() { return repo.actualizarCurso(cursoId, json); }
        });
        cola.add(new Paso(getString(R.string.paso_cortes)) {
            @Override Call<?> crear() { return repo.actualizarCortes(cursoId, docenteId, d.cortes); }
        });

        // Tematicas: primero eliminar, luego actualizar y al final crear (evita choques de nombre).
        List<Integer> actuales = new ArrayList<>();
        for (Tematica t : tematicas) if (t.id != null) actuales.add(t.id);

        for (Integer idViejo : new ArrayList<>(firmasTematicas.keySet())) {
            if (actuales.contains(idViejo)) continue;
            final int id = idViejo;
            cola.add(new Paso(getString(R.string.paso_tematica_eliminar, nombreGuardado(id))) {
                @Override Call<?> crear() { return repo.eliminarTematica(cursoId, id, docenteId); }
                @Override void alExito(Object cuerpo) { firmasTematicas.remove(id); }
            });
        }
        for (Tematica t : tematicas) {
            if (t.id == null || firma(t).equals(firmasTematicas.get(t.id))) continue;
            cola.add(new Paso(getString(R.string.paso_tematica_actualizar, t.nombre)) {
                @Override Call<?> crear() {
                    return repo.actualizarTematica(cursoId, t.id,
                            new TematicaRequest(docenteId, t.nombre.trim(), new ArrayList<>(t.cortes)));
                }
                @Override void alExito(Object cuerpo) { firmasTematicas.put(t.id, firma(t)); }
            });
        }
        for (Tematica t : tematicas) {
            if (t.id != null) continue;
            cola.add(new Paso(getString(R.string.paso_tematica_crear, t.nombre)) {
                @Override Call<?> crear() {
                    return repo.crearTematica(cursoId,
                            new TematicaRequest(docenteId, t.nombre.trim(), new ArrayList<>(t.cortes)));
                }
                @Override void alExito(Object cuerpo) {
                    if (cuerpo instanceof Tematica && ((Tematica) cuerpo).id != null) {
                        t.id = ((Tematica) cuerpo).id;       // la proxima vez ya cuenta como existente
                        firmasTematicas.put(t.id, firma(t));
                    }
                }
            });
        }

        cola.add(new Paso(getString(R.string.paso_horarios)) {
            @Override Call<?> crear() { return repo.actualizarHorarios(cursoId, docenteId, new ArrayList<>(horarios)); }
        });

        setCargando(true);
        ejecutarPasos(cola, new ArrayList<>());
    }

    /** Nombre de una tematica que ya no esta en la lista local (para el mensaje de error). */
    private String nombreGuardado(int id) {
        String firma = firmasTematicas.get(id);
        return firma == null ? String.valueOf(id) : firma.substring(0, firma.lastIndexOf('|'));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void ejecutarPasos(Deque<Paso> cola, List<String> hechos) {
        if (!pantallaViva()) return;
        if (cola.isEmpty()) {
            setCargando(false);
            Toast.makeText(this, R.string.form_actualizado, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
            return;
        }

        final Paso paso = cola.poll();
        Call<Object> call = (Call<Object>) (Call) paso.crear();
        call.enqueue(new Callback<Object>() {
            @Override
            public void onResponse(Call<Object> c, Response<Object> response) {
                if (!pantallaViva()) return;
                if (response.isSuccessful()) {
                    paso.alExito(response.body());
                    hechos.add(paso.nombre);
                    ejecutarPasos(cola, hechos);
                } else {
                    falloPaso(paso, hechos, ApiError.mensaje(CursoFormActivity.this, response));
                }
            }

            @Override
            public void onFailure(Call<Object> c, Throwable t) {
                if (!pantallaViva()) return;
                falloPaso(paso, hechos, ApiError.fallo(CursoFormActivity.this, t));
            }
        });
    }

    private void falloPaso(Paso paso, List<String> hechos, String mensaje) {
        setCargando(false);
        if (hechos.isEmpty()) {
            mostrarErrorServidor(mensaje);
            return;
        }
        String lista = android.text.TextUtils.join(", ", hechos);
        mostrarErrorServidor(getString(R.string.form_parcial, lista, paso.nombre, mensaje));
    }

    // ================================================================ mensajes
    private void setCargando(boolean cargando) {
        progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnGuardar.setEnabled(!cargando);
    }

    private void mostrarError(String mensaje) {
        Snackbar.make(findViewById(android.R.id.content), mensaje, Snackbar.LENGTH_LONG).show();
    }

    /** Mensajes del backend: se muestran tal cual en un dialogo (pueden ser largos). */
    private void mostrarErrorServidor(String mensaje) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.form_error_guardar_titulo)
                .setMessage(mensaje)
                .setPositiveButton(R.string.aceptar, null)
                .show();
    }
}
