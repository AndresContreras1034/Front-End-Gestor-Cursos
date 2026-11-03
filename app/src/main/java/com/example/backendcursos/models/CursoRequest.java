package com.example.backendcursos.models;

import java.util.List;

/** Cuerpo de POST /api/cursos (curso con su organizacion completa). Los null no se envian. */
public class CursoRequest {
    public int docenteId;
    public String nombre;
    public String descripcion;
    public String imagenCurso;
    public String modalidad;      // virtual | presencial | hibrida
    public String semestre;       // AAAA-1 | AAAA-2
    public String codigo;
    public String estado;         // borrador | abierto
    public Double notaMinima;
    public Integer cupoMaximo;
    public String enlaceVirtual;
    public Ubicacion ubicacion;
    public List<Corte> cortes;
    public List<Horario> horarios;
    public List<Tematica> tematicas;
}
