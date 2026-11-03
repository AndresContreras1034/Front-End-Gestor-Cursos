package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Curso;

import java.util.List;

import retrofit2.Call;

public class CursoRepository {
    private final ApiService apiService;

    public CursoRepository() {
        this.apiService = RetrofitClient.getApiService();
    }

    public Call<Curso> crearCurso(Curso curso) {
        return apiService.crearCurso(curso);
    }

    public Call<List<Curso>> listarCursos() {
        return apiService.listarCursos();
    }

    public Call<List<Curso>> buscarCursos(String busqueda) {
        return apiService.buscarCursos(busqueda);
    }

    public Call<Curso> actualizarCurso(int id, Curso curso) {
        return apiService.actualizarCurso(id, curso);
    }
}
