
package com.example.backendcursos.models;

public class CalificacionRequest {

    public int docenteId;
    public double nota;
    public String retroalimentacion;

    public CalificacionRequest(
            int docenteId,
            double nota,
            String retroalimentacion
    ) {
        this.docenteId = docenteId;
        this.nota = nota;
        this.retroalimentacion = retroalimentacion;
    }
}
