package com.example.backendcursos.repositories;

import com.example.backendcursos.api.CursoDetalleApi;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Curso;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;

public class CursoDetalleRepository {

    private final CursoDetalleApi api =
            RetrofitClient.getInstance().create(CursoDetalleApi.class);

    /** GET /cursos/{id}?usuarioId= (los borradores solo los ve su docente). */
    public Call<Curso> obtenerCurso(int cursoId, int usuarioId) {
        return api.obtenerCurso(cursoId, usuarioId);
    }

    /** PATCH /cursos/{id}/estado */
    public Call<Curso> cambiarEstado(int cursoId, int docenteId, String estado) {
        Map<String, Object> body = new HashMap<>();
        body.put("docenteId", docenteId);
        body.put("estado", estado);
        return api.cambiarEstado(cursoId, body);
    }
}
