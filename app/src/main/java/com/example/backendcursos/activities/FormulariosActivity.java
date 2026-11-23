package com.example.backendcursos.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.InputType;
import android.view.View;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.card.MaterialCardView;

import com.example.backendcursos.R;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Formulario;
import com.example.backendcursos.models.FormularioAsignacion;
import com.example.backendcursos.models.FormularioAsignacionSolicitud;
import com.example.backendcursos.models.FormularioEnvioResultado;
import com.example.backendcursos.models.FormularioEnvioSolicitud;
import com.example.backendcursos.models.FormularioGenerado;
import com.example.backendcursos.models.FormularioGenerarSolicitud;
import com.example.backendcursos.models.FormularioIntento;
import com.example.backendcursos.models.FormularioPublicarSolicitud;
import com.example.backendcursos.models.FormularioResultado;
import com.example.backendcursos.models.FormularioResultadosCurso;
import com.example.backendcursos.models.FormularioSolicitud;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.Organizacion;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.FechaUtils;
import com.example.backendcursos.utils.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FormulariosActivity extends AppCompatActivity {
    private int cursoId;
    private int usuarioId;
    private boolean esDocente;
    private LinearLayout contenido;
    private View progresoEvaluaciones;
    private Call<?> llamadaActual;
    private boolean actualizarEstudianteAlVolver;
    private CountDownTimer temporizador;
    private final List<List<Integer>> respuestasActuales = new ArrayList<>();
    private FormularioIntento intentoActual;
    private int preguntaActual;
    private AlertDialog dialogoPregunta;
    private TextView textoTemporizador;
    private final ActivityResultLauncher<Intent> editorLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    cargarAsignacionesDocente();
                    return;
                }
                Intent data = result.getData();
                int id = data.getIntExtra(FormularioEditorActivity.RESULT_FORMULARIO_ID, 0);
                boolean asignarDespues = data.getBooleanExtra(
                        FormularioEditorActivity.RESULT_ASIGNAR_DESPUES, false);
                String tituloActualizado = data.getStringExtra(
                        FormularioEditorActivity.RESULT_FORMULARIO_TITULO);
                if (id <= 0) {
                    cargarAsignacionesDocente();
                } else if (asignarDespues) {
                    asignarFormularioPorId(id);
                } else {
                    actualizarTituloEnLista(id, tituloActualizado);
                    Toast.makeText(this, "Cambios guardados. Actualizando evaluaciones…", Toast.LENGTH_SHORT).show();
                    cargarAsignacionesDocente();
                }
            });

    private static class OpcionBorrador {
        String texto;
        boolean correcta;

        OpcionBorrador(String texto, boolean correcta) {
            this.texto = texto;
            this.correcta = correcta;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cursoId = getIntent().getIntExtra(ComplementosCursoActivity.EXTRA_CURSO_ID, -1);
        String nombreCurso = getIntent().getStringExtra(ComplementosCursoActivity.EXTRA_NOMBRE_CURSO);
        SessionManager sesion = new SessionManager(this);
        usuarioId = sesion.getUsuarioId();
        esDocente = "docente".equals(sesion.getRol());
        if (cursoId <= 0 || usuarioId <= 0) {
            Toast.makeText(this, "Curso o sesión inválidos", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_formularios);
        TextView titulo = findViewById(R.id.tvTituloEvaluaciones);
        TextView descripcion = findViewById(R.id.tvDescripcionEvaluaciones);
        Button btnManual = findViewById(R.id.btnEvaluacionManual);
        Button btnIa = findViewById(R.id.btnEvaluacionIa);
        contenido = findViewById(R.id.layoutEvaluaciones);
        progresoEvaluaciones = findViewById(R.id.progresoEvaluacionesCurso);
        titulo.setText(nombreCurso == null ? "Evaluaciones" : "Evaluaciones · " + nombreCurso);
        findViewById(R.id.btnVolverEvaluaciones).setOnClickListener(v -> finish());
        btnManual.setVisibility(esDocente ? View.VISIBLE : View.GONE);
        btnIa.setVisibility(esDocente ? View.VISIBLE : View.GONE);
        if (esDocente) {
            descripcion.setText("Crea una evaluación manualmente o genera una con IA.");
            btnManual.setOnClickListener(v -> crearFormularioManual());
            btnIa.setOnClickListener(v -> generarConIa());
            cargarAsignacionesDocente();
        } else {
            descripcion.setText("Consulta y responde las evaluaciones de este curso.");
            findViewById(R.id.tvEvaluacionesAsignadas).setVisibility(View.GONE);
            cargarAsignacionesEstudiante();
        }
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        detenerTemporizador();
        if (dialogoPregunta != null && dialogoPregunta.isShowing()) dialogoPregunta.dismiss();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (actualizarEstudianteAlVolver && !esDocente) {
            actualizarEstudianteAlVolver = false;
            cargarAsignacionesEstudiante();
        }
    }

    private void agregarBoton(LinearLayout raiz, String etiqueta, Runnable accion) {
        Button boton = new Button(this);
        boton.setText(etiqueta);
        boton.setOnClickListener(v -> accion.run());
        raiz.addView(boton);
    }

    private TextView texto(String valor, int tamano, boolean negrita) {
        TextView t = new TextView(this);
        t.setText(valor);
        t.setTextSize(tamano);
        if (negrita) t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, 8, 0, 8);
        return t;
    }

    private void limpiar(String mensaje) {
        contenido.removeAllViews();
        if (mensaje != null && !mensaje.isEmpty()) contenido.addView(texto(mensaje, 16, false));
    }

    private <T> void mostrarError(Response<T> response) {
        limpiar(ApiError.mensaje(this, response));
    }

    private void mostrarFallo(Throwable error) {
        if (!isFinishing() && !isDestroyed()) limpiar(ApiError.fallo(this, error));
    }

    private void cargarBanco() {
        limpiar("Cargando banco de formularios…");
        Call<List<Formulario>> llamada = RetrofitClient.getApiService().listarFormularios(usuarioId);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<List<Formulario>>() {
            @Override
            public void onResponse(Call<List<Formulario>> call, Response<List<Formulario>> response) {
                if (isFinishing() || isDestroyed()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    mostrarError(response);
                    return;
                }
                limpiar(null);
                List<Formulario> formularios = response.body();
                if (formularios.isEmpty()) contenido.addView(texto("Todavía no tienes formularios guardados.", 15, false));
                for (Formulario formulario : formularios) {
                    Button item = new Button(FormulariosActivity.this);
                    item.setText(formulario.titulo + " · " + (formulario.preguntas == null ? 0 : formulario.preguntas.size()) + " preguntas");
                    item.setOnClickListener(v -> menuFormulario(formulario));
                    contenido.addView(item);
                }
            }

            @Override
            public void onFailure(Call<List<Formulario>> call, Throwable t) { mostrarFallo(t); }
        });
    }

    private void menuFormulario(Formulario formulario) {
        new AlertDialog.Builder(this).setTitle(formulario.titulo)
                .setItems(new String[]{"Vista previa", "Editar", "Asignar a este curso", "Desactivar del banco"}, (d, which) -> {
                    if (which == 0) vistaPrevia(formulario);
                    else if (which == 1) editarFormulario(formulario);
                    else if (which == 2) asignarFormulario(formulario);
                    else new AlertDialog.Builder(this).setMessage("¿Desactivar este formulario?")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Desactivar", (dialog, button) -> desactivarFormulario(formulario))
                            .show();
                }).show();
    }

    private void vistaPrevia(Formulario formulario) {
        RetrofitClient.getApiService().vistaPreviaFormulario(formulario.id, usuarioId)
                .enqueue(new Callback<Formulario>() {
                    @Override
                    public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        Formulario vista = response.body();
                        StringBuilder mensaje = new StringBuilder(vista.descripcion == null ? "" : vista.descripcion);
                        if (vista.preguntas != null) {
                            for (int i = 0; i < vista.preguntas.size(); i++) {
                                Formulario.Pregunta pregunta = vista.preguntas.get(i);
                                mensaje.append("\n\n").append(i + 1).append(". ").append(pregunta.enunciado);
                                if (pregunta.opciones != null) {
                                    for (Formulario.Opcion opcion : pregunta.opciones) {
                                        mensaje.append("\n  • ").append(opcion.texto);
                                    }
                                }
                            }
                        }
                        new AlertDialog.Builder(FormulariosActivity.this).setTitle(vista.titulo)
                                .setMessage(mensaje.toString()).setPositiveButton("Cerrar", null).show();
                    }

                    @Override
                    public void onFailure(Call<Formulario> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void crearFormularioManual() {
        abrirEditorPropio(0, true);
    }

    private void editarFormulario(Formulario formulario) {
        editarFormulario(formulario, false);
    }

    private void editarFormulario(Formulario formulario, boolean asignarDespues) {
        abrirEditorPropio(formulario.id, asignarDespues);
    }

    private void abrirEditorPropio(int id, boolean asignarDespues) {
        Intent intent = new Intent(this, FormularioEditorActivity.class);
        if (id > 0) intent.putExtra(FormularioEditorActivity.EXTRA_FORMULARIO_ID, id);
        intent.putExtra(FormularioEditorActivity.EXTRA_ASIGNAR_DESPUES, asignarDespues);
        editorLauncher.launch(intent);
    }

    private void asignarFormularioPorId(int id) {
        limpiar("Preparando asignación…");
        RetrofitClient.getApiService().obtenerFormulario(id, usuarioId)
                .enqueue(new Callback<Formulario>() {
                    @Override
                    public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        asignarFormulario(response.body());
                    }

                    @Override
                    public void onFailure(Call<Formulario> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void abrirEditorFormulario(Formulario existente, boolean asignarDespues) {
        LinearLayout campos = campos();
        EditText titulo = campo("Título del formulario", InputType.TYPE_CLASS_TEXT);
        EditText descripcion = campo("Descripción (opcional)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        campos.addView(titulo);
        campos.addView(descripcion);
        if (existente != null) {
            titulo.setText(existente.titulo);
            descripcion.setText(existente.descripcion);
        }
        new AlertDialog.Builder(this).setTitle(existente == null ? "Nuevo formulario" : "Editar formulario")
                .setView(campos).setNegativeButton("Cancelar", null)
                .setPositiveButton("Continuar", (dialog, which) -> {
                    String nombre = titulo.getText().toString().trim();
                    if (nombre.length() < 3 || nombre.length() > 150) {
                        Toast.makeText(this, "El título debe tener entre 3 y 150 caracteres", Toast.LENGTH_LONG).show();
                        return;
                    }
                    FormularioSolicitud solicitud = new FormularioSolicitud();
                    solicitud.docenteId = usuarioId;
                    solicitud.titulo = nombre;
                    solicitud.descripcion = descripcion.getText().toString().trim();
                    solicitud.preguntas = new ArrayList<>();
                    agregarPregunta(solicitud, existente, 0, asignarDespues);
                }).show();
    }

    private void agregarPregunta(FormularioSolicitud solicitud, Formulario existente, int indice,
                                 boolean asignarDespues) {
        Formulario.Pregunta anterior = existente != null && existente.preguntas != null
                && indice < existente.preguntas.size() ? existente.preguntas.get(indice) : null;
        LinearLayout campos = campos();
        EditText enunciado = campo("Enunciado", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText puntaje = campo("Puntaje (mayor a 0 y máximo 100)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText explicacion = campo("Explicación opcional", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        puntaje.setText("1");
        List<OpcionBorrador> borradores = new ArrayList<>();
        if (anterior != null) {
            enunciado.setText(anterior.enunciado);
            puntaje.setText(String.valueOf(anterior.puntaje));
            explicacion.setText(anterior.explicacion);
            if (anterior.opciones != null) {
                for (Formulario.Opcion opcion : anterior.opciones) {
                    borradores.add(new OpcionBorrador(opcion.texto,
                            Boolean.TRUE.equals(opcion.esCorrecta)));
                }
            }
        }
        while (borradores.size() < 2) borradores.add(new OpcionBorrador("", false));

        campos.addView(enunciado);
        TextView ayudaOpciones = texto("Agrega las respuestas y marca el círculo de cada respuesta correcta. Puedes marcar una o varias.", 14, false);
        ayudaOpciones.setTextColor(Color.rgb(95, 99, 104));
        campos.addView(ayudaOpciones);
        LinearLayout opcionesLayout = new LinearLayout(this);
        opcionesLayout.setOrientation(LinearLayout.VERTICAL);
        campos.addView(opcionesLayout);
        List<EditText> camposOpcion = new ArrayList<>();
        List<RadioButton> marcasCorrectas = new ArrayList<>();
        List<View> filasOpciones = new ArrayList<>();
        List<Button> botonesQuitar = new ArrayList<>();
        for (OpcionBorrador borrador : borradores) {
            agregarFilaOpcion(opcionesLayout, borrador, camposOpcion, marcasCorrectas,
                    filasOpciones, botonesQuitar);
        }
        Button agregarOpcion = new Button(this);
        agregarOpcion.setText("+ Agregar respuesta");
        agregarOpcion.setOnClickListener(v -> {
            if (camposOpcion.size() >= 6) {
                Toast.makeText(this, "Cada pregunta permite máximo 6 respuestas", Toast.LENGTH_SHORT).show();
                return;
            }
            agregarFilaOpcion(opcionesLayout, new OpcionBorrador("", false), camposOpcion,
                    marcasCorrectas, filasOpciones, botonesQuitar);
            actualizarFilasOpcion(camposOpcion, botonesQuitar);
        });
        campos.addView(agregarOpcion);
        campos.addView(puntaje);
        campos.addView(explicacion);

        ScrollView scrollEditor = new ScrollView(this);
        scrollEditor.setFillViewport(true);
        scrollEditor.addView(campos);
        AlertDialog.Builder constructor = new AlertDialog.Builder(this)
                .setTitle((anterior == null ? "Pregunta " : "Editar pregunta ") + (indice + 1))
                .setView(scrollEditor).setNegativeButton("Cancelar", null)
                .setPositiveButton(indice + 1 < 50 ? "Guardar y continuar" : "Guardar formulario", null);
        if (!solicitud.preguntas.isEmpty()) {
            constructor.setNeutralButton("Finalizar con las preguntas guardadas", null);
        }
        AlertDialog dialog = constructor.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
                Formulario.Pregunta pregunta;
                try {
                    List<String> respuestas = new ArrayList<>();
                    List<Boolean> correctas = new ArrayList<>();
                    for (int i = 0; i < camposOpcion.size(); i++) {
                        respuestas.add(camposOpcion.get(i).getText().toString());
                        correctas.add(marcasCorrectas.get(i).isChecked());
                    }
                    pregunta = construirPregunta(enunciado.getText().toString(),
                            respuestas, correctas, puntaje.getText().toString(),
                            explicacion.getText().toString());
                } catch (IllegalArgumentException error) {
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
                    return;
                }
                solicitud.preguntas.add(pregunta);
                dialog.dismiss();
                if (indice + 1 < 50) agregarPregunta(solicitud, existente, indice + 1, asignarDespues);
                else guardarFormulario(solicitud, existente, asignarDespues);
            });
            if (!solicitud.preguntas.isEmpty()) {
                dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    dialog.dismiss();
                    guardarFormulario(solicitud, existente, asignarDespues);
                });
            }
        });
        dialog.show();
    }

    private void agregarFilaOpcion(LinearLayout contenedor, OpcionBorrador borrador,
                                   List<EditText> camposOpcion, List<RadioButton> marcasCorrectas,
                                   List<View> filasOpciones, List<Button> botonesQuitar) {
        LinearLayout fila = new LinearLayout(this);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        EditText respuesta = campo("Respuesta " + (camposOpcion.size() + 1), InputType.TYPE_CLASS_TEXT);
        respuesta.setSingleLine(true);
        respuesta.setText(borrador.texto);
        LinearLayout.LayoutParams respuestaParams = new LinearLayout.LayoutParams(
                0, dp(56), 1f);
        fila.addView(respuesta, respuestaParams);

        RadioButton correcta = new RadioButton(this);
        correcta.setContentDescription("Marcar como respuesta correcta");
        correcta.setChecked(borrador.correcta);
        correcta.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.rgb(179, 38, 30), Color.rgb(117, 117, 117)}));
        fila.addView(correcta, new LinearLayout.LayoutParams(dp(48), dp(48)));

        Button quitar = new Button(this);
        quitar.setText("Quitar");
        quitar.setTextSize(11);
        quitar.setOnClickListener(v -> {
            if (camposOpcion.size() <= 2) {
                Toast.makeText(this, "Agrega al menos 2 respuestas", Toast.LENGTH_SHORT).show();
                return;
            }
            int posicion = filasOpciones.indexOf(fila);
            if (posicion >= 0) {
                contenedor.removeView(fila);
                camposOpcion.remove(posicion);
                marcasCorrectas.remove(posicion);
                filasOpciones.remove(posicion);
                botonesQuitar.remove(posicion);
                actualizarFilasOpcion(camposOpcion, botonesQuitar);
            }
        });
        fila.addView(quitar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)));

        camposOpcion.add(respuesta);
        marcasCorrectas.add(correcta);
        filasOpciones.add(fila);
        botonesQuitar.add(quitar);
        contenedor.addView(fila);
        actualizarFilasOpcion(camposOpcion, botonesQuitar);
    }

    private void actualizarFilasOpcion(List<EditText> respuestas, List<Button> botonesQuitar) {
        int cantidad = respuestas.size();
        for (int i = 0; i < cantidad; i++) {
            respuestas.get(i).setHint("Respuesta " + (i + 1));
            botonesQuitar.get(i).setVisibility(cantidad <= 2 ? View.GONE : View.VISIBLE);
        }
    }

    private Formulario.Pregunta construirPregunta(String enunciado, List<String> opcionesTexto,
                                                   List<Boolean> correctas, String puntajeTexto,
                                                   String explicacion) {
        String preguntaTexto = enunciado.trim();
        if (preguntaTexto.length() < 3 || preguntaTexto.length() > 1000) {
            throw new IllegalArgumentException("El enunciado debe tener entre 3 y 1000 caracteres");
        }
        if (opcionesTexto.size() < 2 || opcionesTexto.size() > 6) {
            throw new IllegalArgumentException("Agrega entre 2 y 6 respuestas");
        }
        if (correctas.size() != opcionesTexto.size()
                || correctas.stream().noneMatch(Boolean.TRUE::equals)) {
            throw new IllegalArgumentException("Marca al menos una respuesta correcta con su círculo");
        }
        double valor;
        try {
            valor = Double.parseDouble(puntajeTexto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El puntaje debe ser un número mayor a cero");
        }
        if (valor <= 0 || valor > 100) throw new IllegalArgumentException("El puntaje debe ser mayor a cero y máximo 100");

        Formulario.Pregunta pregunta = new Formulario.Pregunta();
        pregunta.enunciado = preguntaTexto;
        int cantidadCorrectas = 0;
        for (Boolean esCorrecta : correctas) if (Boolean.TRUE.equals(esCorrecta)) cantidadCorrectas++;
        pregunta.tipo = cantidadCorrectas > 1 ? "seleccion_multiple" : "seleccion_unica";
        pregunta.puntaje = valor;
        pregunta.explicacion = explicacion.trim();
        pregunta.opciones = new ArrayList<>();
        List<String> opcionesUnicas = new ArrayList<>();
        for (int i = 0; i < opcionesTexto.size(); i++) {
            String opcionTexto = opcionesTexto.get(i).trim();
            if (opcionTexto.isEmpty()) throw new IllegalArgumentException("No dejes opciones vacías");
            if (opcionTexto.length() > 300) throw new IllegalArgumentException("Cada opción admite máximo 300 caracteres");
            String opcionNormalizada = opcionTexto.toLowerCase(Locale.ROOT);
            if (opcionesUnicas.contains(opcionNormalizada)) {
                throw new IllegalArgumentException("No repitas respuestas en la misma pregunta");
            }
            opcionesUnicas.add(opcionNormalizada);
            Formulario.Opcion opcion = new Formulario.Opcion();
            opcion.texto = opcionTexto;
            opcion.esCorrecta = Boolean.TRUE.equals(correctas.get(i));
            pregunta.opciones.add(opcion);
        }
        return pregunta;
    }

    private void guardarFormulario(FormularioSolicitud solicitud, Formulario existente,
                                  boolean asignarDespues) {
        Call<Formulario> llamada = existente == null
                ? RetrofitClient.getApiService().crearFormulario(solicitud)
                : RetrofitClient.getApiService().actualizarFormulario(existente.id, solicitud);
        llamada.enqueue(new Callback<Formulario>() {
            @Override
            public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                if (response.isSuccessful()) {
                    if (existente == null) {
                        Toast.makeText(FormulariosActivity.this, "Evaluación creada", Toast.LENGTH_SHORT).show();
                        if (response.body() == null) {
                            limpiar("No se recibió la evaluación creada.");
                        } else {
                            asignarFormulario(response.body());
                        }
                    } else if (response.body() == null) {
                        limpiar("El servidor no devolvió la evaluación actualizada.");
                    } else if (asignarDespues) {
                        Toast.makeText(FormulariosActivity.this, "Cambios guardados", Toast.LENGTH_SHORT).show();
                        asignarFormulario(response.body());
                    } else {
                        cargarAsignacionesDocente();
                    }
                } else mostrarError(response);
            }

            @Override
            public void onFailure(Call<Formulario> call, Throwable t) { mostrarFallo(t); }
        });
    }

    private void generarConIa() {
        EditText prompt = campo("Describe el examen (mínimo 10 caracteres)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        new AlertDialog.Builder(this).setTitle("Generar con IA")
                .setMessage("La IA preparará las preguntas. Podrás revisarlas y editarlas antes de asignar la evaluación.")
                .setView(prompt).setNegativeButton("Cancelar", null)
                .setPositiveButton("Generar evaluación", (dialog, which) -> {
                    FormularioGenerarSolicitud solicitud = new FormularioGenerarSolicitud();
                    solicitud.docenteId = usuarioId;
                    solicitud.prompt = prompt.getText().toString().trim();
                    solicitud.guardar = true;
                    limpiar("Generando la evaluación con IA. Puede tardar hasta 90 segundos…");
                    RetrofitClient.getApiService().generarFormulario(solicitud)
                            .enqueue(new Callback<FormularioGenerado>() {
                                @Override
                                public void onResponse(Call<FormularioGenerado> call, Response<FormularioGenerado> response) {
                                    if (response.isSuccessful() && response.body() != null
                                            && response.body().formulario != null) {
                                        Toast.makeText(FormulariosActivity.this, "Evaluación generada; revísala antes de asignar", Toast.LENGTH_SHORT).show();
                                        cargarVistaCompleta(response.body().formulario.id);
                                    } else mostrarError(response);
                                }
                                @Override
                                public void onFailure(Call<FormularioGenerado> call, Throwable t) { mostrarFallo(t); }
                            });
                }).show();
    }

    private void cargarVistaCompleta(int formularioId) {
        limpiar("Cargando preguntas generadas…");
        RetrofitClient.getApiService().obtenerFormulario(formularioId, usuarioId)
                .enqueue(new Callback<Formulario>() {
                    @Override
                    public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        mostrarRevisionGenerada(response.body());
                    }

                    @Override
                    public void onFailure(Call<Formulario> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void mostrarRevisionGenerada(Formulario formulario) {
        mostrarVistaFormulario(formulario, true);
    }

    private void verEvaluacionAsignada(FormularioAsignacion asignacion) {
        limpiar("Cargando evaluación…");
        RetrofitClient.getApiService().obtenerFormulario(asignacion.formularioId, usuarioId)
                .enqueue(new Callback<Formulario>() {
                    @Override
                    public void onResponse(Call<Formulario> call, Response<Formulario> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        Formulario formulario = response.body();
                        mostrarVistaFormulario(formulario, false);
                    }

                    @Override
                    public void onFailure(Call<Formulario> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void mostrarVistaFormulario(Formulario formulario, boolean permitirAsignar) {
        View vista = getLayoutInflater().inflate(R.layout.dialog_vista_evaluacion, null, false);
        LinearLayout preguntasLayout = vista.findViewById(R.id.layoutContenidoVistaEvaluacion);
        LinearLayout acciones = vista.findViewById(R.id.layoutAccionesVistaEvaluacion);
        TextView etiqueta = vista.findViewById(R.id.tvEtiquetaVistaEvaluacion);
        etiqueta.setText(formulario.titulo);
        Button cerrar = vista.findViewById(R.id.btnCerrarVistaEvaluacion);
        Button editar = vista.findViewById(R.id.btnEditarVistaEvaluacion);
        Button asignar = vista.findViewById(R.id.btnAsignarVistaEvaluacion);

        etiqueta.setText(permitirAsignar ? "REVISAR ANTES DE ASIGNAR" : "VISTA DE EVALUACIÓN");
        acciones.setVisibility(permitirAsignar ? View.VISIBLE : View.GONE);

        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setOrientation(LinearLayout.VERTICAL);
        cabecera.setPadding(dp(20), dp(22), dp(20), dp(18));
        cabecera.setBackgroundColor(Color.WHITE);
        cabecera.setElevation(dp(1));
        TextView titulo = texto(formulario.titulo, 24, true);
        titulo.setTextColor(Color.rgb(32, 33, 36));
        cabecera.addView(titulo);

        if (formulario.descripcion != null && !formulario.descripcion.trim().isEmpty()) {
            TextView descripcion = texto(formulario.descripcion.trim(), 15, false);
            descripcion.setTextColor(Color.rgb(95, 99, 104));
            descripcion.setPadding(0, dp(8), 0, dp(4));
            cabecera.addView(descripcion);
        }

        int cantidad = formulario.preguntas == null ? 0 : formulario.preguntas.size();
        double puntajeTotal = 0;
        if (formulario.preguntas != null) {
            for (Formulario.Pregunta pregunta : formulario.preguntas) puntajeTotal += pregunta.puntaje;
        }
        TextView resumen = texto(cantidad + (cantidad == 1 ? " pregunta" : " preguntas")
                + "  ·  " + puntajeTotal + " puntos en total", 14, false);
        resumen.setTextColor(Color.rgb(142, 0, 0));
        resumen.setPadding(0, dp(12), 0, 0);
        cabecera.addView(resumen);
        MaterialCardView cabeceraCard = new MaterialCardView(this);
        cabeceraCard.setCardBackgroundColor(Color.WHITE);
        cabeceraCard.setRadius(dp(12));
        cabeceraCard.setCardElevation(dp(1));
        cabeceraCard.setStrokeColor(Color.rgb(218, 220, 224));
        cabeceraCard.setStrokeWidth(dp(1));
        cabeceraCard.addView(cabecera);
        preguntasLayout.addView(cabeceraCard);

        if (permitirAsignar) {
            TextView avisoDocente = texto("Las respuestas correctas aparecen marcadas para tu revisión.", 13, false);
            avisoDocente.setTextColor(Color.rgb(142, 0, 0));
            avisoDocente.setPadding(dp(4), dp(12), dp(4), dp(2));
            preguntasLayout.addView(avisoDocente);
        }

        if (formulario.preguntas == null || formulario.preguntas.isEmpty()) {
            TextView vacio = texto("Esta evaluación todavía no tiene preguntas.", 15, false);
            vacio.setPadding(dp(8), dp(20), dp(8), dp(20));
            preguntasLayout.addView(vacio);
        } else {
            for (int i = 0; i < formulario.preguntas.size(); i++) {
                Formulario.Pregunta pregunta = formulario.preguntas.get(i);
                View tarjeta = getLayoutInflater().inflate(R.layout.item_pregunta_vista, preguntasLayout, false);
                ((TextView) tarjeta.findViewById(R.id.tvNumeroPreguntaVista))
                        .setText("PREGUNTA " + (i + 1));
                ((TextView) tarjeta.findViewById(R.id.tvPuntajePreguntaVista))
                        .setText(pregunta.puntaje + (pregunta.puntaje == 1 ? " punto" : " puntos"));
                TextView enunciado = tarjeta.findViewById(R.id.tvEnunciadoPreguntaVista);
                enunciado.setText(pregunta.enunciado);

                LinearLayout opciones = tarjeta.findViewById(R.id.layoutOpcionesPreguntaVista);
                if (pregunta.opciones != null) {
                    boolean multiple = "seleccion_multiple".equals(pregunta.tipo);
                    TextView instruccion = texto(multiple
                            ? "Selecciona todas las opciones correctas"
                            : "Selecciona una respuesta", 12, false);
                    instruccion.setTextColor(Color.rgb(95, 99, 104));
                    instruccion.setPadding(dp(2), 0, dp(2), dp(6));
                    opciones.addView(instruccion);
                    for (Formulario.Opcion opcion : pregunta.opciones) {
                        boolean correcta = Boolean.TRUE.equals(opcion.esCorrecta);
                        CompoundButton opcionView = multiple
                                ? new CheckBox(this) : new RadioButton(this);
                        opcionView.setText(opcion.texto);
                        opcionView.setTextSize(15);
                        opcionView.setTextColor(correcta
                                ? Color.rgb(39, 93, 56) : Color.rgb(60, 64, 67));
                        opcionView.setPadding(dp(10), dp(9), dp(10), dp(9));
                        opcionView.setButtonTintList(new ColorStateList(
                                new int[][]{
                                        new int[]{android.R.attr.state_checked},
                                        new int[]{}
                                },
                                new int[]{
                                        Color.rgb(24, 128, 56),
                                        Color.rgb(154, 160, 166)
                                }));
                        opcionView.setChecked(correcta);
                        opcionView.setClickable(false);
                        opcionView.setFocusable(false);
                        LinearLayout.LayoutParams opcionParams = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        opcionParams.bottomMargin = dp(4);
                        opcionView.setLayoutParams(opcionParams);
                        GradientDrawable fondoOpcion = new GradientDrawable();
                        fondoOpcion.setColor(correcta ? Color.rgb(237, 247, 239) : Color.WHITE);
                        fondoOpcion.setCornerRadius(dp(10));
                        fondoOpcion.setStroke(dp(1), correcta
                                ? Color.rgb(168, 210, 177) : Color.rgb(232, 234, 237));
                        opcionView.setBackground(fondoOpcion);
                        opciones.addView(opcionView);
                    }
                }

                TextView explicacion = tarjeta.findViewById(R.id.tvExplicacionPreguntaVista);
                if (pregunta.explicacion != null && !pregunta.explicacion.trim().isEmpty()) {
                    explicacion.setText("Explicación: " + pregunta.explicacion.trim());
                    explicacion.setVisibility(View.VISIBLE);
                }
                preguntasLayout.addView(tarjeta);
            }
        }

        AlertDialog dialogo = new AlertDialog.Builder(this).setView(vista).create();
        cerrar.setOnClickListener(v -> dialogo.dismiss());
        editar.setOnClickListener(v -> {
            dialogo.dismiss();
            editarFormulario(formulario, true);
        });
        asignar.setOnClickListener(v -> {
            dialogo.dismiss();
            asignarFormulario(formulario);
        });
        dialogo.setOnShowListener(d -> {
            Window window = dialogo.getWindow();
            if (window != null) {
                window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT);
                window.setBackgroundDrawableResource(android.R.color.transparent);
            }
        });
        dialogo.show();
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void editarEvaluacionAsignada(FormularioAsignacion asignacion) {
        if (asignacion.totalEnvios != null && asignacion.totalEnvios > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("No se puede editar")
                    .setMessage("Esta evaluación ya tiene respuestas de estudiantes. Para conservar sus resultados, crea una evaluación nueva.")
                    .setPositiveButton("Entendido", null)
                    .show();
            return;
        }
        Formulario formulario = new Formulario();
        formulario.id = asignacion.formularioId;
        editarFormulario(formulario);
    }

    private void desactivarFormulario(Formulario formulario) {
        FormularioPublicarSolicitud solicitud = new FormularioPublicarSolicitud();
        solicitud.docenteId = usuarioId;
        RetrofitClient.getApiService().eliminarFormulario(formulario.id, solicitud)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (response.isSuccessful()) cargarBanco();
                        else mostrarError(response);
                    }
                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void asignarFormulario(Formulario formulario) {
        Toast.makeText(this, "Cargando cortes del curso…", Toast.LENGTH_SHORT).show();
        RetrofitClient.getApiService().obtenerOrganizacion(cursoId)
                .enqueue(new Callback<Organizacion>() {
                    @Override
                    public void onResponse(Call<Organizacion> call, Response<Organizacion> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        List<Corte> cortes = response.body().getCortes();
                        if (cortes == null || cortes.isEmpty()) {
                            new AlertDialog.Builder(FormulariosActivity.this)
                                    .setTitle("No hay cortes configurados")
                                    .setMessage("Configura los tres cortes del curso antes de asignar el examen al GPA.")
                                    .setPositiveButton("Cerrar", null)
                                    .show();
                            return;
                        }
                        mostrarDialogoAsignacion(formulario, cortes);
                    }

                    @Override
                    public void onFailure(Call<Organizacion> call, Throwable t) {
                        mostrarFallo(t);
                    }
                });
    }

    private void mostrarDialogoAsignacion(Formulario formulario, List<Corte> cortes) {
        LinearLayout campos = campos();
        campos.addView(texto("Tipo de parte: Examen · Corte del GPA", 16, true));
        List<String> opcionesCortes = new ArrayList<>();
        for (Corte corte : cortes) {
            opcionesCortes.add("Corte " + corte.numero + " · " + corte.porcentaje + "% del GPA");
        }
        Spinner selectorCorte = new Spinner(this);
        selectorCorte.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, opcionesCortes));
        campos.addView(selectorCorte);

        TextView etiquetaPublicacion = texto("Cuándo mostrar la calificación", 16, true);
        campos.addView(etiquetaPublicacion);
        RadioGroup grupoPublicacion = new RadioGroup(this);
        RadioButton publicarDocente = new RadioButton(this);
        publicarDocente.setId(View.generateViewId());
        publicarDocente.setText("El docente la publica manualmente");
        RadioButton publicarAlEntregar = new RadioButton(this);
        publicarAlEntregar.setId(View.generateViewId());
        publicarAlEntregar.setText("Mostrar al estudiante al entregar");
        grupoPublicacion.addView(publicarDocente);
        grupoPublicacion.addView(publicarAlEntregar);
        publicarDocente.setChecked(true);
        campos.addView(grupoPublicacion);

        TextView etiquetaTiempo = texto("Tiempo para responder", 16, true);
        campos.addView(etiquetaTiempo);
        RadioGroup grupoDuracion = new RadioGroup(this);
        RadioButton conTiempo = new RadioButton(this);
        conTiempo.setId(View.generateViewId());
        conTiempo.setText("Con límite de tiempo");
        RadioButton sinLimite = new RadioButton(this);
        sinLimite.setId(View.generateViewId());
        sinLimite.setText("Sin límite de tiempo");
        grupoDuracion.addView(conTiempo);
        grupoDuracion.addView(sinLimite);
        conTiempo.setChecked(true);
        campos.addView(grupoDuracion);

        EditText duracion = campo("Duración en minutos (1–1440)", InputType.TYPE_CLASS_NUMBER);
        duracion.setText("60");
        campos.addView(duracion);

        TextView etiquetaDisponibilidad = texto("Disponibilidad de la evaluación", 16, true);
        campos.addView(etiquetaDisponibilidad);
        RadioGroup grupoDisponibilidad = new RadioGroup(this);
        RadioButton indefinida = new RadioButton(this);
        indefinida.setId(View.generateViewId());
        indefinida.setText("Disponible indefinidamente");
        RadioButton programada = new RadioButton(this);
        programada.setId(View.generateViewId());
        programada.setText("Programar apertura y cierre");
        grupoDisponibilidad.addView(indefinida);
        grupoDisponibilidad.addView(programada);
        indefinida.setChecked(true);
        campos.addView(grupoDisponibilidad);

        Calendar[] apertura = {null};
        Calendar[] cierre = {null};
        Button btnApertura = new Button(this);
        btnApertura.setText("Apertura: Sin programar");
        btnApertura.setOnClickListener(v ->
                seleccionarFechaHora(apertura, btnApertura, "Apertura", "Sin programar"));
        campos.addView(btnApertura);
        Button btnCierre = new Button(this);
        btnCierre.setText("Cierre: Sin fecha límite");
        btnCierre.setOnClickListener(v ->
                seleccionarFechaHora(cierre, btnCierre, "Cierre", "Sin fecha límite"));
        campos.addView(btnCierre);
        btnApertura.setVisibility(View.GONE);
        btnCierre.setVisibility(View.GONE);
        grupoDuracion.setOnCheckedChangeListener((group, checkedId) ->
                duracion.setVisibility(checkedId == conTiempo.getId() ? View.VISIBLE : View.GONE));
        grupoDisponibilidad.setOnCheckedChangeListener((group, checkedId) -> {
            boolean usarFechas = checkedId == programada.getId();
            btnApertura.setVisibility(usarFechas ? View.VISIBLE : View.GONE);
            btnCierre.setVisibility(usarFechas ? View.VISIBLE : View.GONE);
        });

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Asignar: " + formulario.titulo)
                .setMessage("Configura la publicación del resultado, el tiempo para responder y la disponibilidad.")
                .setView(campos)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Asignar", null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Integer minutos = null;
            if (conTiempo.isChecked()) {
                try {
                    minutos = Integer.parseInt(duracion.getText().toString().trim());
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "La duración debe ser de 1 a 1440 minutos", Toast.LENGTH_LONG).show();
                    return;
                }
                if (minutos < 1 || minutos > 1440) {
                    Toast.makeText(this, "La duración debe ser de 1 a 1440 minutos", Toast.LENGTH_LONG).show();
                    return;
                }
            }
            if (programada.isChecked() && (apertura[0] == null || cierre[0] == null)) {
                Toast.makeText(this, "Selecciona la fecha y hora de apertura y cierre, o elige disponibilidad indefinida", Toast.LENGTH_LONG).show();
                return;
            }
            Calendar fechaApertura = programada.isChecked() ? apertura[0] : null;
            Calendar fechaCierre = programada.isChecked() ? cierre[0] : null;
            if (fechaApertura != null && fechaCierre != null
                    && !fechaCierre.after(fechaApertura)) {
                Toast.makeText(this, "La hora de cierre debe ser posterior a la de apertura", Toast.LENGTH_LONG).show();
                return;
            }

            FormularioAsignacionSolicitud solicitud = new FormularioAsignacionSolicitud();
            solicitud.docenteId = usuarioId;
            solicitud.formularioId = formulario.id;
            solicitud.corteId = cortes.get(selectorCorte.getSelectedItemPosition()).id;
            solicitud.duracionMinutos = minutos;
            solicitud.revisionDocente = publicarDocente.isChecked();
            solicitud.fechaApertura = fechaApertura == null ? null
                    : FechaUtils.aIsoUtc(fechaApertura.getTime());
            solicitud.fechaCierre = fechaCierre == null ? null
                    : FechaUtils.aIsoUtc(fechaCierre.getTime());
            RetrofitClient.getApiService().asignarFormulario(cursoId, solicitud)
                    .enqueue(new Callback<FormularioAsignacion>() {
                        @Override
                        public void onResponse(Call<FormularioAsignacion> call, Response<FormularioAsignacion> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(FormulariosActivity.this, "Evaluación asignada", Toast.LENGTH_SHORT).show();
                                cargarAsignacionesDocente();
                            } else mostrarError(response);
                        }
                        @Override
                        public void onFailure(Call<FormularioAsignacion> call, Throwable t) { mostrarFallo(t); }
                    });
            dialogo.dismiss();
        }));
        dialogo.show();
    }

    private void seleccionarFechaHora(Calendar[] seleccion, Button boton, String etiqueta,
                                      String textoSinFecha) {
        Calendar base = seleccion[0] == null ? Calendar.getInstance() : seleccion[0];
        DatePickerDialog selectorFecha = new DatePickerDialog(this, (datePicker, year, month, day) ->
                new TimePickerDialog(this, (timePicker, hour, minute) -> {
                    Calendar fecha = Calendar.getInstance();
                    fecha.clear();
                    fecha.set(year, month, day, hour, minute, 0);
                    seleccion[0] = fecha;
                    String fechaVisible = new SimpleDateFormat(
                            "dd/MM/yyyy HH:mm", Locale.getDefault()).format(fecha.getTime());
                    boton.setText(etiqueta + ": " + fechaVisible);
                }, base.get(Calendar.HOUR_OF_DAY), base.get(Calendar.MINUTE), true).show(),
                base.get(Calendar.YEAR), base.get(Calendar.MONTH), base.get(Calendar.DAY_OF_MONTH)
        );
        selectorFecha.setButton(DialogInterface.BUTTON_NEUTRAL, "Quitar fecha", (dialog, which) -> {
            seleccion[0] = null;
            boton.setText(etiqueta + ": " + textoSinFecha);
        });
        selectorFecha.show();
    }

    private void cargarAsignacionesDocente() {
        cargarAsignaciones(true);
    }

    private void cargarAsignacionesEstudiante() {
        cargarAsignaciones(false);
    }

    private void cargarAsignaciones(boolean docente) {
        limpiar("Cargando evaluaciones…");
        if (llamadaActual != null) llamadaActual.cancel();
        progresoEvaluaciones.setVisibility(View.VISIBLE);
        Call<List<FormularioAsignacion>> llamada =
                RetrofitClient.getApiService().listarFormulariosCurso(cursoId, usuarioId);
        llamada.timeout().timeout(30, java.util.concurrent.TimeUnit.SECONDS);
        llamadaActual = llamada;
        llamada.enqueue(new Callback<List<FormularioAsignacion>>() {
            @Override
            public void onResponse(Call<List<FormularioAsignacion>> call, Response<List<FormularioAsignacion>> response) {
                if (isFinishing() || isDestroyed() || call.isCanceled()) return;
                progresoEvaluaciones.setVisibility(View.GONE);
                if (!response.isSuccessful() || response.body() == null) {
                    if (hayEvaluacionesCargadas()) {
                        Toast.makeText(FormulariosActivity.this,
                                ApiError.mensaje(FormulariosActivity.this, response), Toast.LENGTH_LONG).show();
                    } else {
                        mostrarError(response);
                    }
                    return;
                }
                limpiar(null);
                List<FormularioAsignacion> lista = response.body();
                if (lista.isEmpty()) contenido.addView(texto("No hay formularios asignados.", 15, false));
                for (FormularioAsignacion asignacion : lista) {
                    String detalle = docente
                            ? asignacion.estado + " · envíos: " + (asignacion.totalEnvios == null ? 0 : asignacion.totalEnvios)
                            + (Boolean.TRUE.equals(asignacion.resultadosPublicados)
                            ? " · notas visibles" : " · pendiente publicar")
                            : (Boolean.TRUE.equals(asignacion.enviado)
                            ? "Respondido" + (asignacion.nota == null ? "" : " · nota " + asignacion.nota + "/5")
                            : Boolean.TRUE.equals(asignacion.disponible) ? "Disponible" : "No disponible");
                    View item = getLayoutInflater().inflate(R.layout.item_evaluacion, contenido, false);
                    item.setTag(asignacion.formularioId);
                    TextView titulo = item.findViewById(R.id.tvEvaluacion);
                    titulo.setText(asignacion.titulo + "\n" + detalle);
                    LinearLayout acciones = item.findViewById(R.id.accionesEvaluacionDocente);
                    Button btnVer = item.findViewById(R.id.btnVerEvaluacion);
                    Button btnEditar = item.findViewById(R.id.btnEditarEvaluacion);
                    acciones.setVisibility(docente ? View.VISIBLE : View.GONE);
                    if (docente) {
                        btnVer.setOnClickListener(v -> verEvaluacionAsignada(asignacion));
                        btnEditar.setOnClickListener(v -> editarEvaluacionAsignada(asignacion));
                        titulo.setOnClickListener(v -> menuAsignacion(asignacion));
                    } else {
                        item.setOnClickListener(v -> abrirFormularioEstudiante(asignacion));
                    }
                    contenido.addView(item);
                }
            }
            @Override
            public void onFailure(Call<List<FormularioAsignacion>> call, Throwable t) {
                if (call.isCanceled()) return;
                progresoEvaluaciones.setVisibility(View.GONE);
                if (hayEvaluacionesCargadas()) {
                    Toast.makeText(FormulariosActivity.this,
                            ApiError.fallo(FormulariosActivity.this, t), Toast.LENGTH_LONG).show();
                } else {
                    mostrarFallo(t);
                }
            }
        });
    }

    private boolean hayEvaluacionesCargadas() {
        for (int i = 0; i < contenido.getChildCount(); i++) {
            if (contenido.getChildAt(i).getTag() instanceof Integer) return true;
        }
        return false;
    }

    private void actualizarTituloEnLista(int asignacionId, String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) return;
        for (int i = 0; i < contenido.getChildCount(); i++) {
            View tarjeta = contenido.getChildAt(i);
            if (!(tarjeta.getTag() instanceof Integer)
                    || ((Integer) tarjeta.getTag()) != asignacionId) continue;
            TextView texto = tarjeta.findViewById(R.id.tvEvaluacion);
            if (texto == null) return;
            String actual = texto.getText().toString();
            int separador = actual.indexOf('\n');
            texto.setText(titulo + (separador >= 0 ? actual.substring(separador) : ""));
            return;
        }
    }

    private void menuAsignacion(FormularioAsignacion asignacion) {
        List<String> opciones = new ArrayList<>();
        opciones.add("Ver resultados");
        if (!Boolean.TRUE.equals(asignacion.resultadosPublicados)) opciones.add("Publicar notas a estudiantes");
        new AlertDialog.Builder(this).setTitle(asignacion.titulo)
                .setItems(opciones.toArray(new String[0]), (dialog, which) -> {
                    if ("Ver resultados".equals(opciones.get(which))) verResultados(asignacion);
                    else confirmarPublicarResultados(asignacion);
                }).show();
    }

    private void confirmarPublicarResultados(FormularioAsignacion asignacion) {
        if (asignacion.actividadId != null || asignacion.corteId != null) {
            new AlertDialog.Builder(this).setTitle("Publicar calificaciones")
                    .setMessage("Tipo de parte: Examen.\nAl publicar, los estudiantes podrán ver sus resultados y la nota se registrará en el corte seleccionado para el GPA.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Publicar", (dialog, which) -> publicarResultados(asignacion, null))
                    .show();
            return;
        }

        Toast.makeText(this, "Cargando cortes del curso…", Toast.LENGTH_SHORT).show();
        RetrofitClient.getApiService().obtenerOrganizacion(cursoId)
                .enqueue(new Callback<Organizacion>() {
                    @Override
                    public void onResponse(Call<Organizacion> call, Response<Organizacion> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        List<Corte> cortes = response.body().getCortes();
                        if (cortes == null || cortes.isEmpty()) {
                            new AlertDialog.Builder(FormulariosActivity.this)
                                    .setTitle("No hay cortes configurados")
                                    .setMessage("Configura los tres cortes del curso antes de publicar este examen para el GPA.")
                                    .setPositiveButton("Cerrar", null)
                                    .show();
                            return;
                        }
                        mostrarDialogoPublicarResultados(asignacion, cortes);
                    }

                    @Override
                    public void onFailure(Call<Organizacion> call, Throwable t) {
                        mostrarFallo(t);
                    }
                });
    }

    private void mostrarDialogoPublicarResultados(FormularioAsignacion asignacion, List<Corte> cortes) {
        LinearLayout panel = campos();
        panel.addView(texto("Tipo de parte: Examen\nSe registrará como actividad independiente y su nota contará para el GPA del corte seleccionado.", 15, false));

        List<String> opciones = new ArrayList<>();
        for (Corte corte : cortes) opciones.add("Corte " + corte.numero + " · " + corte.porcentaje + "% del GPA");
        Spinner selectorCorte = new Spinner(this);
        selectorCorte.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, opciones));
        panel.addView(selectorCorte);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Publicar calificaciones")
                .setView(panel)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Publicar", null)
                .create();
        dialogo.setOnShowListener(dialog -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    Corte corte = cortes.get(selectorCorte.getSelectedItemPosition());
                    publicarResultados(asignacion, corte.id);
                    dialogo.dismiss();
                }));
        dialogo.show();
    }

    private void verResultados(FormularioAsignacion asignacion) {
        limpiar("Cargando resultados…");
        RetrofitClient.getApiService().consultarResultados(asignacion.id, usuarioId)
                .enqueue(new Callback<FormularioResultadosCurso>() {
                    @Override
                    public void onResponse(Call<FormularioResultadosCurso> call,
                                           Response<FormularioResultadosCurso> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        FormularioResultadosCurso r = response.body();
                        String resumen = new StringBuilder("Enviaron: ").append(r.resumen.enviaron)
                                .append(" / ").append(r.resumen.totalInscritos)
                                .append("\nPendientes: ").append(r.resumen.sinEnviar)
                                .append("\nPromedio: ").append(r.resumen.promedioNota == null ? "—" : r.resumen.promedioNota)
                                .toString();
                        limpiar(null);
                        contenido.addView(texto(resumen, 16, false));
                        if (r.envios != null) {
                            for (FormularioResultadosCurso.Envio envio : r.envios) {
                                Button item = new Button(FormulariosActivity.this);
                                item.setText(envio.nombre + " " + envio.apellido + " · "
                                        + envio.nota + "/5 · Ver respuestas");
                                item.setOnClickListener(v -> consultarDetalleEnvio(asignacion.id, envio.envioId));
                                contenido.addView(item);
                            }
                        }
                    }
                    @Override
                    public void onFailure(Call<FormularioResultadosCurso> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void consultarDetalleEnvio(int asignacionId, int envioId) {
        RetrofitClient.getApiService().consultarEnvioFormulario(asignacionId, envioId, usuarioId)
                .enqueue(new Callback<FormularioResultado>() {
                    @Override
                    public void onResponse(Call<FormularioResultado> call, Response<FormularioResultado> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        FormularioResultado resultado = response.body();
                        StringBuilder detalle = new StringBuilder("Nota: ").append(resultado.nota)
                                .append(" / 5\nPuntos: ").append(resultado.puntosObtenidos)
                                .append(" / ").append(resultado.puntosTotales);
                        if (resultado.preguntas != null) {
                            for (FormularioResultado.PreguntaResultado pregunta : resultado.preguntas) {
                                detalle.append("\n\n").append(pregunta.orden).append(". ")
                                        .append(pregunta.enunciado)
                                        .append("\nPuntaje: ").append(pregunta.puntosObtenidos)
                                        .append(" / ").append(pregunta.puntaje);
                                if (pregunta.opciones != null) {
                                    for (Formulario.Opcion opcion : pregunta.opciones) {
                                        if (Boolean.TRUE.equals(opcion.seleccionada)) {
                                            detalle.append("\nRespuesta: ").append(opcion.texto);
                                        }
                                    }
                                }
                                if (pregunta.explicacion != null && !pregunta.explicacion.isEmpty()) {
                                    detalle.append("\n").append(pregunta.explicacion);
                                }
                            }
                        }
                        new AlertDialog.Builder(FormulariosActivity.this).setTitle("Detalle del envío")
                                .setMessage(detalle.toString()).setPositiveButton("Cerrar", null).show();
                    }

                    @Override
                    public void onFailure(Call<FormularioResultado> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void publicarResultados(FormularioAsignacion asignacion, Integer corteId) {
        FormularioPublicarSolicitud solicitud = new FormularioPublicarSolicitud();
        solicitud.docenteId = usuarioId;
        solicitud.corteId = corteId;
        RetrofitClient.getApiService().publicarResultados(asignacion.id, solicitud)
                .enqueue(new Callback<FormularioAsignacion>() {
                    @Override
                    public void onResponse(Call<FormularioAsignacion> call, Response<FormularioAsignacion> response) {
                        if (response.isSuccessful()) {
                            FormularioAsignacion publicada = response.body();
                            Toast.makeText(FormulariosActivity.this,
                                    "Resultados publicados" + (publicada != null
                                            && (publicada.actividadId != null || publicada.corteId != null)
                                            ? "; examen vinculado al GPA" : ""),
                                    Toast.LENGTH_LONG).show();
                            cargarAsignacionesDocente();
                        } else mostrarError(response);
                    }
                    @Override
                    public void onFailure(Call<FormularioAsignacion> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void abrirFormularioEstudiante(FormularioAsignacion asignacion) {
        if (Boolean.TRUE.equals(asignacion.enviado)) {
            abrirResultadoEstudiante(asignacion);
            return;
        }
        if (!Boolean.TRUE.equals(asignacion.disponible)) {
            Toast.makeText(this, Boolean.TRUE.equals(asignacion.tiempoAgotado)
                    ? "El tiempo para este examen ya venció" : "El examen no está disponible", Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(this, EvaluacionEstudianteActivity.class);
        intent.putExtra(EvaluacionEstudianteActivity.EXTRA_ASIGNACION_ID, asignacion.id);
        intent.putExtra(EvaluacionEstudianteActivity.EXTRA_TITULO, asignacion.titulo);
        actualizarEstudianteAlVolver = true;
        startActivity(intent);
    }

    private void abrirResultadoEstudiante(FormularioAsignacion asignacion) {
        Intent intent = new Intent(this, EvaluacionEstudianteActivity.class);
        intent.putExtra(EvaluacionEstudianteActivity.EXTRA_ASIGNACION_ID, asignacion.id);
        intent.putExtra(EvaluacionEstudianteActivity.EXTRA_TITULO, asignacion.titulo);
        intent.putExtra(EvaluacionEstudianteActivity.EXTRA_MOSTRAR_RESULTADO, true);
        actualizarEstudianteAlVolver = true;
        startActivity(intent);
    }

    private void consultarResultado(FormularioAsignacion asignacion) {
        RetrofitClient.getApiService().consultarMiResultado(asignacion.id, usuarioId)
                .enqueue(new Callback<FormularioResultado>() {
                    @Override
                    public void onResponse(Call<FormularioResultado> call, Response<FormularioResultado> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        FormularioResultado r = response.body();
                        String mensaje = Boolean.TRUE.equals(r.resultadosPublicados)
                                ? "Nota: " + r.nota + " / 5\nPuntos: " + r.puntosObtenidos + " / " + r.puntosTotales
                                : (r.aviso == null ? "El docente aún no publica los resultados." : r.aviso);
                        new AlertDialog.Builder(FormulariosActivity.this).setTitle(asignacion.titulo)
                                .setMessage(mensaje).setPositiveButton("Cerrar", null).show();
                    }
                    @Override
                    public void onFailure(Call<FormularioResultado> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private void iniciarIntento(FormularioIntento intento) {
        intentoActual = intento;
        preguntaActual = 0;
        respuestasActuales.clear();
        if (intento.preguntas == null || intento.preguntas.isEmpty()) {
            limpiar("El examen no contiene preguntas.");
            return;
        }
        for (int i = 0; i < intento.preguntas.size(); i++) respuestasActuales.add(new ArrayList<>());
        if (intento.temporizador != null && intento.temporizador.segundosRestantes > 0) {
            temporizador = new CountDownTimer(intento.temporizador.segundosRestantes * 1000L, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    if (textoTemporizador != null) {
                        textoTemporizador.setText("Tiempo restante: " + formatoTiempo(millisUntilFinished / 1000));
                    }
                }
                @Override
                public void onFinish() {
                    if (dialogoPregunta != null) {
                        dialogoPregunta.setOnCancelListener(null);
                        dialogoPregunta.dismiss();
                        dialogoPregunta = null;
                    }
                    new AlertDialog.Builder(FormulariosActivity.this)
                            .setTitle("Tiempo finalizado")
                            .setMessage("La evaluación se enviará con las respuestas que alcanzaste a guardar. No podrás continuar respondiendo.")
                            .setCancelable(false)
                            .setPositiveButton("Enviar respuestas", (dialog, which) -> enviarRespuestas())
                            .show();
                }
            }.start();
        }
        mostrarPregunta();
    }

    private void mostrarPregunta() {
        if (intentoActual == null || preguntaActual >= intentoActual.preguntas.size()) return;
        Formulario.Pregunta pregunta = intentoActual.preguntas.get(preguntaActual);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(32, 12, 32, 0);
        if (intentoActual.temporizador != null) {
            textoTemporizador = texto("Tiempo restante: " + formatoTiempo(
                    intentoActual.temporizador.segundosRestantes), 15, true);
            panel.addView(textoTemporizador);
        }
        panel.addView(texto((preguntaActual + 1) + "/" + intentoActual.preguntas.size()
                + " · " + pregunta.enunciado, 17, true));

        List<Integer> seleccionadas = respuestasActuales.get(preguntaActual);
        boolean multiple = "seleccion_multiple".equals(pregunta.tipo);
        if (multiple) {
            for (Formulario.Opcion opcion : pregunta.opciones) {
                CheckBox check = new CheckBox(this);
                check.setText(opcion.texto);
                check.setChecked(seleccionadas.contains(opcion.id));
                check.setOnCheckedChangeListener((button, checked) -> {
                    if (checked && !seleccionadas.contains(opcion.id)) seleccionadas.add(opcion.id);
                    if (!checked) seleccionadas.remove((Integer) opcion.id);
                });
                panel.addView(check);
            }
        } else {
            RadioGroup grupo = new RadioGroup(this);
            for (Formulario.Opcion opcion : pregunta.opciones) {
                android.widget.RadioButton radio = new android.widget.RadioButton(this);
                radio.setText(opcion.texto);
                radio.setId(View.generateViewId());
                radio.setTag(opcion.id);
                grupo.addView(radio);
                if (seleccionadas.contains(opcion.id)) grupo.check(radio.getId());
            }
            grupo.setOnCheckedChangeListener((g, checkedId) -> {
                android.widget.RadioButton radio = g.findViewById(checkedId);
                if (radio != null) {
                    seleccionadas.clear();
                    seleccionadas.add((Integer) radio.getTag());
                }
            });
            panel.addView(grupo);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(intentoActual.titulo).setView(panel)
                .setNegativeButton("Salir", (d, w) -> cancelarIntento())
                .setPositiveButton(preguntaActual + 1 == intentoActual.preguntas.size() ? "Enviar" : "Siguiente", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (seleccionadas.isEmpty()) {
                Toast.makeText(this, "Selecciona al menos una respuesta", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            if (preguntaActual + 1 == intentoActual.preguntas.size()) enviarRespuestas();
            else {
                preguntaActual++;
                mostrarPregunta();
            }
        }));
        dialog.setOnCancelListener(d -> cancelarIntento());
        dialogoPregunta = dialog;
        dialog.show();
    }

    private void cancelarIntento() {
        detenerTemporizador();
        intentoActual = null;
        textoTemporizador = null;
    }

    private void detenerTemporizador() {
        if (temporizador != null) {
            temporizador.cancel();
            temporizador = null;
        }
    }

    private String formatoTiempo(long segundos) {
        return String.format(Locale.getDefault(), "%02d:%02d", segundos / 60, segundos % 60);
    }

    private void enviarRespuestas() {
        FormularioEnvioSolicitud solicitud = new FormularioEnvioSolicitud();
        solicitud.estudianteId = usuarioId;
        solicitud.respuestas = new ArrayList<>();
        for (int i = 0; i < intentoActual.preguntas.size(); i++) {
            List<Integer> seleccionadas = respuestasActuales.get(i);
            if (seleccionadas.isEmpty()) continue;
            FormularioEnvioSolicitud.Respuesta respuesta = new FormularioEnvioSolicitud.Respuesta();
            respuesta.preguntaId = intentoActual.preguntas.get(i).id;
            respuesta.opcionIds = new ArrayList<>(seleccionadas);
            solicitud.respuestas.add(respuesta);
        }
        detenerTemporizador();
        textoTemporizador = null;
        int asignacionId = intentoActual.asignacionId;
        intentoActual = null;
        limpiar("Enviando respuestas…");
        RetrofitClient.getApiService().enviarFormulario(asignacionId, solicitud)
                .enqueue(new Callback<FormularioEnvioResultado>() {
                    @Override
                    public void onResponse(Call<FormularioEnvioResultado> call, Response<FormularioEnvioResultado> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            mostrarError(response);
                            return;
                        }
                        FormularioEnvioResultado resultado = response.body();
                        String mensaje = Boolean.TRUE.equals(resultado.resultadosPublicados)
                                ? "Respuestas recibidas.\nNota: " + resultado.nota + " / 5"
                                : (resultado.aviso == null ? resultado.mensaje : resultado.aviso);
                        new AlertDialog.Builder(FormulariosActivity.this).setTitle("Examen enviado")
                                .setMessage(mensaje).setPositiveButton("Aceptar", (d, w) -> cargarAsignacionesEstudiante()).show();
                    }
                    @Override
                    public void onFailure(Call<FormularioEnvioResultado> call, Throwable t) { mostrarFallo(t); }
                });
    }

    private LinearLayout campos() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 8, 32, 0);
        return layout;
    }

    private EditText campo(String hint, int inputType) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setInputType(inputType);
        return editText;
    }

    private String nullSiVacio(String valor) {
        String limpio = valor == null ? "" : valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }
}
