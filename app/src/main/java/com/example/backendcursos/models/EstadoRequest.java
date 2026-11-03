package com.example.backendcursos.models;

public class EstadoRequest {
    public int docenteId;
    public String estado;   // abierto | en_curso | finalizado

    public EstadoRequest(int docenteId, String estado) {
        this.docenteId = docenteId;
        this.estado = estado;
    }
}
