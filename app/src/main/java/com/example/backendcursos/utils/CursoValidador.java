package com.example.backendcursos.utils;

import android.content.Context;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.Horario;
import com.example.backendcursos.models.Tematica;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Espejo en el cliente de las validaciones del backend (curso.service.js y
 * organizacion.service.js). Cada metodo devuelve el mensaje de error o null si es valido.
 */
public final class CursoValidador {

    public static final int MAX_HORARIOS = 21;
    public static final int MAX_TEMATICAS = 60;

    private static final Pattern SEMESTRE = Pattern.compile("^\\d{4}-[12]$");
    private static final Pattern CODIGO = Pattern.compile("^[A-Za-z0-9_-]{2,20}$");
    private static final Pattern HORA = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final Pattern FECHA = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern URL = Pattern.compile("^https?://\\S+$", Pattern.CASE_INSENSITIVE);

    private CursoValidador() {}

    public static boolean maxDosDecimales(double n) {
        return Math.abs(Math.round(n * 100) - n * 100) < 1e-9;
    }

    /** 30 -> "30", 33.333 -> "33.33" (siempre con punto). */
    public static String fmt(double n) {
        if (n == Math.floor(n)) return String.valueOf((long) n);
        return String.format(Locale.US, "%.2f", n);
    }

    private static int largo(String s) {
        return s == null ? 0 : s.trim().length();
    }

    // ---------------- Datos generales ----------------
    public static String nombre(Context c, String s) {
        return (largo(s) < 3 || largo(s) > 120) ? c.getString(R.string.val_nombre) : null;
    }

    public static String descripcion(Context c, String s) {
        return largo(s) == 0 ? c.getString(R.string.val_descripcion) : null;
    }

    public static String semestre(Context c, String s) {
        return (s == null || !SEMESTRE.matcher(s).matches()) ? c.getString(R.string.val_semestre) : null;
    }

    /** Opcional: vacio es valido. */
    public static String codigo(Context c, String s) {
        if (s == null || s.trim().isEmpty()) return null;
        return CODIGO.matcher(s.trim()).matches() ? null : c.getString(R.string.val_codigo);
    }

    /** El backend exige 0 < nota <= 5 con maximo 2 decimales (el 0 NO es valido). */
    public static String notaMinima(Context c, Double n) {
        if (n == null || !(n > 0 && n <= 5) || !maxDosDecimales(n)) {
            return c.getString(R.string.val_nota);
        }
        return null;
    }

    /** null = sin limite. */
    public static String cupo(Context c, Integer n) {
        if (n == null) return null;
        return (n < 1 || n > 5000) ? c.getString(R.string.val_cupo) : null;
    }

    // ---------------- Modalidad ----------------
    public static String ubicacion(Context c, String nombre, Double lat, Double lng) {
        if (largo(nombre) < 3 || largo(nombre) > 150) return c.getString(R.string.val_ubic_nombre);
        if (lat == null || lng == null || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            return c.getString(R.string.val_ubic_punto);
        }
        return null;
    }

    public static String enlace(Context c, String s) {
        if (s == null || s.trim().isEmpty()) return null;
        return URL.matcher(s.trim()).matches() ? null : c.getString(R.string.val_enlace);
    }

    // ---------------- Cortes ----------------
    public static String cortes(Context c, List<Corte> cs) {
        if (cs == null || cs.size() != 3) return c.getString(R.string.val_cortes_tres);

        for (int i = 0; i < 3; i++) {
            Corte x = cs.get(i);
            int n = i + 1;
            if (x.fechaInicio == null || x.fechaFin == null
                    || !FECHA.matcher(x.fechaInicio).matches() || !FECHA.matcher(x.fechaFin).matches()) {
                return c.getString(R.string.val_corte_fechas, n);
            }
            if (x.fechaFin.compareTo(x.fechaInicio) < 0) {
                return c.getString(R.string.val_corte_fin_antes, n);
            }
            if (x.porcentaje == null || !(x.porcentaje > 0 && x.porcentaje <= 100)
                    || !maxDosDecimales(x.porcentaje)) {
                return c.getString(R.string.val_corte_porcentaje, n);
            }
        }
        for (int i = 0; i < 2; i++) {
            if (cs.get(i + 1).fechaInicio.compareTo(cs.get(i).fechaFin) <= 0) {
                return c.getString(R.string.val_corte_traslape, i + 2, i + 1);
            }
        }
        double suma = 0;
        for (Corte x : cs) suma += x.porcentaje;
        if (Math.abs(suma - 100) > 1e-6) {
            return c.getString(R.string.val_cortes_suma, fmt(suma));
        }
        return null;
    }

    // ---------------- Tematicas ----------------
    public static String tematicas(Context c, List<Tematica> ts) {
        if (ts.size() > MAX_TEMATICAS) return c.getString(R.string.val_tematicas_max, MAX_TEMATICAS);
        Set<String> vistos = new HashSet<>();
        for (Tematica t : ts) {
            if (largo(t.nombre) < 2 || largo(t.nombre) > 120) return c.getString(R.string.val_tematica_nombre);
            if (!vistos.add(t.nombre.trim().toLowerCase(Locale.ROOT))) {
                return c.getString(R.string.val_tematica_repetida, t.nombre.trim());
            }
        }
        return null;
    }

    // ---------------- Horario ----------------
    public static String horarios(Context c, List<Horario> hs) {
        if (hs.size() > MAX_HORARIOS) return c.getString(R.string.val_horarios_max, MAX_HORARIOS);
        String[] dias = c.getResources().getStringArray(R.array.dias_semana);

        for (int i = 0; i < hs.size(); i++) {
            Horario h = hs.get(i);
            int pos = i + 1;
            if (h.diaSemana == null || h.diaSemana < 1 || h.diaSemana > 7) {
                return c.getString(R.string.val_horario_dia, pos);
            }
            if (h.horaInicio == null || h.horaFin == null
                    || !HORA.matcher(h.horaInicio).matches() || !HORA.matcher(h.horaFin).matches()) {
                return c.getString(R.string.val_horario_hora, pos);
            }
            if (h.horaFin.compareTo(h.horaInicio) <= 0) {
                return c.getString(R.string.val_horario_orden, pos);
            }
            if (h.salon != null && h.salon.trim().length() > 60) {
                return c.getString(R.string.val_horario_salon, pos);
            }
        }
        for (int i = 0; i < hs.size(); i++) {
            for (int j = i + 1; j < hs.size(); j++) {
                Horario a = hs.get(i);
                Horario b = hs.get(j);
                if (a.diaSemana.equals(b.diaSemana)
                        && a.horaInicio.compareTo(b.horaFin) < 0
                        && b.horaInicio.compareTo(a.horaFin) < 0) {
                    return c.getString(R.string.val_horario_traslape, i + 1, j + 1, dias[a.diaSemana - 1]);
                }
            }
        }
        return null;
    }
}
