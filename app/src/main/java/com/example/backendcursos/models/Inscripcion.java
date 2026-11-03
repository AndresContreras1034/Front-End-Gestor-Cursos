package com.example.backendcursos.models;

public class Inscripcion {
    private int id;
    private int estudianteId;
    private int cursoId;
    private String nombre;
    private String descripcion;
    private String imagenCurso;
    private String fechaInscripcion;
    private String estado;
    private Integer ofertaId;

    public Inscripcion() {}

    public Inscripcion(int estudianteId, int cursoId) {
        this.estudianteId = estudianteId;
        this.cursoId = cursoId;
    }

    public Inscripcion(int estudianteId, int cursoId, Integer ofertaId) {
        this(estudianteId, cursoId);
        this.ofertaId = ofertaId;
    }

    public int getId() { return id; }
    public int getEstudianteId() { return estudianteId; }
    public int getCursoId() { return cursoId; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getImagenCurso() { return imagenCurso; }
    public String getFechaInscripcion() { return fechaInscripcion; }
    public String getEstado() { return estado; }

    public void setId(int id) { this.id = id; }
    public void setEstudianteId(int estudianteId) { this.estudianteId = estudianteId; }
    public void setCursoId(int cursoId) { this.cursoId = cursoId; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setImagenCurso(String imagenCurso) { this.imagenCurso = imagenCurso; }
    public void setFechaInscripcion(String fechaInscripcion) { this.fechaInscripcion = fechaInscripcion; }
    public void setEstado(String estado) { this.estado = estado; }

    @Override
    public String toString() {
        return nombre != null ? nombre : "Curso " + cursoId;
    }
}
