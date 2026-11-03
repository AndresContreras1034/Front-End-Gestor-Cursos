package com.example.backendcursos.utils;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Formatos y colores compartidos por las pantallas de cursos. */
public final class FormatoCursos {

    private static final TimeZone BOGOTA = TimeZone.getTimeZone("America/Bogota");
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private FormatoCursos() {}

    /** "YYYY-MM-DD" -> "dd/MM/yyyy" (sin zona horaria: es una fecha de calendario). */
    public static String fechaCorte(String ymd) {
        if (ymd == null || ymd.length() < 10) return ymd == null ? "—" : ymd;
        String[] p = ymd.substring(0, 10).split("-");
        if (p.length != 3) return ymd;
        return p[2] + "/" + p[1] + "/" + p[0];
    }

    /** Fecha ISO del backend (UTC) -> hora local de Colombia. */
    public static String fechaHoraLocal(String iso) {
        if (iso == null || iso.isEmpty()) return "—";
        String[] patrones = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd HH:mm:ss"
        };
        for (String patron : patrones) {
            try {
                SimpleDateFormat entrada = new SimpleDateFormat(patron, Locale.US);
                entrada.setTimeZone(UTC); // solo aplica al patrón sin offset
                Date fecha = entrada.parse(iso);
                if (fecha != null) {
                    SimpleDateFormat salida =
                            new SimpleDateFormat("dd/MM/yyyy hh:mm a", new Locale("es", "CO"));
                    salida.setTimeZone(BOGOTA);
                    return salida.format(fecha);
                }
            } catch (Exception ignorada) {
                // probar el siguiente patrón
            }
        }
        return iso;
    }

    /** 3.0 -> "3", 2.5 -> "2.5", 2.456 -> "2.46". */
    public static String numero(Number n) {
        if (n == null) return "—";
        double v = n.doubleValue();
        if (v == Math.floor(v)) return String.valueOf((long) v);
        String s = String.format(Locale.US, "%.2f", v);
        if (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** El backend a veces repite el nombre en "apellido"; se evita duplicarlo. */
    public static String nombreCompleto(String nombre, String apellido) {
        String n = nombre == null ? "" : nombre.trim();
        String a = apellido == null ? "" : apellido.trim();
        if (a.isEmpty() || n.toLowerCase(Locale.ROOT).contains(a.toLowerCase(Locale.ROOT))) return n;
        if (n.isEmpty()) return a;
        return n + " " + a;
    }

    public static String etiquetaEstado(Context ctx, String estado) {
        if (estado == null) return ctx.getString(R.string.detalle_estado_desconocido);
        switch (estado) {
            case "borrador": return ctx.getString(R.string.detalle_estado_borrador);
            case "abierto": return ctx.getString(R.string.detalle_estado_abierto);
            case "en_curso": return ctx.getString(R.string.detalle_estado_en_curso);
            case "finalizado": return ctx.getString(R.string.detalle_estado_finalizado);
            default: return estado;
        }
    }

    public static int colorEstado(Context ctx, String estado) {
        int res = R.color.detalle_estado_borrador;
        if ("abierto".equals(estado)) res = R.color.detalle_estado_abierto;
        else if ("en_curso".equals(estado)) res = R.color.detalle_estado_en_curso;
        else if ("finalizado".equals(estado)) res = R.color.detalle_estado_finalizado;
        return ContextCompat.getColor(ctx, res);
    }

    /** null si la modalidad no viene. */
    public static String etiquetaModalidad(Context ctx, String modalidad) {
        if (modalidad == null) return null;
        switch (modalidad) {
            case "virtual": return ctx.getString(R.string.detalle_modalidad_virtual);
            case "presencial": return ctx.getString(R.string.detalle_modalidad_presencial);
            case "hibrida": return ctx.getString(R.string.detalle_modalidad_hibrida);
            default: return modalidad;
        }
    }

    /** diaSemana 1 = lunes ... 7 = domingo. */
    public static String diaSemana(Context ctx, Integer dia) {
        String[] dias = ctx.getResources().getStringArray(R.array.dias_semana);
        if (dia == null || dia < 1 || dia > dias.length) return "—";
        return dias[dia - 1];
    }

    public static GradientDrawable fondoRedondeado(int color, float radioPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radioPx);
        return d;
    }
}
