package com.example.backendcursos.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Formato de fechas del backend (UTC) a hora local. Misma lógica que usa CursoDetalleActivity. */
public class FechaUtils {

    private static final String[] PATRONES = {
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
    };

    public static Date parsear(String fecha) {
        if (fecha == null || fecha.isEmpty()) return null;
        for (String patron : PATRONES) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(patron, Locale.US);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = f.parse(fecha);
                if (d != null) return d;
            } catch (ParseException ignorada) {
                // prueba el siguiente patrón
            }
        }
        return null;
    }

    public static String formatearLocal(String fecha) {
        if (fecha == null || fecha.isEmpty()) return "-";
        Date d = parsear(fecha);
        if (d == null) return fecha;
        return formatearLocal(d);
    }

    public static String formatearLocal(Date date) {
        return new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(date);
    }

    public static String aIsoUtc(Date date) {
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        return iso.format(date);
    }
}