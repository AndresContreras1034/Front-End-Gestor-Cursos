package com.example.backendcursos.api;

import com.example.backendcursos.models.Actividad;
import com.example.backendcursos.models.CalificacionRequest;
import com.example.backendcursos.models.CalificacionesResponse;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.CortesRequest;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.CursoRequest;
import com.example.backendcursos.models.DocenteIdRequest;
import com.example.backendcursos.models.Entrega;
import com.example.backendcursos.models.EntregaRequest;
import com.example.backendcursos.models.EntregasActividadResponse;
import com.example.backendcursos.models.Evaluacion;
import com.example.backendcursos.models.Formulario;
import com.example.backendcursos.models.FormularioAsignacion;
import com.example.backendcursos.models.FormularioIntento;
import com.example.backendcursos.models.FormularioResultado;
import com.example.backendcursos.models.FormularioResultadosCurso;
import com.example.backendcursos.models.FormularioGenerado;
import com.example.backendcursos.models.FormularioGenerarSolicitud;
import com.example.backendcursos.models.FormularioEnvioResultado;
import com.example.backendcursos.models.FormularioSolicitud;
import com.example.backendcursos.models.FormularioEnvioSolicitud;
import com.example.backendcursos.models.FormularioAsignacionSolicitud;
import com.example.backendcursos.models.FormularioPublicarSolicitud;
import com.example.backendcursos.models.Oferta;
import com.example.backendcursos.models.ProgresoCurso;
import com.example.backendcursos.models.EstadisticasCurso;
import com.example.backendcursos.models.EstadoRequest;
import com.example.backendcursos.models.Horario;
import com.example.backendcursos.models.HorariosRequest;
import com.example.backendcursos.models.Inscripcion;
import com.example.backendcursos.models.ListaEsperaPosicion;
import com.example.backendcursos.models.ListaEsperaRequest;
import com.example.backendcursos.models.ListaEsperaResponse;
import com.example.backendcursos.models.LoginRequest;
import com.example.backendcursos.models.LoginResponse;
import com.example.backendcursos.models.MatriculaLoteRequest;
import com.example.backendcursos.models.MatriculaLoteResponse;
import com.example.backendcursos.models.MatriculaRequest;
import com.example.backendcursos.models.MatriculaResponse;
import com.example.backendcursos.models.MatriculasResponse;
import com.example.backendcursos.models.MensajeResponse;
import com.example.backendcursos.models.Organizacion;
import com.example.backendcursos.models.Recurso;
import com.example.backendcursos.models.ResumenGpa;
import com.example.backendcursos.models.RetiroResponse;
import com.example.backendcursos.models.Sesion;
import com.example.backendcursos.models.Tematica;
import com.example.backendcursos.models.TematicaRequest;
import com.example.backendcursos.models.Usuario;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface ApiService {

    // ---- Auth ----

    @POST("auth/register")
    Call<Usuario> registrar(@Body Usuario usuario);

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest loginRequest);


    // ---- Usuario ----

    @GET("usuarios/{id}")
    Call<Usuario> obtenerPerfil(@Path("id") int id);

    @PUT("usuarios/{id}")
    Call<Usuario> actualizarPerfil(
            @Path("id") int id,
            @Body Usuario usuario
    );


    // ---- Cursos (existentes) ----

    @POST("cursos")
    Call<Curso> crearCurso(@Body Curso curso);

    @GET("cursos")
    Call<List<Curso>> listarCursos();

    @GET("cursos")
    Call<List<Curso>> buscarCursos(
            @Query("busqueda") String busqueda
    );

    @PUT("cursos/{id}")
    Call<Curso> actualizarCurso(
            @Path("id") int id,
            @Body Curso curso
    );


    // ---- Cursos: organizacion (NUEVO) ----

    /** Crea el curso con cortes, tematicas, horario y ubicacion en una sola llamada. */
    @POST("cursos")
    Call<Curso> crearCursoCompleto(@Body CursoRequest request);

    /** Con docenteId el backend devuelve TODOS los cursos del docente (incluye borradores). */
    @GET("cursos")
    Call<List<Curso>> listarCursosDocente(@Query("docenteId") int docenteId);

    /** usuarioId: un borrador solo lo ve su docente. */
    @GET("cursos/{id}")
    Call<Curso> obtenerCurso(
            @Path("id") int id,
            @Query("usuarioId") int usuarioId
    );

    /**
     * PUT parcial con cuerpo JSON crudo: Gson omite los null y aqui necesitamos enviar
     * "cupoMaximo": null / "codigo": null de forma explicita (= quitar limite / codigo).
     */
    @PUT("cursos/{id}")
    Call<Curso> actualizarCursoJson(
            @Path("id") int id,
            @Body RequestBody cuerpoJson
    );

    @PATCH("cursos/{id}/estado")
    Call<Curso> cambiarEstadoCurso(
            @Path("id") int id,
            @Body EstadoRequest request
    );

    @GET("cursos/{cursoId}/organizacion")
    Call<Organizacion> obtenerOrganizacion(@Path("cursoId") int cursoId);

    @PUT("cursos/{cursoId}/cortes")
    Call<List<Corte>> actualizarCortes(
            @Path("cursoId") int cursoId,
            @Body CortesRequest request
    );

    @POST("cursos/{cursoId}/tematicas")
    Call<Tematica> crearTematica(
            @Path("cursoId") int cursoId,
            @Body TematicaRequest request
    );

    @PUT("cursos/{cursoId}/tematicas/{tematicaId}")
    Call<Tematica> actualizarTematica(
            @Path("cursoId") int cursoId,
            @Path("tematicaId") int tematicaId,
            @Body TematicaRequest request
    );

    @HTTP(method = "DELETE", path = "cursos/{cursoId}/tematicas/{tematicaId}", hasBody = true)
    Call<MensajeResponse> eliminarTematica(
            @Path("cursoId") int cursoId,
            @Path("tematicaId") int tematicaId,
            @Body DocenteIdRequest request
    );

    @PUT("cursos/{cursoId}/horarios")
    Call<List<Horario>> actualizarHorarios(
            @Path("cursoId") int cursoId,
            @Body HorariosRequest request
    );


    // ---- Matriculas y lista de espera (NUEVO) ----

    @GET("cursos/{cursoId}/matriculas")
    Call<MatriculasResponse> listarMatriculas(
            @Path("cursoId") int cursoId,
            @Query("docenteId") int docenteId
    );

    @POST("cursos/{cursoId}/matriculas")
    Call<MatriculaResponse> matricular(
            @Path("cursoId") int cursoId,
            @Body MatriculaRequest request
    );

    @POST("cursos/{cursoId}/matriculas/lote")
    Call<MatriculaLoteResponse> matricularLote(
            @Path("cursoId") int cursoId,
            @Body MatriculaLoteRequest request
    );

    @HTTP(method = "DELETE", path = "cursos/{cursoId}/matriculas/{inscripcionId}", hasBody = true)
    Call<RetiroResponse> retirarMatricula(
            @Path("cursoId") int cursoId,
            @Path("inscripcionId") int inscripcionId,
            @Body DocenteIdRequest request
    );

    @POST("cursos/{cursoId}/lista-espera")
    Call<ListaEsperaResponse> unirseListaEspera(
            @Path("cursoId") int cursoId,
            @Body ListaEsperaRequest request
    );

    @GET("cursos/{cursoId}/lista-espera")
    Call<ListaEsperaPosicion> posicionListaEspera(
            @Path("cursoId") int cursoId,
            @Query("estudianteId") int estudianteId
    );

    @HTTP(method = "DELETE", path = "cursos/{cursoId}/lista-espera", hasBody = true)
    Call<MensajeResponse> salirListaEspera(
            @Path("cursoId") int cursoId,
            @Body ListaEsperaRequest request
    );


    // ---- Calificaciones y GPA (NUEVO) ----

    @GET("cursos/{cursoId}/calificaciones")
    Call<CalificacionesResponse> listarCalificaciones(
            @Path("cursoId") int cursoId,
            @Query("estudianteId") int estudianteId
    );

    @GET("cursos/{cursoId}/calificaciones/resumen")
    Call<ResumenGpa> obtenerResumenGpa(
            @Path("cursoId") int cursoId,
            @Query("estudianteId") int estudianteId
    );

    // ---- Estadísticas, ofertas y evaluaciones ----

    @GET("cursos/{cursoId}/progreso")
    Call<ProgresoCurso> consultarProgreso(
            @Path("cursoId") int cursoId,
            @Query("estudianteId") int estudianteId
    );

    @GET("cursos/{cursoId}/estadisticas")
    Call<EstadisticasCurso> consultarEstadisticas(
            @Path("cursoId") int cursoId,
            @Query("docenteId") int docenteId
    );

    @GET("cursos/{cursoId}/ofertas")
    Call<List<Oferta>> listarOfertas(@Path("cursoId") int cursoId);

    @POST("cursos/{cursoId}/ofertas")
    Call<Oferta> crearOferta(@Path("cursoId") int cursoId, @Body Oferta oferta);

    @PUT("ofertas/{id}")
    Call<Oferta> actualizarOferta(@Path("id") int id, @Body Oferta oferta);

    @HTTP(method = "DELETE", path = "ofertas/{id}", hasBody = true)
    Call<ResponseBody> eliminarOferta(@Path("id") int id, @Body Oferta oferta);

    @GET("cursos/{cursoId}/evaluaciones")
    Call<List<Evaluacion>> listarEvaluaciones(@Path("cursoId") int cursoId);

    @POST("cursos/{cursoId}/evaluaciones")
    Call<Evaluacion> crearEvaluacion(@Path("cursoId") int cursoId, @Body Evaluacion evaluacion);

    @PUT("evaluaciones/{id}")
    Call<Evaluacion> actualizarEvaluacion(@Path("id") int id, @Body Evaluacion evaluacion);

    @HTTP(method = "DELETE", path = "evaluaciones/{id}", hasBody = true)
    Call<ResponseBody> eliminarEvaluacion(@Path("id") int id, @Body Evaluacion evaluacion);

    // ---- Banco de formularios y exámenes ----

    @POST("formularios")
    Call<Formulario> crearFormulario(@Body FormularioSolicitud solicitud);

    @GET("formularios")
    Call<List<Formulario>> listarFormularios(@Query("docenteId") int docenteId);

    @GET("formularios/{id}")
    Call<Formulario> obtenerFormulario(
            @Path("id") int id, @Query("docenteId") int docenteId
    );

    @GET("formularios/{id}/vista-previa")
    Call<Formulario> vistaPreviaFormulario(
            @Path("id") int id, @Query("docenteId") int docenteId
    );

    @PUT("formularios/{id}")
    Call<Formulario> actualizarFormulario(
            @Path("id") int id, @Body FormularioSolicitud solicitud
    );

    @HTTP(method = "DELETE", path = "formularios/{id}", hasBody = true)
    Call<ResponseBody> eliminarFormulario(
            @Path("id") int id, @Body FormularioPublicarSolicitud solicitud
    );

    @POST("formularios/generar-ia")
    Call<FormularioGenerado> generarFormulario(@Body FormularioGenerarSolicitud solicitud);

    @POST("cursos/{cursoId}/formularios")
    Call<FormularioAsignacion> asignarFormulario(
            @Path("cursoId") int cursoId, @Body FormularioAsignacionSolicitud solicitud
    );

    @GET("cursos/{cursoId}/formularios")
    Call<List<FormularioAsignacion>> listarFormulariosCurso(
            @Path("cursoId") int cursoId, @Query("usuarioId") int usuarioId
    );

    @GET("formulario-asignaciones/{id}/responder")
    Call<FormularioIntento> obtenerFormularioParaResponder(
            @Path("id") int asignacionId, @Query("estudianteId") int estudianteId
    );

    @POST("formulario-asignaciones/{id}/envios")
    Call<FormularioEnvioResultado> enviarFormulario(
            @Path("id") int asignacionId, @Body FormularioEnvioSolicitud solicitud
    );

    @GET("formulario-asignaciones/{id}/mi-resultado")
    Call<FormularioResultado> consultarMiResultado(
            @Path("id") int asignacionId, @Query("estudianteId") int estudianteId
    );

    @GET("formulario-asignaciones/{id}/resultados")
    Call<FormularioResultadosCurso> consultarResultados(
            @Path("id") int asignacionId, @Query("docenteId") int docenteId
    );

    @GET("formulario-asignaciones/{id}/resultados/{envioId}")
    Call<FormularioResultado> consultarEnvioFormulario(
            @Path("id") int asignacionId,
            @Path("envioId") int envioId,
            @Query("docenteId") int docenteId
    );

    @PATCH("formulario-asignaciones/{id}/publicar-resultados")
    Call<FormularioAsignacion> publicarResultados(
            @Path("id") int asignacionId, @Body FormularioPublicarSolicitud solicitud
    );


    // ---- Inscripciones ----

    @POST("inscripciones")
    Call<Inscripcion> inscribirse(
            @Body Inscripcion inscripcion
    );

    @GET("inscripciones/estudiante/{estudianteId}")
    Call<List<Inscripcion>> listarInscripciones(
            @Path("estudianteId") int estudianteId
    );


    // ---- Recursos ----

    @POST("recursos")
    Call<Recurso> publicarRecurso(
            @Body Recurso recurso
    );

    @GET("recursos/curso/{cursoId}")
    Call<List<Recurso>> listarRecursosPorCurso(
            @Path("cursoId") int cursoId,
            @Query("estudianteId") int estudianteId
    );

    @PUT("recursos/{id}")
    Call<Recurso> actualizarRecurso(
            @Path("id") int id,
            @Body Recurso recurso
    );

    @HTTP(method = "DELETE", path = "recursos/{id}", hasBody = true)
    Call<Void> eliminarRecurso(
            @Path("id") int id,
            @Body Map<String, Integer> body
    );

    @Streaming
    @GET("recursos/{id}/archivo")
    Call<ResponseBody> descargarArchivoRecurso(
            @Path("id") int id,
            @Query("usuarioId") int usuarioId
    );


    // ---- Actividades ----

    @POST("cursos/{cursoId}/actividades")
    Call<Actividad> crearActividad(
            @Path("cursoId") int cursoId,
            @Body Actividad actividad
    );

    @GET("cursos/{cursoId}/actividades")
    Call<List<Actividad>> listarActividades(
            @Path("cursoId") int cursoId,
            @Query("usuarioId") int usuarioId
    );


    // ---- Entregas de actividades ----

    @POST("cursos/{cursoId}/actividades/{actividadId}/entregas")
    Call<Entrega> entregarActividad(
            @Path("cursoId") int cursoId,
            @Path("actividadId") int actividadId,
            @Body EntregaRequest request
    );

    @GET("cursos/{cursoId}/actividades/{actividadId}/entregas")
    Call<EntregasActividadResponse> listarEntregas(
            @Path("cursoId") int cursoId,
            @Path("actividadId") int actividadId,
            @Query("docenteId") int docenteId
    );

    @Streaming
    @GET("cursos/{cursoId}/actividades/{actividadId}/entregas/{entregaId}/archivo")
    Call<ResponseBody> descargarArchivoEntrega(
            @Path("cursoId") int cursoId,
            @Path("actividadId") int actividadId,
            @Path("entregaId") int entregaId,
            @Query("docenteId") int docenteId,
            @Query("descargar") Boolean descargar
    );

    @PUT("cursos/{cursoId}/actividades/{actividadId}/entregas/{entregaId}/calificacion")
    Call<Entrega> calificarEntrega(
            @Path("cursoId") int cursoId,
            @Path("actividadId") int actividadId,
            @Path("entregaId") int entregaId,
            @Body CalificacionRequest request
    );


    // ---- Cronograma (sesiones del curso) ----

    @GET("cursos/{cursoId}/sesiones")
    Call<List<Sesion>> listarSesiones(
            @Path("cursoId") int cursoId
    );

    @POST("cursos/{cursoId}/sesiones")
    Call<Sesion> crearSesion(
            @Path("cursoId") int cursoId,
            @Body Sesion sesion
    );

    @PUT("sesiones/{id}")
    Call<Sesion> actualizarSesion(
            @Path("id") int id,
            @Body Sesion sesion
    );

    @HTTP(method = "DELETE", path = "sesiones/{id}", hasBody = true)
    Call<Void> eliminarSesion(
            @Path("id") int id,
            @Body Map<String, Integer> body
    );
}
