package com.agrosig.creditos.modelo.entidad;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Abono registrado sobre un crédito. Inmutable: solo se inserta, nunca se edita ni se borra.
 */
@Entity
@Table(name = "pagos_credito")
@Immutable
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "credito_id", nullable = false, updatable = false)
    private Long creditoId;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal monto;

    @Column(name = "fecha_pago", nullable = false, updatable = false)
    private LocalDateTime fechaPago;

    @Column(columnDefinition = "TEXT", updatable = false)
    private String observaciones;
}
