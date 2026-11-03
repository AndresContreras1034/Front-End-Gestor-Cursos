package com.example.backendcursos.models;
public class Recurso {
    private int id;
    private int cursoId;
    private int docenteId;
    private String nombre;
    private String descripcion;
    private String enlace;
    private String archivo;
    private String archivoNombre;
    private String archivoTipo;
    private String fechaCreacion;
    public Recurso() {}
    // Constructor para publicar con enlace
    public Recurso(int cursoId, int docenteId, String nombre, String descripcion, String enlace) {
        this.cursoId = cursoId;
        this.docenteId = docenteId;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.enlace = enlace;
    }
    // Constructor para publicar con archivo (imagen/pdf/zip en base64)
    public Recurso(int cursoId, int docenteId, String nombre, String descripcion,
                   String archivo, String archivoNombre) {
        this.cursoId = cursoId;
        this.docenteId = docenteId;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.archivo = archivo;
        this.archivoNombre = archivoNombre;
    }
    public int getId() { return id; }
    public int getCursoId() { return cursoId; }
    public int getDocenteId() { return docenteId; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getEnlace() { return enlace; }
    public String getArchivo() { return archivo; }
    public String getArchivoNombre() { return archivoNombre; }
    public String getArchivoTipo() { return archivoTipo; }
    public String getFechaCreacion() { return fechaCreacion; }
    public void setId(int id) { this.id = id; }
    public void setCursoId(int cursoId) { this.cursoId = cursoId; }
    public void setDocenteId(int docenteId) { this.docenteId = docenteId; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setEnlace(String enlace) { this.enlace = enlace; }
    public void setArchivo(String archivo) { this.archivo = archivo; }
    public void setArchivoNombre(String archivoNombre) { this.archivoNombre = archivoNombre; }
    public void setArchivoTipo(String archivoTipo) { this.archivoTipo = archivoTipo; }
    public void setFechaCreacion(String fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    @Override
    public String toString() {
        boolean esArchivo = archivoNombre != null && !archivoNombre.isEmpty();
        return nombre + "\n" + (esArchivo ? "Archivo: " + archivoNombre : "Enlace: " + enlace);
    }
}