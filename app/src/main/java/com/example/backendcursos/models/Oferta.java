package com.example.backendcursos.models;

public class Oferta {
    public int id;
    public int cursoId;
    public int docenteId;
    public int cupos;
    public String fechaApertura;
    public String fechaCierre;
    public String modalidad;

    @Override
    public String toString() {
        return modalidad + " — " + cupos + " cupos";
    }
}
