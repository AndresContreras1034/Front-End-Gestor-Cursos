
package com.example.backendcursos.models;

public class EntregaRequest {

    public int estudianteId;
    public String archivo;
    public String archivoNombre;
    public String comentario;

    public EntregaRequest(
            int estudianteId,
            String archivo,
            String archivoNombre,
            String comentario
    ) {
        this.estudianteId = estudianteId;
        this.archivo = archivo;
        this.archivoNombre = archivoNombre;
        this.comentario = comentario;
    }
}
