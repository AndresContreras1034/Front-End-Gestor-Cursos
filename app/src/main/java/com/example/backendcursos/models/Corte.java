package com.example.backendcursos.models;

import java.util.List;

/** Corte academico (siempre 3, numerados 1-3). Fechas "YYYY-MM-DD". */
public class Corte {
    public Integer id;
    public Integer cursoId;
    public Integer numero;
    public String fechaInicio;
    public String fechaFin;
    public Double porcentaje;
    /** Solo viene en GET (organizacion / detalle). Gson lo omite si es null. */
    public List<Tematica> tematicas;

    public Corte() {}

    public Corte(int numero, String fechaInicio, String fechaFin, Double porcentaje) {
        this.numero = numero;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.porcentaje = porcentaje;
    }

    public Integer getId() { return id; }
    public Integer getNumero() { return numero; }
    public String getFechaInicio() { return fechaInicio; }
    public String getFechaFin() { return fechaFin; }
    public Double getPorcentaje() { return porcentaje; }
    public List<Tematica> getTematicas() { return tematicas; }
}
