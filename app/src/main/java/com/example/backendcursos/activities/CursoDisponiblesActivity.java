package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.Inscripcion;
import com.example.backendcursos.models.Oferta;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.repositories.CursoDetalleRepository;
import com.example.backendcursos.repositories.CursoRepository;
import com.example.backendcursos.repositories.InscripcionRepository;
import com.example.backendcursos.repositories.MatriculaRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.FormatoCursos;
import com.example.backendcursos.utils.JsonLeniente;
import com.example.backendcursos.utils.SessionManager;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CursoDisponiblesActivity extends AppCompatActivity {

    private EditText etBusqueda;
    private Button btnBuscar, btnTodos, btnAtras;
    private LinearLayout layoutCursos;

    private CursoRepository cursoRepository;
    private InscripcionRepository inscripcionRepository;
    private CursoDetalleRepository detalleRepository;
    private MatriculaRepository matriculaRepository;
    private SessionManager sessionManager;

    private final Set<Integer> cursosInscritos = new HashSet<>();
    private int generacion = 0;   // descarta respuestas de búsquedas anteriores

    /** Vistas de una tarjeta de curso. */
    private static final class Tarjeta {
        Curso curso;
        LinearLayout card;
        TextView tvEstado, tvCupos, tvEspera;
        Button btnInscribirme, btnEspera, btnSalirEspera;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cursos_disponibles);

        etBusqueda = findViewById(R.id.etBusqueda);
        btnBuscar = findViewById(R.id.btnBuscar);
        btnTodos = findViewById(R.id.btnTodos);
        btnAtras = findViewById(R.id.btnAtras);
        layoutCursos = findViewById(R.id.layoutCursos);

        cursoRepository = new CursoRepository();
        inscripcionRepository = new InscripcionRepository();
        detalleRepository = new CursoDetalleRepository();
        matriculaRepository = new MatriculaRepository();
        sessionManager = new SessionManager(this);

        btnBuscar.setOnClickListener(v -> cargar(etBusqueda.getText().toString().trim()));
        btnTodos.setOnClickListener(v -> {
            etBusqueda.setText("");
            cargar("");
        });
        btnAtras.setOnClickListener(v -> finish());

        cargar("");
    }

    private boolean activa() {
        return !isFinishing() && !isDestroyed();
    }

    // =====================================================================
    // LISTA
    // =====================================================================

    /** Primero se consultan mis inscripciones (para marcar "Inscrito") y luego los cursos. */
    private void cargar(String busqueda) {
        final int gen = ++generacion;
        mostrarMensaje(getString(R.string.disp_cargando), null);

        int estudianteId = sessionManager.getUsuarioId();
        if (estudianteId == -1) {
            cargarCursos(busqueda, gen);
            return;
        }

        inscripcionRepository.listarInscripciones(estudianteId)
                .enqueue(new Callback<List<Inscripcion>>() {
                    @Override
                    public void onResponse(Call<List<Inscripcion>> call,
                                           Response<List<Inscripcion>> response) {
                        if (!activa() || gen != generacion) return;
                        cursosInscritos.clear();
                        if (response.isSuccessful() && response.body() != null) {
                            for (Inscripcion i : response.body()) {
                                cursosInscritos.add(i.getCursoId());
                            }
                        }
                        cargarCursos(busqueda, gen);
                    }

                    @Override
                    public void onFailure(Call<List<Inscripcion>> call, Throwable t) {
                        if (!activa() || gen != generacion) return;
                        cargarCursos(busqueda, gen);   // sin la marca "Inscrito"
                    }
                });
    }

    private void cargarCursos(String busqueda, int gen) {
        Call<List<Curso>> call = busqueda.isEmpty()
                ? cursoRepository.listarCursos()
                : cursoRepository.buscarCursos(busqueda);

        call.enqueue(new Callback<List<Curso>>() {
            @Override
            public void onResponse(Call<List<Curso>> call, Response<List<Curso>> response) {
                if (!activa() || gen != generacion) return;

                if (!response.isSuccessful() || response.body() == null) {
                    mostrarMensaje(ApiError.mensaje(CursoDisponiblesActivity.this, response),
                            () -> cargar(busqueda));
                    return;
                }
                mostrarCursos(response.body());
            }

            @Override
            public void onFailure(Call<List<Curso>> call, Throwable t) {
                if (!activa() || gen != generacion) return;
                mostrarMensaje(ApiError.fallo(CursoDisponiblesActivity.this, t),
                        () -> cargar(busqueda));
            }
        });
    }

    /** Muestra un mensaje (cargando / vacío / error); con reintento si se pasa acción. */
    private void mostrarMensaje(String mensaje, Runnable reintentar) {
        layoutCursos.removeAllViews();
        layoutCursos.addView(texto(mensaje, 15, false, R.color.detalle_texto));

        if (reintentar != null) {
            Button b = new Button(this);
            b.setText(R.string.disp_reintentar);
            b.setOnClickListener(v -> reintentar.run());
            layoutCursos.addView(b);
        }
    }

    private void mostrarCursos(List<Curso> cursos) {
        layoutCursos.removeAllViews();

        if (cursos.isEmpty()) {
            mostrarMensaje(getString(R.string.disp_vacio), null);
            return;
        }

        for (Curso curso : cursos) {
            Tarjeta t = construirTarjeta(curso);
            layoutCursos.addView(t.card);
            cargarDetalle(t);
        }
    }

    // =====================================================================
    // TARJETA
    // =====================================================================

    private Tarjeta construirTarjeta(Curso curso) {
        Tarjeta t = new Tarjeta();
        t.curso = curso;

        t.card = new LinearLayout(this);
        t.card.setOrientation(LinearLayout.VERTICAL);
        t.card.setPadding(dp(16), dp(16), dp(16), dp(16));

        t.card.addView(texto(curso.getNombre(), 19, true, R.color.detalle_texto));
        t.card.addView(texto(curso.getDescripcion(), 14, false, R.color.detalle_texto));

        String docente = curso.getDocenteNombre() == null
                ? getString(R.string.disp_docente_nd) : curso.getDocenteNombre();
        t.card.addView(texto(getString(R.string.disp_docente_fmt, docente),
                14, false, R.color.detalle_texto_sec));

        t.tvEstado = texto("", 14, true, R.color.detalle_texto);
        t.card.addView(t.tvEstado);

        t.tvCupos = texto("", 14, false, R.color.detalle_texto_sec);
        t.card.addView(t.tvCupos);

        t.tvEspera = texto("", 14, true, R.color.detalle_acento_oscuro);
        t.tvEspera.setVisibility(View.GONE);
        t.card.addView(t.tvEspera);

        t.btnInscribirme = new Button(this);
        t.btnInscribirme.setText(R.string.disp_inscribirme);
        t.btnInscribirme.setOnClickListener(v -> inscribirse(t));
        t.card.addView(t.btnInscribirme);

        t.btnEspera = new Button(this);
        t.btnEspera.setText(R.string.disp_unirme_espera);
        t.btnEspera.setVisibility(View.GONE);
        t.btnEspera.setOnClickListener(v -> unirseEspera(t));
        t.card.addView(t.btnEspera);

        t.btnSalirEspera = new Button(this);
        t.btnSalirEspera.setText(R.string.disp_salir_espera);
        t.btnSalirEspera.setVisibility(View.GONE);
        t.btnSalirEspera.setOnClickListener(v -> salirEspera(t));
        t.card.addView(t.btnSalirEspera);

        // Estado inicial con lo que traiga la lista; el detalle lo refina.
        aplicarDatos(t, curso);
        return t;
    }

    /** GET /cursos/{id}: estado y cuposDisponibles actualizados. */
    private void cargarDetalle(Tarjeta t) {
        int estudianteId = sessionManager.getUsuarioId();
        final int gen = generacion;

        detalleRepository.obtenerCurso(t.curso.getId(), estudianteId).enqueue(new Callback<Curso>() {
            @Override
            public void onResponse(Call<Curso> call, Response<Curso> response) {
                if (!activa() || gen != generacion) return;
                if (response.isSuccessful() && response.body() != null) {
                    t.curso = response.body();
                    aplicarDatos(t, response.body());
                }
            }

            @Override
            public void onFailure(Call<Curso> call, Throwable t2) {
                // Se mantiene el estado de la lista; el servidor validará al inscribirse.
            }
        });
    }

    private void aplicarDatos(Tarjeta t, Curso c) {
        String estado = c.getEstado();
        boolean inscrito = cursosInscritos.contains(c.getId());
        boolean abierto = estado == null || "abierto".equals(estado);   // null: aún sin dato
        Integer maximo = c.getCupoMaximo();
        Integer disponibles = c.getCuposDisponibles();
        boolean sinCupos = disponibles != null && disponibles.intValue() == 0;

        t.tvEstado.setText(getString(R.string.disp_estado_fmt,
                FormatoCursos.etiquetaEstado(this, estado)));
        t.tvEstado.setTextColor(FormatoCursos.colorEstado(this, estado));

        if (maximo == null) {
            t.tvCupos.setText(estado == null && disponibles == null
                    ? "" : getString(R.string.disp_cupos_sin_limite));
        } else {
            t.tvCupos.setText(getString(R.string.disp_cupos_fmt,
                    disponibles == null ? "—" : String.valueOf(disponibles),
                    String.valueOf(maximo)));
        }

        t.tvEspera.setVisibility(View.GONE);
        t.btnEspera.setVisibility(View.GONE);
        t.btnSalirEspera.setVisibility(View.GONE);
        t.btnInscribirme.setVisibility(View.VISIBLE);

        if (inscrito) {
            t.btnInscribirme.setText(R.string.disp_inscrito);
            t.btnInscribirme.setEnabled(false);
        } else if (!abierto) {
            t.btnInscribirme.setText(R.string.disp_no_disponible);   // borrador/en_curso/finalizado
            t.btnInscribirme.setEnabled(false);
        } else if (sinCupos) {
            t.btnInscribirme.setText(R.string.disp_sin_cupos);
            t.btnInscribirme.setEnabled(false);
            consultarPosicion(t);                                     // lista de espera
        } else {
            t.btnInscribirme.setText(R.string.disp_inscribirme);
            t.btnInscribirme.setEnabled(true);
        }
    }

    // =====================================================================
    // INSCRIPCIÓN
    // =====================================================================

    private void inscribirse(Tarjeta t) {
        int estudianteId = sessionManager.getUsuarioId();
        if (estudianteId == -1) {
            Toast.makeText(this, R.string.disp_sin_sesion, Toast.LENGTH_SHORT).show();
            return;
        }

        t.btnInscribirme.setEnabled(false);
        RetrofitClient.getApiService().listarOfertas(t.curso.getId())
                .enqueue(new Callback<List<Oferta>>() {
                    @Override
                    public void onResponse(Call<List<Oferta>> call, Response<List<Oferta>> response) {
                        if (!activa()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            t.btnInscribirme.setEnabled(true);
                            Toast.makeText(CursoDisponiblesActivity.this,
                                    ApiError.mensaje(CursoDisponiblesActivity.this, response),
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        List<Oferta> ofertas = response.body();
                        if (ofertas.isEmpty()) {
                            realizarInscripcion(t, null);
                            return;
                        }
                        String[] opciones = new String[ofertas.size()];
                        for (int i = 0; i < ofertas.size(); i++) {
                            Oferta oferta = ofertas.get(i);
                            opciones[i] = oferta.modalidad + " · " + oferta.cupos + " cupos"
                                    + (oferta.fechaCierre == null ? "" : " · Cierre: " + oferta.fechaCierre);
                        }
                        new AlertDialog.Builder(CursoDisponiblesActivity.this)
                                .setTitle("Elige la oferta para inscribirte")
                                .setItems(opciones, (dialog, position) ->
                                        realizarInscripcion(t, ofertas.get(position).id))
                                .setOnCancelListener(dialog -> t.btnInscribirme.setEnabled(true))
                                .show();
                    }

                    @Override
                    public void onFailure(Call<List<Oferta>> call, Throwable error) {
                        if (!activa()) return;
                        t.btnInscribirme.setEnabled(true);
                        Toast.makeText(CursoDisponiblesActivity.this,
                                ApiError.fallo(CursoDisponiblesActivity.this, error),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void realizarInscripcion(Tarjeta t, Integer ofertaId) {
        int estudianteId = sessionManager.getUsuarioId();
        inscripcionRepository.inscribirse(estudianteId, t.curso.getId(), ofertaId)
                .enqueue(new Callback<Inscripcion>() {
                    @Override
                    public void onResponse(Call<Inscripcion> call, Response<Inscripcion> response) {
                        if (!activa()) return;

                        if (response.isSuccessful()) {
                            cursosInscritos.add(t.curso.getId());
                            Toast.makeText(CursoDisponiblesActivity.this,
                                    R.string.disp_inscripcion_ok, Toast.LENGTH_SHORT).show();
                            aplicarDatos(t, t.curso);
                            cargarDetalle(t);
                        } else {
                            t.btnInscribirme.setEnabled(true);
                            // Mensaje del servidor tal cual (cupos, curso cerrado, ofertaId, etc.)
                            Toast.makeText(CursoDisponiblesActivity.this,
                                    ApiError.mensaje(CursoDisponiblesActivity.this, response),
                                    Toast.LENGTH_LONG).show();
                            cargarDetalle(t);   // el cupo o el estado pudieron cambiar
                        }
                    }

                    @Override
                    public void onFailure(Call<Inscripcion> call, Throwable err) {
                        if (!activa()) return;
                        t.btnInscribirme.setEnabled(true);
                        Toast.makeText(CursoDisponiblesActivity.this,
                                ApiError.fallo(CursoDisponiblesActivity.this, err),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // =====================================================================
    // LISTA DE ESPERA
    // =====================================================================

    private void consultarPosicion(Tarjeta t) {
        int estudianteId = sessionManager.getUsuarioId();
        if (estudianteId == -1) return;

        matriculaRepository.posicionEspera(t.curso.getId(), estudianteId)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                        if (!activa()) return;

                        boolean enEspera = response.isSuccessful() && response.body() != null
                                && JsonLeniente.bool(response.body(), "enListaEspera");

                        if (enEspera) {
                            Integer pos = JsonLeniente.entero(response.body(), "posicion");
                            t.tvEspera.setText(getString(R.string.disp_posicion_fmt,
                                    pos != null ? pos : 0));
                            t.tvEspera.setVisibility(View.VISIBLE);
                            t.btnSalirEspera.setVisibility(View.VISIBLE);
                            t.btnEspera.setVisibility(View.GONE);
                        } else {
                            t.tvEspera.setVisibility(View.GONE);
                            t.btnSalirEspera.setVisibility(View.GONE);
                            t.btnEspera.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable err) {
                        if (!activa()) return;
                        t.btnEspera.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void unirseEspera(Tarjeta t) {
        int estudianteId = sessionManager.getUsuarioId();
        if (estudianteId == -1) {
            Toast.makeText(this, R.string.disp_sin_sesion, Toast.LENGTH_SHORT).show();
            return;
        }

        t.btnEspera.setEnabled(false);
        matriculaRepository.unirseEspera(t.curso.getId(), estudianteId)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                        if (!activa()) return;
                        t.btnEspera.setEnabled(true);

                        if (response.isSuccessful()) {
                            String mensaje = JsonLeniente.str(response.body(), "mensaje");
                            if (mensaje != null) {
                                Toast.makeText(CursoDisponiblesActivity.this, mensaje,
                                        Toast.LENGTH_LONG).show();
                            }
                            consultarPosicion(t);
                        } else {
                            Toast.makeText(CursoDisponiblesActivity.this,
                                    ApiError.mensaje(CursoDisponiblesActivity.this, response),
                                    Toast.LENGTH_LONG).show();
                            cargarDetalle(t);   // quizá ya hay cupos: inscríbete directamente
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable err) {
                        if (!activa()) return;
                        t.btnEspera.setEnabled(true);
                        Toast.makeText(CursoDisponiblesActivity.this,
                                ApiError.fallo(CursoDisponiblesActivity.this, err),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void salirEspera(Tarjeta t) {
        int estudianteId = sessionManager.getUsuarioId();
        t.btnSalirEspera.setEnabled(false);

        matriculaRepository.salirEspera(t.curso.getId(), estudianteId)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                        if (!activa()) return;
                        t.btnSalirEspera.setEnabled(true);

                        if (response.isSuccessful()) {
                            String mensaje = JsonLeniente.str(response.body(), "mensaje");
                            if (mensaje != null) {
                                Toast.makeText(CursoDisponiblesActivity.this, mensaje,
                                        Toast.LENGTH_SHORT).show();
                            }
                            consultarPosicion(t);
                        } else {
                            Toast.makeText(CursoDisponiblesActivity.this,
                                    ApiError.mensaje(CursoDisponiblesActivity.this, response),
                                    Toast.LENGTH_LONG).show();
                            consultarPosicion(t);
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable err) {
                        if (!activa()) return;
                        t.btnSalirEspera.setEnabled(true);
                        Toast.makeText(CursoDisponiblesActivity.this,
                                ApiError.fallo(CursoDisponiblesActivity.this, err),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // =====================================================================
    // UTILIDADES
    // =====================================================================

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
