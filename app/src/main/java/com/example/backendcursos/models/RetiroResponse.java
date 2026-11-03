package com.example.backendcursos.models;

import java.util.List;

/** Respuesta de DELETE /matriculas/{id}: quien fue promovido desde la lista de espera. */
public class RetiroResponse {
    public MatriculaResponse inscripcion;
    public List<EstudianteResumen> promovidos;
}
