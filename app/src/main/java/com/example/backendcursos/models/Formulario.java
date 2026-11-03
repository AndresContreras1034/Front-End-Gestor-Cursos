package com.example.backendcursos.models;

import java.util.List;

public class Formulario {
    public int id;
    public int docenteId;
    public String titulo;
    public String descripcion;
    public String origen;
    public List<Pregunta> preguntas;

    @Override
    public String toString() {
        return titulo;
    }

    public static class Pregunta {
        public int id;
        public int orden;
        public String enunciado;
        public String tipo;
        public double puntaje;
        public String explicacion;
        public List<Opcion> opciones;
    }

    public static class Opcion {
        public int id;
        public int orden;
        public String texto;
        public Boolean esCorrecta;
        public Boolean seleccionada;
    }
}
