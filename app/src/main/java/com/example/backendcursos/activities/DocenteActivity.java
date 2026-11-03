package com.example.backendcursos.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.utils.SessionManager;

/** Panel principal del docente (equivalente a EstudianteActivity). */
public class DocenteActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        // Protección: solo un docente con sesión activa puede ver este panel
        if (!sessionManager.haySesionActiva() || !"docente".equals(sessionManager.getRol())) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_docente);

        findViewById(R.id.btnAdministrarCursos).setOnClickListener(v ->
                abrirCursos(CursosActivity.MODO_ADMINISTRAR));

        findViewById(R.id.btnCalendario).setOnClickListener(v ->
                startActivity(new Intent(this, CalendarioActivity.class)));

        findViewById(R.id.btnVerPerfil).setOnClickListener(v ->
                startActivity(new Intent(this, PerfilActivity.class)));

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            sessionManager.cerrarSesion();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void abrirCursos(String modo) {
        Intent intent = new Intent(this, CursosActivity.class);
        intent.putExtra(CursosActivity.EXTRA_MODO, modo);
        startActivity(intent);
    }
}