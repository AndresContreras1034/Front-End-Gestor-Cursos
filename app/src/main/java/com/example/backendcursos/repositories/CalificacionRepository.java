package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.CalificacionesResponse;
import com.example.backendcursos.models.ResumenGpa;

import retrofit2.Call;

public class CalificacionRepository {
    private final ApiService apiService;

    public CalificacionRepository() {
        apiService = RetrofitClient.getApiService();
    }

    // HU-016
    public Call<CalificacionesResponse> calificaciones(int cursoId, int estudianteId) {
        return apiService.listarCalificaciones(cursoId, estudianteId);
    }

    // HU-017
    public Call<ResumenGpa> resumenGpa(int cursoId, int estudianteId) {
        return apiService.obtenerResumenGpa(cursoId, estudianteId);
    }
}
