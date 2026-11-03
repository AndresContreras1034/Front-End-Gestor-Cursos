package com.example.backendcursos.utils;

import android.content.Context;

import com.example.backendcursos.R;

import org.json.JSONObject;

import retrofit2.Response;

/** Convierte respuestas fallidas del backend ({"error": "..."}) en texto para el usuario. */
public final class ApiError {

    private ApiError() {}

    /** Mensaje del backend tal cual; si no se puede leer, uno generico con el codigo HTTP. */
    public static String mensaje(Context context, Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String cuerpo = response.errorBody().string();
                String mensaje = new JSONObject(cuerpo).optString("error", "");
                if (!mensaje.isEmpty()) {
                    return mensaje;
                }
            }
        } catch (Exception ignorada) {
            // Se usa el mensaje generico.
        }
        return context.getString(R.string.error_generico_http, response.code());
    }

    public static String fallo(Context context, Throwable t) {
        String detalle = t.getMessage() != null ? t.getMessage() : "";
        return context.getString(R.string.error_conexion, detalle);
    }
}
