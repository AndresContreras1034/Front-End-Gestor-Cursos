package com.example.backendcursos.models;

import java.util.List;

public class CortesRequest {
    public int docenteId;
    public List<Corte> cortes;

    public CortesRequest(int docenteId, List<Corte> cortes) {
        this.docenteId = docenteId;
        this.cortes = cortes;
    }
}
