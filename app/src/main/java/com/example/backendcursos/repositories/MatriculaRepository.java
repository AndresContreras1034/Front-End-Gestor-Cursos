package com.example.backendcursos.repositories;

import com.example.backendcursos.api.CursoDetalleApi;
import com.example.backendcursos.api.RetrofitClient;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/** Matrículas del docente y lista de espera del estudiante. */
public class MatriculaRepository {

    private final CursoDetalleApi api =
            RetrofitClient.getInstance().create(CursoDetalleApi.class);

    // ---- Docente ----

    public Call<JsonObject> consultarMatriculas(int cursoId, int docenteId) {
        return api.consultarMatriculas(cursoId, docenteId);
    }

    /** referencia: {"email": ...} | {"cedula": ...} | {"estudianteId": n}. */
    public Call<JsonObject> matricular(int cursoId, int docenteId, Map<String, Object> referencia) {
        Map<String, Object> body = new HashMap<>(referencia);
        body.put("docenteId", docenteId);
        return api.matricular(cursoId, body);
    }

    public Call<JsonObject> matricularLote(int cursoId, int docenteId,
                                           List<Map<String, Object>> estudiantes) {
        Map<String, Object> body = new HashMap<>();
        body.put("docenteId", docenteId);
        body.put("estudiantes", estudiantes);
        return api.matricularLote(cursoId, body);
    }

    public Call<JsonObject> retirar(int cursoId, int inscripcionId, int docenteId) {
        Map<String, Object> body = new HashMap<>();
        body.put("docenteId", docenteId);
        return api.retirar(cursoId, inscripcionId, body);
    }

    // ---- Estudiante ----

    public Call<JsonObject> unirseEspera(int cursoId, int estudianteId) {
        Map<String, Object> body = new HashMap<>();
        body.put("estudianteId", estudianteId);
        return api.unirseEspera(cursoId, body);
    }

    public Call<JsonObject> posicionEspera(int cursoId, int estudianteId) {
        return api.posicionEspera(cursoId, estudianteId);
    }

    public Call<JsonObject> salirEspera(int cursoId, int estudianteId) {
        Map<String, Object> body = new HashMap<>();
        body.put("estudianteId", estudianteId);
        return api.salirEspera(cursoId, body);
    }
}
