package com.agrosig.creditos.modelo.dto;

import com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Valores aceptados en GET /api/creditos?estado=. Sin parámetro se listan los activos. */
public enum FiltroEstadoCredito {
    PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO, ANULADO, ALL;

    public static final Set<EstadoCredito> ACTIVOS = Collections.unmodifiableSet(
            EnumSet.of(EstadoCredito.PENDIENTE, EstadoCredito.PAGADO_PARCIAL, EstadoCredito.VENCIDO));

    public static Set<EstadoCredito> estados(FiltroEstadoCredito filtro) {
        if (filtro == null) {
            return ACTIVOS;
        }
        if (filtro == ALL) {
            return EnumSet.allOf(EstadoCredito.class);
        }
        return EnumSet.of(EstadoCredito.valueOf(filtro.name()));
    }
}
