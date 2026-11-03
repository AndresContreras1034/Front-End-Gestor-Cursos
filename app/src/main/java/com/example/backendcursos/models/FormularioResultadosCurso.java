package com.example.backendcursos.models;

import java.util.List;

public class FormularioResultadosCurso {
    public FormularioAsignacion asignacion;
    public Resumen resumen;
    public List<Envio> envios;
    public List<EstudiantePendiente> sinEnviar;

    public static class Resumen {
        public int totalInscritos;
        public int enviaron;
        public int sinEnviar;
        public Double promedioNota;
    }

    public static class Envio {
        public int envioId;
        public int estudianteId;
        public String nombre;
        public String apellido;
        public String email;
        public String fechaEnvio;
        public double puntosObtenidos;
        public double puntosTotales;
        public double nota;
    }

    public static class EstudiantePendiente {
        public int estudianteId;
        public String nombre;
        public String apellido;
        public String email;
    }
}
