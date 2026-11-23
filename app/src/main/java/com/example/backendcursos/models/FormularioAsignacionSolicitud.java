package com.example.backendcursos.models;

public class FormularioAsignacionSolicitud {
    public int docenteId;
    public int formularioId;
    public Integer corteId;
    public String fechaApertura;
    public String fechaCierre;
    public Integer duracionMinutos;
    public boolean revisionDocente = true;
    public String estado = "publicada";
}
