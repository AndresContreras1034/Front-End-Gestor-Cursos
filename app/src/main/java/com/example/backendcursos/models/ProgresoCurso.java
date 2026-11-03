package com.example.backendcursos.models;

import java.util.List;

public class ProgresoCurso {
    public CursoRef curso;
    public Progreso progreso;
    public List<DetalleActividad> detalleActividades;

    public static class CursoRef {
        public int id;
        public String nombre;
    }

    public static class Progreso {
        public Actividades actividades;
        public double porcentajeAvance;
        public Double promedioActividades;
        public Double promedioGeneral;
        public int escala;
    }

    public static class Actividades {
        public int total;
        public int entregadas;
        public int calificadas;
        public int pendientes;
        public int vencidasSinEntrega;
    }

    public static class DetalleActividad {
        public int actividadId;
        public String titulo;
        public String fechaLimite;
        public String estado;
        public Double nota;
        public double puntajeMaximo;
    }
}
