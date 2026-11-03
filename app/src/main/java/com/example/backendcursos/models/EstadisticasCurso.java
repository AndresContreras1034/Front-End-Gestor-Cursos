package com.example.backendcursos.models;

import java.util.List;
import java.util.Map;

public class EstadisticasCurso {
    public CursoRef curso;
    public int escala;
    public double notaAprobacion;
    public Resumen resumen;
    public Map<String, Integer> distribucionNotas;
    public List<ActividadEstadistica> porActividad;
    public List<EstudianteEstadistica> estudiantes;

    public static class CursoRef {
        public int id;
        public String nombre;
    }

    public static class Resumen {
        public int totalEstudiantes;
        public int totalActividades;
        public Double promedioGeneralCurso;
        public Double avancePromedio;
        public int aprobados;
        public int reprobados;
        public int sinCalificar;
    }

    public static class ActividadEstadistica {
        public int actividadId;
        public String titulo;
        public int entregas;
        public int sinEntregar;
        public double porcentajeEntrega;
        public int entregasTardias;
        public int calificadas;
        public Double promedio;
        public Double notaMaxima;
        public Double notaMinima;
    }

    public static class EstudianteEstadistica {
        public int estudianteId;
        public String nombre;
        public String apellido;
        public String email;
        public ProgresoCurso.Progreso progreso;
    }
}
