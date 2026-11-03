package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Actividad;

import java.util.List;

import retrofit2.Call;

public class ActividadRepository {
    private final ApiService apiService;

    public ActividadRepository() {
        apiService = RetrofitClient.getApiService();
    }

    // HU-011
    public Call<Actividad> crearActividad(int cursoId, Actividad actividad) {
        return apiService.crearActividad(cursoId, actividad);
    }

    // HU-012
    public Call<List<Actividad>> listarActividades(int cursoId, int usuarioId) {
        return apiService.listarActividades(cursoId, usuarioId);
    }
}