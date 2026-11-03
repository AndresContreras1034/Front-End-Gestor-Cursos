
package com.example.backendcursos.models;

import java.util.List;

public class EntregasActividadResponse {

    public ActividadInfo actividad;
    public Resumen resumen;
    public List<Entrega> entregaron;
    public List<Entrega> noEntregaron;

    public static class ActividadInfo {
        public Integer id;
        public String titulo;
        public String fechaLimite;
        public Double puntajeMaximo;
    }

    public static class Resumen {
        public Integer totalEstudiantes;
        public Integer entregaron;
        public Integer noEntregaron;
        public Integer pendientesDeRevision;
    }
}
