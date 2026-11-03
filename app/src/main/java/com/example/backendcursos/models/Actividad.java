package com.example.backendcursos.models;

/**
 * Modelo de actividad. Se usa para crear (HU-011) y para listar (HU-012).
 *
 * Todos los campos son wrappers (Integer, Double, Boolean) a proposito: Gson omite los null
 * al serializar, asi el POST solo envia lo que el backend espera y no manda ceros de mas
 * (por ejemplo puntajeMaximo = 0, que el backend rechazaria).
 */
public class Actividad {

    // ---- Campos comunes ----
    private Integer id;
    private Integer cursoId;
    private Integer cronogramaId;
    private String titulo;
    private String instrucciones;
    private String fechaLimite;
    private Double puntajeMaximo;
    private Boolean permiteEntregaTardia;
    private Boolean permiteReemplazoEntrega;

    // ---- Corte y tematica (se envian al crear, vienen al listar) ----
    private Integer corteId;
    private Integer tematicaId;

    // ---- Solo se envian al crear ----
    private Integer docenteId;

    // ---- Vista del docente ----
    private Integer creadorId;
    private String estado;            // borrador | publicada | cerrada
    private Integer totalEntregas;
    private String fechaCreacion;

    // ---- Vista del estudiante ----
    private String estadoActividad;   // publicada | cerrada
    private Boolean entregada;
    private String estadoEntrega;     // pendiente | vencida | entregada | calificada
    private String fechaEntrega;
    private Boolean entregaTardia;
    private Double nota;
    private Boolean puedeEntregar;
    private Boolean puedeReemplazar;

    public Actividad() {}

    // Constructor para crear una actividad (HU-011). No se envia cronogramaId (es opcional).
    public Actividad(int docenteId, String titulo, String instrucciones, String fechaLimite,
                     Double puntajeMaximo, Boolean permiteEntregaTardia) {
        this.docenteId = docenteId;
        this.titulo = titulo;
        this.instrucciones = instrucciones;
        this.fechaLimite = fechaLimite;
        this.puntajeMaximo = puntajeMaximo;
        this.permiteEntregaTardia = permiteEntregaTardia;
    }

    public Integer getId() { return id; }
    public Integer getCursoId() { return cursoId; }
    public Integer getCronogramaId() { return cronogramaId; }
    public String getTitulo() { return titulo; }
    public String getInstrucciones() { return instrucciones; }
    public String getFechaLimite() { return fechaLimite; }
    public Double getPuntajeMaximo() { return puntajeMaximo; }
    public Boolean getPermiteEntregaTardia() { return permiteEntregaTardia; }
    public Boolean getPermiteReemplazoEntrega() { return permiteReemplazoEntrega; }
    public Integer getCorteId() { return corteId; }
    public Integer getTematicaId() { return tematicaId; }
    public Integer getDocenteId() { return docenteId; }
    public Integer getCreadorId() { return creadorId; }
    public String getEstado() { return estado; }
    public Integer getTotalEntregas() { return totalEntregas; }
    public String getFechaCreacion() { return fechaCreacion; }
    public String getEstadoActividad() { return estadoActividad; }
    public Boolean getEntregada() { return entregada; }
    public String getEstadoEntrega() { return estadoEntrega; }
    public String getFechaEntrega() { return fechaEntrega; }
    public Boolean getEntregaTardia() { return entregaTardia; }
    public Double getNota() { return nota; }
    public Boolean getPuedeEntregar() { return puedeEntregar; }
    public Boolean getPuedeReemplazar() { return puedeReemplazar; }

    public void setId(Integer id) { this.id = id; }
    public void setCursoId(Integer cursoId) { this.cursoId = cursoId; }
    public void setCronogramaId(Integer cronogramaId) { this.cronogramaId = cronogramaId; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setInstrucciones(String instrucciones) { this.instrucciones = instrucciones; }
    public void setFechaLimite(String fechaLimite) { this.fechaLimite = fechaLimite; }
    public void setPuntajeMaximo(Double puntajeMaximo) { this.puntajeMaximo = puntajeMaximo; }
    public void setPermiteEntregaTardia(Boolean v) { this.permiteEntregaTardia = v; }
    public void setPermiteReemplazoEntrega(Boolean v) { this.permiteReemplazoEntrega = v; }
    public void setCorteId(Integer corteId) { this.corteId = corteId; }
    public void setTematicaId(Integer tematicaId) { this.tematicaId = tematicaId; }
    public void setDocenteId(Integer docenteId) { this.docenteId = docenteId; }
    public void setCreadorId(Integer creadorId) { this.creadorId = creadorId; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setTotalEntregas(Integer totalEntregas) { this.totalEntregas = totalEntregas; }
    public void setFechaCreacion(String fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public void setEstadoActividad(String estadoActividad) { this.estadoActividad = estadoActividad; }
    public void setEntregada(Boolean entregada) { this.entregada = entregada; }
    public void setEstadoEntrega(String estadoEntrega) { this.estadoEntrega = estadoEntrega; }
    public void setFechaEntrega(String fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public void setEntregaTardia(Boolean entregaTardia) { this.entregaTardia = entregaTardia; }
    public void setNota(Double nota) { this.nota = nota; }
    public void setPuedeEntregar(Boolean puedeEntregar) { this.puedeEntregar = puedeEntregar; }
    public void setPuedeReemplazar(Boolean puedeReemplazar) { this.puedeReemplazar = puedeReemplazar; }
}
