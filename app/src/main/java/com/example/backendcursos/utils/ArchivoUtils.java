package com.example.backendcursos.utils;

import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Utilidades para archivos seleccionados con el selector de documentos.
 * Antes eran métodos privados de CursosActivity; se extrajeron para reutilizarlos
 * al publicar y al editar recursos sin duplicar código.
 */
public final class ArchivoUtils {

    private ArchivoUtils() {}

    // Devuelve "data:<mime>;base64,<contenido>", el formato que espera el backend
    public static String uriToBase64(ContentResolver resolver, Uri uri) throws IOException {
        String mimeType = resolver.getType(uri);
        if (mimeType == null) mimeType = "application/octet-stream";

        try (InputStream inputStream = resolver.openInputStream(uri)) {
            if (inputStream == null) throw new IOException("No se pudo abrir el archivo");

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(chunk)) != -1) {
                buffer.write(chunk, 0, bytesRead);
            }

            String base64 = Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
            return "data:" + mimeType + ";base64," + base64;
        }
    }

    public static String obtenerNombreArchivo(ContentResolver resolver, Uri uri) {
        String nombre = "archivo";
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx != -1) {
                    String valor = cursor.getString(idx);
                    if (valor != null) nombre = valor;
                }
            }
        }
        return nombre;
    }

    // Decodifica "data:image/...;base64,..." (o base64 puro) a un Bitmap reducido. null si falla.
    public static Bitmap base64ToBitmap(String dataUri, int maxPx) {
        if (dataUri == null || dataUri.isEmpty()) return null;
        try {
            int coma = dataUri.indexOf(',');
            String puro = (dataUri.startsWith("data:") && coma >= 0)
                    ? dataUri.substring(coma + 1)
                    : dataUri;
            byte[] bytes = Base64.decode(puro, Base64.DEFAULT);
            return decodificarBitmap(bytes, maxPx);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // Decodifica bytes de imagen reduciendo el tamaño para no agotar memoria
    public static Bitmap decodificarBitmap(byte[] datos, int maxPx) {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(datos, 0, datos.length, limites);

        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = calcularMuestra(limites.outWidth, limites.outHeight, maxPx);
        return BitmapFactory.decodeByteArray(datos, 0, datos.length, opciones);
    }

    public static Bitmap decodificarBitmapDesdeArchivo(String ruta, int maxPx) {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, limites);

        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = calcularMuestra(limites.outWidth, limites.outHeight, maxPx);
        return BitmapFactory.decodeFile(ruta, opciones);
    }

    private static int calcularMuestra(int ancho, int alto, int maxPx) {
        int muestra = 1;
        if (ancho <= 0 || alto <= 0) return muestra;
        while (ancho / muestra > maxPx || alto / muestra > maxPx) muestra *= 2;
        return muestra;
    }
}