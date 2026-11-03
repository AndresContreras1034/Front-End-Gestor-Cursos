package com.example.backendcursos.models;

import com.google.gson.annotations.SerializedName;

/**
 * Respuesta de POST /matriculas. OJO: el backend devuelve la fila de SQLite tal cual
 * (snake_case), por eso se aceptan ambas variantes.
 */
public class MatriculaResponse {
    public Integer id;

    @SerializedName(value = "estudianteId", alternate = {"estudiante_id"})
    public Integer estudianteId;

    @SerializedName(value = "cursoId", alternate = {"curso_id"})
    public Integer cursoId;

    @SerializedName(value = "fechaInscripcion", alternate = {"fecha_inscripcion"})
    public String fechaInscripcion;

    public String estado;

    @SerializedName(value = "ofertaId", alternate = {"oferta_id"})
    public Integer ofertaId;

    @SerializedName(value = "matriculadoPor", alternate = {"matriculado_por"})
    public Integer matriculadoPor;

    public EstudianteResumen estudiante;
}
