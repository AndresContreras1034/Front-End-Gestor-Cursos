package com.example.backendcursos.views;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;
import com.example.backendcursos.models.Corte;
import com.example.backendcursos.models.Curso;
import com.example.backendcursos.models.Horario;
import com.example.backendcursos.models.Organizacion;
import com.example.backendcursos.models.Tematica;
import com.example.backendcursos.models.Ubicacion;
import com.example.backendcursos.utils.FormatoCursos;

import java.util.ArrayList;
import java.util.List;

/**
 * Muestra la información de un curso: estado, modalidad, cupos, ubicación (mapa de solo lectura),
 * enlace virtual, horario semanal y los cortes con sus temáticas.
 */
public class CursoInfoView extends LinearLayout {

    private MapaUbicacionView mapa;

    public CursoInfoView(Context context) {
        this(context, null);
    }

    public CursoInfoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
    }

    public void mostrar(Curso curso) {
        destruir();
        removeAllViews();
        Context ctx = getContext();

        // Chips: estado y modalidad
        LinearLayout chips = new LinearLayout(ctx);
        chips.setOrientation(HORIZONTAL);
        chips.addView(chip(FormatoCursos.etiquetaEstado(ctx, curso.getEstado()),
                FormatoCursos.colorEstado(ctx, curso.getEstado())));
        String modalidad = FormatoCursos.etiquetaModalidad(ctx, curso.getModalidad());
        if (modalidad != null) {
            chips.addView(chip(modalidad, ContextCompat.getColor(ctx, R.color.detalle_acento)));
        }
        addView(chips);

        // Semestre y código
        if (curso.getSemestre() != null) {
            addView(texto(ctx.getString(R.string.detalle_semestre_fmt, curso.getSemestre()),
                    14, false, 12));
        }
        if (curso.getCodigo() != null && !curso.getCodigo().isEmpty()) {
            addView(texto(ctx.getString(R.string.detalle_codigo_fmt, curso.getCodigo()),
                    14, false, 2));
        }

        // Cupos
        Integer maximo = curso.getCupoMaximo();
        Integer disponibles = curso.getCuposDisponibles();
        if (maximo == null) {
            addView(texto(ctx.getString(R.string.detalle_cupos_sin_limite), 14, false, 2));
        } else {
            addView(texto(ctx.getString(R.string.detalle_cupos_fmt,
                    disponibles == null ? "—" : String.valueOf(disponibles),
                    String.valueOf(maximo)), 14, false, 2));
        }

        // Descripción
        if (curso.getDescripcion() != null && !curso.getDescripcion().isEmpty()) {
            addView(texto(curso.getDescripcion(), 14, false, 12));
        }

        // Ubicación + mapa de solo lectura
        Ubicacion ubicacion = curso.getUbicacion();
        if (ubicacion != null) {
            if (ubicacion.getNombre() != null) {
                addView(texto(ctx.getString(R.string.detalle_ubicacion_fmt, ubicacion.getNombre()),
                        14, true, 12));
            }
            Double lat = ubicacion.getLatitud();
            Double lng = ubicacion.getLongitud();
            if (lat != null && lng != null) {
                mapa = new MapaUbicacionView(ctx);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LayoutParams.MATCH_PARENT, dp(220));
                lp.topMargin = dp(8);
                mapa.setLayoutParams(lp);
                mapa.setSoloLectura(true);
                mapa.setUbicacion(lat, lng);
                addView(mapa);
                mapa.cargar();
            }
        }

        // Enlace virtual
        String enlace = curso.getEnlaceVirtual();
        if (enlace != null && !enlace.isEmpty()) {
            Button abrir = new Button(ctx);
            abrir.setText(R.string.detalle_abrir_enlace);
            abrir.setAllCaps(false);
            abrir.setTextColor(ContextCompat.getColor(ctx, R.color.detalle_acento_oscuro));
            abrir.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.detalle_acento_claro)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            abrir.setLayoutParams(lp);
            abrir.setOnClickListener(v -> {
                try {
                    ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(enlace)));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(ctx, R.string.detalle_enlace_sin_app, Toast.LENGTH_SHORT).show();
                }
            });
            addView(abrir);
        }

        Organizacion org = curso.getOrganizacion();

        // Horario semanal
        addView(seccion(ctx.getString(R.string.detalle_titulo_horario)));
        List<Horario> horarios = org != null ? org.getHorarios() : null;
        if (horarios == null || horarios.isEmpty()) {
            addView(texto(ctx.getString(R.string.detalle_sin_horario), 14, false, 6));
        } else {
            for (Horario h : horarios) {
                String dia = FormatoCursos.diaSemana(ctx, h.getDiaSemana());
                String linea = (h.getSalon() != null && !h.getSalon().isEmpty())
                        ? ctx.getString(R.string.detalle_horario_salon_fmt,
                        dia, h.getHoraInicio(), h.getHoraFin(), h.getSalon())
                        : ctx.getString(R.string.detalle_horario_fmt,
                        dia, h.getHoraInicio(), h.getHoraFin());
                addView(texto(linea, 14, false, 4));
            }
        }

        // Cortes con sus temáticas
        addView(seccion(ctx.getString(R.string.detalle_titulo_cortes)));
        List<Corte> cortes = org != null ? org.getCortes() : null;
        if (cortes == null || cortes.isEmpty()) {
            addView(texto(ctx.getString(R.string.detalle_sin_cortes), 14, false, 6));
        } else {
            for (Corte c : cortes) {
                addView(tarjetaCorte(c));
            }
        }
    }

    /** Libera el WebView del mapa; llamar desde onDestroy de la Activity. */
    public void destruir() {
        if (mapa != null) {
            mapa.destruir();
            mapa = null;
        }
    }

    // ------------------------------------------------------------------
    private View tarjetaCorte(Corte c) {
        Context ctx = getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackgroundColor(ContextCompat.getColor(ctx, R.color.detalle_card_bg));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        card.setLayoutParams(lp);

        Number porcentaje = c.getPorcentaje();
        card.addView(texto(ctx.getString(R.string.detalle_corte_titulo_fmt,
                String.valueOf(c.getNumero()), FormatoCursos.numero(porcentaje)), 16, true, 0));
        card.addView(texto(ctx.getString(R.string.detalle_fechas_fmt,
                FormatoCursos.fechaCorte(c.getFechaInicio()),
                FormatoCursos.fechaCorte(c.getFechaFin())), 13, false, 2));

        List<String> nombres = new ArrayList<>();
        if (c.getTematicas() != null) {
            for (Tematica t : c.getTematicas()) {
                if (t.getNombre() != null) nombres.add(t.getNombre());
            }
        }
        card.addView(texto(nombres.isEmpty()
                ? ctx.getString(R.string.detalle_sin_tematicas)
                : ctx.getString(R.string.detalle_tematicas_fmt, String.join(", ", nombres)),
                13, false, 4));
        return card;
    }

    private TextView seccion(String titulo) {
        TextView tv = texto(titulo, 19, true, 22);
        tv.setTextColor(ContextCompat.getColor(getContext(), R.color.detalle_acento_oscuro));
        return tv;
    }

    private TextView chip(String texto, int color) {
        TextView tv = new TextView(getContext());
        tv.setText(texto);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(5), dp(12), dp(5));
        tv.setBackground(FormatoCursos.fondoRedondeado(color, dp(16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView texto(String texto, float sp, boolean negrita, int margenSuperiorDp) {
        TextView tv = new TextView(getContext());
        tv.setText(texto);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(ContextCompat.getColor(getContext(), R.color.detalle_texto));
        if (negrita) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(margenSuperiorDp);
        tv.setLayoutParams(lp);
        return tv;
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }
}
