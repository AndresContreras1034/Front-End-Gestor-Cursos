package com.example.backendcursos.models;

import java.util.List;

public class MatriculaLoteResponse {
    public Integer totalMatriculados;
    public Integer totalOmitidos;
    public List<MatriculaResponse> matriculados;
    public List<Omitido> omitidos;

    public static class Omitido {
        public EstudianteRef referencia;
        public String motivo;
    }
}
