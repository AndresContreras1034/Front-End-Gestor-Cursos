package com.example.backendcursos.models;

import java.util.ArrayList;
import java.util.List;

/** Tematica del curso. "cortes" = numeros de corte (1-3) donde aparece. */
public class Tematica {
    public Integer id;
    public Integer cursoId;
    public String nombre;
    public String descripcion;
    public List<Integer> cortes = new ArrayList<>();

    public Tematica() {}

    public Tematica(String nombre, List<Integer> cortes) {
        this.nombre = nombre;
        this.cortes = cortes;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
}
