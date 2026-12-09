
package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoMovimiento;

@Entity
@Table(name = "movimientos_inventario")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idMovimiento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_producto", nullable = false)
    private ProductoPantalla producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoMovimiento tipoMovimiento;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(length = 30)
    private String stockOrigen;

    @Column(length = 30)
    private String stockDestino;

    @Column(precision = 10, scale = 2)
    private BigDecimal costoUnitario;

    @Column(nullable = false)
    private LocalDateTime fechaMovimiento;

    @Column(length = 250)
    private String motivo;

    @Column(length = 60)
    private String referencia;
}
