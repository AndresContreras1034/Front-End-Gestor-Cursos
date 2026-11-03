package com.example.backendcursos.models;

/** Cuerpo minimo de los DELETE que solo piden docenteId. */
public class DocenteIdRequest {
    public int docenteId;

    public DocenteIdRequest(int docenteId) {
        this.docenteId = docenteId;
    }
}
