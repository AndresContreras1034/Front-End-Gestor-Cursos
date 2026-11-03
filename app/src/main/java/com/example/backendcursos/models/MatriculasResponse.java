package com.example.backendcursos.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * GET /cursos/{id}/matriculas (vista docente).
 * SUPUESTO: no recibi matricula.repository.js, asi que los campos de "inscritos" y
 * "listaEspera" son los mas probables; se aceptan alias snake_case. Verificar en etapa D.
 */
public class MatriculasResponse {
    public CursoRef curso;
    public Integer cupoMaximo;
    public Integer cuposDisponibles;
    public Integer totalInscritos;
    public List<Inscrito> inscritos;
    public List<EsperaItem> listaEspera;

    public static class Inscrito {
        /** id de la inscripcion (el que se usa en DELETE /matriculas/{id}). */
        @SerializedName(value = "id", alternate = {"inscripcionId"})
        public Integer id;
        @SerializedName(value = "estudianteId", alternate = {"estudiante_id"})
        public Integer estudianteId;
        public String nombre;
        public String apellido;
        public String email;
        @SerializedName(value = "fechaInscripcion", alternate = {"fecha_inscripcion"})
        public String fechaInscripcion;
        public String estado;
    }

    public static class EsperaItem {
        public Integer posicion;
        @SerializedName(value = "estudianteId", alternate = {"estudiante_id"})
        public Integer estudianteId;
        public String nombre;
        public String apellido;
        public String email;
        @SerializedName(value = "ofertaId", alternate = {"oferta_id"})
        public Integer ofertaId;
    }
}
