package com.example.backendcursos.models;

/** Sirve para POST y DELETE /cursos/{id}/lista-espera. */
public class ListaEsperaRequest {
    public int estudianteId;
    public Integer ofertaId;

    public ListaEsperaRequest(int estudianteId) {
        this.estudianteId = estudianteId;
    }
}
