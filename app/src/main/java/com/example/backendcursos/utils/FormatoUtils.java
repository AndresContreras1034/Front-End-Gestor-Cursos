package com.example.backendcursos.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Formato de fechas (UTC del backend -> hora de Colombia) y números. */
public final class FormatoUtils {

    public static final TimeZone ZONA_CO = TimeZone.getTimeZone("America/Bogota");
    private static final Locale LOCALE_CO = new Locale("es", "CO");

    private FormatoUtils() {}

    /** ISO UTC ("...Z" o "yyyy-MM-dd HH:mm:ss" de SQLite) -> "dd/MM/yyyy hh:mm a" en Colombia. */
    public static String fechaHoraLocal(String iso) {
        if (iso == null || iso.isEmpty()) return "-";
        String[] patrones = {
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss"
        };
        for (String patron : patrones) {
            try {
                SimpleDateFormat in = new SimpleDateFormat(patron, Locale.US);
                in.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = in.parse(iso);
                if (d != null) {
                    SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy hh:mm a", LOCALE_CO);
                    out.setTimeZone(ZONA_CO);
                    return out.format(d);
                }
            } catch (ParseException ignorada) {
                // probar el siguiente patrón
            }
        }
        return iso;
    }

    /** "YYYY-MM-DD" -> "DD/MM/YYYY" sin tocar zonas horarias (son fechas de calendario). */
    public static String fechaCorte(String ymd) {
        if (ymd == null) return "-";
        String[] p = ymd.split("-");
        return p.length == 3 ? p[2] + "/" + p[1] + "/" + p[0] : ymd;
    }

    /** Hasta 2 decimales sin ceros sobrantes: 5 -> "5", 3.5 -> "3,5". */
    public static String numero(Number n) {
        if (n == null) return "-";
        DecimalFormat f = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(LOCALE_CO));
        return f.format(n.doubleValue());
    }

    /** Siempre 2 decimales: 3.5 -> "3,50". */
    public static String gpa(Number n) {
        if (n == null) return "—";
        DecimalFormat f = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(LOCALE_CO));
        return f.format(n.doubleValue());
    }
}
