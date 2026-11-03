
package com.example.backendcursos.models;

public class Entrega {

    public Integer id;
    public Integer entregaId;
    public Integer actividadId;
    public Integer estudianteId;

    public String nombre;
    public String apellido;
    public String email;

    public String comentario;
    public String archivoNombre;
    public String archivoTipo;
    public Long archivoTamano;

    public String fechaEntrega;
    public Boolean esTardia;
    public String estado;

    public Double nota;
    public String retroalimentacion;
    public String fechaCalificacion;
}
