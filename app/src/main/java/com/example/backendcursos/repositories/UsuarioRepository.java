package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.LoginRequest;
import com.example.backendcursos.models.LoginResponse;
import com.example.backendcursos.models.Usuario;

import retrofit2.Call;

public class UsuarioRepository {

    private final ApiService apiService;

    public UsuarioRepository() {
        this.apiService = RetrofitClient.getApiService();
    }

    public Call<Usuario> registrar(Usuario usuario) {
        return apiService.registrar(usuario);
    }

    public Call<LoginResponse> login(String email, String password) {
        LoginRequest request = new LoginRequest(email, password);
        return apiService.login(request);
    }

    public Call<Usuario> obtenerPerfil(int id) {
        return apiService.obtenerPerfil(id);
    }

    public Call<Usuario> actualizarPerfil(int id, Usuario usuario) {
        return apiService.actualizarPerfil(id, usuario);
    }
}