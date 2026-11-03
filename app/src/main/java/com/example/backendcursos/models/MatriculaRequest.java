package com.example.backendcursos.models;

public class MatriculaRequest {
    public int docenteId;
    public Integer estudianteId;
    public String email;
    public String cedula;
    public Integer ofertaId;

    public MatriculaRequest(int docenteId) {
        this.docenteId = docenteId;
    }
}
