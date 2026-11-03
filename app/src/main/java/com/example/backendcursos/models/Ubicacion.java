package com.example.backendcursos.models;

/** Ubicacion de un curso presencial o hibrido. */
public class Ubicacion {
    public String nombre;
    public Double latitud;
    public Double longitud;

    public Ubicacion() {}

    public Ubicacion(String nombre, Double latitud, Double longitud) {
        this.nombre = nombre;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getNombre() { return nombre; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
}
