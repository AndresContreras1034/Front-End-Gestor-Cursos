package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Sesion;

import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class CronogramaRepository {
    private final ApiService apiService;

    public CronogramaRepository() {
        apiService = RetrofitClient.getApiService();
    }

    public Call<List<Sesion>> listarSesiones(int cursoId) {
        return apiService.listarSesiones(cursoId);
    }

    public Call<Sesion> crearSesion(int cursoId, Sesion sesion) {
        return apiService.crearSesion(cursoId, sesion);
    }

    public Call<Sesion> actualizarSesion(int id, Sesion sesion) {
        return apiService.actualizarSesion(id, sesion);
    }

    public Call<Void> eliminarSesion(int id, Map<String, Integer> body) {
        return apiService.eliminarSesion(id, body);
    }
}