package com.example.backendcursos.models;

import java.util.List;

public class MatriculaLoteRequest {
    public int docenteId;
    public Integer ofertaId;
    public List<EstudianteRef> estudiantes;

    public MatriculaLoteRequest(int docenteId, List<EstudianteRef> estudiantes) {
        this.docenteId = docenteId;
        this.estudiantes = estudiantes;
    }
}
