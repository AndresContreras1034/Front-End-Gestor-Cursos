package com.example.backendcursos.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Formulario;
import com.example.backendcursos.models.FormularioSolicitud;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.SessionManager;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FormularioEditorActivity extends AppCompatActivity {
    public static final String EXTRA_FORMULARIO_ID = "formularioEditorId";
    public static final String EXTRA_ASIGNAR_DESPUES = "asignarDespues";
    public static final String RESULT_FORMULARIO_ID = "formularioResultadoId";
    public static final String RESULT_ASIGNAR_DESPUES = "formularioResultadoAsignar";
    public static final String RESULT_FORMULARIO_TITULO = "formularioResultadoTitulo";

    private static class RespuestaEditor {
        final EditText texto;
        final RadioButton correcta;
        final Button quitar;

        RespuestaEditor(EditText texto, RadioButton correcta, Button quitar) {
            this.texto = texto;
            this.correcta = correcta;
            this.quitar = quitar;
        }
    }

    private static class PreguntaEditor {
        final View vista;
        final EditText enunciado;
        final EditText puntaje;
        final EditText explicacion;
        final LinearLayout respuestasLayout;
        final List<RespuestaEditor> respuestas = new ArrayList<>();

        PreguntaEditor(View vista) {
            this.vista = vista;
            enunciado = vista.findViewById(R.id.etEnunciadoPreguntaEditor);
            puntaje = vista.findViewById(R.id.etPuntajePreguntaEditor);
            explicacion = vista.findViewById(R.id.etExplicacionPreguntaEditor);
            respuestasLayout = vista.findViewById(R.id.layoutRespuestasEditor);
        }
    }

    private int usuarioId;
    private int formularioId;
    private boolean asignarDespues;
    private boolean cargando;
    private Call<?> llamadaActual;
    private EditText titulo;
    private EditText descripcion;
    private LinearLayout preguntasLayout;
    private ProgressBar progreso;
    private Button guardar;
    private final List<PreguntaEditor> preguntas = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_editor);

        SessionManager sesion = new SessionManager(this);
        usuarioId = sesion.getUsuarioId();
        formularioId = getIntent().getIntExtra(EXTRA_FORMULARIO_ID, 0);
        asignarDespues = getIntent().getBooleanExtra(EXTRA_ASIGNAR_DESPUES, false);
        if (usuarioId <= 0) {
            Toast.makeText(this, "Sesión inválida", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        titulo = findViewById(R.id.etTituloEditorEvaluacion);
        descripcion = findViewById(R.id.etDescripcionEditorEvaluacion);
        preguntasLayout = findViewById(R.id.layoutPreguntasEditorEvaluacion);
        progreso = findViewById(R.id.progresoEditorEvaluacion);
        guardar = findViewById(R.id.btnGuardarEditorEvaluacion);
        ((TextView) findViewById(R.id.tvTituloEditorEvaluacion))
                .setText(formularioId > 0 ? "Editar evaluación" : "Nueva evaluación");

        findViewById(R.id.btnCancelarEditorEvaluacion).setOnClickListener(v -> finish());
        guardar.setOnClickListener(v -> guardarFormulario());
        findViewById(R.id.btnAgregarPreguntaEditorEvaluacion).setOnClickListener(v -> {
            if (preguntas.size() >= 50) {
                Toast.makeText(this, "Cada evaluación permite máximo 50 preguntas", Toast.LENGTH_SHORT).show();
                return;
            }
            agregarPregunta(null);
            actualizarNumerosPreguntas();
        });

        if (formularioId > 0) cargarFormulario();
        else agregarPregunta(null);
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        super.onDestroy();
    }

    private void cargarFormulario() {
        mostrarCarga(true);
        Call<Formulario> llamada = RetrofitClient.getApiService().obtenerFormulario(formularioId, usuarioId);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<Formulario>() {
            @Override
            public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                if (isFinishing() || isDestroyed()) return;
                mostrarCarga(false);
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(FormularioEditorActivity.this,
                            ApiError.mensaje(FormularioEditorActivity.this, response), Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                Formulario formulario = response.body();
                titulo.setText(formulario.titulo);
                descripcion.setText(formulario.descripcion);
                preguntasLayout.removeAllViews();
                preguntas.clear();
                if (formulario.preguntas != null) {
                    for (Formulario.Pregunta pregunta : formulario.preguntas) agregarPregunta(pregunta);
                }
                if (preguntas.isEmpty()) agregarPregunta(null);
                actualizarNumerosPreguntas();
            }

            @Override
            public void onFailure(Call<Formulario> call, Throwable error) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                Toast.makeText(FormularioEditorActivity.this,
                        ApiError.fallo(FormularioEditorActivity.this, error), Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void agregarPregunta(Formulario.Pregunta existente) {
        View vista = getLayoutInflater().inflate(
                R.layout.item_pregunta_editor, preguntasLayout, false);
        PreguntaEditor pregunta = new PreguntaEditor(vista);
        if (existente != null) {
            pregunta.enunciado.setText(existente.enunciado);
            pregunta.puntaje.setText(String.valueOf(existente.puntaje));
            pregunta.explicacion.setText(existente.explicacion);
            if (existente.opciones != null) {
                for (Formulario.Opcion opcion : existente.opciones) {
                    agregarRespuesta(pregunta, opcion.texto, Boolean.TRUE.equals(opcion.esCorrecta));
                }
            }
        }
        while (pregunta.respuestas.size() < 2) agregarRespuesta(pregunta, "", false);

        vista.findViewById(R.id.btnAgregarRespuestaEditor).setOnClickListener(v -> {
            if (pregunta.respuestas.size() >= 6) {
                Toast.makeText(this, "Cada pregunta permite máximo 6 respuestas", Toast.LENGTH_SHORT).show();
                return;
            }
            agregarRespuesta(pregunta, "", false);
        });
        vista.findViewById(R.id.btnQuitarPreguntaEditor).setOnClickListener(v -> {
            if (preguntas.size() <= 1) {
                Toast.makeText(this, "La evaluación debe tener al menos una pregunta", Toast.LENGTH_SHORT).show();
                return;
            }
            preguntasLayout.removeView(pregunta.vista);
            preguntas.remove(pregunta);
            actualizarNumerosPreguntas();
        });
        preguntas.add(pregunta);
        preguntasLayout.addView(vista);
        actualizarNumerosPreguntas();
    }

    private void agregarRespuesta(PreguntaEditor pregunta, String valor, boolean esCorrecta) {
        LinearLayout fila = new LinearLayout(this);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        EditText texto = new EditText(this);
        texto.setSingleLine(true);
        texto.setHint("Respuesta " + (pregunta.respuestas.size() + 1));
        texto.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        texto.setText(valor);
        fila.addView(texto, new LinearLayout.LayoutParams(0, dp(52), 1f));

        RadioButton correcta = new RadioButton(this);
        correcta.setContentDescription("Marcar respuesta correcta");
        correcta.setButtonTintList(android.content.res.ColorStateList.valueOf(
                Color.rgb(179, 38, 30)));
        correcta.setChecked(esCorrecta);
        fila.addView(correcta, new LinearLayout.LayoutParams(dp(48), dp(48)));

        Button quitar = new Button(this);
        quitar.setText("Quitar");
        quitar.setTextSize(11);
        quitar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                Color.rgb(252, 232, 232)));
        quitar.setTextColor(Color.rgb(142, 0, 0));
        fila.addView(quitar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(46)));

        RespuestaEditor respuesta = new RespuestaEditor(texto, correcta, quitar);
        pregunta.respuestas.add(respuesta);
        pregunta.respuestasLayout.addView(fila);
        quitar.setOnClickListener(v -> {
            if (pregunta.respuestas.size() <= 2) {
                Toast.makeText(this, "Cada pregunta debe tener al menos 2 respuestas", Toast.LENGTH_SHORT).show();
                return;
            }
            pregunta.respuestas.remove(respuesta);
            pregunta.respuestasLayout.removeView(fila);
            actualizarRespuestas(pregunta);
        });
        actualizarRespuestas(pregunta);
    }

    private void actualizarRespuestas(PreguntaEditor pregunta) {
        for (int i = 0; i < pregunta.respuestas.size(); i++) {
            RespuestaEditor respuesta = pregunta.respuestas.get(i);
            respuesta.texto.setHint("Respuesta " + (i + 1));
            respuesta.quitar.setVisibility(pregunta.respuestas.size() <= 2 ? View.GONE : View.VISIBLE);
        }
    }

    private void actualizarNumerosPreguntas() {
        for (int i = 0; i < preguntas.size(); i++) {
            TextView etiqueta = preguntas.get(i).vista.findViewById(R.id.tvNumeroPreguntaEditor);
            etiqueta.setText("Pregunta " + (i + 1));
        }
    }

    private void guardarFormulario() {
        if (cargando) return;
        String nombre = titulo.getText().toString().trim();
        if (nombre.length() < 3 || nombre.length() > 150) {
            titulo.setError("El título debe tener entre 3 y 150 caracteres");
            titulo.requestFocus();
            return;
        }
        if (preguntas.isEmpty() || preguntas.size() > 50) {
            Toast.makeText(this, "La evaluación debe tener entre 1 y 50 preguntas", Toast.LENGTH_LONG).show();
            return;
        }

        FormularioSolicitud solicitud = new FormularioSolicitud();
        solicitud.docenteId = usuarioId;
        solicitud.titulo = nombre;
        solicitud.descripcion = descripcion.getText().toString().trim();
        solicitud.preguntas = new ArrayList<>();
        try {
            for (int i = 0; i < preguntas.size(); i++) {
                solicitud.preguntas.add(construirPregunta(preguntas.get(i), i + 1));
            }
        } catch (IllegalArgumentException error) {
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        mostrarCarga(true);
        Call<Formulario> llamada = formularioId > 0
                ? RetrofitClient.getApiService().actualizarFormulario(formularioId, solicitud)
                : RetrofitClient.getApiService().crearFormulario(solicitud);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<Formulario>() {
            @Override
            public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                if (isFinishing() || isDestroyed()) return;
                mostrarCarga(false);
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(FormularioEditorActivity.this,
                            ApiError.mensaje(FormularioEditorActivity.this, response), Toast.LENGTH_LONG).show();
                    return;
                }
                getIntent().putExtra(RESULT_FORMULARIO_ID, response.body().id);
                getIntent().putExtra(RESULT_ASIGNAR_DESPUES, formularioId == 0 || asignarDespues);
                getIntent().putExtra(RESULT_FORMULARIO_TITULO, response.body().titulo);
                setResult(RESULT_OK, getIntent());
                finish();
            }

            @Override
            public void onFailure(Call<Formulario> call, Throwable error) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                mostrarCarga(false);
                Toast.makeText(FormularioEditorActivity.this,
                        ApiError.fallo(FormularioEditorActivity.this, error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private Formulario.Pregunta construirPregunta(PreguntaEditor editor, int numero) {
        String enunciado = editor.enunciado.getText().toString().trim();
        if (enunciado.length() < 3 || enunciado.length() > 1000) {
            throw new IllegalArgumentException("Pregunta " + numero + ": escribe un enunciado de 3 a 1000 caracteres");
        }
        if (editor.respuestas.size() < 2 || editor.respuestas.size() > 6) {
            throw new IllegalArgumentException("Pregunta " + numero + ": agrega entre 2 y 6 respuestas");
        }

        Formulario.Pregunta pregunta = new Formulario.Pregunta();
        pregunta.enunciado = enunciado;
        pregunta.puntaje = parsearPuntaje(editor.puntaje.getText().toString(), numero);
        pregunta.explicacion = editor.explicacion.getText().toString().trim();
        pregunta.opciones = new ArrayList<>();
        int correctas = 0;
        List<String> opcionesNormalizadas = new ArrayList<>();
        for (RespuestaEditor respuesta : editor.respuestas) {
            String texto = respuesta.texto.getText().toString().trim();
            if (texto.isEmpty() || texto.length() > 300) {
                throw new IllegalArgumentException("Pregunta " + numero + ": cada respuesta debe tener entre 1 y 300 caracteres");
            }
            String normalizada = texto.toLowerCase(Locale.ROOT);
            if (opcionesNormalizadas.contains(normalizada)) {
                throw new IllegalArgumentException("Pregunta " + numero + ": no repitas respuestas");
            }
            opcionesNormalizadas.add(normalizada);
            Formulario.Opcion opcion = new Formulario.Opcion();
            opcion.texto = texto;
            opcion.esCorrecta = respuesta.correcta.isChecked();
            if (Boolean.TRUE.equals(opcion.esCorrecta)) correctas++;
            pregunta.opciones.add(opcion);
        }
        if (correctas == 0) {
            throw new IllegalArgumentException("Pregunta " + numero + ": marca al menos una respuesta correcta");
        }
        pregunta.tipo = correctas > 1 ? "seleccion_multiple" : "seleccion_unica";
        return pregunta;
    }

    private double parsearPuntaje(String valor, int numero) {
        try {
            double puntaje = Double.parseDouble(valor.trim());
            if (puntaje > 0 && puntaje <= 100) return puntaje;
        } catch (NumberFormatException ignored) {
            // Report the same validation message for empty and malformed values.
        }
        throw new IllegalArgumentException("Pregunta " + numero + ": el puntaje debe ser mayor a 0 y máximo 100");
    }

    private void mostrarCarga(boolean visible) {
        cargando = visible;
        progreso.setVisibility(visible ? View.VISIBLE : View.GONE);
        guardar.setEnabled(!visible);
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density + 0.5f);
    }
}
