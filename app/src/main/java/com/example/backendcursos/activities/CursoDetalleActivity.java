
package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Actividad;
import com.example.backendcursos.models.CalificacionRequest;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.Entrega;
import com.example.backendcursos.models.EntregaRequest;
import com.example.backendcursos.models.EntregasActividadResponse;
import com.example.backendcursos.models.Recurso;
import com.example.backendcursos.models.Tematica;
import com.example.backendcursos.repositories.ActividadRepository;
import com.example.backendcursos.repositories.CursoDetalleRepository;
import com.example.backendcursos.repositories.EntregaRepository;
import com.example.backendcursos.repositories.RecursoRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.ArchivoUtils;
import com.example.backendcursos.utils.FormatoUtils;
import com.example.backendcursos.utils.SessionManager;
import com.example.backendcursos.views.CursoInfoView;
import com.example.backendcursos.views.GpaView;
import com.google.android.material.tabs.TabLayout;

import org.json.JSONObject;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Pantalla común de detalle de curso para estudiante y docente.
 *
 * HU-009: listar recursos y abrirlos.
 * HU-010: editar y eliminar recursos.
 * HU-011: crear actividades.
 * HU-012: consultar actividades y fechas límite.
 * Entregas: adjuntar archivos, consultar entregas y calificarlas.
 */
public class CursoDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_CURSO_ID = "cursoId";
    public static final String EXTRA_NOMBRE_CURSO = "nombreCurso";

    private int cursoId;
    private int usuarioId;
    private boolean esDocente;

    private TextView tvNombreCursoView;
    private ImageView ivImagenCursoDetalle;

    private final List<Recurso> recursos = new ArrayList<>();
    private ArrayAdapter<Recurso> recursosAdapter;
    private ListView listRecursos;
    private TextView tvMensajeRecursos;
    private LinearLayout layoutActividades;

    private CursoDetalleRepository cursoDetalleRepository;
    private Curso cursoActual;
    private boolean recargarAlVolver;
    private ProgressBar progresoCurso;
    private View layoutErrorCurso, layoutAccionesDocente;
    private TextView tvErrorCurso;
    private CursoInfoView infoCurso;
    private Button btnCambiarEstado, btnEditarOrganizacion, btnVerMatriculas;
    private TabLayout tabsEstudiante;
    private View layoutPestanaContenido, layoutPestanaGpa;
    private GpaView gpaView;

    private SessionManager sessionManager;
    private RecursoRepository recursoRepository;
    private ActividadRepository actividadRepository;
    private EntregaRepository entregaRepository;

    // Selector de archivos para editar recursos.
    private Uri archivoSeleccionadoUri;
    private TextView tvArchivoSeleccionado;
    private ActivityResultLauncher<String[]> filePickerLauncher;

    // Selector de archivos para entregar actividades.
    private Uri uriEntregaSeleccionada;
    private TextView tvArchivoEntrega;
    private ActivityResultLauncher<String[]> selectorArchivoEntrega;

    // Diálogo para crear actividades.
    private Calendar fechaLimiteSeleccionada;
    private TextView tvFechaLimite;
    private static final TimeZone ZONA_CO = FormatoUtils.ZONA_CO;
    private List<Actividad> ultimasActividades;
    private Corte corteDialogo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_curso_detalle);

        cursoId = getIntent().getIntExtra(EXTRA_CURSO_ID, -1);
        String nombreCurso = getIntent().getStringExtra(EXTRA_NOMBRE_CURSO);

        tvNombreCursoView = findViewById(R.id.tvNombreCurso);
        tvNombreCursoView.setText(nombreCurso);

        ivImagenCursoDetalle = findViewById(R.id.ivImagenCursoDetalle);
        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());

        if (cursoId == -1) {
            Toast.makeText(this, "Curso no válido", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        layoutActividades = findViewById(R.id.layoutActividades);

        sessionManager = new SessionManager(this);
        recursoRepository = new RecursoRepository();
        actividadRepository = new ActividadRepository();
        entregaRepository = new EntregaRepository();

        usuarioId = sessionManager.getUsuarioId();
        esDocente = "docente".equals(sessionManager.getRol());

        // Selector de archivos para editar recursos existentes.
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        archivoSeleccionadoUri = uri;

                        if (tvArchivoSeleccionado != null) {
                            tvArchivoSeleccionado.setText(
                                    "Archivo nuevo: "
                                            + ArchivoUtils.obtenerNombreArchivo(
                                            getContentResolver(), uri)
                            );
                        }
                    }
                }
        );

        // Selector independiente para entregar actividades.
        selectorArchivoEntrega = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        uriEntregaSeleccionada = uri;

                        if (tvArchivoEntrega != null) {
                            tvArchivoEntrega.setText(
                                    "Archivo seleccionado: "
                                            + ArchivoUtils.obtenerNombreArchivo(
                                            getContentResolver(), uri)
                            );
                        }
                    }
                }
        );

        Button btnCrearActividad = findViewById(R.id.btnCrearActividad);

        if (esDocente) {
            btnCrearActividad.setVisibility(View.GONE);
            btnCrearActividad.setOnClickListener(
                    v -> mostrarDialogoCrearActividad()
            );
        } else {
            btnCrearActividad.setVisibility(View.GONE);
        }

        // Acceso al calendario del curso.
        findViewById(R.id.btnCalendarioCurso).setOnClickListener(v -> {
            Intent i = new Intent(
                    CursoDetalleActivity.this,
                    CalendarioActivity.class
            );
            i.putExtra("cursoId", cursoId);
            i.putExtra("nombreCurso", nombreCurso);
            startActivity(i);
        });

        findViewById(R.id.btnComplementosCurso).setOnClickListener(v -> {
            Intent intent = new Intent(this, ComplementosCursoActivity.class);
            intent.putExtra(ComplementosCursoActivity.EXTRA_CURSO_ID, cursoId);
            intent.putExtra(ComplementosCursoActivity.EXTRA_NOMBRE_CURSO, nombreCurso);
            startActivity(intent);
        });

        configurarListaRecursos();
        configurarCabeceraYAcciones();
        cargarCurso();
        cargarRecursos();
        cargarActividades();

        // Abrir el diálogo de creación si se llega desde "Publicar tarea".
        if (esDocente
                && "crear_actividad".equals(
                getIntent().getStringExtra("accion"))) {
            mostrarDialogoCrearActividad();
        }
    }

    // =====================================================================
    // CABECERA DEL CURSO
    // =====================================================================

    private void configurarCabeceraYAcciones() {
        cursoDetalleRepository = new CursoDetalleRepository();
        progresoCurso = findViewById(R.id.progresoCurso);
        layoutErrorCurso = findViewById(R.id.layoutErrorCurso);
        tvErrorCurso = findViewById(R.id.tvErrorCurso);
        infoCurso = findViewById(R.id.infoCurso);
        layoutAccionesDocente = findViewById(R.id.layoutAccionesDocente);
        btnCambiarEstado = findViewById(R.id.btnCambiarEstado);
        btnEditarOrganizacion = findViewById(R.id.btnEditarOrganizacion);
        btnVerMatriculas = findViewById(R.id.btnVerMatriculas);
        tabsEstudiante = findViewById(R.id.tabsEstudiante);
        layoutPestanaContenido = findViewById(R.id.layoutPestanaContenido);
        layoutPestanaGpa = findViewById(R.id.layoutPestanaGpa);
        gpaView = findViewById(R.id.gpaView);

        findViewById(R.id.btnReintentarCurso).setOnClickListener(v -> cargarCurso());

        if (esDocente) {
            btnEditarOrganizacion.setOnClickListener(v -> {
                recargarAlVolver = true;
                Intent intent = new Intent(this, CursoFormActivity.class);
                intent.putExtra(CursoFormActivity.EXTRA_CURSO_ID, cursoId);
                startActivity(intent);
            });
            btnVerMatriculas.setOnClickListener(v -> {
                recargarAlVolver = true;
                Intent intent = new Intent(this, MatriculasActivity.class);
                intent.putExtra(MatriculasActivity.EXTRA_CURSO_ID, cursoId);
                intent.putExtra(MatriculasActivity.EXTRA_NOMBRE_CURSO,
                        cursoActual != null ? cursoActual.getNombre() : null);
                startActivity(intent);
            });
            findViewById(R.id.btnGestionarEvaluaciones).setOnClickListener(v -> {
                Intent intent = new Intent(this, ComplementosCursoActivity.class);
                intent.putExtra(ComplementosCursoActivity.EXTRA_CURSO_ID, cursoId);
                intent.putExtra(ComplementosCursoActivity.EXTRA_NOMBRE_CURSO,
                        cursoActual != null ? cursoActual.getNombre() : null);
                intent.putExtra(ComplementosCursoActivity.EXTRA_ABRIR_EVALUACIONES, true);
                startActivity(intent);
            });
            btnCambiarEstado.setOnClickListener(v -> {
                String siguiente = siguienteEstado(
                        cursoActual != null ? cursoActual.getEstado() : null);
                if (siguiente != null) confirmarCambioEstado(siguiente);
            });
        } else {
            tabsEstudiante.setVisibility(View.VISIBLE);
            tabsEstudiante.addTab(tabsEstudiante.newTab()
                    .setText(R.string.detalle_tab_contenido));
            tabsEstudiante.addTab(tabsEstudiante.newTab()
                    .setText(R.string.detalle_tab_gpa));
            tabsEstudiante.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
                @Override
                public void onTabSelected(TabLayout.Tab tab) {
                    boolean esGpa = tab.getPosition() == 1;
                    layoutPestanaContenido.setVisibility(esGpa ? View.GONE : View.VISIBLE);
                    layoutPestanaGpa.setVisibility(esGpa ? View.VISIBLE : View.GONE);
                    if (esGpa) onPestanaGpaSeleccionada();
                }

                @Override
                public void onTabUnselected(TabLayout.Tab tab) { }

                @Override
                public void onTabReselected(TabLayout.Tab tab) { }
            });
        }
    }

    private void onPestanaGpaSeleccionada() {
        gpaView.cargar(cursoId, usuarioId);
    }

    private void cargarCurso() {
        progresoCurso.setVisibility(View.VISIBLE);
        layoutErrorCurso.setVisibility(View.GONE);
        cursoDetalleRepository.obtenerCurso(cursoId, usuarioId).enqueue(new Callback<Curso>() {
            @Override
            public void onResponse(Call<Curso> call, Response<Curso> response) {
                if (isFinishing() || isDestroyed()) return;
                progresoCurso.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    aplicarCurso(response.body());
                } else {
                    mostrarErrorCurso(ApiError.mensaje(CursoDetalleActivity.this, response));
                }
            }

            @Override
            public void onFailure(Call<Curso> call, Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                progresoCurso.setVisibility(View.GONE);
                mostrarErrorCurso(ApiError.fallo(CursoDetalleActivity.this, t));
            }
        });
    }

    private void mostrarErrorCurso(String mensaje) {
        tvErrorCurso.setText(mensaje);
        layoutErrorCurso.setVisibility(View.VISIBLE);
        infoCurso.setVisibility(View.GONE);
        layoutAccionesDocente.setVisibility(View.GONE);
    }

    private void aplicarCurso(Curso curso) {
        cursoActual = curso;
        if (ultimasActividades != null) mostrarActividades(ultimasActividades);
        if (curso.getNombre() != null) tvNombreCursoView.setText(curso.getNombre());

        Bitmap imagen = ArchivoUtils.base64ToBitmap(curso.getImagenCurso(), 1000);
        if (imagen != null) {
            ivImagenCursoDetalle.setImageBitmap(imagen);
            ivImagenCursoDetalle.setVisibility(View.VISIBLE);
        } else {
            ivImagenCursoDetalle.setVisibility(View.GONE);
        }

        layoutErrorCurso.setVisibility(View.GONE);
        infoCurso.setVisibility(View.VISIBLE);
        infoCurso.mostrar(curso);

        if (esDocente) {
            boolean finalizado = "finalizado".equals(curso.getEstado());
            String siguiente = siguienteEstado(curso.getEstado());
            layoutAccionesDocente.setVisibility(View.VISIBLE);
            findViewById(R.id.btnCrearActividad)
                    .setVisibility(finalizado ? View.GONE : View.VISIBLE);

            btnCambiarEstado.setVisibility(finalizado || siguiente == null
                    ? View.GONE : View.VISIBLE);
            if (siguiente != null && !finalizado) {
                btnCambiarEstado.setText(textoAccionEstado(siguiente));
            }
            btnEditarOrganizacion.setVisibility(finalizado ? View.GONE : View.VISIBLE);
            btnVerMatriculas.setVisibility(View.VISIBLE);
        }
    }

    private String siguienteEstado(String estado) {
        if (estado == null) return null;
        switch (estado) {
            case "borrador": return "abierto";
            case "abierto": return "en_curso";
            case "en_curso": return "finalizado";
            default: return null;
        }
    }

    private int textoAccionEstado(String siguiente) {
        switch (siguiente) {
            case "abierto": return R.string.detalle_accion_abrir;
            case "en_curso": return R.string.detalle_accion_iniciar;
            default: return R.string.detalle_accion_finalizar;
        }
    }

    private void confirmarCambioEstado(String siguiente) {
        int mensaje;
        switch (siguiente) {
            case "abierto": mensaje = R.string.detalle_confirm_abrir_msg; break;
            case "en_curso": mensaje = R.string.detalle_confirm_iniciar_msg; break;
            default: mensaje = R.string.detalle_confirm_finalizar_msg; break;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.detalle_confirm_titulo)
                .setMessage(mensaje)
                .setPositiveButton(R.string.detalle_confirmar,
                        (dialog, which) -> cambiarEstado(siguiente))
                .setNegativeButton(R.string.detalle_cancelar, null)
                .show();
    }

    private void cambiarEstado(String siguiente) {
        btnCambiarEstado.setEnabled(false);
        cursoDetalleRepository.cambiarEstado(cursoId, usuarioId, siguiente)
                .enqueue(new Callback<Curso>() {
                    @Override
                    public void onResponse(Call<Curso> call, Response<Curso> response) {
                        if (isFinishing() || isDestroyed()) return;
                        btnCambiarEstado.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null) {
                            Toast.makeText(CursoDetalleActivity.this,
                                    R.string.detalle_estado_actualizado,
                                    Toast.LENGTH_SHORT).show();
                            aplicarCurso(response.body());
                            if ("finalizado".equals(siguiente)) cargarActividades();
                        } else {
                            Toast.makeText(CursoDetalleActivity.this,
                                    ApiError.mensaje(CursoDetalleActivity.this, response),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Curso> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) return;
                        btnCambiarEstado.setEnabled(true);
                        Toast.makeText(CursoDetalleActivity.this,
                                ApiError.fallo(CursoDetalleActivity.this, t),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (recargarAlVolver) {
            recargarAlVolver = false;
            cargarCurso();
            cargarActividades();
        }
    }

    @Override
    protected void onDestroy() {
        if (infoCurso != null) infoCurso.destruir();
        super.onDestroy();
    }

    // =====================================================================
    // RECURSOS
    // =====================================================================

    private void configurarListaRecursos() {
        listRecursos = findViewById(R.id.list_recursos);
        tvMensajeRecursos = findViewById(R.id.tvMensajeRecursos);

        recursosAdapter = new ArrayAdapter<>(
                this,
android.R.layout.simple_list_item_1,
                recursos
        );

        listRecursos.setAdapter(recursosAdapter);

        listRecursos.setOnItemClickListener(
                (parent, view, position, id) -> {
                    Recurso seleccionado = recursos.get(position);

                    boolean esArchivo =
                            seleccionado.getArchivoNombre() != null
                                    && !seleccionado.getArchivoNombre().isEmpty();

                    abrirRecurso(seleccionado, esArchivo);
                }
        );

        if (esDocente) {
            listRecursos.setOnItemLongClickListener(
                    (parent, view, position, id) -> {
                        mostrarOpcionesRecurso(recursos.get(position));
                        return true;
                    }
            );
        }
    }

    private void mostrarOpcionesRecurso(Recurso recurso) {
        new AlertDialog.Builder(this)
                .setTitle(recurso.getNombre())
                .setItems(new String[]{"Editar", "Eliminar"},
                        (dialog, which) -> {
                            if (which == 0) {
                                mostrarDialogoEditarRecurso(recurso);
                            } else {
                                confirmarEliminarRecurso(recurso);
                            }
                        })
                .show();
    }

    private void cargarRecursos() {
        recursoRepository.listarRecursosPorCurso(
                cursoId, usuarioId
        ).enqueue(new Callback<List<Recurso>>() {
            @Override
            public void onResponse(
                    Call<List<Recurso>> call,
                    Response<List<Recurso>> response) {

                if (response.isSuccessful() && response.body() != null) {
                    mostrarRecursos(response.body());
                } else {
                    mostrarMensajeRecursos(
                            "No se pudieron cargar los recursos: "
                                    + mensajeError(response)
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<List<Recurso>> call, Throwable t) {
                mostrarMensajeRecursos(
                        "Error de conexión: " + t.getMessage()
                );
            }
        });
    }

    private void mostrarRecursos(List<Recurso> lista) {
        recursos.clear();
        recursos.addAll(lista);
        recursosAdapter.notifyDataSetChanged();

        if (recursos.isEmpty()) {
            mostrarMensajeRecursos("Este curso aún no tiene recursos.");
        } else {
            tvMensajeRecursos.setVisibility(View.GONE);
            ajustarAlturaLista(listRecursos);
        }
    }

    private void mostrarMensajeRecursos(String mensaje) {
        recursos.clear();
        recursosAdapter.notifyDataSetChanged();
        ajustarAlturaLista(listRecursos);
        tvMensajeRecursos.setText(mensaje);
        tvMensajeRecursos.setVisibility(View.VISIBLE);
    }

    private void ajustarAlturaLista(ListView lista) {
        ListAdapter adaptador = lista.getAdapter();
        if (adaptador == null) return;

        int ancho = getResources().getDisplayMetrics().widthPixels - dp(48);
        int anchoSpec = View.MeasureSpec.makeMeasureSpec(
                ancho, View.MeasureSpec.EXACTLY
        );
        int altoSpec = View.MeasureSpec.makeMeasureSpec(
                0, View.MeasureSpec.UNSPECIFIED
        );

        int total = 0;

        for (int i = 0; i < adaptador.getCount(); i++) {
            View fila = adaptador.getView(i, null, lista);
            fila.measure(anchoSpec, altoSpec);
            total += fila.getMeasuredHeight();
        }

        total += lista.getDividerHeight()
                * Math.max(0, adaptador.getCount() - 1);

        ViewGroup.LayoutParams params = lista.getLayoutParams();
        params.height = total;
        lista.setLayoutParams(params);
    }

    private void abrirRecurso(Recurso recurso, boolean esArchivo) {
        if (esArchivo) {
            Intent visor = new Intent(
                    this, RecursoVisorActivity.class
            );

            visor.putExtra(
                    RecursoVisorActivity.EXTRA_RECURSO_ID,
                    recurso.getId()
            );
            visor.putExtra(
                    RecursoVisorActivity.EXTRA_NOMBRE,
                    recurso.getNombre()
            );
            visor.putExtra(
                    RecursoVisorActivity.EXTRA_TIPO,
                    recurso.getArchivoTipo()
            );

            startActivity(visor);
            return;
        }

        String url = recurso.getEnlace();

        if (url == null || url.isEmpty()) {
            Toast.makeText(
                    this, "El recurso no tiene enlace",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(
                    this,
                    "No hay una aplicación para abrir este recurso",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void confirmarEliminarRecurso(Recurso recurso) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar recurso")
                .setMessage(
                        "¿Eliminar \"" + recurso.getNombre()
                                + "\"? Los estudiantes dejarán de verlo."
                )
                .setPositiveButton(
                        "Eliminar",
                        (dialog, which) -> eliminarRecurso(recurso)
                )
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarRecurso(Recurso recurso) {
        recursoRepository.eliminarRecurso(
                recurso.getId(), usuarioId
        ).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(
                    Call<Void> call, Response<Void> response) {

                if (response.isSuccessful()) {
                    Toast.makeText(
                            CursoDetalleActivity.this,
                            "Recurso eliminado",
                            Toast.LENGTH_SHORT
                    ).show();

                    cargarRecursos();
                } else {
                    Toast.makeText(
                            CursoDetalleActivity.this,
                            mensajeError(response),
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(
                        CursoDetalleActivity.this,
                        "Error de conexión: " + t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void mostrarDialogoEditarRecurso(Recurso recurso) {
        archivoSeleccionadoUri = null;

        final boolean esArchivo =
                recurso.getArchivoNombre() != null
                        && !recurso.getArchivoNombre().isEmpty();

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 0);

        EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del recurso");
        etNombre.setText(
                recurso.getNombre() != null ? recurso.getNombre() : ""
        );
        layout.addView(etNombre);

        EditText etDescripcion = new EditText(this);
        etDescripcion.setHint("Descripción (opcional)");
        etDescripcion.setText(
                recurso.getDescripcion() != null
                        ? recurso.getDescripcion() : ""
        );
        layout.addView(etDescripcion);

        EditText etEnlace = new EditText(this);
        etEnlace.setHint("Enlace (http:// o https://)");
        etEnlace.setText(
                recurso.getEnlace() != null ? recurso.getEnlace() : ""
        );
        layout.addView(etEnlace);

        Button btnAdjuntar = new Button(this);
        btnAdjuntar.setText("Reemplazar archivo (imagen, PDF o ZIP)");
        layout.addView(btnAdjuntar);

        tvArchivoSeleccionado = new TextView(this);
        tvArchivoSeleccionado.setText(
                esArchivo
                        ? "Archivo actual: " + recurso.getArchivoNombre()
                        : "Sin archivo adjunto"
        );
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

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Editar recurso")
                .setView(layout)
                .setPositiveButton("Guardar", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            String descripcion = etDescripcion.getText().toString().trim();
            String enlace = etEnlace.getText().toString().trim();

            if (nombre.isEmpty()) {
                Toast.makeText(
                        this, "El nombre es obligatorio",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (!esArchivo && enlace.isEmpty()
                    && archivoSeleccionadoUri == null) {
                Toast.makeText(
                        this,
                        "Debes indicar un enlace o adjuntar un archivo",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (!enlace.isEmpty()
                    && !enlace.startsWith("http://")
                    && !enlace.startsWith("https://")) {
                Toast.makeText(
                        this,
                        "El enlace debe empezar por http:// o https://",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            Recurso cambios = new Recurso();
            cambios.setDocenteId(usuarioId);
            cambios.setNombre(nombre);
            cambios.setDescripcion(descripcion);

            if (!enlace.isEmpty()) {
                cambios.setEnlace(enlace);
            }

            if (archivoSeleccionadoUri != null) {
                try {
                    cambios.setArchivo(
                            ArchivoUtils.uriToBase64(
                                    getContentResolver(),
                                    archivoSeleccionadoUri
                            )
                    );

                    cambios.setArchivoNombre(
                            ArchivoUtils.obtenerNombreArchivo(
                                    getContentResolver(),
                                    archivoSeleccionadoUri
                            )
                    );
                } catch (IOException e) {
                    Toast.makeText(
                            this,
                            "No se pudo leer el archivo: " + e.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
            }

            recursoRepository.actualizarRecurso(
                    recurso.getId(), cambios
            ).enqueue(new Callback<Recurso>() {
                @Override
                public void onResponse(
                        Call<Recurso> call,
                        Response<Recurso> response) {

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                "Recurso actualizado",
                                Toast.LENGTH_SHORT
                        ).show();

                        cargarRecursos();
                    } else {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                mensajeError(response),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }

                @Override
                public void onFailure(
                        Call<Recurso> call, Throwable t) {
                    Toast.makeText(
                            CursoDetalleActivity.this,
                            "Error de conexión: " + t.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });

            dialogo.dismiss();
        }));

        dialogo.setOnDismissListener(d -> tvArchivoSeleccionado = null);
        dialogo.show();
    }

    // =====================================================================
    // ACTIVIDADES
    // =====================================================================

    private void cargarActividades() {
        actividadRepository.listarActividades(
                cursoId, usuarioId
        ).enqueue(new Callback<List<Actividad>>() {
            @Override
            public void onResponse(
                    Call<List<Actividad>> call,
                    Response<List<Actividad>> response) {

                if (response.isSuccessful() && response.body() != null) {
                    mostrarActividades(response.body());
                } else {
                    layoutActividades.removeAllViews();
                    layoutActividades.addView(crearTexto(
                            "No se pudieron cargar las actividades: "
                                    + mensajeError(response),
                            14, false
                    ));
                }
            }

            @Override
            public void onFailure(
                    Call<List<Actividad>> call, Throwable t) {

                layoutActividades.removeAllViews();
                layoutActividades.addView(crearTexto(
                        "Error de conexión: " + t.getMessage(),
                        14, false
                ));
            }
        });
    }

    private void mostrarActividades(List<Actividad> actividades) {
        ultimasActividades = actividades;
        layoutActividades.removeAllViews();

        if (actividades == null || actividades.isEmpty()) {
            layoutActividades.addView(crearTexto(
                    "Este curso aún no tiene actividades.",
                    14, false
            ));
            return;
        }

        for (Actividad a : actividades) {
            LinearLayout card = crearCard();

            card.addView(crearTexto(a.getTitulo(), 17, true));
            View etiquetas = crearFilaEtiquetas(a);
            if (etiquetas != null) card.addView(etiquetas);
            card.addView(crearTexto(
                    "Fecha límite: " + formatearFecha(a.getFechaLimite()),
                    14, false
            ));
            card.addView(crearTexto(
                    a.getInstrucciones() != null
                            ? a.getInstrucciones() : "",
                    14, false
            ));

            if (a.getPuntajeMaximo() != null) {
                card.addView(crearTexto(
                        "Puntaje máximo: "
                                + formatearNumero(a.getPuntajeMaximo()),
                        13, false
                ));
            }

            if (esDocente) {
                card.addView(crearTexto(
                        "Estado de la actividad: "
                                + textoONulo(a.getEstado()),
                        13, false
                ));

                int total = a.getTotalEntregas() != null
                        ? a.getTotalEntregas() : 0;

                card.addView(crearTexto(
                        "Entregas recibidas: " + total,
                        13, false
                ));

                Button btnEntregas = new Button(this);
                btnEntregas.setText("Ver entregas y calificar");
                btnEntregas.setOnClickListener(
                        v -> mostrarEntregasActividad(a)
                );
                card.addView(btnEntregas);

            } else {
                card.addView(crearTexto(
                        textoEstadoEntrega(a),
                        14, true
                ));

                Button btnEntregar = new Button(this);
                btnEntregar.setText("Adjuntar y entregar");

                // Si el backend indica expresamente que no se puede
                // entregar, desactivamos el botón.
                boolean puedeEntregar = a.getPuedeEntregar() == null
                        || a.getPuedeEntregar();

                btnEntregar.setEnabled(puedeEntregar);

                if (!puedeEntregar) {
                    btnEntregar.setText("Entrega no disponible");
                }

                btnEntregar.setOnClickListener(
                        v -> mostrarDialogoEntregarActividad(a)
                );

                card.addView(btnEntregar);
            }

            layoutActividades.addView(card);
        }
    }

    private String textoEstadoEntrega(Actividad a) {
        String estado = a.getEstadoEntrega() != null
                ? a.getEstadoEntrega() : "pendiente";

        switch (estado) {
            case "entregada":
                return "Entregada"
                        + (a.getFechaEntrega() != null
                        ? " el " + formatearFecha(a.getFechaEntrega())
                        : "");

            case "calificada":
                String nota = a.getNota() != null
                        ? formatearNumero(a.getNota()) : "-";

                String maximo = a.getPuntajeMaximo() != null
                        ? formatearNumero(a.getPuntajeMaximo()) : "-";

                return "Entregada y calificada. Nota: "
                        + nota + " / " + maximo;

            case "vencida":
                return "No entregada (vencida)";

            default:
                return "No entregada (pendiente)";
        }
    }

    // =====================================================================
    // ENTREGAS DEL ESTUDIANTE
    // =====================================================================

    private void mostrarDialogoEntregarActividad(Actividad actividad) {
        uriEntregaSeleccionada = null;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(8), dp(16), 0);

        TextView titulo = crearTexto(
                "Actividad: " + actividad.getTitulo(),
                17, true
        );
        layout.addView(titulo);

        TextView instrucciones = crearTexto(
                actividad.getInstrucciones() != null
                        ? actividad.getInstrucciones() : "",
                14, false
        );
        layout.addView(instrucciones);

        EditText etComentario = new EditText(this);
        etComentario.setHint("Comentario (opcional)");
        etComentario.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );
        etComentario.setMinLines(2);
        etComentario.setGravity(Gravity.TOP);
        layout.addView(etComentario);

        Button btnSeleccionar = new Button(this);
        btnSeleccionar.setText("Seleccionar archivo");
        layout.addView(btnSeleccionar);

        tvArchivoEntrega = new TextView(this);
        tvArchivoEntrega.setText("No has seleccionado un archivo.");
        tvArchivoEntrega.setPadding(0, dp(8), 0, dp(8));
        layout.addView(tvArchivoEntrega);

        btnSeleccionar.setOnClickListener(v ->
                selectorArchivoEntrega.launch(new String[]{"*/*"})
        );

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Entregar actividad")
                .setView(layout)
                .setPositiveButton("Entregar", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(v -> {
            if (uriEntregaSeleccionada == null) {
                Toast.makeText(
                        this,
                        "Primero selecciona el archivo que vas a entregar",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            String comentario = etComentario.getText()
                    .toString().trim();

            enviarEntregaSeleccionada(
                    actividad,
                    uriEntregaSeleccionada,
                    comentario,
                    dialogo
            );
        }));

        dialogo.setOnDismissListener(d -> tvArchivoEntrega = null);
        dialogo.show();
    }

    private void enviarEntregaSeleccionada(
            Actividad actividad,
            Uri uri,
            String comentario,
            AlertDialog dialogo) {

        String nombreArchivo = ArchivoUtils.obtenerNombreArchivo(
                getContentResolver(), uri
        );

        if (nombreArchivo == null || nombreArchivo.trim().isEmpty()) {
            nombreArchivo = "archivo";
        }

        long tamano = obtenerTamanoArchivo(uri);

        if (tamano == 0) {
            Toast.makeText(
                    this, "El archivo está vacío",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // El backend admite archivos de hasta 10 MB.
        if (tamano > 10L * 1024L * 1024L) {
            Toast.makeText(
                    this,
                    "El archivo supera el límite de 10 MB",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String mime = getContentResolver().getType(uri);

        if (mime == null || mime.trim().isEmpty()) {
            mime = obtenerMimePorExtension(nombreArchivo);
        }

        if (mime == null || !tipoArchivoAdmitido(mime)) {
            Toast.makeText(
                    this,
                    "Formato no admitido. Usa PNG, JPG, PDF, ZIP, TXT, DOC o DOCX.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        final String mimeFinal = mime;
        final String nombreFinal = nombreArchivo;

        try {
            String contenido = ArchivoUtils.uriToBase64(
                    getContentResolver(), uri
            );

            if (contenido == null || contenido.trim().isEmpty()) {
                Toast.makeText(
                        this, "No se pudo leer el archivo",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // El endpoint de entregas espera una Data URI.
            if (!contenido.startsWith("data:")) {
                contenido = "data:" + mimeFinal + ";base64," + contenido;
            }

            EntregaRequest request = new EntregaRequest(
                    usuarioId,
                    contenido,
                    nombreFinal,
                    comentario
            );

            entregaRepository.entregarActividad(
                    cursoId,
                    actividad.getId(),
                    request
            ).enqueue(new Callback<Entrega>() {
                @Override
                public void onResponse(
                        Call<Entrega> call,
                        Response<Entrega> response) {

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                "Actividad entregada correctamente",
                                Toast.LENGTH_LONG
                        ).show();

                        dialogo.dismiss();
                        cargarActividades();

                    } else {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                mensajeError(response),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }

                @Override
                public void onFailure(
                        Call<Entrega> call, Throwable t) {
                    Toast.makeText(
                            CursoDetalleActivity.this,
                            "Error de conexión: " + t.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

        } catch (IOException e) {
            Toast.makeText(
                    this,
                    "No se pudo leer el archivo: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private long obtenerTamanoArchivo(Uri uri) {
        try (Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        )) {
            if (cursor != null
                    && cursor.moveToFirst()) {
                int columna = cursor.getColumnIndex(
                        OpenableColumns.SIZE
                );

                if (columna >= 0 && !cursor.isNull(columna)) {
                    return cursor.getLong(columna);
                }
            }
        } catch (Exception ignorada) {
            // Algunos proveedores no informan el tamaño.
        }

        return -1;
    }

    private String obtenerMimePorExtension(String nombre) {
        String archivo = nombre.toLowerCase(Locale.ROOT);

        if (archivo.endsWith(".png")) {
            return "image/png";
        }
        if (archivo.endsWith(".jpg") || archivo.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (archivo.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (archivo.endsWith(".zip")) {
            return "application/zip";
        }
        if (archivo.endsWith(".txt")) {
            return "text/plain";
        }
        if (archivo.endsWith(".doc")) {
            return "application/msword";
        }
        if (archivo.endsWith(".docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }

        return null;
    }

    private boolean tipoArchivoAdmitido(String mime) {
        return "image/png".equalsIgnoreCase(mime)
                || "image/jpeg".equalsIgnoreCase(mime)
                || "application/pdf".equalsIgnoreCase(mime)
                || "application/zip".equalsIgnoreCase(mime)
                || "application/x-zip-compressed".equalsIgnoreCase(mime)
                || "text/plain".equalsIgnoreCase(mime)
                || "application/msword".equalsIgnoreCase(mime)
                || "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                .equalsIgnoreCase(mime);
    }

    // =====================================================================
    // ENTREGAS DEL DOCENTE
    // =====================================================================

    private void mostrarEntregasActividad(Actividad actividad) {
        Toast.makeText(
                this, "Consultando entregas...",
                Toast.LENGTH_SHORT
        ).show();

        entregaRepository.listarEntregas(
                cursoId,
                actividad.getId(),
                usuarioId
        ).enqueue(new Callback<EntregasActividadResponse>() {
            @Override
            public void onResponse(
                    Call<EntregasActividadResponse> call,
                    Response<EntregasActividadResponse> response) {

                if (response.isSuccessful() && response.body() != null) {
                    mostrarListaEntregas(actividad, response.body());
                } else {
                    Toast.makeText(
                            CursoDetalleActivity.this,
                            mensajeError(response),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<EntregasActividadResponse> call,
                    Throwable t) {

                Toast.makeText(
                        CursoDetalleActivity.this,
                        "Error al consultar entregas: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void mostrarListaEntregas(
            Actividad actividad,
            EntregasActividadResponse resultado) {

        EntregasActividadResponse.Resumen resumen = resultado.resumen;
        View contenido = getLayoutInflater().inflate(
                R.layout.dialog_resumen_entregas, null);
        TextView tvTitulo = contenido.findViewById(R.id.tvTituloDialogEntregas);
        TextView tvResumen = contenido.findViewById(R.id.tvResumenDialogEntregas);
        LinearLayout layoutEntregas = contenido.findViewById(
                R.id.layoutDialogEntregasRecibidas);
        LinearLayout layoutSinEntrega = contenido.findViewById(
                R.id.layoutDialogSinEntrega);
        TextView tvEntregasVacias = contenido.findViewById(
                R.id.tvDialogEntregasVacias);
        TextView tvSinEntregaVacio = contenido.findViewById(
                R.id.tvDialogSinEntregaVacio);

        String titulo = resultado.actividad != null
                && resultado.actividad.titulo != null
                ? resultado.actividad.titulo : actividad.getTitulo();
        tvTitulo.setText(titulo);
        if (resumen == null) {
            tvResumen.setVisibility(View.GONE);
        } else {
            tvResumen.setText("Estudiantes: " + numeroSeguro(resumen.totalEstudiantes)
                    + "\nEntregaron: " + numeroSeguro(resumen.entregaron)
                    + "\nNo entregaron: " + numeroSeguro(resumen.noEntregaron)
                    + "\nPendientes de revisión: "
                    + numeroSeguro(resumen.pendientesDeRevision));
        }

        List<Entrega> entregas = resultado.entregaron;
        if (entregas == null || entregas.isEmpty()) {
            tvEntregasVacias.setVisibility(View.VISIBLE);
        } else {
            for (Entrega entrega : entregas) {
                String nota = entrega.nota != null
                        ? formatearNumero(entrega.nota) : "Sin calificar";
                View fila = crearFilaEntregaResumen(
                        nombreEstudiante(entrega),
                        "Estado: " + textoONulo(entrega.estado) + "  ·  Nota: " + nota);
                fila.setOnClickListener(v -> mostrarDetalleEntrega(actividad, entrega));
                layoutEntregas.addView(fila);
            }
        }

        List<Entrega> sinEntrega = resultado.noEntregaron;
        if (sinEntrega == null || sinEntrega.isEmpty()) {
            tvSinEntregaVacio.setVisibility(View.VISIBLE);
        } else {
            for (Entrega estudiante : sinEntrega) {
                layoutSinEntrega.addView(crearFilaEntregaResumen(
                        nombreEstudiante(estudiante), "No ha entregado la actividad"));
            }
        }

        new AlertDialog.Builder(this)
                .setView(contenido)
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private View crearFilaEntregaResumen(String titulo, String subtitulo) {
        View fila = getLayoutInflater().inflate(R.layout.item_entrega_resumen, null);
        TextView tvTitulo = fila.findViewById(R.id.tvTituloEntregaResumen);
        TextView tvSubtitulo = fila.findViewById(R.id.tvSubtituloEntregaResumen);
        tvTitulo.setText(titulo);
        tvSubtitulo.setText(subtitulo);
        fila.setFocusable(true);
        fila.setClickable(true);
        return fila;
    }

    private String nombreEstudiante(Entrega entrega) {
        String nombre = "";

        if (entrega.nombre != null) {
            nombre += entrega.nombre;
        }

        if (entrega.apellido != null) {
            if (!nombre.isEmpty()) {
                nombre += " ";
            }
            nombre += entrega.apellido;
        }

        if (nombre.trim().isEmpty()) {
            nombre = entrega.email != null
                    ? entrega.email : "Estudiante";
        }

        return nombre;
    }

    private void mostrarDetalleEntrega(
            Actividad actividad,
            Entrega entrega) {

        View contenido = getLayoutInflater().inflate(
                R.layout.dialog_detalle_entrega, null);
        ((TextView) contenido.findViewById(R.id.tvNombreDetalleEntrega))
                .setText(nombreEstudiante(entrega));
        ((TextView) contenido.findViewById(R.id.tvEstadoDetalleEntrega))
                .setText(textoONulo(entrega.estado));
        ((TextView) contenido.findViewById(R.id.tvCorreoDetalleEntrega))
                .setText(textoONulo(entrega.email));
        ((TextView) contenido.findViewById(R.id.tvFechaDetalleEntrega))
                .setText(formatearFecha(entrega.fechaEntrega));
        ((TextView) contenido.findViewById(R.id.tvTardiaDetalleEntrega))
                .setText(Boolean.TRUE.equals(entrega.esTardia) ? "Sí" : "No");
        ((TextView) contenido.findViewById(R.id.tvArchivoDetalleEntrega))
                .setText(textoONulo(entrega.archivoNombre));
        ((TextView) contenido.findViewById(R.id.tvComentarioDetalleEntrega))
                .setText(entrega.comentario != null
                        && !entrega.comentario.trim().isEmpty()
                        ? entrega.comentario : "Sin comentario");
        ((TextView) contenido.findViewById(R.id.tvNotaDetalleEntrega))
                .setText(entrega.nota != null
                        ? formatearNumero(entrega.nota) : "Sin calificar");
        ((TextView) contenido.findViewById(R.id.tvRetroalimentacionDetalleEntrega))
                .setText(entrega.retroalimentacion != null
                        && !entrega.retroalimentacion.trim().isEmpty()
                        ? entrega.retroalimentacion : "Sin retroalimentación");

        Integer idEntrega = entrega.entregaId != null
                ? entrega.entregaId : entrega.id;

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setView(contenido)
                .setPositiveButton("Calificar", null)
                .setNeutralButton("Ver archivo", null)
                .setNegativeButton("Cerrar", null)
                .create();

        dialogo.setOnShowListener(d -> {
            Button btnCalificar = dialogo.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );
            Button btnVerArchivo = dialogo.getButton(
                    AlertDialog.BUTTON_NEUTRAL
            );

            boolean tieneArchivo = entrega.archivoNombre != null
                    && !entrega.archivoNombre.trim().isEmpty();
            if (!tieneArchivo) {
                btnVerArchivo.setVisibility(View.GONE);
            } else {
                btnVerArchivo.setOnClickListener(v -> {
                    if (idEntrega == null || idEntrega <= 0) {
                        Toast.makeText(
                                this,
                                "No se encontró el identificador de la entrega",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    Intent visor = new Intent(
                            CursoDetalleActivity.this,
                            RecursoVisorActivity.class
                    );
                    visor.putExtra(
                            RecursoVisorActivity.EXTRA_CURSO_ID, cursoId
                    );
                    visor.putExtra(
                            RecursoVisorActivity.EXTRA_ACTIVIDAD_ID,
                            actividad.getId()
                    );
                    visor.putExtra(
                            RecursoVisorActivity.EXTRA_ENTREGA_ID,
                            idEntrega
                    );
                    visor.putExtra(
                            RecursoVisorActivity.EXTRA_NOMBRE,
                            entrega.archivoNombre
                    );
                    visor.putExtra(
                            RecursoVisorActivity.EXTRA_TIPO,
                            entrega.archivoTipo
                    );
                    startActivity(visor);
                });
            }

            btnCalificar.setOnClickListener(v -> {
                if (idEntrega == null || idEntrega <= 0) {
                    Toast.makeText(
                            this,
                            "No se encontró el identificador de la entrega",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                dialogo.dismiss();
                mostrarDialogoCalificar(actividad, entrega);
            });
        });

        dialogo.show();
    }

    private void mostrarDialogoCalificar(
            Actividad actividad,
            Entrega entrega) {

        Integer idEntrega = entrega.entregaId != null
                ? entrega.entregaId : entrega.id;

        if (idEntrega == null || idEntrega <= 0) {
            Toast.makeText(
                    this,
                    "No se encontró el identificador de la entrega",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(8), dp(16), 0);

        double maximo = actividad.getPuntajeMaximo() != null
                ? actividad.getPuntajeMaximo() : 5.0;

        TextView tvMaximo = crearTexto(
                "Estudiante: " + nombreEstudiante(entrega)
                        + "\nPuntaje máximo: " + formatearNumero(maximo),
                15, true
        );
        layout.addView(tvMaximo);

        EditText etNota = new EditText(this);
        etNota.setHint("Nota");
        etNota.setInputType(
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        if (entrega.nota != null) {
            etNota.setText(formatearNumero(entrega.nota));
        }

        layout.addView(etNota);

        EditText etRetroalimentacion = new EditText(this);
        etRetroalimentacion.setHint(
                "Retroalimentación (opcional, máximo 1000 caracteres)"
        );
        etRetroalimentacion.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );
        etRetroalimentacion.setMinLines(3);
        etRetroalimentacion.setGravity(Gravity.TOP);

        if (entrega.retroalimentacion != null) {
            etRetroalimentacion.setText(entrega.retroalimentacion);
        }

        layout.addView(etRetroalimentacion);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Calificar entrega")
                .setView(layout)
                .setPositiveButton("Guardar calificación", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(v -> {
            String notaTexto = etNota.getText().toString().trim();
            String retroalimentacion = etRetroalimentacion.getText()
                    .toString().trim();

            if (notaTexto.isEmpty()) {
                Toast.makeText(
                        this, "Debes ingresar una nota",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            double nota;

            try {
                nota = Double.parseDouble(
                        notaTexto.replace(',', '.')
                );
            } catch (NumberFormatException e) {
                Toast.makeText(
                        this, "La nota no es válida",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (nota < 0 || nota > maximo) {
                Toast.makeText(
                        this,
                        "La nota debe estar entre 0 y "
                                + formatearNumero(maximo),
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            if (Math.round(nota * 100.0) != Math.round(nota * 100.0)
                    || retroalimentacion.length() > 1000) {
                Toast.makeText(
                        this,
                        "Revisa la nota o la retroalimentación",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // El backend acepta notas con máximo dos decimales.
            if (Math.abs(nota * 100.0 - Math.round(nota * 100.0)) > 0.000001) {
                Toast.makeText(
                        this,
                        "La nota admite máximo dos decimales",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            CalificacionRequest request = new CalificacionRequest(
                    usuarioId,
                    nota,
                    retroalimentacion
            );

            entregaRepository.calificarEntrega(
                    cursoId,
                    actividad.getId(),
                    idEntrega,
                    request
            ).enqueue(new Callback<Entrega>() {
                @Override
                public void onResponse(
                        Call<Entrega> call,
                        Response<Entrega> response) {

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                "Calificación guardada",
                                Toast.LENGTH_SHORT
                        ).show();

                        dialogo.dismiss();
                        mostrarEntregasActividad(actividad);
                        cargarActividades();

                    } else {
                        Toast.makeText(
                                CursoDetalleActivity.this,
                                mensajeError(response),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }

                @Override
                public void onFailure(
                        Call<Entrega> call, Throwable t) {

                    Toast.makeText(
                            CursoDetalleActivity.this,
                            "Error de conexión: " + t.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }));

        dialogo.show();
    }

    private int numeroSeguro(Integer valor) {
        return valor != null ? valor : 0;
    }

    // =====================================================================
    // CREACIÓN DE ACTIVIDADES
    // =====================================================================


    private List<Corte> cortesDelCurso() {
        if (cursoActual == null
                || cursoActual.getOrganizacion() == null
                || cursoActual.getOrganizacion().getCortes() == null) {
            return new ArrayList<>();
        }
        return cursoActual.getOrganizacion().getCortes();
    }

    private void mostrarDialogoCrearActividad() {
        if (cursoActual != null && "finalizado".equals(cursoActual.getEstado())) {
            Toast.makeText(this, R.string.act_curso_finalizado, Toast.LENGTH_LONG).show();
            return;
        }

        fechaLimiteSeleccionada = null;
        corteDialogo = null;

        final List<Corte> cortes = cortesDelCurso();
        final boolean conCortes = !cortes.isEmpty();

        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 0);
        scroll.addView(layout);

        EditText etTitulo = new EditText(this);
        etTitulo.setHint("Nombre de la actividad");
        layout.addView(etTitulo);

        EditText etInstrucciones = new EditText(this);
        etInstrucciones.setHint("Instrucciones");
        etInstrucciones.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etInstrucciones.setMinLines(3);
        etInstrucciones.setGravity(Gravity.TOP);
        layout.addView(etInstrucciones);

        // ---- Corte y temática ----
        final Spinner spCorte = new Spinner(this);
        final Spinner spTematica = new Spinner(this);
        final List<Tematica> tematicasVisibles = new ArrayList<>();
        final ArrayAdapter<String> adapterTematica = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, new ArrayList<String>());
        adapterTematica.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        adapterTematica.add(getString(R.string.act_tematica_placeholder));
        spTematica.setAdapter(adapterTematica);
        final TextView tvRango = crearTexto("", 12, false);

        if (conCortes) {
            List<String> opciones = new ArrayList<>();
            opciones.add(getString(R.string.act_corte_placeholder));
            for (Corte c : cortes) {
                opciones.add(getString(R.string.act_corte_opcion,
                        c.getNumero(),
                        FormatoUtils.fechaCorte(c.getFechaInicio()),
                        FormatoUtils.fechaCorte(c.getFechaFin()),
                        FormatoUtils.numero(c.getPorcentaje())));
            }
            ArrayAdapter<String> adapterCorte = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, opciones);
            adapterCorte.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spCorte.setAdapter(adapterCorte);

            layout.addView(crearTexto(getString(R.string.act_corte_label), 14, true));
            layout.addView(spCorte);
            layout.addView(crearTexto(getString(R.string.act_tematica_label), 14, true));
            layout.addView(spTematica);
            layout.addView(tvRango);

            spCorte.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    corteDialogo = pos == 0 ? null : cortes.get(pos - 1);

                    // La temática solo ofrece las del corte elegido
                    tematicasVisibles.clear();
                    adapterTematica.clear();
                    adapterTematica.add(getString(R.string.act_tematica_placeholder));
                    if (corteDialogo != null && corteDialogo.getTematicas() != null) {
                        for (Tematica t : corteDialogo.getTematicas()) {
                            tematicasVisibles.add(t);
                            adapterTematica.add(t.getNombre());
                        }
                    }
                    spTematica.setSelection(0);

                    tvRango.setText(corteDialogo == null ? "" : getString(R.string.act_rango_corte,
                            FormatoUtils.fechaCorte(corteDialogo.getFechaInicio()),
                            FormatoUtils.fechaCorte(corteDialogo.getFechaFin())));

                    // Si la fecha ya elegida queda fuera del nuevo corte, se reinicia
                    if (fechaLimiteSeleccionada != null && corteDialogo != null
                            && !fechaEnCorte(fechaLimiteSeleccionada, corteDialogo)) {
                        fechaLimiteSeleccionada = null;
                        if (tvFechaLimite != null) tvFechaLimite.setText(R.string.act_sin_fecha);
                        Toast.makeText(CursoDetalleActivity.this,
                                R.string.act_fecha_reiniciada, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

        Button btnFecha = new Button(this);
        btnFecha.setText("Elegir fecha y hora límite");
        layout.addView(btnFecha);

        tvFechaLimite = new TextView(this);
        tvFechaLimite.setText(R.string.act_sin_fecha);
        tvFechaLimite.setPadding(0, 8, 0, 8);
        layout.addView(tvFechaLimite);

        btnFecha.setOnClickListener(v -> {
            if (conCortes && corteDialogo == null) {
                Toast.makeText(this, R.string.act_fecha_primero_corte, Toast.LENGTH_SHORT).show();
                return;
            }
            seleccionarFechaHora(corteDialogo);
        });

        EditText etPuntaje = new EditText(this);
        etPuntaje.setHint(R.string.act_puntaje_hint);
        etPuntaje.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etPuntaje);

        CheckBox cbTardia = new CheckBox(this);
        cbTardia.setText("Permitir entrega tardía");
        layout.addView(cbTardia);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Crear actividad")
                .setView(scroll)
                .setPositiveButton("Crear", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
            String titulo = etTitulo.getText().toString().trim();
            String instrucciones = etInstrucciones.getText().toString().trim();
            String puntajeTexto = etPuntaje.getText().toString().trim();

            if (titulo.length() < 3 || titulo.length() > 150) {
                Toast.makeText(this, "El nombre debe tener entre 3 y 150 caracteres",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (instrucciones.length() < 5) {
                Toast.makeText(this, "Las instrucciones deben tener al menos 5 caracteres",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (conCortes && corteDialogo == null) {
                Toast.makeText(this, R.string.act_corte_obligatorio, Toast.LENGTH_SHORT).show();
                return;
            }
            if (fechaLimiteSeleccionada == null) {
                Toast.makeText(this, "Debes elegir la fecha límite", Toast.LENGTH_SHORT).show();
                return;
            }
            if (corteDialogo != null && !fechaEnCorte(fechaLimiteSeleccionada, corteDialogo)) {
                Toast.makeText(this, R.string.act_fecha_fuera_corte, Toast.LENGTH_LONG).show();
                return;
            }
            Double puntaje = null;
            if (!puntajeTexto.isEmpty()) {
                try {
                    puntaje = Double.parseDouble(puntajeTexto.replace(',', '.'));
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Puntaje inválido", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!Double.isFinite(puntaje) || puntaje <= 0) {
                    Toast.makeText(this, "El puntaje debe ser un número mayor a 0",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            // ISO 8601 con offset de Colombia: 2026-12-15T23:59:00-05:00
            String fechaLimite = formatoIsoColombia().format(fechaLimiteSeleccionada.getTime());

            Actividad nueva = new Actividad(usuarioId, titulo, instrucciones, fechaLimite,
                    puntaje, cbTardia.isChecked());

            if (corteDialogo != null) {
                nueva.setCorteId(corteDialogo.getId());
                int pos = spTematica.getSelectedItemPosition();
                if (pos > 0 && pos - 1 < tematicasVisibles.size()) {
                    nueva.setTematicaId(tematicasVisibles.get(pos - 1).getId());
                }
            }

            v.setEnabled(false);   // evita doble envío

            actividadRepository.crearActividad(cursoId, nueva).enqueue(new Callback<Actividad>() {
                @Override
                public void onResponse(Call<Actividad> call, Response<Actividad> response) {
                    if (isFinishing() || isDestroyed()) return;
                    if (response.isSuccessful()) {
                        Toast.makeText(CursoDetalleActivity.this, "Actividad creada",
                                Toast.LENGTH_SHORT).show();
                        dialogo.dismiss();
                        cargarActividades();
                    } else {
                        v.setEnabled(true);
                        // 400 "corteId es obligatorio", 409 curso finalizado, etc.
                        Toast.makeText(CursoDetalleActivity.this,
                                ApiError.mensaje(CursoDetalleActivity.this, response),
                                Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<Actividad> call, Throwable t) {
                    if (isFinishing() || isDestroyed()) return;
                    v.setEnabled(true);
                    Toast.makeText(CursoDetalleActivity.this,
                            ApiError.fallo(CursoDetalleActivity.this, t),
                            Toast.LENGTH_LONG).show();
                }
            });
        }));

        dialogo.setOnDismissListener(d -> { tvFechaLimite = null; corteDialogo = null; });
        dialogo.show();
    }

    /** Date picker acotado al corte (inclusive en ambos extremos). corte == null: sin límites. */
    private void seleccionarFechaHora(Corte corte) {
        Calendar inicial = Calendar.getInstance();   // el DatePicker trabaja en la zona del dispositivo
        Calendar min = null;
        Calendar max = null;

        if (corte != null) {
            min = fechaParaPicker(corte.getFechaInicio(), false);
            max = fechaParaPicker(corte.getFechaFin(), true);
            if (inicial.before(min)) inicial = (Calendar) min.clone();
            if (inicial.after(max)) inicial = (Calendar) max.clone();
        }

        DatePickerDialog dp = new DatePickerDialog(
                this,
                (view, year, month, day) -> new TimePickerDialog(
                        this,
                        (timeView, hour, minute) -> {
                            // El día elegido se interpreta como día de Colombia
                            Calendar elegida = Calendar.getInstance(ZONA_CO);
                            elegida.clear();
                            elegida.set(year, month, day, hour, minute, 0);

                            if (corte != null && !fechaEnCorte(elegida, corte)) {
                                Toast.makeText(this, R.string.act_fecha_fuera_corte,
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            fechaLimiteSeleccionada = elegida;
                            if (tvFechaLimite != null) {
                                tvFechaLimite.setText(getString(R.string.act_fecha_limite,
                                        formatoLocal().format(elegida.getTime())));
                            }
                        },
                        23, 59, false).show(),
                inicial.get(Calendar.YEAR),
                inicial.get(Calendar.MONTH),
                inicial.get(Calendar.DAY_OF_MONTH));

        if (min != null) dp.getDatePicker().setMinDate(min.getTimeInMillis());
        if (max != null) dp.getDatePicker().setMaxDate(max.getTimeInMillis());
        dp.show();
    }

    /** "YYYY-MM-DD" -> Calendar (zona del dispositivo) a 00:00:00 o 23:59:59. */
    private Calendar fechaParaPicker(String ymd, boolean finDelDia) {
        String[] p = ymd.split("-");
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]),
                finDelDia ? 23 : 0, finDelDia ? 59 : 0, finDelDia ? 59 : 0);
        return c;
    }

    /** ¿El día (en Colombia) de la fecha cae dentro de [fechaInicio, fechaFin] del corte? */
    private boolean fechaEnCorte(Calendar fecha, Corte corte) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(ZONA_CO);
        String dia = f.format(fecha.getTime());
        return dia.compareTo(corte.getFechaInicio()) >= 0
                && dia.compareTo(corte.getFechaFin()) <= 0;
    }

    private SimpleDateFormat formatoIsoColombia() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
        f.setTimeZone(ZONA_CO);
        return f;
    }

    // ---- Etiquetas "Corte N" + temática en las listas de actividades ----

    private Corte buscarCorte(Integer corteId) {
        if (corteId == null) return null;
        for (Corte c : cortesDelCurso()) {
            if (c.getId() == corteId.intValue()) return c;
        }
        return null;
    }

    private Tematica buscarTematica(Integer tematicaId) {
        if (tematicaId == null) return null;
        for (Corte c : cortesDelCurso()) {
            if (c.getTematicas() == null) continue;
            for (Tematica t : c.getTematicas()) {
                if (t.getId() == tematicaId.intValue()) return t;
            }
        }
        return null;
    }

    private View crearFilaEtiquetas(Actividad a) {
        Corte corte = buscarCorte(a.getCorteId());
        Tematica tematica = buscarTematica(a.getTematicaId());
        if (corte == null && tematica == null) return null;

        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(4));
        fila.setLayoutParams(lp);

        if (corte != null) {
            fila.addView(crearChip(getString(R.string.act_chip_corte, corte.getNumero()),
                    0xFFC62828, Color.WHITE));
        }
        if (tematica != null) {
            fila.addView(crearChip(tematica.getNombre(), 0xFFFFEBEE, 0xFF8E0000));
        }
        return fila;
    }

    private TextView crearChip(String texto, int fondo, int colorTexto) {
        TextView chip = new TextView(this);
        chip.setText(texto);
        chip.setTextSize(12);
        chip.setTextColor(colorTexto);
        chip.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(fondo);
        chip.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0);
        chip.setLayoutParams(lp);
        return chip;
    }

    // =====================================================================
    // UTILIDADES DE UI Y FORMATO
    // =====================================================================

    private LinearLayout crearCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackgroundColor(0xFFF2F2F2);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

        params.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(params);

        return card;
    }

    private TextView crearTexto(
            String texto,
            float tamano,
            boolean negrita) {

        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(tamano);

        if (negrita) {
            tv.setTypeface(null, Typeface.BOLD);
        }

        return tv;
    }

    private int dp(int valor) {
        return (int) (
                valor * getResources().getDisplayMetrics().density
        );
    }

    private SimpleDateFormat formatoLocal() {
        SimpleDateFormat formato = new SimpleDateFormat(
                "dd/MM/yyyy hh:mm a", Locale.getDefault());
        formato.setTimeZone(ZONA_CO);
        return formato;
    }

    private String formatearFecha(String fecha) {
        if (fecha == null || fecha.isEmpty()) {
            return "-";
        }

        String[] patrones = {
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss"
        };

        for (String patron : patrones) {
            try {
                SimpleDateFormat entrada = new SimpleDateFormat(
                        patron, Locale.US
                );

                entrada.setTimeZone(TimeZone.getTimeZone("UTC"));

                Date date = entrada.parse(fecha);

                if (date != null) {
                    return formatoLocal().format(date);
                }
            } catch (ParseException ignorada) {
                // Probar el siguiente patrón.
            }
        }

        return fecha;
    }

    private String formatearNumero(double valor) {
        if (valor == Math.floor(valor)) {
            return String.valueOf((long) valor);
        }

        return String.valueOf(valor);
    }

    private String textoONulo(String texto) {
        return texto != null ? texto : "-";
    }

    private String mensajeError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String cuerpo = response.errorBody().string();
                String mensaje = new JSONObject(cuerpo)
                        .optString("error", "");

                if (!mensaje.isEmpty()) {
                    return mensaje;
                }
            }
        } catch (Exception ignorada) {
            // Se utiliza el mensaje por defecto.
        }

        return "Error (" + response.code() + ")";
    }
}
