package com.example.backendcursos.models;

import com.google.gson.annotations.SerializedName;

/** Sesión del cronograma de un curso (backend: /cursos/{id}/sesiones y /sesiones/{id}). */
public class Sesion {
    private Integer id;

    @SerializedName(value = "cursoId", alternate = {"curso_id"})
    private Integer cursoId;

    private String titulo;
    private String descripcion;

    @SerializedName(value = "fechaInicio", alternate = {"fecha_inicio"})
    private String fechaInicio;

    @SerializedName(value = "fechaFin", alternate = {"fecha_fin"})
    private String fechaFin;

    private Integer orden;

    // Solo se envía al crear/editar/eliminar (el backend valida que sea el dueño del curso)
    private Integer docenteId;

    public Sesion() {}

    public Integer getId() { return id; }
    public Integer getCursoId() { return cursoId; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public String getFechaInicio() { return fechaInicio; }
    public String getFechaFin() { return fechaFin; }
    public Integer getOrden() { return orden; }

    public void setId(Integer id) { this.id = id; }
    public void setCursoId(Integer cursoId) { this.cursoId = cursoId; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setFechaInicio(String fechaInicio) { this.fechaInicio = fechaInicio; }
    public void setFechaFin(String fechaFin) { this.fechaFin = fechaFin; }
    public void setOrden(Integer orden) { this.orden = orden; }
    public void setDocenteId(Integer docenteId) { this.docenteId = docenteId; }
}