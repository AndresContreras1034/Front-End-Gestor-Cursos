package com.example.backendcursos.models;

/** Franja semanal. diaSemana: 1 = lunes ... 7 = domingo. Horas "HH:MM" 24 h. */
public class Horario {
    public Integer id;
    public Integer cursoId;
    public Integer diaSemana;
    public String horaInicio;
    public String horaFin;
    public String salon;

    public Horario() {}

    public Integer getDiaSemana() { return diaSemana; }
    public String getHoraInicio() { return horaInicio; }
    public String getHoraFin() { return horaFin; }
    public String getSalon() { return salon; }
}
