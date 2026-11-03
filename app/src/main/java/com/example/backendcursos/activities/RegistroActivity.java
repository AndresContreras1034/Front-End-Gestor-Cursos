package com.example.backendcursos.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Usuario;
import com.example.backendcursos.repositories.UsuarioRepository;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistroActivity extends AppCompatActivity {

    private EditText etNombre;
    private EditText etApellido;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etFechaNacimiento;
    private EditText etTelefono;
    private EditText etCedula;

    private RadioGroup rgGenero;
    private RadioGroup rgRol;
    private RadioGroup rgTipoDocumento;

    private LinearLayout layoutFamiliar;

    private EditText etFamiliarNombre;
    private Spinner spParentesco;
    private EditText etFamiliarTelefono;
    private EditText etFamiliarEmail;

    private Button btnRegistrar;
    private Button btnAtras;

    private UsuarioRepository usuarioRepository;

    private boolean esMenorDeEdad = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        inicializarVistas();

        usuarioRepository = new UsuarioRepository();

        btnRegistrar.setOnClickListener(v -> intentarRegistrar());

        btnAtras.setOnClickListener(v -> finish());

        /*
         * Al escribir/cambiar la fecha no es necesario mostrar el familiar
         * inmediatamente. Se determina correctamente al intentar registrar.
         */
        layoutFamiliar.setVisibility(View.GONE);
    }

    private void inicializarVistas() {

        // Datos personales
        etNombre = findViewById(R.id.etNombre);
        etApellido = findViewById(R.id.etApellido);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etFechaNacimiento = findViewById(R.id.etFechaNacimiento);
        etTelefono = findViewById(R.id.etTelefono);
        etCedula = findViewById(R.id.etCedula);

        // RadioGroups
        rgGenero = findViewById(R.id.rgGenero);
        rgRol = findViewById(R.id.rgRol);
        rgTipoDocumento = findViewById(R.id.rgTipoDocumento);

        // Familiar
        layoutFamiliar = findViewById(R.id.layoutFamiliar);
        etFamiliarNombre = findViewById(R.id.etFamiliarNombre);
        spParentesco = findViewById(R.id.spParentesco);
        etFamiliarTelefono = findViewById(R.id.etFamiliarTelefono);
        etFamiliarEmail = findViewById(R.id.etFamiliarEmail);

        // Botones
        btnRegistrar = findViewById(R.id.btnRegistrar);
        btnAtras = findViewById(R.id.btnAtras);
    }

    private void intentarRegistrar() {

        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String fechaNacimiento = etFechaNacimiento.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();
        String cedula = etCedula.getText().toString().trim();

        // =========================
        // VALIDACIONES OBLIGATORIAS
        // =========================

        if (nombre.isEmpty()) {
            mostrarMensaje("El nombre es obligatorio");
            return;
        }

        if (apellido.isEmpty()) {
            mostrarMensaje("El apellido es obligatorio");
            return;
        }

        if (email.isEmpty()) {
            mostrarMensaje("El email es obligatorio");
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarMensaje("Ingresa un email válido");
            return;
        }

        if (password.isEmpty()) {
            mostrarMensaje("La contraseña es obligatoria");
            return;
        }

        if (password.length() < 8) {
            mostrarMensaje("La contraseña debe tener mínimo 8 caracteres");
            return;
        }

        if (!contieneMayuscula(password)) {
            mostrarMensaje("La contraseña debe contener una mayúscula");
            return;
        }

        if (!contieneMinuscula(password)) {
            mostrarMensaje("La contraseña debe contener una minúscula");
            return;
        }

        if (!contieneNumero(password)) {
            mostrarMensaje("La contraseña debe contener un número");
            return;
        }

        if (fechaNacimiento.isEmpty()) {
            mostrarMensaje("La fecha de nacimiento es obligatoria");
            return;
        }

        if (!esFechaValida(fechaNacimiento)) {
            mostrarMensaje("La fecha debe tener formato AAAA-MM-DD");
            return;
        }

        // =========================
        // GÉNERO
        // =========================

        int generoId = rgGenero.getCheckedRadioButtonId();

        if (generoId == -1) {
            mostrarMensaje("Selecciona un género");
            return;
        }

        String genero = obtenerGenero(generoId);

        // =========================
        // ROL
        // =========================

        int rolId = rgRol.getCheckedRadioButtonId();

        if (rolId == -1) {
            mostrarMensaje("Selecciona un rol");
            return;
        }

        String rol = obtenerRol(rolId);

        // =========================
        // DOCUMENTO
        // =========================

        int tipoDocumentoId = rgTipoDocumento.getCheckedRadioButtonId();

        String tipoDocumento = null;

        if (tipoDocumentoId != -1) {
            tipoDocumento = obtenerTipoDocumento(tipoDocumentoId);

            if (cedula.isEmpty()) {
                mostrarMensaje("El número de documento es obligatorio");
                return;
            }

            if (cedula.length() < 5 || cedula.length() > 15) {
                mostrarMensaje("El documento debe tener entre 5 y 15 caracteres");
                return;
            }

        } else if (!cedula.isEmpty()) {
            mostrarMensaje("Selecciona el tipo de documento");
            return;
        }

        // =========================
        // TELÉFONO
        // =========================

        if (!telefono.isEmpty()) {

            String telefonoLimpio = telefono.replaceAll("[^0-9]", "");

            if (telefonoLimpio.length() < 7 || telefonoLimpio.length() > 15) {
                mostrarMensaje("El teléfono debe tener entre 7 y 15 dígitos");
                return;
            }

            telefono = telefonoLimpio;
        }

        // =========================
        // EDAD
        // =========================

        esMenorDeEdad = esMenorDe18(fechaNacimiento);

        if (esMenorDeEdad) {

            layoutFamiliar.setVisibility(View.VISIBLE);

            if (!validarFamiliar()) {
                return;
            }

        } else {

            layoutFamiliar.setVisibility(View.GONE);
        }

        // =========================
        // CREAR USUARIO
        // =========================

        Usuario nuevoUsuario = new Usuario();

        nuevoUsuario.setNombre(nombre);
        nuevoUsuario.setApellido(apellido);
        nuevoUsuario.setEmail(email);
        nuevoUsuario.setPassword(password);
        nuevoUsuario.setRol(rol);
        nuevoUsuario.setFechaNacimiento(fechaNacimiento);
        nuevoUsuario.setGenero(genero);

        if (!telefono.isEmpty()) {
            nuevoUsuario.setTelefono(telefono);
        }

        if (tipoDocumento != null) {
            nuevoUsuario.setTipoDocumento(tipoDocumento);
            nuevoUsuario.setCedula(cedula);
        }

        // =========================
        // FAMILIAR PARA MENORES
        // =========================

        if (esMenorDeEdad) {

            String nombreFamiliar =
                    etFamiliarNombre.getText().toString().trim();

            String parentesco =
                    spParentesco.getSelectedItem().toString().trim();

            String telefonoFamiliar =
                    etFamiliarTelefono.getText().toString().trim();

            String emailFamiliar =
                    etFamiliarEmail.getText().toString().trim();

            if (emailFamiliar.isEmpty()) {
                emailFamiliar = null;
            }

            Usuario.Familiar familiar = new Usuario.Familiar(
                    nombreFamiliar,
                    convertirParentesco(parentesco),
                    telefonoFamiliar,
                    emailFamiliar
            );

            nuevoUsuario.setFamiliar(familiar);
        }

        // =========================
        // ENVIAR AL BACKEND
        // =========================

        btnRegistrar.setEnabled(false);

        usuarioRepository.registrar(nuevoUsuario).enqueue(new Callback<Usuario>() {

            @Override
            public void onResponse(
                    Call<Usuario> call,
                    Response<Usuario> response
            ) {

                btnRegistrar.setEnabled(true);

                if (response.isSuccessful()) {

                    Toast.makeText(
                            RegistroActivity.this,
                            "Cuenta creada exitosamente",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();

                } else {

                    String mensaje = obtenerMensajeError(response);

                    Toast.makeText(
                            RegistroActivity.this,
                            mensaje,
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<Usuario> call,
                    Throwable t
            ) {

                btnRegistrar.setEnabled(true);

                Toast.makeText(
                        RegistroActivity.this,
                        "Error de conexión: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // =========================================================
    // GÉNERO
    // =========================================================

    private String obtenerGenero(int radioButtonId) {

        if (radioButtonId == R.id.rbMasculino) {
            return "masculino";
        }

        if (radioButtonId == R.id.rbFemenino) {
            return "femenino";
        }

        if (radioButtonId == R.id.rbGeneroOtro) {
            return "otro";
        }

        if (radioButtonId == R.id.rbPrefieroNoDecir) {
            return "prefiero_no_decir";
        }

        return null;
    }

    // =========================================================
    // ROL
    // =========================================================

    private String obtenerRol(int radioButtonId) {

        if (radioButtonId == R.id.rbEstudiante) {
            return "estudiante";
        }

        if (radioButtonId == R.id.rbDocente) {
            return "docente";
        }

        return null;
    }

    // =========================================================
    // TIPO DE DOCUMENTO
    // =========================================================

    private String obtenerTipoDocumento(int radioButtonId) {

        if (radioButtonId == R.id.rbCC) {
            return "CC";
        }

        if (radioButtonId == R.id.rbTI) {
            return "TI";
        }

        if (radioButtonId == R.id.rbCE) {
            return "CE";
        }

        if (radioButtonId == R.id.rbPasaporte) {
            return "PASAPORTE";
        }

        return null;
    }

    // =========================================================
    // PARENTESCO
    // =========================================================

    private String convertirParentesco(String parentesco) {

        String valor = parentesco
                .trim()
                .toLowerCase(Locale.ROOT)
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u");

        switch (valor) {

            case "padre":
                return "padre";

            case "madre":
                return "madre";

            case "acudiente":
                return "acudiente";

            case "hermano":
                return "hermano";

            case "abuelo":
                return "abuelo";

            case "tio":
                return "tio";

            case "conyuge":
                return "conyuge";

            case "otro":
                return "otro";

            default:
                return valor;
        }
    }

    // =========================================================
    // VALIDAR FAMILIAR
    // =========================================================

    private boolean validarFamiliar() {

        String nombre =
                etFamiliarNombre.getText().toString().trim();

        String telefono =
                etFamiliarTelefono.getText().toString().trim();

        if (nombre.isEmpty()) {
            mostrarMensaje("El nombre del familiar es obligatorio");
            return false;
        }

        if (spParentesco.getSelectedItem() == null) {
            mostrarMensaje("Selecciona el parentesco");
            return false;
        }

        String parentesco =
                spParentesco.getSelectedItem().toString().trim();

        if (parentesco.isEmpty()) {
            mostrarMensaje("Selecciona el parentesco");
            return false;
        }

        if (telefono.isEmpty()) {
            mostrarMensaje("El teléfono del familiar es obligatorio");
            return false;
        }

        String telefonoLimpio =
                telefono.replaceAll("[^0-9]", "");

        if (telefonoLimpio.length() < 7 ||
                telefonoLimpio.length() > 15) {

            mostrarMensaje(
                    "El teléfono del familiar debe tener entre 7 y 15 dígitos"
            );

            return false;
        }

        String email =
                etFamiliarEmail.getText().toString().trim();

        if (!email.isEmpty() &&
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            mostrarMensaje("El email del familiar no es válido");
            return false;
        }

        return true;
    }

    // =========================================================
    // FECHA
    // =========================================================

    private boolean esFechaValida(String fecha) {

        SimpleDateFormat formato =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        formato.setLenient(false);

        try {

            Date date = formato.parse(fecha);

            if (date == null) {
                return false;
            }

            Calendar fechaIngresada = Calendar.getInstance();
            fechaIngresada.setTime(date);

            Calendar hoy = Calendar.getInstance();

            /*
             * No permitimos fechas futuras.
             */
            if (fechaIngresada.after(hoy)) {
                mostrarMensaje("La fecha de nacimiento no puede ser futura");
                return false;
            }

            return true;

        } catch (ParseException e) {

            return false;
        }
    }

    // =========================================================
    // EDAD
    // =========================================================

    private boolean esMenorDe18(String fechaNacimiento) {

        try {

            SimpleDateFormat formato =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            formato.setLenient(false);

            Date nacimiento = formato.parse(fechaNacimiento);

            if (nacimiento == null) {
                return false;
            }

            Calendar fechaNacimientoCal = Calendar.getInstance();
            fechaNacimientoCal.setTime(nacimiento);

            Calendar hoy = Calendar.getInstance();

            int edad =
                    hoy.get(Calendar.YEAR)
                            - fechaNacimientoCal.get(Calendar.YEAR);

            if (hoy.get(Calendar.DAY_OF_YEAR)
                    < fechaNacimientoCal.get(Calendar.DAY_OF_YEAR)) {

                edad--;
            }

            return edad < 18;

        } catch (ParseException e) {

            return false;
        }
    }

    // =========================================================
    // CONTRASEÑA
    // =========================================================

    private boolean contieneMayuscula(String password) {
        return password.matches(".*[A-Z].*");
    }

    private boolean contieneMinuscula(String password) {
        return password.matches(".*[a-z].*");
    }

    private boolean contieneNumero(String password) {
        return password.matches(".*[0-9].*");
    }

    // =========================================================
    // ERROR DEL BACKEND
    // =========================================================

    private String obtenerMensajeError(Response<Usuario> response) {

        try {

            if (response.errorBody() != null) {

                String errorJson =
                        response.errorBody().string();

                JsonObject json =
                        JsonParser.parseString(errorJson)
                                .getAsJsonObject();

                if (json.has("error")) {

                    return json.get("error").getAsString();
                }

                if (json.has("message")) {

                    return json.get("message").getAsString();
                }
            }

        } catch (Exception e) {

            // Si no se puede interpretar la respuesta,
            // usamos el mensaje genérico.
        }

        return "Error al registrar. Código: " + response.code();
    }

    // =========================================================
    // UTILIDAD
    // =========================================================

    private void mostrarMensaje(String mensaje) {

        Toast.makeText(
                this,
                mensaje,
                Toast.LENGTH_LONG
        ).show();
    }
}
