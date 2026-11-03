package com.example.backendcursos.models;

import java.util.List;

public class FormularioIntento {
    public int asignacionId;
    public String titulo;
    public String descripcion;
    public String fechaCierre;
    public Temporizador temporizador;
    public int totalPreguntas;
    public List<Formulario.Pregunta> preguntas;

    public static class Temporizador {
        public int duracionMinutos;
        public String fechaInicio;
        public String fechaExpiracion;
        public int segundosRestantes;
    }
}
