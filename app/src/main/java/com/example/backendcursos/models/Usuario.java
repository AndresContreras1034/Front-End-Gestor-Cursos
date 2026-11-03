package com.example.backendcursos.models;

import com.google.gson.annotations.SerializedName;

public class Usuario {
    private int id;
    private String nombre;
    private String apellido;
    private String email;
    private String password; // solo se usa al registrar, nunca llega en las respuestas
    private String rol;
    private String tipoDocumento; // CC | TI | CE | PASAPORTE (va junto con cedula)
    private String cedula;
    private String genero;        // masculino | femenino | otro | prefiero_no_decir
    private String telefono;

    @SerializedName(value = "fechaNacimiento", alternate = {"fecha_nacimiento"})
    private String fechaNacimiento;

    @SerializedName(value = "fotoPerfil", alternate = {"foto_perfil"})
    private String fotoPerfil; // imagen en base64

    // Solo se envía al registrar a un menor de 18 años (la respuesta usa "familiares", que no se mapea aquí)
    private Familiar familiar;

    // Constructor vacío (necesario para Gson)
    public Usuario() {
    }

    // Constructor para registro (crear cuenta). Los demás datos se asignan con los setters.
    public Usuario(String nombre, String email, String password, String rol) {
        this.nombre = nombre;
        this.email = email;
        this.password = password;
        this.rol = rol;
    }

    // Datos del familiar o acudiente que exige el backend para menores de edad
    public static class Familiar {
        private String nombreCompleto;
        private String parentesco; // padre | madre | acudiente | hermano | abuelo | tio | conyuge | otro
        private String telefono;
        private String email;      // opcional

        public Familiar(String nombreCompleto, String parentesco, String telefono, String email) {
            this.nombreCompleto = nombreCompleto;
            this.parentesco = parentesco;
            this.telefono = telefono;
            this.email = email;
        }

        public String getNombreCompleto() { return nombreCompleto; }
        public String getParentesco() { return parentesco; }
        public String getTelefono() { return telefono; }
        public String getEmail() { return email; }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(String fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getFotoPerfil() {
        return fotoPerfil;
    }

    public void setFotoPerfil(String fotoPerfil) {
        this.fotoPerfil = fotoPerfil;
    }

    public Familiar getFamiliar() {
        return familiar;
    }

    public void setFamiliar(Familiar familiar) {
        this.familiar = familiar;
    }
}