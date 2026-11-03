package com.example.backendcursos.models;

import java.util.List;

public class FormularioEnvioSolicitud {
    public int estudianteId;
    public List<Respuesta> respuestas;

    public static class Respuesta {
        public int preguntaId;
        public List<Integer> opcionIds;
    }
}
