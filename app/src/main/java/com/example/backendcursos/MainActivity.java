package com.example.backendcursos;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.backendcursos.activities.DocenteActivity;
import com.example.backendcursos.activities.EstudianteActivity;
import com.example.backendcursos.activities.LoginActivity;
import com.example.backendcursos.utils.SessionManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        SessionManager sessionManager = new SessionManager(this);

        Class<?> destino;
        if (!sessionManager.haySesionActiva()) {
            destino = LoginActivity.class;
        } else if ("docente".equals(sessionManager.getRol())) {
            destino = DocenteActivity.class;
        } else if ("estudiante".equals(sessionManager.getRol())) {
            destino = EstudianteActivity.class;
        } else {
            destino = LoginActivity.class;
        }

        Intent intent = new Intent(MainActivity.this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}