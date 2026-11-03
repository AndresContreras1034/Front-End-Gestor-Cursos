package com.example.backendcursos.repositories;

import com.example.backendcursos.api.ApiService;
import com.example.backendcursos.api.RetrofitClient;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.CortesRequest;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.CursoRequest;
import com.example.backendcursos.models.DocenteIdRequest;
import com.example.backendcursos.models.EstadoRequest;
import com.example.backendcursos.models.Horario;
import com.example.backendcursos.models.HorariosRequest;
import com.example.backendcursos.models.MensajeResponse;
import com.example.backendcursos.models.Organizacion;
import com.example.backendcursos.models.Tematica;
import com.example.backendcursos.models.TematicaRequest;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

/** Curso con organizacion (cortes, tematicas, horario, ubicacion, estado). */
public class CursoGestionRepository {

    private final ApiService api = RetrofitClient.getApiService();

    public Call<Curso> obtenerCurso(int cursoId, int usuarioId) {
        return api.obtenerCurso(cursoId, usuarioId);
    }

    public Call<List<Curso>> listarCursosDocente(int docenteId) {
        return api.listarCursosDocente(docenteId);
    }

    public Call<Curso> crearCurso(CursoRequest request) {
        return api.crearCursoCompleto(request);
    }

    /** PUT parcial: se envia exactamente el JSON dado (permite null explicitos). */
    public Call<Curso> actualizarCurso(int cursoId, JSONObject cambios) {
        RequestBody cuerpo = RequestBody.create(
                cambios.toString(), MediaType.get("application/json; charset=utf-8"));
        return api.actualizarCursoJson(cursoId, cuerpo);
    }

    public Call<Curso> cambiarEstado(int cursoId, int docenteId, String estado) {
        return api.cambiarEstadoCurso(cursoId, new EstadoRequest(docenteId, estado));
    }

    public Call<Organizacion> obtenerOrganizacion(int cursoId) {
        return api.obtenerOrganizacion(cursoId);
    }

    public Call<List<Corte>> actualizarCortes(int cursoId, int docenteId, List<Corte> cortes) {
        return api.actualizarCortes(cursoId, new CortesRequest(docenteId, cortes));
    }

    public Call<Tematica> crearTematica(int cursoId, TematicaRequest request) {
        return api.crearTematica(cursoId, request);
    }

    public Call<Tematica> actualizarTematica(int cursoId, int tematicaId, TematicaRequest request) {
        return api.actualizarTematica(cursoId, tematicaId, request);
    }

    public Call<MensajeResponse> eliminarTematica(int cursoId, int tematicaId, int docenteId) {
        return api.eliminarTematica(cursoId, tematicaId, new DocenteIdRequest(docenteId));
    }

    public Call<List<Horario>> actualizarHorarios(int cursoId, int docenteId, List<Horario> horarios) {
        return api.actualizarHorarios(cursoId, new HorariosRequest(docenteId, horarios));
    }
}
