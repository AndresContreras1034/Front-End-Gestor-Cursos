package com.example.backendcursos.models;

import java.util.List;

public class TematicaRequest {
    public int docenteId;
    public String nombre;
    public String descripcion;     // null = no se envia (en PUT se conserva la actual)
    public List<Integer> cortes;

    public TematicaRequest(int docenteId, String nombre, List<Integer> cortes) {
        this.docenteId = docenteId;
        this.nombre = nombre;
        this.cortes = cortes;
    }
}
