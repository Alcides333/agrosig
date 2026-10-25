package com.agrosig.inventario.modelo.dto;

/**
 * Conteos de estado de stock de los productos activos de un usuario, en una sola consulta.
 * Los getters pueden devolver null si el usuario no tiene productos (SUM sobre cero filas).
 */
public interface ConteoStockProyeccion {
    /** Regla 11: stock = 0. */
    Long getSinStock();

    /** Regla 11: 0 &lt; stock &lt;= mínimo, con mínimo &gt; 0. */
    Long getStockBajo();

    /** Regla 10: stock &lt;= mínimo, con mínimo &gt; 0 (incluye los sin stock que tienen mínimo). */
    Long getAlertasStock();
}
