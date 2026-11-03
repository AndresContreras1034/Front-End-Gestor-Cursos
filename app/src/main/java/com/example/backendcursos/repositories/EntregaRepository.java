 package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.CalificacionRequest;
import com.example.backendcursos.models.Entrega;
import com.example.backendcursos.models.EntregaRequest;
import com.example.backendcursos.models.EntregasActividadResponse;

import okhttp3.ResponseBody;
import retrofit2.Call;

public class EntregaRepository {

    private final ApiService apiService;

    public EntregaRepository() {
        apiService = RetrofitClient.getApiService();
    }

    // Enviar una actividad como estudiante
    public Call<Entrega> entregarActividad(
            int cursoId,
            int actividadId,
            EntregaRequest request
    ) {
        return apiService.entregarActividad(
                cursoId,
                actividadId,
                request
        );
    }

    // Consultar entregas como docente
    public Call<EntregasActividadResponse> listarEntregas(
            int cursoId,
            int actividadId,
            int docenteId
    ) {
        return apiService.listarEntregas(
                cursoId,
                actividadId,
                docenteId
        );
    }

    // Obtener el archivo enviado por el estudiante
    public Call<ResponseBody> descargarArchivoEntrega(
            int cursoId,
            int actividadId,
            int entregaId,
            int docenteId,
            boolean descargar
    ) {
        return apiService.descargarArchivoEntrega(
                cursoId,
                actividadId,
                entregaId,
                docenteId,
                descargar
        );
    }

    // Registrar la nota y los comentarios del docente
    public Call<Entrega> calificarEntrega(
            int cursoId,
            int actividadId,
            int entregaId,
            CalificacionRequest request
    ) {
        return apiService.calificarEntrega(
                cursoId,
                actividadId,
                entregaId,
                request
        );
    }
}
