package com.example.backendcursos.models;

public class Evaluacion {
    public int id;
    public int cursoId;
    public int docenteId;
    public String titulo;
    public String descripcion;
    public String fechaLimite;
    public double puntajeMaximo;

    @Override
    public String toString() {
        return titulo + " · máximo " + puntajeMaximo;
    }
}
