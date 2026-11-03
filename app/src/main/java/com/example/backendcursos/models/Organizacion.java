package com.example.backendcursos.models;

import java.util.List;

public class Organizacion {
    public List<Corte> cortes;
    public List<Tematica> tematicas;
    public List<Horario> horarios;

    public List<Corte> getCortes() { return cortes; }
    public List<Tematica> getTematicas() { return tematicas; }
    public List<Horario> getHorarios() { return horarios; }
}
