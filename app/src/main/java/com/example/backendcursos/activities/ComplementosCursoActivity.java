package com.example.backendcursos.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ComplementosCursoActivity extends AppCompatActivity {
    public static final String EXTRA_CURSO_ID = "cursoId";
    public static final String EXTRA_NOMBRE_CURSO = "nombreCurso";
    public static final String EXTRA_ABRIR_EVALUACIONES = "abrirEvaluaciones";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int cursoId = getIntent().getIntExtra(EXTRA_CURSO_ID, -1);
        if (cursoId <= 0) {
            Toast.makeText(this, "Curso inválido", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Intent intent = new Intent(this, FormulariosActivity.class);
        intent.putExtra(EXTRA_CURSO_ID, cursoId);
        intent.putExtra(EXTRA_NOMBRE_CURSO, getIntent().getStringExtra(EXTRA_NOMBRE_CURSO));
        startActivity(intent);
        finish();
    }
}
