package com.example.backendcursos.models;

public class FormularioAsignacion {
    public int id;
    public int cursoId;
    public int formularioId;
    public Integer actividadId;
    public Integer corteId;
    public String titulo;
    public String descripcion;
    public String fechaApertura;
    public String fechaCierre;
    public int puntajeMaximo;
    public Integer duracionMinutos;
    public Boolean revisionDocente;
    public Boolean resultadosPublicados;
    public String estado;
    public Integer totalEnvios;
    public Integer segundosRestantes;
    public Boolean tiempoAgotado;
    public Boolean disponible;
    public Boolean enviado;
    public String fechaEnvio;
    public Double nota;

    @Override
    public String toString() {
        String estadoVista = Boolean.TRUE.equals(enviado) ? " · Respondido"
                : Boolean.TRUE.equals(disponible) ? " · Disponible"
                : Boolean.TRUE.equals(tiempoAgotado) ? " · Tiempo agotado"
                : " · No disponible";
        return titulo + estadoVista;
    }
}
