package com.example.backendcursos.utils;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public final class ImagenUtils {

    private ImagenUtils() {}

    /**
     * Reduce (lado maximo 1600 px) y comprime a JPEG la imagen elegida.
     * Devuelve "data:image/jpeg;base64,..." o null si no se pudo leer.
     * Es una operacion pesada: llamarla fuera del hilo principal.
     */
    public static String aDataUri(ContentResolver resolver, Uri uri) {
        try {
            BitmapFactory.Options limites = new BitmapFactory.Options();
            limites.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, limites);
            }

            int lado = Math.max(limites.outWidth, limites.outHeight);
            int muestra = 1;
            while (lado / muestra > 1600) {
                muestra *= 2;
            }

            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = muestra;

            Bitmap bmp;
            try (InputStream in = resolver.openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opciones);
            }
            if (bmp == null) {
                return null;
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, out);
            return "data:image/jpeg;base64,"
                    + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }
}
