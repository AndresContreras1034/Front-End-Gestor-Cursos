package com.example.backendcursos.views;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.backendcursos.R;
import com.example.backendcursos.models.ResumenGpa;
import com.example.backendcursos.repositories.CalificacionRepository;
import com.example.backendcursos.utils.ApiError;
import com.example.backendcursos.utils.FormatoUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Pestaña GPA (HU-017): GPA, estado académico, avance, desglose por corte y proyección. */
public class GpaView extends FrameLayout {

    private View progress, error, contenido, bloquePonderado, barraCalificado, barraPendiente;
    private TextView tvError, tvValor, tvEstado, tvMensaje, tvNotaMinima, tvLeyenda, tvProyeccion;
    private LinearLayout layoutCortes;

    private final CalificacionRepository repositorio = new CalificacionRepository();
    private Call<ResumenGpa> llamada;
    private int cursoId = -1;
    private int estudianteId = -1;
    private boolean cargado = false;

    public GpaView(Context context) {
        this(context, null);
    }

    public GpaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.view_gpa, this, true);

        progress = findViewById(R.id.gpaProgress);
        error = findViewById(R.id.gpaError);
        contenido = findViewById(R.id.gpaContenido);
        bloquePonderado = findViewById(R.id.gpaPonderado);
        barraCalificado = findViewById(R.id.gpaBarraCalificado);
        barraPendiente = findViewById(R.id.gpaBarraPendiente);
        tvError = findViewById(R.id.gpaTvError);
        tvValor = findViewById(R.id.gpaTvValor);
        tvEstado = findViewById(R.id.gpaTvEstado);
        tvMensaje = findViewById(R.id.gpaTvMensaje);
        tvNotaMinima = findViewById(R.id.gpaTvNotaMinima);
        tvLeyenda = findViewById(R.id.gpaTvLeyenda);
        tvProyeccion = findViewById(R.id.gpaTvProyeccion);
        layoutCortes = findViewById(R.id.gpaCortes);

        findViewById(R.id.gpaBtnReintentar).setOnClickListener(v -> recargar());
    }

    /** Se llama al seleccionar la pestaña; solo consulta la primera vez (o tras un error). */
    public void cargar(int cursoId, int estudianteId) {
        this.cursoId = cursoId;
        this.estudianteId = estudianteId;
        if (!cargado) recargar();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (llamada != null) llamada.cancel();
        super.onDetachedFromWindow();
    }

    private void estado(View visible) {
        progress.setVisibility(visible == progress ? VISIBLE : GONE);
        error.setVisibility(visible == error ? VISIBLE : GONE);
        contenido.setVisibility(visible == contenido ? VISIBLE : GONE);
    }

    private void recargar() {
        if (cursoId == -1 || estudianteId == -1) return;
        if (llamada != null) llamada.cancel();
        estado(progress);

        Call<ResumenGpa> call = repositorio.resumenGpa(cursoId, estudianteId);
        llamada = call;
        call.enqueue(new Callback<ResumenGpa>() {
            @Override
            public void onResponse(Call<ResumenGpa> c, Response<ResumenGpa> r) {
                if (c.isCanceled() || !isAttachedToWindow()) return;
                if (r.isSuccessful() && r.body() != null) {
                    cargado = true;
                    mostrarResumen(r.body());
                } else {
                    // 403 "Debes estar inscrito..." se muestra tal cual
                    tvError.setText(ApiError.mensaje(getContext(), r));
                    estado(error);
                }
            }

            @Override
            public void onFailure(Call<ResumenGpa> c, Throwable t) {
                if (c.isCanceled() || !isAttachedToWindow()) return;
                tvError.setText(ApiError.fallo(getContext(), t));
                estado(error);
            }
        });
    }

    // ---------------- Render ----------------

    private void mostrarResumen(ResumenGpa r) {
        boolean sinGpa = r.gpa == null;

        tvValor.setText(sinGpa ? "—" : FormatoUtils.gpa(r.gpa));
        pintarEstado(r.estadoAcademico);

        if (sinGpa && r.mensaje != null && !r.mensaje.isEmpty()) {
            tvMensaje.setText(r.mensaje);
            tvMensaje.setVisibility(VISIBLE);
        } else {
            tvMensaje.setVisibility(GONE);
        }

        tvNotaMinima.setText(getContext().getString(R.string.gpa_nota_minima,
                FormatoUtils.numero(r.notaMinima)));

        // Curso sin cortes: solo GPA simple (desglose, barra y proyección vienen null)
        boolean ponderado = Boolean.TRUE.equals(r.ponderado);
        bloquePonderado.setVisibility(ponderado ? VISIBLE : GONE);
        if (ponderado) {
            pintarBarra(r);
            pintarCortes(r);
            pintarProyeccion(r);
        }
        estado(contenido);
    }

    private void pintarEstado(String estadoAcademico) {
        int texto;
        int color;
        String e = estadoAcademico != null ? estadoAcademico : "sin_notas";
        switch (e) {
            case "aprobando":
                texto = R.string.gpa_estado_aprobando;
                color = R.color.gpa_aprobando;
                break;
            case "en_riesgo":
                texto = R.string.gpa_estado_en_riesgo;
                color = R.color.gpa_en_riesgo;
                break;
            case "reprobando":
                texto = R.string.gpa_estado_reprobando;
                color = R.color.gpa_reprobando;
                break;
            default:
                texto = R.string.gpa_estado_sin_notas;
                color = R.color.gpa_sin_notas;
                break;
        }
        tvEstado.setText(texto);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(ContextCompat.getColor(getContext(), color));
        tvEstado.setBackground(bg);
    }

    private void pintarBarra(ResumenGpa r) {
        double cal = r.porcentajeCalificado != null ? r.porcentajeCalificado : 0;
        double pen = r.porcentajePendiente != null ? r.porcentajePendiente : 100 - cal;
        setPeso(barraCalificado, (float) cal);
        setPeso(barraPendiente, (float) pen);
        tvLeyenda.setText(getContext().getString(R.string.gpa_leyenda,
                FormatoUtils.numero(cal), FormatoUtils.numero(pen)));
    }

    private void setPeso(View v, float peso) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = peso;
        v.setLayoutParams(lp);
    }

    private void pintarCortes(ResumenGpa r) {
        layoutCortes.removeAllViews();
        if (r.cortes == null) return;

        for (ResumenGpa.CorteResumen c : r.cortes) {
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            card.setBackgroundColor(0xFFF2F2F2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(8));
            card.setLayoutParams(lp);

            card.addView(texto(getContext().getString(R.string.gpa_corte_titulo,
                    c.numero, FormatoUtils.numero(c.porcentaje)), 16, true, 0xFF212121));
            card.addView(texto(getContext().getString(R.string.gpa_corte_promedio,
                    c.promedio != null ? FormatoUtils.gpa(c.promedio) : "—"),
                    14, false, 0xFF212121));
            card.addView(texto(getContext().getString(R.string.gpa_corte_actividades,
                    c.actividadesCalificadas != null ? c.actividadesCalificadas : 0,
                    c.totalActividades != null ? c.totalActividades : 0),
                    14, false, 0xFF212121));
            card.addView(texto(getContext().getString(R.string.gpa_corte_fechas,
                    FormatoUtils.fechaCorte(c.fechaInicio), FormatoUtils.fechaCorte(c.fechaFin)),
                    12, false, 0xFF757575));
            layoutCortes.addView(card);
        }
    }

    private void pintarProyeccion(ResumenGpa r) {
        ResumenGpa.Proyeccion p = r.proyeccion;
        if (p == null) {
            tvProyeccion.setVisibility(GONE);
            return;
        }
        String msg;
        if (Boolean.TRUE.equals(p.yaAprobado)) {
            msg = getContext().getString(R.string.gpa_proy_aprobado);
        } else if (Boolean.FALSE.equals(p.aunPuedeAprobar)) {
            msg = getContext().getString(R.string.gpa_proy_imposible);
        } else {
            msg = getContext().getString(R.string.gpa_proy_necesitas,
                    FormatoUtils.gpa(p.notaNecesariaEnPendiente),
                    FormatoUtils.numero(r.porcentajePendiente));
        }
        tvProyeccion.setText(msg);
        tvProyeccion.setVisibility(VISIBLE);
    }

    private TextView texto(String s, float size, boolean negrita, int color) {
        TextView tv = new TextView(getContext());
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(color);
        if (negrita) tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
