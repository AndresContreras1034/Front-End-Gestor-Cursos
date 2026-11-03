package com.example.backendcursos.models;

import java.util.List;

public class FormularioResultado {
    public boolean enviado;
    public boolean resultadosPublicados;
    public String fechaEnvio;
    public String aviso;
    public int envioId;
    public double nota;
    public double puntosObtenidos;
    public double puntosTotales;
    public List<PreguntaResultado> preguntas;

    public static class PreguntaResultado {
        public int preguntaId;
        public int orden;
        public String enunciado;
        public String tipo;
        public double puntaje;
        public double puntosObtenidos;
        public boolean esCorrecta;
        public String explicacion;
        public List<Formulario.Opcion> opciones;
    }
}
