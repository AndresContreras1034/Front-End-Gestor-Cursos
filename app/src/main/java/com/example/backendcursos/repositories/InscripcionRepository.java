package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Inscripcion;

import java.util.List;

import retrofit2.Call;

public class InscripcionRepository {
    private final ApiService apiService;

    public InscripcionRepository() {
        apiService = RetrofitClient.getApiService();
    }

    public Call<Inscripcion> inscribirse(int estudianteId, int cursoId) {
        return apiService.inscribirse(new Inscripcion(estudianteId, cursoId));
    }

    public Call<Inscripcion> inscribirse(int estudianteId, int cursoId, Integer ofertaId) {
        return apiService.inscribirse(new Inscripcion(estudianteId, cursoId, ofertaId));
    }

    public Call<List<Inscripcion>> listarInscripciones(int estudianteId) {
        return apiService.listarInscripciones(estudianteId);
    }
}
