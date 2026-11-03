package com.example.backendcursos.models;

import java.util.List;

public class ResumenGpa {
    public CursoInfo curso;
    public Integer escala;
    public Double notaMinima;
    public Integer actividadesCalificadas;
    public Integer totalActividades;
    public Boolean ponderado;                 // false = curso sin cortes
    public Double gpa;                        // null si aún no hay notas
    public Double porcentajeCalificado;       // null si ponderado == false
    public Double porcentajePendiente;        // null si ponderado == false
    public List<CorteResumen> cortes;         // OJO: "cortes", no "desglose"
    public Proyeccion proyeccion;             // null si no aplica
    public String estadoAcademico;            // sin_notas | aprobando | en_riesgo | reprobando
    public String mensaje;                    // solo cuando gpa == null

    public static class CursoInfo {
        public Integer id;
        public String nombre;
    }

    public static class CorteResumen {
        public Integer corteId;
        public Integer numero;
        public String fechaInicio;            // YYYY-MM-DD
        public String fechaFin;
        public Double porcentaje;
        public Double promedio;               // null si no hay notas en el corte
        public Integer actividadesCalificadas;
        public Integer totalActividades;
    }

    public static class Proyeccion {
        public Double notaNecesariaEnPendiente;
        public Boolean yaAprobado;
        public Boolean aunPuedeAprobar;
    }
}
