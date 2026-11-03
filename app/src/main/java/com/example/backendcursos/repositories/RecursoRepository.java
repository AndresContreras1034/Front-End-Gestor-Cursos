package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Recurso;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;

public class RecursoRepository {
    private final ApiService apiService;

    public RecursoRepository() {
        this.apiService = RetrofitClient.getApiService();
    }

    public Call<Recurso> publicarRecurso(Recurso recurso) {
        return apiService.publicarRecurso(recurso);
    }

    // HU-009: usuarioId se envía como estudianteId (así lo exige el backend actual)
    public Call<List<Recurso>> listarRecursosPorCurso(int cursoId, int usuarioId) {
        return apiService.listarRecursosPorCurso(cursoId, usuarioId);
    }

    // Visor: bytes del archivo del recurso (se lee en un hilo aparte con execute())
    public Call<ResponseBody> descargarArchivo(int recursoId, int usuarioId) {
        return apiService.descargarArchivoRecurso(recursoId, usuarioId);
    }

    // HU-010
    public Call<Recurso> actualizarRecurso(int id, Recurso recurso) {
        return apiService.actualizarRecurso(id, recurso);
    }

    // HU-010
    public Call<Void> eliminarRecurso(int id, int docenteId) {
        Map<String, Integer> body = new HashMap<>();
        body.put("docenteId", docenteId);
        return apiService.eliminarRecurso(id, body);
    }
}