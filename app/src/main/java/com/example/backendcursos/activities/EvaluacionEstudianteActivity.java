package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Formulario;
import com.example.backendcursos.models.FormularioEnvioResultado;
import com.example.backendcursos.models.FormularioEnvioSolicitud;
import com.example.backendcursos.models.FormularioIntento;
import com.example.backendcursos.models.FormularioResultado;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.SessionManager;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EvaluacionEstudianteActivity extends AppCompatActivity {
    public static final String EXTRA_ASIGNACION_ID = "asignacionEvaluacionId";
    public static final String EXTRA_TITULO = "tituloEvaluacion";
    public static final String EXTRA_MOSTRAR_RESULTADO = "mostrarResultadoEvaluacion";

    private int asignacionId;
    private int estudianteId;
    private String tituloEvaluacion;
    private LinearLayout contenido;
    private TextView temporizadorVista;
    private Button enviar;
    private ProgressBar progreso;
    private Call<?> llamadaActual;
    private CountDownTimer temporizador;
    private FormularioIntento intento;
    private final Map<Integer, List<Integer>> respuestas = new HashMap<>();
    private boolean enviando;
    private boolean entregado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        asignacionId = getIntent().getIntExtra(EXTRA_ASIGNACION_ID, 0);
        tituloEvaluacion = getIntent().getStringExtra(EXTRA_TITULO);
        estudianteId = new SessionManager(this).getUsuarioId();
        if (asignacionId <= 0 || estudianteId <= 0) {
            Toast.makeText(this, "Evaluación o sesión inválidas", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (getIntent().getBooleanExtra(EXTRA_MOSTRAR_RESULTADO, false)) cargarResultado();
        else cargarExamen();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmarSalida();
            }
        });
    }

    @Override
    protected void onDestroy() {
        detenerTemporizador();
        if (llamadaActual != null) llamadaActual.cancel();
        super.onDestroy();
    }

    private void cargarExamen() {
        setContentView(R.layout.activity_examen_estudiante);
        contenido = findViewById(R.id.layoutExamenEstudiante);
        temporizadorVista = findViewById(R.id.tvTemporizadorExamen);
        enviar = findViewById(R.id.btnEnviarExamenEstudiante);
        progreso = findViewById(R.id.progresoExamenEstudiante);
        findViewById(R.id.btnSalirExamen).setOnClickListener(v -> confirmarSalida());
        enviar.setOnClickListener(v -> entregarExamen(false));
        mostrarCarga(true);

        Call<FormularioIntento> llamada =
                RetrofitClient.getApiService().obtenerFormularioParaResponder(asignacionId, estudianteId);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<FormularioIntento>() {
            @Override
            public void onResponse(Call<FormularioIntento> call, Response<FormularioIntento> response) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                if (!response.isSuccessful() || response.body() == null) {
                    mostrarMensaje(ApiError.mensaje(EvaluacionEstudianteActivity.this, response));
                    enviar.setVisibility(View.GONE);
                    return;
                }
                intento = response.body();
                if (intento.preguntas == null || intento.preguntas.isEmpty()) {
                    mostrarMensaje("Esta evaluación no contiene preguntas.");
                    enviar.setVisibility(View.GONE);
                    return;
                }
                dibujarExamen();
            }

            @Override
            public void onFailure(Call<FormularioIntento> call, Throwable error) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                mostrarMensaje(ApiError.fallo(EvaluacionEstudianteActivity.this, error));
                enviar.setVisibility(View.GONE);
            }
        });
    }

    private void dibujarExamen() {
        contenido.removeAllViews();
        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setOrientation(LinearLayout.VERTICAL);
        cabecera.setPadding(dp(20), dp(20), dp(20), dp(18));
        cabecera.setBackgroundColor(Color.WHITE);

        TextView titulo = texto(intento.titulo == null ? tituloEvaluacion : intento.titulo, 24, true);
        titulo.setTextColor(Color.rgb(41, 45, 51));
        cabecera.addView(titulo);
        if (intento.descripcion != null && !intento.descripcion.trim().isEmpty()) {
            TextView descripcion = texto(intento.descripcion.trim(), 15, false);
            descripcion.setTextColor(Color.rgb(85, 90, 98));
            descripcion.setPadding(0, dp(8), 0, dp(8));
            cabecera.addView(descripcion);
        }
        String reglas = "Lee cada pregunta y selecciona una respuesta"
                + (tieneSeleccionMultiple() ? " o todas las que correspondan" : "")
                + ". Puedes revisar todas antes de entregar.";
        TextView instrucciones = texto(reglas, 14, false);
        instrucciones.setTextColor(Color.rgb(95, 99, 104));
        cabecera.addView(instrucciones);
        TextView conteo = texto(intento.preguntas.size()
                + (intento.preguntas.size() == 1 ? " pregunta" : " preguntas"), 14, true);
        conteo.setTextColor(Color.rgb(142, 0, 0));
        conteo.setPadding(0, dp(10), 0, 0);
        cabecera.addView(conteo);
        contenido.addView(tarjeta(cabecera));

        for (int i = 0; i < intento.preguntas.size(); i++) {
            Formulario.Pregunta pregunta = intento.preguntas.get(i);
            respuestas.put(pregunta.id, new ArrayList<>());
            View tarjeta = getLayoutInflater().inflate(
                    R.layout.item_pregunta_vista, contenido, false);
            ((TextView) tarjeta.findViewById(R.id.tvNumeroPreguntaVista))
                    .setText("PREGUNTA " + (i + 1));
            ((TextView) tarjeta.findViewById(R.id.tvPuntajePreguntaVista))
                    .setText(pregunta.puntaje + (pregunta.puntaje == 1 ? " punto" : " puntos"));
            ((TextView) tarjeta.findViewById(R.id.tvEnunciadoPreguntaVista))
                    .setText(pregunta.enunciado);
            LinearLayout opciones = tarjeta.findViewById(R.id.layoutOpcionesPreguntaVista);
            boolean multiple = "seleccion_multiple".equals(pregunta.tipo);
            TextView ayuda = texto(multiple
                    ? "Marca todas las respuestas que consideres correctas"
                    : "Marca una respuesta", 12, false);
            ayuda.setTextColor(Color.rgb(95, 99, 104));
            opciones.addView(ayuda);
            if (multiple) {
                for (Formulario.Opcion opcion : pregunta.opciones) {
                    CheckBox check = crearCheckbox(opcion);
                    opciones.addView(check);
                }
            } else {
                RadioGroup grupo = new RadioGroup(this);
                grupo.setOrientation(LinearLayout.VERTICAL);
                for (Formulario.Opcion opcion : pregunta.opciones) {
                    RadioButton radio = crearRadio(opcion);
                    grupo.addView(radio);
                }
                opciones.addView(grupo);
            }
            contenido.addView(tarjeta);
        }

        if (intento.temporizador != null && intento.temporizador.segundosRestantes > 0) {
            iniciarTemporizador(intento.temporizador.segundosRestantes);
        }
    }

    private boolean tieneSeleccionMultiple() {
        for (Formulario.Pregunta pregunta : intento.preguntas) {
            if ("seleccion_multiple".equals(pregunta.tipo)) return true;
        }
        return false;
    }

    private CheckBox crearCheckbox(Formulario.Opcion opcion) {
        CheckBox check = new CheckBox(this);
        check.setText(opcion.texto);
        check.setTextSize(15);
        check.setTextColor(Color.rgb(60, 64, 67));
        check.setPadding(dp(10), dp(9), dp(10), dp(9));
        check.setButtonTintList(tinteOpciones());
        check.setBackground(fondoOpcion());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(5);
        check.setLayoutParams(params);
        check.setOnCheckedChangeListener((button, checked) -> actualizarSeleccion(opcion.id, checked));
        return check;
    }

    private RadioButton crearRadio(Formulario.Opcion opcion) {
        RadioButton radio = new RadioButton(this);
        radio.setText(opcion.texto);
        radio.setTextSize(15);
        radio.setTextColor(Color.rgb(60, 64, 67));
        radio.setPadding(dp(10), dp(9), dp(10), dp(9));
        radio.setButtonTintList(tinteOpciones());
        radio.setBackground(fondoOpcion());
        radio.setId(View.generateViewId());
        radio.setTag(opcion.id);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(5);
        radio.setLayoutParams(params);
        radio.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                List<Integer> seleccionadas = respuestas.get(buscarPreguntaId(opcion.id));
                if (seleccionadas != null) {
                    seleccionadas.clear();
                    seleccionadas.add(opcion.id);
                }
            }
        });
        return radio;
    }

    private int buscarPreguntaId(int opcionId) {
        for (Formulario.Pregunta pregunta : intento.preguntas) {
            if (pregunta.opciones != null) {
                for (Formulario.Opcion opcion : pregunta.opciones) {
                    if (opcion.id == opcionId) return pregunta.id;
                }
            }
        }
        return 0;
    }

    private void actualizarSeleccion(int opcionId, boolean seleccionada) {
        int preguntaId = buscarPreguntaId(opcionId);
        List<Integer> opciones = respuestas.get(preguntaId);
        if (opciones == null) return;
        if (seleccionada && !opciones.contains(opcionId)) opciones.add(opcionId);
        if (!seleccionada) opciones.remove(Integer.valueOf(opcionId));
    }

    private ColorStateList tinteOpciones() {
        return ColorStateList.valueOf(Color.rgb(179, 38, 30));
    }

    private GradientDrawable fondoOpcion() {
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.WHITE);
        fondo.setCornerRadius(dp(10));
        fondo.setStroke(dp(1), Color.rgb(232, 234, 237));
        return fondo;
    }

    private void iniciarTemporizador(int segundos) {
        temporizadorVista.setVisibility(View.VISIBLE);
        long fechaLimite = SystemClock.elapsedRealtime() + segundos * 1000L;
        long antesDeVencer = Math.max(250L, segundos * 1000L - 2500L);
        actualizarTextoTemporizador(segundos);
        temporizador = new CountDownTimer(antesDeVencer, 250) {
            @Override
            public void onTick(long millisUntilFinished) {
                long restante = Math.max(0, fechaLimite - SystemClock.elapsedRealtime());
                actualizarTextoTemporizador((restante + 999) / 1000);
            }

            @Override
            public void onFinish() {
                temporizadorVista.setText("Tiempo terminado. Entregando respuestas…");
                entregarExamen(true);
            }
        }.start();
    }

    private void actualizarTextoTemporizador(long segundos) {
        temporizadorVista.setText("Tiempo restante: "
                + String.format(Locale.getDefault(), "%02d:%02d", segundos / 60, segundos % 60));
    }

    private void entregarExamen(boolean automatico) {
        if (enviando || entregado || intento == null) return;
        boolean hayRespuestas = false;
        for (List<Integer> seleccionadas : respuestas.values()) {
            if (!seleccionadas.isEmpty()) {
                hayRespuestas = true;
                break;
            }
        }
        if (!automatico && !hayRespuestas) {
            new AlertDialog.Builder(this).setTitle("Examen sin respuestas")
                    .setMessage("No has marcado ninguna respuesta. ¿Quieres entregar el examen así?")
                    .setNegativeButton("Seguir revisando", null)
                    .setPositiveButton("Entregar", (dialog, which) -> enviarRespuestas())
                    .show();
            return;
        }
        enviarRespuestas();
    }

    private void enviarRespuestas() {
        if (enviando || entregado || intento == null) return;
        FormularioEnvioSolicitud solicitud = new FormularioEnvioSolicitud();
        solicitud.estudianteId = estudianteId;
        solicitud.respuestas = new ArrayList<>();
        for (Formulario.Pregunta pregunta : intento.preguntas) {
            FormularioEnvioSolicitud.Respuesta respuesta = new FormularioEnvioSolicitud.Respuesta();
            respuesta.preguntaId = pregunta.id;
            List<Integer> seleccionadas = respuestas.get(pregunta.id);
            respuesta.opcionIds = seleccionadas == null
                    ? new ArrayList<>() : new ArrayList<>(seleccionadas);
            solicitud.respuestas.add(respuesta);
        }
        enviando = true;
        enviar.setEnabled(false);
        enviar.setText("Entregando…");
        mostrarCarga(true);
        detenerTemporizador();

        Call<FormularioEnvioResultado> llamada =
                RetrofitClient.getApiService().enviarFormulario(asignacionId, solicitud);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<FormularioEnvioResultado>() {
            @Override
            public void onResponse(Call<FormularioEnvioResultado> call,
                                   Response<FormularioEnvioResultado> response) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                if (!response.isSuccessful() || response.body() == null) {
                    enviando = false;
                    enviar.setEnabled(true);
                    enviar.setText("Entregar examen");
                    Toast.makeText(EvaluacionEstudianteActivity.this,
                            ApiError.mensaje(EvaluacionEstudianteActivity.this, response),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                entregado = true;
                FormularioEnvioResultado resultado = response.body();
                if (resultado.resultadosPublicados) cargarResultado();
                else mostrarResultadoPendiente(resultado);
            }

            @Override
            public void onFailure(Call<FormularioEnvioResultado> call, Throwable error) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                enviando = false;
                enviar.setEnabled(true);
                enviar.setText("Entregar examen");
                Toast.makeText(EvaluacionEstudianteActivity.this,
                        ApiError.fallo(EvaluacionEstudianteActivity.this, error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void cargarResultado() {
        setContentView(R.layout.activity_resultado_estudiante);
        contenido = findViewById(R.id.layoutResultadoEstudiante);
        progreso = findViewById(R.id.progresoResultadoEstudiante);
        findViewById(R.id.btnCerrarResultadoEstudiante).setOnClickListener(v -> finish());
        mostrarCarga(true);
        Call<FormularioResultado> llamada =
                RetrofitClient.getApiService().consultarMiResultado(asignacionId, estudianteId);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<FormularioResultado>() {
            @Override
            public void onResponse(Call<FormularioResultado> call,
                                   Response<FormularioResultado> response) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                if (!response.isSuccessful() || response.body() == null) {
                    mostrarMensaje(ApiError.mensaje(EvaluacionEstudianteActivity.this, response));
                    return;
                }
                if (!response.body().resultadosPublicados) {
                    mostrarResultadoAunNoPublicado(response.body().aviso);
                } else {
                    mostrarDetalleResultado(response.body());
                }
            }

            @Override
            public void onFailure(Call<FormularioResultado> call, Throwable error) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                mostrarMensaje(ApiError.fallo(EvaluacionEstudianteActivity.this, error));
            }
        });
    }

    private void mostrarResultadoPendiente(FormularioEnvioResultado resultado) {
        mostrarResultadoAunNoPublicado(resultado.aviso);
    }

    private void mostrarResultadoAunNoPublicado(String aviso) {
        entregado = true;
        setContentView(R.layout.activity_resultado_estudiante);
        contenido = findViewById(R.id.layoutResultadoEstudiante);
        progreso = findViewById(R.id.progresoResultadoEstudiante);
        ((TextView) findViewById(R.id.tvEstadoResultadoEstudiante)).setText("Examen entregado");
        findViewById(R.id.btnCerrarResultadoEstudiante).setOnClickListener(v -> finish());
        TextView mensaje = texto("Tus respuestas se entregaron correctamente.\n\n"
                + (aviso == null
                ? "El docente publicará el resultado cuando esté disponible."
                : aviso), 17, false);
        mensaje.setPadding(dp(18), dp(22), dp(18), dp(22));
        contenido.addView(tarjeta(mensaje));
    }

    private void mostrarDetalleResultado(FormularioResultado resultado) {
        entregado = true;
        ((TextView) findViewById(R.id.tvEstadoResultadoEstudiante)).setText("Resultado del examen");
        LinearLayout resumen = new LinearLayout(this);
        resumen.setOrientation(LinearLayout.VERTICAL);
        resumen.setPadding(dp(20), dp(22), dp(20), dp(20));
        resumen.setBackgroundColor(Color.WHITE);
        TextView nota = texto(String.format(Locale.getDefault(), "%.2f / 5", resultado.nota), 30, true);
        nota.setTextColor(Color.rgb(142, 0, 0));
        resumen.addView(nota);
        TextView puntos = texto(String.format(Locale.getDefault(), "%.2f de %.2f puntos",
                resultado.puntosObtenidos, resultado.puntosTotales), 15, false);
        puntos.setTextColor(Color.rgb(95, 99, 104));
        resumen.addView(puntos);
        contenido.addView(tarjeta(resumen));
        if (resultado.preguntas != null) {
            for (int i = 0; i < resultado.preguntas.size(); i++) {
                FormularioResultado.PreguntaResultado pregunta = resultado.preguntas.get(i);
                View tarjeta = getLayoutInflater().inflate(
                        R.layout.item_pregunta_vista, contenido, false);
                ((TextView) tarjeta.findViewById(R.id.tvNumeroPreguntaVista))
                        .setText("PREGUNTA " + (i + 1)
                                + (pregunta.esCorrecta ? " · Correcta" : " · Incorrecta"));
                ((TextView) tarjeta.findViewById(R.id.tvPuntajePreguntaVista))
                        .setText(pregunta.puntosObtenidos + " / " + pregunta.puntaje + " puntos");
                ((TextView) tarjeta.findViewById(R.id.tvEnunciadoPreguntaVista))
                        .setText(pregunta.enunciado);
                LinearLayout opcionesLayout = tarjeta.findViewById(R.id.layoutOpcionesPreguntaVista);
                if (pregunta.opciones != null) {
                    for (Formulario.Opcion opcion : pregunta.opciones) {
                        boolean seleccionada = Boolean.TRUE.equals(opcion.seleccionada);
                        boolean correcta = Boolean.TRUE.equals(opcion.esCorrecta);
                        TextView opcionView = texto((seleccionada ? "●  " : "○  ") + opcion.texto,
                                15, seleccionada || correcta);
                        opcionView.setTextColor(seleccionada && !correcta
                                ? Color.rgb(179, 38, 30)
                                : correcta ? Color.rgb(39, 93, 56) : Color.rgb(60, 64, 67));
                        opcionView.setPadding(dp(12), dp(10), dp(12), dp(10));
                        opcionesLayout.addView(opcionView);
                    }
                }
                TextView explicacion = tarjeta.findViewById(R.id.tvExplicacionPreguntaVista);
                if (pregunta.explicacion != null && !pregunta.explicacion.trim().isEmpty()) {
                    explicacion.setText("Explicación: " + pregunta.explicacion);
                    explicacion.setVisibility(View.VISIBLE);
                }
                contenido.addView(tarjeta);
            }
        }
    }

    private MaterialCardView tarjeta(View contenidoTarjeta) {
        MaterialCardView tarjeta = new MaterialCardView(this);
        tarjeta.setCardBackgroundColor(Color.WHITE);
        tarjeta.setRadius(dp(12));
        tarjeta.setCardElevation(dp(1));
        tarjeta.setStrokeColor(Color.rgb(218, 220, 224));
        tarjeta.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        tarjeta.setLayoutParams(params);
        tarjeta.addView(contenidoTarjeta);
        return tarjeta;
    }

    private void confirmarSalida() {
        if (entregado) {
            finish();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Salir del examen")
                .setMessage("Puedes volver al examen mientras siga disponible. ¿Quieres salir ahora?")
                .setNegativeButton("Seguir respondiendo", null)
                .setPositiveButton("Salir", (dialog, which) -> finish())
                .show();
    }

    private void mostrarCarga(boolean visible) {
        if (progreso != null) progreso.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (enviar != null) enviar.setEnabled(!visible && !entregado);
    }

    private void mostrarMensaje(String mensaje) {
        if (contenido == null) return;
        contenido.removeAllViews();
        TextView texto = texto(mensaje, 16, false);
        texto.setPadding(dp(18), dp(24), dp(18), dp(24));
        contenido.addView(texto);
    }

    private TextView texto(String valor, int tamano, boolean negrita) {
        TextView texto = new TextView(this);
        texto.setText(valor);
        texto.setTextSize(tamano);
        texto.setTextColor(Color.rgb(41, 45, 51));
        if (negrita) texto.setTypeface(null, android.graphics.Typeface.BOLD);
        texto.setPadding(0, dp(6), 0, dp(6));
        return texto;
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void detenerTemporizador() {
        if (temporizador != null) {
            temporizador.cancel();
            temporizador = null;
        }
    }
}
