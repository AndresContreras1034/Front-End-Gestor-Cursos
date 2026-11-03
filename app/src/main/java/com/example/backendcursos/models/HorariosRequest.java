package com.example.backendcursos.models;

import java.util.List;

public class HorariosRequest {
    public int docenteId;
    public List<Horario> horarios;

    public HorariosRequest(int docenteId, List<Horario> horarios) {
        this.docenteId = docenteId;
        this.horarios = horarios;
    }
}
