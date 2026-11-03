package com.example.backendcursos.models;

/**
 * Curso. Los campos originales se conservan; los nuevos son wrappers (null cuando el
 * backend no los envia, p. ej. en GET /cursos) para que Gson los omita al serializar.
 */
public class Curso {
    private int id;
    private String nombre;
    private String descripcion;
    private int docenteId;
    private String docenteNombre;
    private String imagenCurso; // data:image/...;base64,...

    // ---- Nuevos (detalle GET /cursos/{id}) ----
    private String docenteApellido;
    private String fechaCreacion;
    private String fechaActualizacion;
    private String modalidad;        // virtual | presencial | hibrida
    private String semestre;         // AAAA-1 | AAAA-2
    private String codigo;
    private String estado;           // borrador | abierto | en_curso | finalizado
    private String enlaceVirtual;
    private Double notaMinima;
    private Integer cupoMaximo;      // null = sin limite
    private Integer cuposDisponibles; // null = sin limite
    private Integer totalEstudiantes;
    private Integer totalActividades;
    private Integer totalListaEspera;
    private Ubicacion ubicacion;     // null si el curso es virtual
    private Organizacion organizacion;

    public Curso() {
    }

    public Curso(String nombre, String descripcion, int docenteId) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.docenteId = docenteId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public int getDocenteId() { return docenteId; }
    public void setDocenteId(int docenteId) { this.docenteId = docenteId; }
    public String getDocenteNombre() { return docenteNombre; }
    public void setDocenteNombre(String docenteNombre) { this.docenteNombre = docenteNombre; }
    public String getImagenCurso() { return imagenCurso; }
    public void setImagenCurso(String imagenCurso) { this.imagenCurso = imagenCurso; }

    public String getDocenteApellido() { return docenteApellido; }
    public String getFechaCreacion() { return fechaCreacion; }
    public String getFechaActualizacion() { return fechaActualizacion; }
    public String getModalidad() { return modalidad; }
    public String getSemestre() { return semestre; }
    public String getCodigo() { return codigo; }
    public String getEstado() { return estado; }
    public String getEnlaceVirtual() { return enlaceVirtual; }
    public Double getNotaMinima() { return notaMinima; }
    public Integer getCupoMaximo() { return cupoMaximo; }
    public Integer getCuposDisponibles() { return cuposDisponibles; }
    public Integer getTotalEstudiantes() { return totalEstudiantes; }
    public Integer getTotalActividades() { return totalActividades; }
    public Integer getTotalListaEspera() { return totalListaEspera; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public Organizacion getOrganizacion() { return organizacion; }

    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public void setSemestre(String semestre) { this.semestre = semestre; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setEnlaceVirtual(String enlaceVirtual) { this.enlaceVirtual = enlaceVirtual; }
    public void setNotaMinima(Double notaMinima) { this.notaMinima = notaMinima; }
    public void setCupoMaximo(Integer cupoMaximo) { this.cupoMaximo = cupoMaximo; }
    public void setUbicacion(Ubicacion ubicacion) { this.ubicacion = ubicacion; }
}
