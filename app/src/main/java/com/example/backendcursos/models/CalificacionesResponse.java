package com.example.backendcursos.models;

import java.util.List;

public class CalificacionesResponse {
    public CursoInfo curso;
    public Integer totalCalificadas;
    public List<CalificacionItem> calificaciones;

    public static class CursoInfo {
        public Integer id;
        public String nombre;
    }
}
