package com.example.backendcursos.models;

public class CalificacionItem {
    public Integer actividadId;
    public String titulo;
    public Integer cronogramaId;
    public Integer corteId;
    public Integer corteNumero;        // null si la actividad no tiene corte
    public Integer tematicaId;
    public String tematicaNombre;
    public Double puntajeMaximo;
    public Integer entregaId;
    public Double nota;
    public String retroalimentacion;
    public String fechaEntrega;
    public Boolean esTardia;
    public String fechaCalificacion;   // ISO UTC
}
