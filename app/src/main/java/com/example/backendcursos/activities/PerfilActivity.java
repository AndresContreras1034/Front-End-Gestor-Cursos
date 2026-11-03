package com.example.backendcursos.activities;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Usuario;
import com.example.backendcursos.repositories.UsuarioRepository;
import com.example.backendcursos.utils.SessionManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PerfilActivity extends AppCompatActivity {

    private EditText etNombre, etEmail, etCedula, etFechaNacimiento;
    private Button btnGuardar, btnAtras, btnSeleccionarFoto;
    private ImageView ivFotoPerfil;

    private UsuarioRepository usuarioRepository;
    private SessionManager sessionManager;
    private int usuarioId;

    // Aquí guardamos la foto ya convertida a base64 (data:image/...;base64,....)
    private String fotoPerfilBase64 = null;

    private ActivityResultLauncher<String> seleccionarImagenLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        etNombre = findViewById(R.id.etNombre);
        etEmail = findViewById(R.id.etEmail);
        etCedula = findViewById(R.id.etCedula);
        etFechaNacimiento = findViewById(R.id.etFechaNacimiento);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnAtras = findViewById(R.id.btnAtras);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFoto);
        ivFotoPerfil = findViewById(R.id.ivFotoPerfil);

        usuarioRepository = new UsuarioRepository();
        sessionManager = new SessionManager(this);
        usuarioId = sessionManager.getUsuarioId();

        // Registrar el selector de imágenes (galería)
        seleccionarImagenLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        procesarImagenSeleccionada(uri);
                    }
                }
        );

        cargarPerfil();

        btnGuardar.setOnClickListener(v -> guardarCambios());
        btnSeleccionarFoto.setOnClickListener(v -> seleccionarImagenLauncher.launch("image/*"));

        // Vuelve a la pantalla anterior (Cursos o Estudiante), la que sea que abrió Perfil
        btnAtras.setOnClickListener(v -> finish());
    }

    private void procesarImagenSeleccionada(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            if (inputStream == null) {
                Toast.makeText(this, "No se pudo leer la imagen", Toast.LENGTH_SHORT).show();
                return;
            }

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int bytesLeidos;
            while ((bytesLeidos = inputStream.read(chunk)) != -1) {
                buffer.write(chunk, 0, bytesLeidos);
            }
            inputStream.close();
            byte[] imagenBytes = buffer.toByteArray();

            // Detectar el mime type real (png, jpeg, etc.)
            String mimeType = getContentResolver().getType(uri);
            if (mimeType == null) {
                mimeType = "image/jpeg";
            }

            String base64 = Base64.encodeToString(imagenBytes, Base64.NO_WRAP);
            fotoPerfilBase64 = "data:" + mimeType + ";base64," + base64;

            // Mostrar preview
            Bitmap bitmap = BitmapFactory.decodeByteArray(imagenBytes, 0, imagenBytes.length);
            ivFotoPerfil.setImageBitmap(bitmap);

        } catch (IOException e) {
            Toast.makeText(this, "Error al procesar la imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void cargarPerfil() {
        usuarioRepository.obtenerPerfil(usuarioId).enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Usuario usuario = response.body();
                    etNombre.setText(usuario.getNombre());
                    etEmail.setText(usuario.getEmail());
                    etCedula.setText(usuario.getCedula());
                    etFechaNacimiento.setText(usuario.getFechaNacimiento());

                    if (usuario.getFotoPerfil() != null && !usuario.getFotoPerfil().isEmpty()) {
                        mostrarFotoDesdeBase64(usuario.getFotoPerfil());
                        fotoPerfilBase64 = usuario.getFotoPerfil();
                    }
                } else {
                    Toast.makeText(PerfilActivity.this, "No se pudo cargar el perfil", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                Toast.makeText(PerfilActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarFotoDesdeBase64(String dataUrl) {
        try {
            // dataUrl viene como "data:image/png;base64,AAAA..."
            String base64Data = dataUrl.substring(dataUrl.indexOf(",") + 1);
            byte[] bytes = Base64.decode(base64Data, Base64.NO_WRAP);
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap != null) {
                ivFotoPerfil.setImageBitmap(bitmap);
            }
        } catch (Exception e) {
            // Si la data URL viene mal formada, simplemente no mostramos preview
        }
    }

    private void guardarCambios() {
        Usuario usuarioActualizado = new Usuario();
        usuarioActualizado.setNombre(etNombre.getText().toString().trim());
        usuarioActualizado.setEmail(etEmail.getText().toString().trim());
        usuarioActualizado.setCedula(etCedula.getText().toString().trim());
        usuarioActualizado.setFechaNacimiento(etFechaNacimiento.getText().toString().trim());

        // Solo se envía si el usuario seleccionó una foto nueva o ya tenía una cargada
        if (fotoPerfilBase64 != null) {
            usuarioActualizado.setFotoPerfil(fotoPerfilBase64);
        }

        usuarioRepository.actualizarPerfil(usuarioId, usuarioActualizado).enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(PerfilActivity.this, "Perfil actualizado", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(PerfilActivity.this, "Error al actualizar", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                Toast.makeText(PerfilActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}