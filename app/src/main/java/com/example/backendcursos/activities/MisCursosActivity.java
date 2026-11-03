package com.example.backendcursos.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Inscripcion;
import com.example.backendcursos.repositories.InscripcionRepository;
import com.example.backendcursos.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** CATEGORY: lista de cursos en los que el estudiante está inscrito. */
public class MisCursosActivity extends AppCompatActivity {

    private final List<Inscripcion> inscripciones = new ArrayList<>();
    private ArrayAdapter<Inscripcion> adapter;
    private InscripcionRepository inscripcionRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mis_cursos);

        findViewById(R.id.btnAtras).setOnClickListener(v -> finish());

        inscripcionRepository = new InscripcionRepository();
        sessionManager = new SessionManager(this);

        adapter = new ArrayAdapter<Inscripcion>(
                this,
                android.R.layout.simple_list_item_2,
                android.R.id.text1,
                inscripciones
        ) {
            @Override
            public android.view.View getView(
                    int position,
                    android.view.View convertView,
                    android.view.ViewGroup parent) {
                android.view.View fila = super.getView(position, convertView, parent);
                Inscripcion inscripcion = getItem(position);
                TextView nombreCurso = fila.findViewById(android.R.id.text1);
                TextView accionCurso = fila.findViewById(android.R.id.text2);

                nombreCurso.setText(inscripcion != null
                        ? inscripcion.toString() : "Curso");
                accionCurso.setText("Toca para entrar al curso y ver sus actividades");
                return fila;
            }
        };

        ListView listMisCursos = findViewById(R.id.list_mis_cursos);
        listMisCursos.setEmptyView(findViewById(R.id.tvVacio));
        listMisCursos.setAdapter(adapter);

        AdapterView.OnItemClickListener itemClickListener = (parent, view, position, id) -> {
            Inscripcion seleccionada = inscripciones.get(position);
            Intent intent = new Intent(MisCursosActivity.this, CursoDetalleActivity.class);
            intent.putExtra(CursoDetalleActivity.EXTRA_CURSO_ID, seleccionada.getCursoId());
            intent.putExtra(CursoDetalleActivity.EXTRA_NOMBRE_CURSO, seleccionada.getNombre());
            startActivity(intent);
        };
        listMisCursos.setOnItemClickListener(itemClickListener);

        cargarMisCursos();
    }

    private void cargarMisCursos() {
        int estudianteId = sessionManager.getUsuarioId();

        inscripcionRepository.listarInscripciones(estudianteId).enqueue(new Callback<List<Inscripcion>>() {
            @Override
            public void onResponse(Call<List<Inscripcion>> call, Response<List<Inscripcion>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(MisCursosActivity.this, "No se pudieron consultar tus cursos", Toast.LENGTH_SHORT).show();
                    return;
                }
                inscripciones.clear();
                inscripciones.addAll(response.body());
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(Call<List<Inscripcion>> call, Throwable t) {
                Toast.makeText(MisCursosActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
