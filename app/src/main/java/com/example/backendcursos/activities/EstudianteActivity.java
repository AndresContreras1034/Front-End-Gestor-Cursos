package com.example.backendcursos.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.AdapterView;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.utils.SessionManager;

/** TOP-LEVEL: pantalla de entrada del estudiante con la lista de opciones. */
public class EstudianteActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_estudiante);

        SessionManager sessionManager = new SessionManager(this);

        AdapterView.OnItemClickListener itemClickListener = (listView, itemView, position, id) -> {
            Class<?> destino;
            switch (position) {
                case 0: destino = CursoDisponiblesActivity.class; break;
                case 1: destino = MisCursosActivity.class; break;
                case 2: destino = CalendarioActivity.class; break;
                case 3: destino = PerfilActivity.class; break;
                default: return;
            }
            startActivity(new Intent(EstudianteActivity.this, destino));
        };

        ListView listOpciones = findViewById(R.id.list_opciones_estudiante);
        listOpciones.setOnItemClickListener(itemClickListener);

        findViewById(R.id.btnMisCalificaciones).setOnClickListener(v ->
                startActivity(new Intent(this, MisCalificacionesActivity.class)));

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            sessionManager.cerrarSesion();
            startActivity(new Intent(EstudianteActivity.this, LoginActivity.class));
            finish();
        });
    }
}
