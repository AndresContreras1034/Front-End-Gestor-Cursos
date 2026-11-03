package com.example.backendcursos.api;

import com.example.backendcursos.models.Curso;
import com.google.gson.JsonObject;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Endpoints de las etapas C y D (detalle, estado, matrículas y lista de espera). */
public interface CursoDetalleApi {

    // ---- Detalle y estado ----
    @GET("cursos/{id}")
    Call<Curso> obtenerCurso(@Path("id") int id, @Query("usuarioId") int usuarioId);

    @PATCH("cursos/{id}/estado")
    Call<Curso> cambiarEstado(@Path("id") int id, @Body Map<String, Object> body);

    // ---- Matrículas (docente) ----
    @GET("cursos/{cursoId}/matriculas")
    Call<JsonObject> consultarMatriculas(@Path("cursoId") int cursoId,
                                         @Query("docenteId") int docenteId);

    @POST("cursos/{cursoId}/matriculas")
    Call<JsonObject> matricular(@Path("cursoId") int cursoId, @Body Map<String, Object> body);

    @POST("cursos/{cursoId}/matriculas/lote")
    Call<JsonObject> matricularLote(@Path("cursoId") int cursoId, @Body Map<String, Object> body);

    @HTTP(method = "DELETE", path = "cursos/{cursoId}/matriculas/{inscripcionId}", hasBody = true)
    Call<JsonObject> retirar(@Path("cursoId") int cursoId,
                             @Path("inscripcionId") int inscripcionId,
                             @Body Map<String, Object> body);

    // ---- Lista de espera (estudiante) ----
    @POST("cursos/{cursoId}/lista-espera")
    Call<JsonObject> unirseEspera(@Path("cursoId") int cursoId, @Body Map<String, Object> body);

    @GET("cursos/{cursoId}/lista-espera")
    Call<JsonObject> posicionEspera(@Path("cursoId") int cursoId,
                                    @Query("estudianteId") int estudianteId);

    @HTTP(method = "DELETE", path = "cursos/{cursoId}/lista-espera", hasBody = true)
    Call<JsonObject> salirEspera(@Path("cursoId") int cursoId, @Body Map<String, Object> body);
}
